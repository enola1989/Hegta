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
import com.example.core.model.AppLanguage
import com.example.core.model.AssetStatus
import com.example.core.model.CorrectiveActionStatus
import com.example.core.model.DashboardWidgetType
import com.example.core.model.DocumentType
import com.example.core.model.IssueSeverity
import com.example.core.model.KpiDirection
import com.example.core.model.MeetingStatus
import com.example.core.model.NumeralMode
import com.example.core.model.ObjectiveScope
import com.example.core.model.ProjectPriority
import com.example.core.model.ReportType
import com.example.core.model.RiskLevel
import com.example.core.model.TaskStatusCode
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpsMigrationAndRepoTest {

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
  private lateinit var peopleRepo: PeopleAndAssetsRepository
  private lateinit var docsRepo: DocsAndMeetingsRepository
  private lateinit var strategyRepo: StrategyAndRiskRepository
  private lateinit var reportsRepo: ReportsRepository
  private lateinit var exportHelper: ReportExportHelper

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
    peopleRepo = PeopleAndAssetsRepository(sessionManager, storageManager, testDispatchers)
    docsRepo = DocsAndMeetingsRepository(sessionManager, storageManager, testDispatchers)
    strategyRepo = StrategyAndRiskRepository(sessionManager, testDispatchers)
    reportsRepo = ReportsRepository(sessionManager, testDispatchers)
    exportHelper = ReportExportHelper(context, testDispatchers)
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `migration 3 to 4 to 5 preserves existing data and validates Phase 5 schema`() {
    val dbName = "migration_company_v3_to_v5.db"
    migrationHelper.createDatabase(dbName, 3).apply {
      execSQL(
        """
        INSERT INTO projects (
          id, code, name, description, manager_person_id, manager_label, calendar_id,
          start_date_iso, planned_end_date_iso, actual_end_date_iso, priority, status,
          progress_percent, progress_mode, is_template, created_at, updated_at, deleted_at
        ) VALUES (
          'proj-v3-keep', 'PRJ-KEEP', 'پروژه ماندگار', '', NULL, 'مدیر', NULL,
          '2026-01-01', '2026-12-30', NULL, 'HIGH', 'ACTIVE',
          40.0, 'WEIGHTED_AUTO', 0, 1000, 1000, NULL
        )
        """.trimIndent(),
      )
      close()
    }

    val migratedDb = migrationHelper.runMigrationsAndValidate(
      dbName,
      5,
      true,
      CompanyDatabaseMigrations.MIGRATION_3_4,
      CompanyDatabaseMigrations.MIGRATION_4_5,
    )

    migratedDb.query("SELECT name FROM projects WHERE id = 'proj-v3-keep'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("پروژه ماندگار", cursor.getString(0))
    }

    migratedDb.execSQL(
      """
      INSERT INTO objectives (
        id, scope, project_id, project_label, title, description, owner_person_id, owner_label,
        start_date_iso, due_date_iso, priority, status, progress_percent, created_at, updated_at, deleted_at
      ) VALUES (
        'obj-v5', 'COMPANY', NULL, '', 'افزایش کیفیت تحویل', '', NULL, 'مدیرعامل',
        '2026-01-01', '2026-12-30', 'HIGH', 'ACTIVE', 0.0, 2000, 2000, NULL
      )
      """.trimIndent(),
    )
    migratedDb.query("SELECT title FROM objectives WHERE id = 'obj-v5'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("افزایش کیفیت تحویل", cursor.getString(0))
    }
    migratedDb.close()
  }

  @Test
  fun `objectives KPI recalculation, risk matrix, and atomic conversions persist properly`() = runBlocking {
    val company = (
      masterRepo.createOrUpdateCompany(
        CreateOrUpdateCompanyInput(name = "هلدینگ هگتا", internalCode = "HEG-05", industry = "فناوری"),
      ) as AppResult.Success
      ).data
    sessionManager.openCompany(company.id)

    val projectId = (
      projectRepo.saveProject(
        company.id,
        SaveProjectInput(
          code = "PRJ-OPS",
          name = "پروژه استراتژیک",
          startDateIso = "2026-01-01",
          plannedEndDateIso = "2026-12-30",
        ),
      ) as AppResult.Success
      ).data.id

    val personId = (
      peopleRepo.savePerson(
        company.id,
        SavePersonInput(
          internalCode = "EMP-501",
          fullName = "سارا محمدی",
          hireDateIso = "2024-01-01",
        ),
      ) as AppResult.Success
      ).data.id

    // Objectives & KPI attainment auto calculation
    val objId = (
      strategyRepo.saveObjective(
        company.id,
        SaveObjectiveInput(
          scope = ObjectiveScope.PROJECT,
          projectId = projectId,
          title = "بهبود تحویل به‌موقع",
          ownerPersonId = personId,
          startDateIso = "2026-01-01",
          dueDateIso = "2026-12-30",
          priority = ProjectPriority.HIGH,
        ),
      ) as AppResult.Success
      ).data

    val kpiId = (
      strategyRepo.saveKpi(
        company.id,
        SaveKpiInput(
          objectiveId = objId,
          name = "نرخ تحویل به‌موقع",
          unit = "%",
          targetValue = 100.0,
          currentValue = 50.0,
          direction = KpiDirection.HIGHER_BETTER,
        ),
      ) as AppResult.Success
      ).data

    assertTrue(
      strategyRepo.addKpiRecord(
        company.id,
        SaveKpiRecordInput(
          kpiId = kpiId,
          recordedDateIso = "2026-05-01",
          periodLabel = "اردیبهشت",
          actualValue = 80.0,
        ),
      ) is AppResult.Success,
    )

    val detail = strategyRepo.observeObjectiveDetail(company.id, objId).first()
    assertNotNull(detail)
    assertEquals(80.0, detail!!.kpis.single().attainmentPercent, 0.5)
    assertEquals(80.0, detail.objective.progressPercent, 0.5)

    // Risk 5x5 matrix & atomic task conversion
    assertEquals(RiskLevel.LOW, computeRiskLevel(1, 2))
    assertEquals(RiskLevel.MEDIUM, computeRiskLevel(3, 3))
    assertEquals(RiskLevel.HIGH, computeRiskLevel(4, 3))
    assertEquals(RiskLevel.CRITICAL, computeRiskLevel(5, 5))

    val riskId = (
      strategyRepo.saveRisk(
        company.id,
        SaveRiskInput(
          projectId = projectId,
          title = "تاخیر تامین سرور",
          probabilityScore = 5,
          impactScore = 4,
          ownerPersonId = personId,
          identifiedDateIso = "2026-05-01",
        ),
      ) as AppResult.Success
      ).data

    val convertedRiskTaskId = (strategyRepo.convertRiskToTask(company.id, riskId) as AppResult.Success).data
    val riskItem = strategyRepo.observeRisks(company.id).first().single()
    assertEquals(RiskLevel.CRITICAL, riskItem.riskLevel)
    assertEquals(convertedRiskTaskId, riskItem.convertedTaskId)
    assertTrue(riskItem.convertedTaskCode!!.startsWith("RSK-"))

    // Issue + Corrective Action + atomic task conversion
    val issueId = (
      strategyRepo.saveIssue(
        company.id,
        SaveIssueInput(
          projectId = projectId,
          title = "اختلال در شبکه آزمایشگاه",
          reportedDateIso = "2026-05-02",
          ownerPersonId = personId,
          severity = IssueSeverity.BLOCKER,
        ),
      ) as AppResult.Success
      ).data

    val actionRes = strategyRepo.saveCorrectiveAction(
      company.id,
      SaveCorrectiveActionInput(
        issueId = issueId,
        title = "تعویض سوئیچ پشتیبان",
        responsiblePersonId = personId,
        status = CorrectiveActionStatus.DONE,
      ),
    )
    assertTrue(actionRes is AppResult.Success)
    assertEquals(1, strategyRepo.observeAllCorrectiveActions(company.id).first().size)

    val convertedIssueTaskId = (strategyRepo.convertIssueToTask(company.id, issueId) as AppResult.Success).data
    val issueItem = strategyRepo.observeIssues(company.id).first().single()
    assertEquals(convertedIssueTaskId, issueItem.convertedTaskId)
    assertTrue(issueItem.convertedTaskCode!!.startsWith("ISS-"))

    val projectDetail = projectRepo.observeProjectDetail(company.id, projectId).first()!!
    assertTrue(projectDetail.tasks.any { it.id == convertedRiskTaskId })
    assertTrue(projectDetail.tasks.any { it.id == convertedIssueTaskId })
  }

  @Test
  fun `reports repository generates all 11 reports and exports valid UTF-8 BOM CSV and PDF bytes`() = runBlocking {
    val company = (
      masterRepo.createOrUpdateCompany(
        CreateOrUpdateCompanyInput(name = "گروه مهندسی هگتا", internalCode = "HEG-RPT", industry = "فناوری"),
      ) as AppResult.Success
      ).data
    sessionManager.openCompany(company.id)

    val projectId = (
      projectRepo.saveProject(
        company.id,
        SaveProjectInput(
          code = "PRJ-RPT",
          name = "پروژه گزارش‌گیری",
          startDateIso = "2026-01-01",
          plannedEndDateIso = "2026-12-30",
        ),
      ) as AppResult.Success
      ).data.id
    val taskId = (
      projectRepo.saveTask(
        company.id,
        SaveTaskInput(
          taskCode = "TSK-RPT-1",
          projectId = projectId,
          title = "وظیفه عقب‌افتاده نمونه",
          startDateIso = "2025-01-01",
          dueDateIso = "2025-02-01",
          statusId = TaskStatusCode.IN_PROGRESS.code,
        ),
      ) as AppResult.Success
      ).data.id
    assertNotNull(taskId)

    val personId = (
      peopleRepo.savePerson(
        company.id,
        SavePersonInput(internalCode = "P-RPT", fullName = "رضا کریمی", hireDateIso = "2024-01-01"),
      ) as AppResult.Success
      ).data.id
    val assetId = (
      peopleRepo.saveAsset(
        company.id,
        SaveAssetInput(
          assetCode = "AST-RPT",
          name = "ژنراتور صنعتی",
          status = AssetStatus.UNDER_MAINTENANCE,
          custodianPersonId = personId,
          nextServiceDateIso = "2026-06-01",
        ),
      ) as AppResult.Success
      ).data.id
    peopleRepo.saveMaintenanceRecord(
      company.id,
      SaveMaintenanceInput(
        assetId = assetId,
        issueDescription = "سرویس دوره‌ای و بررسی ژنراتور",
        reportedDateIso = "2026-05-05",
      ),
    )
    docsRepo.saveDocument(
      company.id,
      SaveDocumentInput(
        documentNumber = "D-RPT-1",
        title = "سند فنی",
        documentType = DocumentType.TECHNICAL,
        docDateIso = "2026-05-01",
        projectId = projectId,
      ),
    )
    docsRepo.saveMeeting(
      company.id,
      SaveMeetingInput(
        title = "جلسه هم‌افزایی",
        meetingDateIso = "2026-05-10",
        projectId = projectId,
        status = MeetingStatus.HELD,
      ),
    )
    strategyRepo.saveObjective(
      company.id,
      SaveObjectiveInput(
        title = "هدف کلان",
        startDateIso = "2026-01-01",
        dueDateIso = "2026-12-30",
      ),
    )
    strategyRepo.saveRisk(
      company.id,
      SaveRiskInput(
        projectId = projectId,
        title = "ریسک تست",
        probabilityScore = 4,
        impactScore = 4,
        identifiedDateIso = "2026-05-01",
      ),
    )

    val snapshot = reportsRepo.observeDashboardSnapshot(company.id).first()
    assertEquals(1, snapshot.totalProjects)
    assertEquals(1, snapshot.overdueTasks)
    assertEquals(1, snapshot.totalAssets)
    assertEquals(1, snapshot.maintenanceAssets)
    assertEquals(1, snapshot.highCriticalRisks)

    for (reportType in ReportType.entries) {
      val result = reportsRepo.generateReport(company.id, reportType)
      assertTrue("Expected success for $reportType", result is AppResult.Success)
      val report = (result as AppResult.Success).data
      assertTrue("Expected headers for $reportType", report.headers.isNotEmpty())
      assertTrue("Expected rows for $reportType", report.rows.isNotEmpty())

      val csvBytes = exportHelper.buildCsvBytes(report)
      assertTrue(csvBytes.size > 3)
      // Verify UTF-8 BOM (EF BB BF)
      assertEquals(0xEF.toByte(), csvBytes[0])
      assertEquals(0xBB.toByte(), csvBytes[1])
      assertEquals(0xBF.toByte(), csvBytes[2])

      val pdfBytes = exportHelper.buildPdfBytes(report)
      val pdfHeader = String(pdfBytes.copyOfRange(0, minOf(4, pdfBytes.size)))
      assertEquals("%PDF", pdfHeader)
    }
  }

  @Test
  fun `language and dashboard widget preferences persist and sync numeral mode`() = runBlocking {
    assertEquals(AppLanguage.FA, masterRepo.observeAppLanguage().first())

    masterRepo.setAppLanguage(AppLanguage.EN, autoAlignNumeralMode = true)
    assertEquals(AppLanguage.EN, masterRepo.observeAppLanguage().first())
    assertEquals(NumeralMode.LATIN, masterRepo.observeNumeralMode().first())

    masterRepo.setAppLanguage(AppLanguage.FA, autoAlignNumeralMode = true)
    assertEquals(AppLanguage.FA, masterRepo.observeAppLanguage().first())
    assertEquals(NumeralMode.PERSIAN, masterRepo.observeNumeralMode().first())

    val defaults = masterRepo.observeDashboardWidgets().first()
    assertEquals(DashboardWidgetType.entries.size, defaults.size)
    assertTrue(defaults.all { it.visible })

    val customized = defaults.map {
      if (it.type == DashboardWidgetType.PROJECTS_COMPLETED) it.copy(visible = false) else it
    }
    masterRepo.saveDashboardWidgets(customized)
    val saved = masterRepo.observeDashboardWidgets().first()
    assertFalse(saved.first { it.type == DashboardWidgetType.PROJECTS_COMPLETED }.visible)

    masterRepo.resetDashboardWidgets()
    val reset = masterRepo.observeDashboardWidgets().first()
    assertTrue(reset.all { it.visible })
  }
}
