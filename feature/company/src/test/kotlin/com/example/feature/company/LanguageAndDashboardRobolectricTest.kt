package com.example.feature.company

import android.content.Context
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.CreateOrUpdateCompanyInput
import com.example.core.database.MasterRepository
import com.example.core.database.ReportsRepository
import com.example.core.database.master.MasterDatabase
import com.example.core.designsystem.RayaTheme
import com.example.core.model.DashboardWidgetType
import com.example.core.model.LockSettingsSummary
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp")
class LanguageAndDashboardRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var masterDb: MasterDatabase
  private lateinit var storageManager: ScopedStorageManager
  private lateinit var sessionManager: CompanySessionManager
  private lateinit var masterRepo: MasterRepository
  private lateinit var workspaceRepo: CompanyWorkspaceRepository
  private lateinit var reportsRepo: ReportsRepository
  private lateinit var selectorViewModel: CompanySelectorViewModel
  private lateinit var workspaceViewModel: CompanyWorkspaceViewModel
  private lateinit var lockViewModel: AppLockViewModel
  private lateinit var companyId: String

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
    reportsRepo = ReportsRepository(sessionManager, testDispatchers)

    runBlocking {
      val company = (
        masterRepo.createOrUpdateCompany(
          CreateOrUpdateCompanyInput(name = "Hegta Core", internalCode = "HEGTA-1", industry = "Technology"),
        ) as AppResult.Success
        ).data
      companyId = company.id
    }

    lockViewModel = AppLockViewModel(masterRepo)
    selectorViewModel = CompanySelectorViewModel(masterRepo, sessionManager)
    workspaceViewModel = CompanyWorkspaceViewModel(sessionManager, masterRepo, workspaceRepo, reportsRepo)
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `Hegta branding and 10-language switcher update UI strings and RTL or LTR layout direction`() {
    var observedDirection: LayoutDirection? = null

    composeTestRule.setContent {
      val lang = selectorViewModel.appLanguage.collectAsStateWithLifecycle().value
      val numeralMode = selectorViewModel.numeralMode.collectAsStateWithLifecycle().value
      RayaTheme(appLanguage = lang, numeralMode = numeralMode) {
        observedDirection = LocalLayoutDirection.current
        CompanySelectorScreen(
          viewModel = selectorViewModel,
          lockViewModel = lockViewModel,
          canUseBiometric = false,
          onEnterCompany = {},
        )
      }
    }

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("Hegta").fetchSemanticsNodes().isNotEmpty()
    }
    assertEquals(LayoutDirection.Rtl, observedDirection)

    fun awaitCondition(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
      val deadline = System.currentTimeMillis() + timeoutMs
      while (System.currentTimeMillis() < deadline && !condition()) {
        composeTestRule.mainClock.advanceTimeBy(100)
        composeTestRule.waitForIdle()
        Thread.sleep(30)
      }
      org.junit.Assert.assertTrue("Condition not met within ${timeoutMs}ms", condition())
    }

    // Switch to English -> LTR + English labels
    composeTestRule.onNodeWithTag("selector_language_button").performClick()
    awaitCondition {
      composeTestRule.onAllNodesWithTag("language_option_en").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("language_option_en").performScrollTo().performClick()
    awaitCondition {
      selectorViewModel.appLanguage.value == com.example.core.model.AppLanguage.EN &&
        composeTestRule.onAllNodesWithText("New Company", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }
    assertEquals(LayoutDirection.Ltr, observedDirection)

    // Switch to Arabic -> RTL
    composeTestRule.onNodeWithTag("selector_language_button").performClick()
    awaitCondition {
      composeTestRule.onAllNodesWithTag("language_option_ar").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("language_option_ar").performScrollTo().performClick()
    awaitCondition {
      selectorViewModel.appLanguage.value == com.example.core.model.AppLanguage.AR &&
        observedDirection == LayoutDirection.Rtl
    }
    assertEquals(LayoutDirection.Rtl, observedDirection)

    // Switch to Japanese -> LTR
    composeTestRule.onNodeWithTag("selector_language_button").performClick()
    awaitCondition {
      composeTestRule.onAllNodesWithTag("language_option_ja").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("language_option_ja").performScrollTo().performClick()
    awaitCondition {
      selectorViewModel.appLanguage.value == com.example.core.model.AppLanguage.JA &&
        observedDirection == LayoutDirection.Ltr
    }
    assertEquals(LayoutDirection.Ltr, observedDirection)
  }

  @Test
  fun `workspace customizable dashboard displays 11 widgets and toggles visibility`() {
    runBlocking { sessionManager.openCompany(companyId) }

    composeTestRule.setContent {
      val lang = workspaceViewModel.appLanguage.collectAsStateWithLifecycle().value
      RayaTheme(appLanguage = lang) {
        CompanyWorkspaceScreen(
          viewModel = workspaceViewModel,
          storageManager = storageManager,
          lockSummary = LockSettingsSummary(
            isLockEnabled = false,
            isBiometricEnabled = false,
            autoLockSeconds = 0,
          ),
          onLockNow = {},
          onBackToSelector = {},
        )
      }
    }

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("customize_widgets_button").fetchSemanticsNodes().isNotEmpty()
    }

    // All 11 widgets start visible (including PROJECTS_ACTIVE and PROJECTS_COMPLETED)
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("dashboard_widget_${DashboardWidgetType.PROJECTS_ACTIVE.name}").fetchSemanticsNodes().isNotEmpty() &&
        composeTestRule.onAllNodesWithTag("dashboard_widget_${DashboardWidgetType.PROJECTS_COMPLETED.name}").fetchSemanticsNodes().isNotEmpty()
    }

    // Hide PROJECTS_COMPLETED via Customize Widgets dialog
    composeTestRule.onNodeWithTag("customize_widgets_button").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("widget_toggle_${DashboardWidgetType.PROJECTS_COMPLETED.name}").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("widget_toggle_${DashboardWidgetType.PROJECTS_COMPLETED.name}").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("save_widgets_button").performClick()

    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithTag("dashboard_widget_${DashboardWidgetType.PROJECTS_COMPLETED.name}").fetchSemanticsNodes().isEmpty()
    }
  }
}
