package com.example.feature.docs_meetings

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
import com.example.core.database.DocsAndMeetingsRepository
import com.example.core.database.MasterRepository
import com.example.core.database.PeopleAndAssetsRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.SaveProjectInput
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
class DocsAndMeetingsUiRobolectricTest {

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
  private lateinit var docsRepo: DocsAndMeetingsRepository
  private lateinit var viewModel: DocsAndMeetingsViewModel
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
    docsRepo = DocsAndMeetingsRepository(sessionManager, storageManager, testDispatchers)

    runBlocking {
      val company = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(name = "هگتا اسناد", internalCode = "DOC-UI", industry = "فناوری"),
        ) as AppResult.Success
        ).data
      companyId = company.id
      sessionManager.openCompany(companyId)
      projectId = (
        projectRepo.saveProject(
          companyId,
          SaveProjectInput(
            code = "PRJ-MTG-UI",
            name = "پروژه اصلی جلسات",
            startDateIso = "2026-01-01",
            plannedEndDateIso = "2026-12-30",
          ),
        ) as AppResult.Success
        ).data.id
    }

    viewModel = DocsAndMeetingsViewModel(
      sessionManager = sessionManager,
      workspaceRepository = workspaceRepo,
      projectRepository = projectRepo,
      peopleRepository = peopleRepo,
      repository = docsRepo,
    )
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `create document and meeting then convert meeting decision to project task`() {
    composeTestRule.setContent {
      RayaTheme {
        DocsAndMeetingsRootScreen(viewModel = viewModel, isWide = true)
      }
    }

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_document_fab").fetchSemanticsNodes().isNotEmpty()
    }

    // 1. Create Document
    composeTestRule.onNodeWithTag("add_document_fab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("doc_number_input").performScrollTo().performTextInput("CNT-900")
    composeTestRule.onNodeWithTag("doc_title_input").performScrollTo().performTextInput("قرارداد جامع خدمات")
    composeTestRule.onNodeWithTag("save_document_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("قرارداد جامع خدمات", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    // 2. Switch to Meetings Tab & Create Meeting linked to project
    composeTestRule.onNodeWithTag("tab_meetings_section").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_meeting_fab").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("add_meeting_fab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("meeting_title_input").performScrollTo().performTextInput("جلسه راهبری")
    composeTestRule.onNodeWithTag("meeting_project_option_PRJ-MTG-UI").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("save_meeting_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_decision_button").fetchSemanticsNodes().isNotEmpty()
    }

    // 3. Add a decision and convert it to a real project task
    composeTestRule.onNodeWithTag("add_decision_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("decision_text_input").performScrollTo().performTextInput("پیگیری تجهیز کارگاه")
    composeTestRule.onNodeWithTag("decision_action_title_input").performScrollTo().performTextInput("تجهیز کارگاه")
    composeTestRule.onNodeWithTag("save_decision_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("convert_decision_button_0").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("convert_decision_button_0").performScrollTo().performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("converted_task_badge_0").fetchSemanticsNodes().isNotEmpty()
    }

    val tasks = runBlocking { projectRepo.observeProjectDetail(companyId, projectId).first()!!.tasks }
    assertTrue(tasks.any { it.title == "تجهیز کارگاه" })
  }
}
