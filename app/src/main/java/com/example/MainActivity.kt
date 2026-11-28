package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.designsystem.RayaLoadingState
import com.example.core.designsystem.RayaTheme
import com.example.core.model.CompanySessionState
import com.example.core.model.SecurityLockState
import com.example.feature.company.AppLockScreen
import com.example.feature.company.AppLockViewModel
import com.example.feature.company.CompanySelectorScreen
import com.example.feature.company.CompanySelectorViewModel
import com.example.feature.company.CompanyWorkspaceScreen
import com.example.feature.company.CompanyWorkspaceViewModel
import com.example.feature.docs_meetings.DocsAndMeetingsRootScreen
import com.example.feature.docs_meetings.DocsAndMeetingsViewModel
import com.example.feature.operations.OperationsRootScreen
import com.example.feature.operations.OperationsViewModel
import com.example.feature.people_assets.PeopleAndAssetsRootScreen
import com.example.feature.people_assets.PeopleAndAssetsViewModel
import com.example.feature.projects.ProjectsRootScreen
import com.example.feature.projects.ProjectsViewModel
import kotlinx.serialization.Serializable

@Serializable
object CompanySelectorRoute

@Serializable
object CompanyWorkspaceRoute

class MainActivity : FragmentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val container = (application as RayaCompanyApplication).appContainer
    val canUseBiometric = container.biometricAuthHelper.isBiometricAvailable(this)

    setContent {
      val lockViewModel: AppLockViewModel = viewModel(
        factory = AppLockViewModel.Factory(container.masterRepository),
      )
      val selectorViewModel: CompanySelectorViewModel = viewModel(
        factory = CompanySelectorViewModel.Factory(
          container.masterRepository,
          container.companySessionManager,
        ),
      )
      val workspaceViewModel: CompanyWorkspaceViewModel = viewModel(
        factory = CompanyWorkspaceViewModel.Factory(
          container.companySessionManager,
          container.masterRepository,
          container.companyWorkspaceRepository,
          container.reportsRepository,
        ),
      )
      val projectsViewModel: ProjectsViewModel = viewModel(
        factory = ProjectsViewModel.Factory(
          container.companySessionManager,
          container.companyWorkspaceRepository,
          container.projectRepository,
        ),
      )
      val peopleAndAssetsViewModel: PeopleAndAssetsViewModel = viewModel(
        factory = PeopleAndAssetsViewModel.Factory(
          container.companySessionManager,
          container.companyWorkspaceRepository,
          container.projectRepository,
          container.peopleAndAssetsRepository,
        ),
      )
      val docsAndMeetingsViewModel: DocsAndMeetingsViewModel = viewModel(
        factory = DocsAndMeetingsViewModel.Factory(
          container.companySessionManager,
          container.companyWorkspaceRepository,
          container.projectRepository,
          container.peopleAndAssetsRepository,
          container.docsAndMeetingsRepository,
        ),
      )
      val operationsViewModel: OperationsViewModel = viewModel(
        factory = OperationsViewModel.Factory(
          container.companySessionManager,
          container.companyWorkspaceRepository,
          container.projectRepository,
          container.peopleAndAssetsRepository,
          container.strategyAndRiskRepository,
          container.reportsRepository,
          container.reportExportHelper,
        ),
      )

      val lockState by lockViewModel.lockState.collectAsStateWithLifecycle()
      val lockError by lockViewModel.errorMessage.collectAsStateWithLifecycle()
      val lockSummary by lockViewModel.lockSummary.collectAsStateWithLifecycle()
      val themePref by selectorViewModel.themePreference.collectAsStateWithLifecycle()
      val numeralMode by selectorViewModel.numeralMode.collectAsStateWithLifecycle()
      val appLanguage by selectorViewModel.appLanguage.collectAsStateWithLifecycle()
      val sessionState by container.companySessionManager.sessionState.collectAsStateWithLifecycle()

      val activeBrandHex = (sessionState as? CompanySessionState.Active)?.context?.brandColorHex

      // Auto-lock lifecycle observer
      DisposableEffect(lockViewModel) {
        val observer = object : DefaultLifecycleObserver {
          override fun onStop(owner: LifecycleOwner) {
            lockViewModel.onAppBackgrounded()
          }

          override fun onStart(owner: LifecycleOwner) {
            lockViewModel.onAppForegrounded()
          }
        }
        val processLifecycle = ProcessLifecycleOwner.get().lifecycle
        processLifecycle.addObserver(observer)
        onDispose {
          processLifecycle.removeObserver(observer)
        }
      }

      // Protect sensitive screens with FLAG_SECURE when lock is active
      LaunchedEffect(lockState) {
        if (lockState is SecurityLockState.Locked) {
          window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }

      RayaTheme(
        themePreference = themePref,
        numeralMode = numeralMode,
        appLanguage = appLanguage,
        companyBrandHex = activeBrandHex,
      ) {
        when (val currentLock = lockState) {
          SecurityLockState.Loading -> {
            RayaLoadingState("در حال بررسی امنیت برنامه...")
          }
          is SecurityLockState.Locked -> {
            AppLockScreen(
              lockState = currentLock,
              errorMessage = lockError,
              canUseBiometric = canUseBiometric,
              onVerifyPin = lockViewModel::verifyPin,
              onTriggerBiometric = {
                container.biometricAuthHelper.authenticate(
                  activity = this@MainActivity,
                  onSuccess = lockViewModel::onBiometricSucceeded,
                  onFailure = lockViewModel::onBiometricError,
                )
              },
              onResetWithRecovery = lockViewModel::resetPinWithRecoveryCode,
            )
          }
          SecurityLockState.SetupRequired, SecurityLockState.Unlocked -> {
            val navController = rememberNavController()
            NavHost(
              navController = navController,
              startDestination = CompanySelectorRoute,
            ) {
              composable<CompanySelectorRoute> {
                CompanySelectorScreen(
                  viewModel = selectorViewModel,
                  lockViewModel = lockViewModel,
                  canUseBiometric = canUseBiometric,
                  onEnterCompany = {
                    navController.navigate(CompanyWorkspaceRoute) {
                      launchSingleTop = true
                    }
                  },
                )
              }
              composable<CompanyWorkspaceRoute> {
                CompanyWorkspaceScreen(
                  viewModel = workspaceViewModel,
                  storageManager = container.storageManager,
                  lockSummary = lockSummary,
                  onLockNow = lockViewModel::lockNow,
                  onBackToSelector = {
                    navController.popBackStack(CompanySelectorRoute, inclusive = false)
                  },
                  projectsContent = { isWide ->
                    ProjectsRootScreen(
                      viewModel = projectsViewModel,
                      isWide = isWide,
                    )
                  },
                  peopleAndAssetsContent = { isWide ->
                    PeopleAndAssetsRootScreen(
                      viewModel = peopleAndAssetsViewModel,
                      storageManager = container.storageManager,
                      isWide = isWide,
                    )
                  },
                  docsMeetingsContent = { isWide ->
                    DocsAndMeetingsRootScreen(
                      viewModel = docsAndMeetingsViewModel,
                      isWide = isWide,
                    )
                  },
                  operationsContent = { isWide ->
                    OperationsRootScreen(
                      viewModel = operationsViewModel,
                      isWide = isWide,
                    )
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}
