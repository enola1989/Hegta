package com.example.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.database.company.CompanyDatabase
import com.example.core.database.company.CompanyDatabaseMigrations
import com.example.core.database.master.MasterDatabase
import com.example.core.model.CalendarSystemType
import com.example.core.model.ProgressCalculationMode
import com.example.core.model.ProjectPriority
import com.example.core.model.ProjectStatus
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskStatusCode
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompanyMigrationAndProjectRobolectricTest {

  @get:Rule
  val migrationHelper = MigrationTestHelper(
    InstrumentationRegistry.getInstrumentation(),
    CompanyDatabase::class.java,
    emptyList(),
    FrameworkSQLiteOpenHelperFactory(),
  )

  private lateinit var context: Context
  private lateinit var masterDb: MasterDatabase
  private lateinit var storageManager: ScopedStorageManager
  private lateinit var sessionManager: CompanySessionManager
  private lateinit var masterRepo: MasterRepository
  private lateinit var projectRepo: ProjectRepository

  private val testDispatchers = object : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Unconfined
    override val io: CoroutineDispatcher = Dispatchers.Unconfined
    override val default: CoroutineDispatcher = Dispatchers.Unconfined
  }

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    storageManager = ScopedStorageManager(context, testDispatchers)
    storageManager.appPrivateRoot.deleteRecursively()
    masterDb = Room.inMemoryDatabaseBuilder(context, MasterDatabase::class.java)
      .allowMainThreadQueries()
      .addCallback(MasterDatabase.foreignKeyCallback)
      .build()
    sessionManager = CompanySessionManager(context, masterDb, storageManager, testDispatchers)
    masterRepo = MasterRepository(masterDb, storageManager, sessionManager, testDispatchers)
    projectRepo = ProjectRepository(sessionManager, testDispatchers)
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `migration 2 to 5 preserves existing company data and validates v5 schema`() {
    val dbName = "migration_company_v2_v5.db"
    migrationHelper.createDatabase(dbName, 2).apply {
      execSQL(
        """
        INSERT INTO company_profile (id, company_uuid, name, internal_code, industry, description,
          manager_name, phone, email, address, founded_date_iso, logo_rel_path, badge_rel_path,
          brand_color_hex, default_calendar, custom_settings_json, created_at, updated_at)
        VALUES ('prof-1', 'comp-1', 'شرکت پیشگام', 'PSH-01', 'عمران', '', 'مدیر عامل', '', '', '',
          NULL, NULL, NULL, '#134E4A', 'JALALI', '{}', 1000, 1000)
        """.trimIndent(),
      )
      execSQL(
        """
        INSERT INTO departments (id, parent_department_id, name, code, manager_name, description,
          created_at, updated_at, deleted_at)
        VALUES ('dept-1', NULL, 'واحد فنی', 'TECH-1', 'مهندس رضایی', '', 1000, 1000, NULL)
        """.trimIndent(),
      )
      close()
    }

    val migratedDb = migrationHelper.runMigrationsAndValidate(
      dbName,
      5,
      true,
      CompanyDatabaseMigrations.MIGRATION_2_3,
      CompanyDatabaseMigrations.MIGRATION_3_4,
      CompanyDatabaseMigrations.MIGRATION_4_5,
    )
    val cursor = migratedDb.query("SELECT name FROM company_profile WHERE id = 'prof-1'")
    assertTrue(cursor.moveToFirst())
    assertEquals("شرکت پیشگام", cursor.getString(0))
    cursor.close()
    migratedDb.close()
  }

  @Test
  fun `AC-05 to AC-08 full project hierarchy, multi-executors, multi-level subtasks, cycle rejection, and company isolation`() =
    runBlocking {
      val companyA = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(name = "شرکت الف", internalCode = "CMP-A", industry = "فنی"),
        ) as AppResult.Success
        ).data
      val companyB = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(name = "شرکت ب", internalCode = "CMP-B", industry = "تولیدی"),
        ) as AppResult.Success
        ).data

      assertTrue(sessionManager.openCompany(companyA.id) is AppResult.Success)

      // AC-05: Create Project -> Phase -> WorkPackage
      val proj = (
        projectRepo.saveProject(
          companyA.id,
          SaveProjectInput(
            code = "PRJ-101",
            name = "طراحی خط تولید",
            managerLabel = "علی مرادی",
            startDateIso = "2026-04-01",
            plannedEndDateIso = "2026-06-30",
            priority = ProjectPriority.HIGH,
            status = ProjectStatus.ACTIVE,
            progressMode = ProgressCalculationMode.WEIGHTED_AUTO,
          ),
        ) as AppResult.Success
        ).data

      val phase1 = (
        projectRepo.savePhase(
          companyA.id,
          SavePhaseInput(
            projectId = proj.id,
            title = "فاز اول: مهندسی",
            startDateIso = "2026-04-01",
            endDateIso = "2026-05-01",
            weight = 2.0,
          ),
        ) as AppResult.Success
        ).data

      val phase2 = (
        projectRepo.savePhase(
          companyA.id,
          SavePhaseInput(
            projectId = proj.id,
            title = "فاز دوم: اجرا",
            startDateIso = "2026-05-02",
            endDateIso = "2026-06-30",
            weight = 2.0,
            predecessorPhaseId = phase1.id,
          ),
        ) as AppResult.Success
        ).data

      // Phase cycle check: setting phase1 predecessor = phase2 must fail
      val phaseCycleRes = projectRepo.savePhase(
        companyA.id,
        SavePhaseInput(
          id = phase1.id,
          projectId = proj.id,
          title = phase1.title,
          startDateIso = phase1.startDateIso,
          endDateIso = phase1.endDateIso,
          weight = 2.0,
          predecessorPhaseId = phase2.id,
        ),
      )
      assertTrue(phaseCycleRes is AppResult.Error)

      assertTrue(
        projectRepo.saveWorkPackage(
          companyA.id,
          SaveWorkPackageInput(
            projectId = proj.id,
            phaseId = phase1.id,
            title = "بسته نقشه‌کشی",
            startDateIso = "2026-04-01",
            dueDateIso = "2026-04-20",
            weight = 1.0,
          ),
        ) is AppResult.Success,
      )
      val detail1 = projectRepo.observeProjectDetail(companyA.id, proj.id).first()!!
      val wp = detail1.workPackages.first()

      // AC-07: Task with Accountable + Reviewer + Multiple Executors
      val t1 = (
        projectRepo.saveTask(
          companyA.id,
          SaveTaskInput(
            taskCode = "T-101",
            projectId = proj.id,
            phaseId = phase1.id,
            workPackageId = wp.id,
            title = "مدل‌سازی سه‌بعدی",
            accountableLabel = "سارا کاظمی",
            reviewerLabel = "علی مرادی",
            executorNames = listOf("رضا احمدی", "مینا شریفی"),
            startDateIso = "2026-04-02",
            dueDateIso = "2026-04-12",
            estimatedMinutes = 240,
          ),
        ) as AppResult.Success
        ).data

      val t2 = (
        projectRepo.saveTask(
          companyA.id,
          SaveTaskInput(
            taskCode = "T-102",
            projectId = proj.id,
            phaseId = phase2.id,
            title = "تست نمونه اولیه",
            accountableLabel = "رضا احمدی",
            startDateIso = "2026-05-03",
            dueDateIso = "2026-05-20",
            statusId = TaskStatusCode.COMPLETED.code,
          ),
        ) as AppResult.Success
        ).data

      assertTrue(
        projectRepo.addTaskAssignee(companyA.id, t1.id, "حسین کریمی", TaskAssigneeRole.COLLABORATOR) is AppResult.Success,
      )

      // AC-06: Multi-level Subtasks (depth 1 -> 2 -> 3) and weighted progress propagation (AC-08)
      val s1 = (
        projectRepo.saveSubtask(
          companyA.id,
          SaveSubtaskInput(taskId = t1.id, title = "بدنه اصلی", weight = 1.0),
        ) as AppResult.Success
        ).data
      val s2 = (
        projectRepo.saveSubtask(
          companyA.id,
          SaveSubtaskInput(taskId = t1.id, parentSubtaskId = s1.id, title = "برش قطعات", weight = 1.0),
        ) as AppResult.Success
        ).data
      val s3 = (
        projectRepo.saveSubtask(
          companyA.id,
          SaveSubtaskInput(taskId = t1.id, parentSubtaskId = s2.id, title = "کنترل ابعاد", weight = 1.0),
        ) as AppResult.Success
        ).data
      assertEquals(1, s1.depthLevel)
      assertEquals(2, s2.depthLevel)
      assertEquals(3, s3.depthLevel)

      // Complete leaf s3 -> s2 -> s1 -> t1 = 100%, phase1 = 100%, project = 100% (since phase2's t2 is completed)
      assertTrue(projectRepo.toggleSubtaskCompleted(companyA.id, s3.id) is AppResult.Success)
      val updatedDetail = projectRepo.observeProjectDetail(companyA.id, proj.id).first()!!
      assertEquals(100.0, updatedDetail.tasks.first { it.id == t1.id }.progressPercent, 0.01)
      assertEquals(100.0, updatedDetail.phases.first { it.id == phase1.id }.progressPercent, 0.01)
      assertEquals(100.0, updatedDetail.project.progressPercent, 0.01)

      // Task dependencies + Cycle Rejection
      assertTrue(projectRepo.addTaskDependency(companyA.id, t1.id, t2.id, TaskDependencyType.FS, 1) is AppResult.Success)
      val cycleAttempt = projectRepo.addTaskDependency(companyA.id, t2.id, t1.id, TaskDependencyType.SS, 0)
      assertTrue("Reverse dependency must be rejected as cycle", cycleAttempt is AppResult.Error)

      // Time entries sum into actualMinutes
      assertTrue(projectRepo.addTimeEntry(companyA.id, t1.id, "رضا احمدی", "2026-04-03", 90) is AppResult.Success)
      assertTrue(projectRepo.addTimeEntry(companyA.id, t1.id, "مینا شریفی", "2026-04-04", 45) is AppResult.Success)
      val t1Bundle = projectRepo.observeTaskDetail(companyA.id, t1.id).first()!!
      assertEquals(3, t1Bundle.assignees.size)
      assertEquals(135, t1Bundle.task.actualMinutes)

      // Switch to Company B -> 0 projects, 0 tasks (AC-02 isolation)
      assertTrue(sessionManager.openCompany(companyB.id) is AppResult.Success)
      assertEquals(0, projectRepo.observeProjects(companyB.id).first().size)
      assertEquals(0, projectRepo.observeAllTasks(companyB.id).first().size)
    }
}
