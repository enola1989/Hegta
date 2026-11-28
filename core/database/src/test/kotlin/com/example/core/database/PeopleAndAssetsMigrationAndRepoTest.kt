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
import com.example.core.model.AssetStatus
import com.example.core.model.CollaborationStatus
import com.example.core.model.MaintenanceRecordType
import com.example.core.model.MaintenanceStatus
import com.example.core.model.PerformanceCriterionScore
import com.example.core.model.TaskStatusCode
import com.example.core.model.WorkHistoryEventType
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PeopleAndAssetsMigrationAndRepoTest {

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
  private lateinit var peopleAssetsRepo: PeopleAndAssetsRepository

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
    peopleAssetsRepo = PeopleAndAssetsRepository(sessionManager, storageManager, testDispatchers)
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `AC-21 migration 2 to 3 preserves v2 projects and tasks and creates Phase 3 tables`() {
    val dbName = "migration_company_v2_v3.db"
    migrationHelper.createDatabase(dbName, 2).apply {
      execSQL(
        """
        INSERT INTO projects (
          id, code, name, description, manager_person_id, manager_label, calendar_id,
          start_date_iso, planned_end_date_iso, actual_end_date_iso, priority, status,
          progress_percent, progress_mode, is_template, created_at, updated_at, deleted_at
        ) VALUES (
          'proj-v2-1', 'PRJ-V2', 'پروژه نسخه ۲', '', NULL, 'مدیر پروژه', NULL,
          '2026-01-01', '2026-06-01', NULL, 'MEDIUM', 'ACTIVE',
          40.0, 'WEIGHTED_AUTO', 0, 1000, 1000, NULL
        )
        """.trimIndent(),
      )
      execSQL(
        """
        INSERT INTO tasks (
          id, task_code, project_id, phase_id, work_package_id, title, description,
          accountable_person_id, accountable_label, reviewer_person_id, reviewer_label,
          start_date_iso, due_date_iso, actual_end_date_iso, priority, status_id,
          progress_percent, weight, estimated_minutes, actual_minutes, blockers_text,
          expected_output, delivered_output, is_approved, approved_at, is_template,
          created_at, updated_at, deleted_at
        ) VALUES (
          'task-v2-1', 'TSK-V2', 'proj-v2-1', NULL, NULL, 'وظیفه محفوظ', '',
          NULL, 'سارا رضایی', NULL, '',
          '2026-01-01', '2026-02-01', NULL, 'HIGH', 'IN_PROGRESS',
          20.0, 1.0, 120, 60, '', '', '', 0, NULL, 0,
          1000, 1000, NULL
        )
        """.trimIndent(),
      )
      close()
    }

    val migratedDb = migrationHelper.runMigrationsAndValidate(
      dbName,
      3,
      true,
      CompanyDatabaseMigrations.MIGRATION_2_3,
    )
    migratedDb.query("SELECT name FROM projects WHERE id = 'proj-v2-1'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("پروژه نسخه ۲", cursor.getString(0))
    }
    migratedDb.query("SELECT title FROM tasks WHERE id = 'task-v2-1'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("وظیفه محفوظ", cursor.getString(0))
    }
    migratedDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='people'").use { cursor ->
      assertTrue(cursor.moveToFirst())
    }
    migratedDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='assets'").use { cursor ->
      assertTrue(cursor.moveToFirst())
    }
    migratedDb.close()
  }

  @Test
  fun `AC-09 AC-10 AC-02 full people HR lifecycle, asset assignment & maintenance, and strict company isolation`() =
    runBlocking {
      val compA = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(name = "شرکت اول", internalCode = "CMP-A", industry = "صنعت"),
        ) as AppResult.Success
        ).data
      val compB = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(name = "شرکت دوم", internalCode = "CMP-B", industry = "فناوری"),
        ) as AppResult.Success
        ).data

      sessionManager.openCompany(compA.id)

      // 1. Create a person (pure HR resource, no login account)
      val person = (
        peopleAssetsRepo.savePerson(
          compA.id,
          SavePersonInput(
            internalCode = "EMP-101",
            fullName = "مهسا کریمی",
            jobTitle = "مهندس ناظر",
            phone = "09120001122",
            hireDateIso = "2026-01-10",
            collaborationStatus = CollaborationStatus.ACTIVE,
            specialtiesText = "کنترل کیفیت، بازرسی فنی",
          ),
        ) as AppResult.Success
        ).data

      // Update job title -> auto logs ROLE_CHANGE in work history
      peopleAssetsRepo.savePerson(
        compA.id,
        SavePersonInput(
          id = person.id,
          internalCode = "EMP-101",
          fullName = "مهسا کریمی",
          jobTitle = "سرپرست کنترل کیفیت",
          hireDateIso = "2026-01-10",
          collaborationStatus = CollaborationStatus.ACTIVE,
        ),
      )

      // Add skill -> auto logs SKILL_GAINED
      assertTrue(
        peopleAssetsRepo.addSkillToPerson(
          companyId = compA.id,
          personId = person.id,
          skillName = "بازرسی غیرمخرب NDT",
          category = "فنی",
          proficiencyLevel = 5,
          yearsExperience = 4,
        ) is AppResult.Success,
      )

      // Add qualification
      assertTrue(
        peopleAssetsRepo.saveQualification(
          compA.id,
          SaveQualificationInput(
            personId = person.id,
            title = "گواهینامه سطح ۲ ISO-9712",
            issuer = "انجمن کیفیت",
            obtainedDateIso = "2025-11-01",
            certificateCode = "NDT-998",
          ),
        ) is AppResult.Success,
      )

      // Create project and two tasks assigned to مهسا کریمی (one completed on time, one overdue)
      val project = (
        projectRepo.saveProject(
          compA.id,
          SaveProjectInput(
            code = "PRJ-301",
            name = "خط تولید جدید",
            managerLabel = "مهسا کریمی",
            startDateIso = "2026-01-01",
            plannedEndDateIso = "2026-12-20",
          ),
        ) as AppResult.Success
        ).data

      val task1 = (
        projectRepo.saveTask(
          compA.id,
          SaveTaskInput(
            taskCode = "T-1",
            projectId = project.id,
            title = "تست اولیه تجهیزات",
            accountableLabel = "مهسا کریمی",
            startDateIso = "2026-02-01",
            dueDateIso = LocalDate.now().plusDays(10).toString(),
            statusId = TaskStatusCode.COMPLETED.code,
            progressPercent = 100.0,
          ),
        ) as AppResult.Success
        ).data

      projectRepo.saveTask(
        compA.id,
        SaveTaskInput(
          taskCode = "T-2",
          projectId = project.id,
          title = "کالیبراسیون سنسور",
          accountableLabel = "مهسا کریمی",
          startDateIso = "2026-02-10",
          dueDateIso = "2026-02-20",
          statusId = TaskStatusCode.IN_PROGRESS.code,
          progressPercent = 40.0,
        ),
      )

      // Add configurable performance review -> computes weighted average & real completed/on-time snapshot
      val review = (
        peopleAssetsRepo.savePerformanceReview(
          compA.id,
          SavePerformanceReviewInput(
            personId = person.id,
            periodLabel = "ارزیابی فصل اول",
            reviewDateIso = "2026-03-10",
            reviewerLabel = "مدیر فنی",
            criteriaScores = listOf(
              PerformanceCriterionScore("کیفیت کار", 90.0, 2.0),
              PerformanceCriterionScore("زمان‌بندی", 75.0, 1.0),
            ),
            strengths = "دقت بالا در کنترل کیفیت",
          ),
        ) as AppResult.Success
        ).data

      assertEquals(85.0, review.overallScorePercent, 0.01)
      assertEquals(1, review.taskCompletedSnapshotCount)
      assertEquals(1, review.taskOnTimeSnapshotCount)

      val personDetail = peopleAssetsRepo.observePersonDetail(compA.id, person.id, todayIso = "2026-03-10").first()!!
      assertEquals(1, personDetail.skills.size)
      assertEquals(1, personDetail.qualifications.size)
      assertEquals(3, personDetail.workHistory.size) // JOINED + ROLE_CHANGE + SKILL_GAINED
      assertEquals(WorkHistoryEventType.SKILL_GAINED, personDetail.workHistory.first().eventType)
      assertEquals(1, personDetail.taskMetrics.participatedProjectsCount)
      assertEquals(2, personDetail.taskMetrics.assignedTasksCount)
      assertEquals(1, personDetail.taskMetrics.completedTasksCount)
      assertEquals(1, personDetail.taskMetrics.overdueTasksCount)

      // 2. Asset lifecycle: Create -> Assign to Project & Task -> Return -> Maintenance Breakdown -> Completed
      val asset = (
        peopleAssetsRepo.saveAsset(
          compA.id,
          SaveAssetInput(
            assetCode = "AST-501",
            name = "دوربین حرارتی صنعتی",
            serialNumber = "FLIR-8821",
            categoryLabel = "ابزار دقیق",
            brand = "FLIR",
            model = "E8",
            location = "انبار مرکزی",
            status = AssetStatus.READY,
            serviceIntervalDays = 90,
          ),
        ) as AppResult.Success
        ).data

      assertTrue(
        peopleAssetsRepo.assignAsset(
          compA.id,
          AssignAssetInput(
            assetId = asset.id,
            projectId = project.id,
            taskId = task1.id,
            personId = person.id,
            assignedDateIso = "2026-03-01",
            conditionNotes = "تحویل سالم همراه کیف",
          ),
        ) is AppResult.Success,
      )

      var assetDetail = peopleAssetsRepo.observeAssetDetail(compA.id, asset.id).first()!!
      assertEquals(AssetStatus.IN_USE, assetDetail.asset.status)
      assertEquals(project.id, assetDetail.asset.assignedProjectId)
      assertEquals(1, assetDetail.assignments.size)
      assertNull(assetDetail.assignments.first().returnedDateIso)

      // Verify ProjectRepository & PersonDetailBundle reflect assigned asset
      val updatedPersonDetail = peopleAssetsRepo.observePersonDetail(compA.id, person.id).first()!!
      assertEquals(1, updatedPersonDetail.assignedAssets.size)
      val projectBundle = projectRepo.observeProjectDetail(compA.id, project.id).first()!!
      assertEquals(1, projectBundle.assignedAssets.size)

      // Return asset -> status becomes READY and assignment gets returnedDateIso
      assertTrue(peopleAssetsRepo.returnAsset(compA.id, asset.id, "2026-03-05", "سالم برگشت داده شد") is AppResult.Success)
      assetDetail = peopleAssetsRepo.observeAssetDetail(compA.id, asset.id).first()!!
      assertEquals(AssetStatus.READY, assetDetail.asset.status)
      assertEquals("2026-03-05", assetDetail.assignments.first().returnedDateIso)

      // Log breakdown maintenance IN_PROGRESS -> asset switches to UNDER_MAINTENANCE
      assertTrue(
        peopleAssetsRepo.saveMaintenanceRecord(
          compA.id,
          SaveMaintenanceInput(
            assetId = asset.id,
            recordType = MaintenanceRecordType.BREAKDOWN,
            maintenanceStatus = MaintenanceStatus.IN_PROGRESS,
            issueDescription = "خطای کالیبراسیون لنز",
            reportedDateIso = "2026-03-08",
            handlerPersonId = person.id,
            nonFinancialCostNote = "تعویض سنسور تحت پوشش گارانتی",
          ),
        ) is AppResult.Success,
      )
      assetDetail = peopleAssetsRepo.observeAssetDetail(compA.id, asset.id).first()!!
      assertEquals(AssetStatus.UNDER_MAINTENANCE, assetDetail.asset.status)

      // Log completed preventive maintenance -> asset returns to READY and nextServiceDateIso computed (+90 days)
      val maintId = assetDetail.maintenanceRecords.first().id
      assertTrue(
        peopleAssetsRepo.saveMaintenanceRecord(
          compA.id,
          SaveMaintenanceInput(
            id = maintId,
            assetId = asset.id,
            recordType = MaintenanceRecordType.PREVENTIVE,
            maintenanceStatus = MaintenanceStatus.COMPLETED,
            issueDescription = "کالیبراسیون و سرویس کامل انجام شد",
            reportedDateIso = "2026-03-08",
            repairEndDateIso = "2026-03-10",
            replacedParts = "درپوش محافظ لنز",
            nonFinancialCostNote = "بدون هزینه مالی (مصرفی انبار)",
          ),
        ) is AppResult.Success,
      )
      assetDetail = peopleAssetsRepo.observeAssetDetail(compA.id, asset.id).first()!!
      assertEquals(AssetStatus.READY, assetDetail.asset.status)
      assertEquals("2026-03-10", assetDetail.asset.lastServiceDateIso)
      assertEquals("2026-06-08", assetDetail.asset.nextServiceDateIso)

      // 3. Cross-company isolation check (AC-02)
      sessionManager.openCompany(compB.id)
      val compBPeople = peopleAssetsRepo.observePeople(compB.id).first()
      val compBAssets = peopleAssetsRepo.observeAssets(compB.id).first()
      assertEquals(0, compBPeople.size)
      assertEquals(0, compBAssets.size)
    }
}
