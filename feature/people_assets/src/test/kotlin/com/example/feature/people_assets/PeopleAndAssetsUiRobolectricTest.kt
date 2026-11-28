package com.example.feature.people_assets

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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
import com.example.core.database.PeopleAndAssetsRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.SaveProjectInput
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
class PeopleAndAssetsUiRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var masterDb: MasterDatabase
  private lateinit var storageManager: ScopedStorageManager
  private lateinit var sessionManager: CompanySessionManager
  private lateinit var masterRepo: MasterRepository
  private lateinit var workspaceRepo: CompanyWorkspaceRepository
  private lateinit var projectRepo: ProjectRepository
  private lateinit var peopleAssetsRepo: PeopleAndAssetsRepository
  private lateinit var viewModel: PeopleAndAssetsViewModel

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
    peopleAssetsRepo = PeopleAndAssetsRepository(sessionManager, storageManager, testDispatchers)

    runBlocking {
      val company = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(
            name = "صنایع پیشرو رایا",
            internalCode = "RAYA-03",
            industry = "مهندسی",
          ),
        ) as AppResult.Success
        ).data
      sessionManager.openCompany(company.id)
      projectRepo.saveProject(
        company.id,
        SaveProjectInput(
          code = "PRJ-900",
          name = "تجهیز کارگاه مرکزی",
          startDateIso = "2026-01-01",
          plannedEndDateIso = "2026-12-01",
        ),
      )
    }

    viewModel = PeopleAndAssetsViewModel(
      sessionManager = sessionManager,
      workspaceRepository = workspaceRepo,
      projectRepository = projectRepo,
      repository = peopleAssetsRepo,
    )
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `tablet flow creates person with skill and review, then creates asset, assigns to project, and logs maintenance`() {
    composeTestRule.setContent {
      RayaTheme {
        PeopleAndAssetsRootScreen(
          viewModel = viewModel,
          storageManager = storageManager,
          isWide = true,
        )
      }
    }

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("افراد و منابع انسانی").fetchSemanticsNodes().isNotEmpty()
    }

    // 1. Add a Person
    composeTestRule.onNodeWithTag("add_person_fab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("person_name_input").performScrollTo().performTextInput("رضا محمدی")
    composeTestRule.onNodeWithTag("person_code_input").performScrollTo().performTextReplacement("EMP-701")
    composeTestRule.onNodeWithTag("person_job_title_input").performScrollTo().performTextInput("تکنسین ارشد")
    composeTestRule.onNodeWithTag("save_person_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("رضا محمدی", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    // 2. Add Skill to selected person
    composeTestRule.onNodeWithTag("add_skill_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("skill_name_input").performScrollTo().performTextInput("جوشکاری تخصصی")
    composeTestRule.onNodeWithTag("save_skill_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("جوشکاری تخصصی", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    // 3. Add Performance Review
    composeTestRule.onNodeWithTag("add_review_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("review_period_input").performScrollTo().performTextReplacement("ارزیابی سه‌ماهه بهار")
    composeTestRule.onNodeWithTag("save_review_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("ارزیابی سه‌ماهه بهار").fetchSemanticsNodes().isNotEmpty()
    }

    // 4. Switch to Assets tab
    composeTestRule.onNodeWithTag("tab_assets_resources").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("add_asset_fab").fetchSemanticsNodes().isNotEmpty()
    }

    // 5. Create an Asset
    composeTestRule.onNodeWithTag("add_asset_fab").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("asset_name_input").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("asset_name_input").performScrollTo().performTextInput("اسیلوسکوپ دیجیتال")
    composeTestRule.onNodeWithTag("asset_code_input").performScrollTo().performTextReplacement("AST-801")
    composeTestRule.onNodeWithTag("asset_category_input").performScrollTo().performTextInput("آزمایشگاه الکترونیک")
    composeTestRule.onNodeWithTag("save_asset_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("اسیلوسکوپ دیجیتال", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    // 6. Assign Asset to existing project PRJ-900
    composeTestRule.onNodeWithTag("assign_asset_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("assign_project_chip_PRJ-900").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("confirm_assign_asset_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("تجهیز کارگاه مرکزی", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    // 7. Log Maintenance record
    composeTestRule.onNodeWithTag("add_maintenance_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("maintenance_desc_input").performScrollTo().performTextInput("بررسی پراب و کالیبراسیون")
    composeTestRule.onNodeWithTag("save_maintenance_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("بررسی پراب و کالیبراسیون").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onAllNodesWithText("بررسی پراب و کالیبراسیون").onFirst().performScrollTo().assertIsDisplayed()
  }
}
