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
import org.junit.Assert.assertTrue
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

  @Test
  fun `overview collapsible phases, project role registration, and project member pickers work end to end`() {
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

    // Create and open a project
    composeTestRule.onNodeWithTag("add_project_fab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("project_name_input").performTextInput("پلتفرم هگتا")
    composeTestRule.onNodeWithTag("project_code_input").performTextReplacement("HEG-101")
    composeTestRule.onNodeWithTag("save_project_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("پلتفرم هگتا", substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("پلتفرم هگتا").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_phase_button").fetchSemanticsNodes().isNotEmpty()
    }

    // 1. Add a phase and verify expand/collapse drawer behavior
    composeTestRule.onNodeWithTag("add_phase_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("phase_title_input").performTextInput("فاز طراحی")
    composeTestRule.onNodeWithTag("save_phase_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("phase_expand_toggle_فاز طراحی").fetchSemanticsNodes().isNotEmpty()
    }
    // Collapsed initially
    assertTrue(
      composeTestRule.onAllNodesWithTag("add_wp_button_فاز طراحی").fetchSemanticsNodes().isEmpty(),
    )
    // Expand phase
    composeTestRule.onNodeWithTag("phase_expand_toggle_فاز طراحی").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_wp_button_فاز طراحی").fetchSemanticsNodes().isNotEmpty()
    }
    // Collapse phase again
    composeTestRule.onNodeWithTag("phase_expand_toggle_فاز طراحی").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_wp_button_فاز طراحی").fetchSemanticsNodes().isEmpty()
    }

    // 2. Add a project member with a role -> role auto-registers as selectable project role
    composeTestRule.onNodeWithTag("member_name_input").performScrollTo().performTextInput("علیرضا محمدی")
    composeTestRule.onNodeWithTag("member_role_input").performScrollTo().performTextInput("معمار نرم‌افزار")
    composeTestRule.onNodeWithTag("add_member_button").performScrollTo().performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("registered_role_chip_معمار نرم‌افزار").fetchSemanticsNodes().isNotEmpty()
    }

    // Select registered role chip when adding second member
    composeTestRule.onNodeWithTag("member_name_input").performScrollTo().performTextInput("نگار رضایی")
    composeTestRule.onNodeWithTag("member_role_pick_معمار نرم‌افزار").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("add_member_button").performScrollTo().performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("edit_member_نگار رضایی").fetchSemanticsNodes().isNotEmpty()
    }

    // Register an additional role directly for this project
    composeTestRule.onNodeWithTag("new_project_role_input").performScrollTo().performTextInput("تحلیلگر ارشد")
    composeTestRule.onNodeWithTag("add_project_role_button").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("registered_role_chip_تحلیلگر ارشد").fetchSemanticsNodes().isNotEmpty()
    }

    // 3. Re-expand phase, open WorkPackageEditorDialog, verify project member picker appears
    composeTestRule.onNodeWithTag("phase_expand_toggle_فاز طراحی").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_wp_button_فاز طراحی").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("add_wp_button_فاز طراحی").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("wp_owner_member_علیرضا محمدی").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("wp_title_input").performTextInput("بسته معماری پایه")
    composeTestRule.onNodeWithTag("wp_owner_member_علیرضا محمدی").performClick()
    composeTestRule.onNodeWithTag("save_wp_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("بسته کاری: بسته معماری پایه").fetchSemanticsNodes().isNotEmpty()
    }

    // 4. Switch to LIST, open TaskEditorDialog, pick project member, then assign another member with registered role in TaskDetailPane
    composeTestRule.onNodeWithTag("project_view_chip_LIST").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("empty_create_task_button").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("task_accountable_member_علیرضا محمدی").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("task_title_input").performTextInput("طراحی پایگاه داده")
    composeTestRule.onNodeWithTag("task_accountable_member_علیرضا محمدی").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("save_task_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("طراحی پایگاه داده").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("طراحی پایگاه داده").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("task_detail_assignee_member_نگار رضایی").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("save_task_deliverables_button").performScrollTo()
    composeTestRule.onNodeWithTag("task_detail_assignee_member_نگار رضایی").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("assignee_role_chip_تحلیلگر ارشد").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("add_assignee_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("assigned_chip_نگار رضایی").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("نگار رضایی (تحلیلگر ارشد) ×").performScrollTo().assertIsDisplayed()
  }
}
