package com.example.feature.operations

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.CreateOrUpdateCompanyInput
import com.example.core.database.MasterRepository
import com.example.core.database.PeopleAndAssetsRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.ReportExportHelper
import com.example.core.database.ReportsRepository
import com.example.core.database.SaveProjectInput
import com.example.core.database.StrategyAndRiskRepository
import com.example.core.database.master.MasterDatabase
import com.example.core.designsystem.RayaTheme
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp")
class OperationsUiRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var masterDb: MasterDatabase
  private lateinit var storageManager: ScopedStorageManager
  private lateinit var sessionManager: CompanySessionManager
  private lateinit var masterRepo: MasterRepository
  private lateinit var workspaceRepo: CompanyWorkspaceRepository
  private lateinit var projectRepo: ProjectRepository
  private lateinit var peopleRepo: PeopleAndAssetsRepository
  private lateinit var strategyRepo: StrategyAndRiskRepository
  private lateinit var reportsRepo: ReportsRepository
  private lateinit var exportHelper: ReportExportHelper
  private lateinit var viewModel: OperationsViewModel
  private lateinit var companyId: String
  private lateinit var projectId: String

  private val testDispatchers = object : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Main.immediate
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
    workspaceRepo = CompanyWorkspaceRepository(sessionManager, masterRepo, storageManager, testDispatchers)
    projectRepo = ProjectRepository(sessionManager, testDispatchers)
    peopleRepo = PeopleAndAssetsRepository(sessionManager, storageManager, testDispatchers)
    strategyRepo = StrategyAndRiskRepository(sessionManager, testDispatchers)
    reportsRepo = ReportsRepository(sessionManager, testDispatchers)
    exportHelper = ReportExportHelper(context, testDispatchers)

    runBlocking {
      val company = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(name = "هلدینگ عملیات هگتا", internalCode = "OPS-UI", industry = "فناوری"),
        ) as AppResult.Success
        ).data
      companyId = company.id
      sessionManager.openCompany(companyId)
      projectId = (
        projectRepo.saveProject(
          companyId,
          SaveProjectInput(
            code = "PRJ-OPS-UI",
            name = "پروژه زیرساخت",
            startDateIso = "2026-01-01",
            plannedEndDateIso = "2026-12-30",
          ),
        ) as AppResult.Success
        ).data.id
    }

    viewModel = OperationsViewModel(
      sessionManager = sessionManager,
      workspaceRepository = workspaceRepo,
      projectRepository = projectRepo,
      peopleAndAssetsRepository = peopleRepo,
      strategyAndRiskRepository = strategyRepo,
      reportsRepository = reportsRepo,
      reportExportHelper = exportHelper,
    )
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `operations flow covers objectives KPIs, risk to task conversion, and report switching`() {
    composeTestRule.setContent {
      RayaTheme {
        OperationsRootScreen(viewModel = viewModel, isWide = true)
      }
    }

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_objective_fab").fetchSemanticsNodes().isNotEmpty()
    }

    // 1. Create Objective -> Add KPI -> Log KPI record
    composeTestRule.onNodeWithTag("add_objective_fab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("objective_title_input").performScrollTo().performTextInput("ارتقای رضایت کارفرما")
    composeTestRule.onNodeWithTag("save_objective_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_kpi_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("add_kpi_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("kpi_name_input").performScrollTo().performTextInput("امتیاز نظرسنجی")
    composeTestRule.onNodeWithTag("save_kpi_button").performClick()

    val createdObjective = runBlocking { strategyRepo.observeObjectives(companyId).first().single() }
    composeTestRule.waitUntil(5_000) {
      val detail = runBlocking { strategyRepo.observeObjectiveDetail(companyId, createdObjective.id).first() }
      detail != null && detail.kpis.isNotEmpty()
    }
    val kpiId = runBlocking {
      strategyRepo.observeObjectiveDetail(companyId, createdObjective.id).first()!!.kpis.single().id
    }
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("record_kpi_button_$kpiId").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("record_kpi_button_$kpiId").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("kpi_record_value_input").performTextInput("90")
    composeTestRule.onNodeWithTag("save_kpi_record_button").performClick()

    // 2. Switch to Risks & Issues -> Create critical risk -> Convert to task
    composeTestRule.onNodeWithTag("tab_risks_issues").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_risk_fab").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("add_risk_fab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("risk_title_input").performScrollTo().performTextInput("ریسک تاخیر تجهیزات")
    composeTestRule.onNodeWithTag("risk_prob_5").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("risk_impact_5").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("save_risk_button").performClick()

    composeTestRule.waitUntil(5_000) {
      runBlocking { strategyRepo.observeRisks(companyId).first().isNotEmpty() }
    }
    val riskId = runBlocking { strategyRepo.observeRisks(companyId).first().single().id }
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("convert_risk_button_$riskId").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("convert_risk_button_$riskId").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("پروژه زیرساخت", substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onAllNodesWithText("پروژه زیرساخت", substring = true).onFirst().performClick()

    composeTestRule.waitUntil(5_000) {
      runBlocking { projectRepo.observeProjectDetail(companyId, projectId).first()!!.tasks.isNotEmpty() }
    }
    val projectTasks = runBlocking { projectRepo.observeProjectDetail(companyId, projectId).first()!!.tasks }
    assertTrue(projectTasks.any { it.taskCode.startsWith("RSK-") })

    // 3. Switch to Reports -> Verify real reports load when switching chips
    composeTestRule.onNodeWithTag("tab_reports_analytics").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("report_chip_RISKS_ISSUES").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("report_chip_RISKS_ISSUES").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("report_row_0").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("report_chip_GOALS_KPIS").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("report_row_0").fetchSemanticsNodes().isNotEmpty()
    }
  }
}
