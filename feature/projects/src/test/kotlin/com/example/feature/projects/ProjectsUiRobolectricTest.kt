package com.example.feature.projects

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.CreateOrUpdateCompanyInput
import com.example.core.database.MasterRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.master.MasterDatabase
import com.example.core.designsystem.RayaTheme
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp")
class ProjectsUiRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var masterDb: MasterDatabase
  private lateinit var storageManager: ScopedStorageManager
  private lateinit var sessionManager: CompanySessionManager
  private lateinit var masterRepo: MasterRepository
  private lateinit var workspaceRepo: CompanyWorkspaceRepository
  private lateinit var projectRepo: ProjectRepository
  private lateinit var viewModel: ProjectsViewModel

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

    runBlocking {
      val company = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(
            name = "گروه صنعتی رایا",
            internalCode = "RAYA-01",
            industry = "صنعتی",
          ),
        ) as AppResult.Success
        ).data
      sessionManager.openCompany(company.id)
    }

    viewModel = ProjectsViewModel(sessionManager, workspaceRepo, projectRepo)
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `tablet projects flow supports creating project, task, kanban transition, and gantt chart`() {
    composeTestRule.setContent {
      RayaTheme {
        ProjectsRootScreen(
          viewModel = viewModel,
          isWide = true,
        )
      }
    }

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_project_fab").fetchSemanticsNodes().isNotEmpty()
    }

    // 1. Create a new project via FAB
    composeTestRule.onNodeWithTag("add_project_fab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("project_name_input").performTextInput("نوسازی سامانه")
    composeTestRule.onNodeWithTag("project_code_input").performTextReplacement("P-202")
    composeTestRule.onNodeWithTag("save_project_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("نوسازی سامانه", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    // 2. Open project workspace
    composeTestRule.onNodeWithText("نوسازی سامانه").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("project_view_chip_LIST").fetchSemanticsNodes().isNotEmpty()
    }

    // 3. Switch to List view & create a task with accountable + multiple executors
    composeTestRule.onNodeWithTag("project_view_chip_LIST").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("empty_create_task_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("task_title_input").performTextInput("تحلیل نیازمندی‌ها")
    composeTestRule.onNodeWithTag("task_accountable_input").performTextInput("محمد حسینی")
    composeTestRule.onNodeWithTag("task_executors_input").performTextInput("زهرا کریمی، امید نوری")
    composeTestRule.onNodeWithTag("save_task_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("تحلیل نیازمندی‌ها").fetchSemanticsNodes().isNotEmpty()
    }

    // 4. Switch to Kanban Board and verify board renders
    composeTestRule.onNodeWithTag("project_view_chip_KANBAN").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("kanban_col_NEW").assertIsDisplayed()
    composeTestRule.onNodeWithText("تحلیل نیازمندی‌ها").assertIsDisplayed()

    // 5. Switch to Gantt Chart and verify Canvas renders
    composeTestRule.onNodeWithTag("project_view_chip_GANTT").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gantt_canvas").assertIsDisplayed()

    // 6. Switch to Timeline, Calendar, and Workload views
    composeTestRule.onNodeWithTag("project_view_chip_TIMELINE").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("project_timeline_list").assertIsDisplayed()

    composeTestRule.onNodeWithTag("project_view_chip_CALENDAR").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("امروز").assertIsDisplayed()

    composeTestRule.onNodeWithTag("project_view_chip_WORKLOAD").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("project_workload_list").assertIsDisplayed()
  }
}
