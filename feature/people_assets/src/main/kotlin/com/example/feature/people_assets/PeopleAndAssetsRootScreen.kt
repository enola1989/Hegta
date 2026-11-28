package com.example.feature.people_assets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.RayaLoadingState
import com.example.core.designsystem.RayaSpacing
import com.example.core.storage.ScopedStorageManager

@Composable
fun PeopleAndAssetsRootScreen(
  viewModel: PeopleAndAssetsViewModel,
  storageManager: ScopedStorageManager,
  isWide: Boolean,
  modifier: Modifier = Modifier,
) {
  val workspace by viewModel.workspaceState.collectAsStateWithLifecycle()
  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val selectedPersonId by viewModel.selectedPersonId.collectAsStateWithLifecycle()
  val selectedPersonDetail by viewModel.selectedPersonDetail.collectAsStateWithLifecycle()
  val selectedAssetId by viewModel.selectedAssetId.collectAsStateWithLifecycle()
  val selectedAssetDetail by viewModel.selectedAssetDetail.collectAsStateWithLifecycle()
  val personSearch by viewModel.personSearch.collectAsStateWithLifecycle()
  val personStatusFilter by viewModel.personStatusFilter.collectAsStateWithLifecycle()
  val assetSearch by viewModel.assetSearch.collectAsStateWithLifecycle()
  val assetStatusFilter by viewModel.assetStatusFilter.collectAsStateWithLifecycle()
  val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(feedback) {
    feedback?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearFeedback()
    }
  }

  // Handle back navigation when viewing person/asset detail on compact width
  BackHandler(
    enabled = !isWide && (
      (activeTab == ResourcesTabMode.PEOPLE && selectedPersonId != null) ||
        (activeTab == ResourcesTabMode.ASSETS && selectedAssetId != null)
      ),
  ) {
    if (activeTab == ResourcesTabMode.PEOPLE) {
      viewModel.selectPerson(null)
    } else {
      viewModel.selectAsset(null)
    }
  }

  val state = workspace
  if (state == null) {
    RayaLoadingState("در حال بارگذاری اطلاعات افراد و تجهیزات...")
    return
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          FilterChip(
            selected = activeTab == ResourcesTabMode.PEOPLE,
            onClick = { viewModel.selectTab(ResourcesTabMode.PEOPLE) },
            leadingIcon = { Icon(Icons.Outlined.Group, contentDescription = null) },
            label = { Text(ResourcesTabMode.PEOPLE.title) },
            modifier = Modifier.testTag("tab_people_resources"),
          )
          FilterChip(
            selected = activeTab == ResourcesTabMode.ASSETS,
            onClick = { viewModel.selectTab(ResourcesTabMode.ASSETS) },
            leadingIcon = { Icon(Icons.Outlined.PrecisionManufacturing, contentDescription = null) },
            label = { Text(ResourcesTabMode.ASSETS.title) },
            modifier = Modifier.testTag("tab_assets_resources"),
          )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when (activeTab) {
            ResourcesTabMode.PEOPLE -> PeopleManagementPane(
              workspace = state,
              selectedPersonId = selectedPersonId,
              selectedPersonDetail = selectedPersonDetail,
              searchQuery = personSearch,
              statusFilter = personStatusFilter,
              storageManager = storageManager,
              isWide = isWide,
              viewModel = viewModel,
            )
            ResourcesTabMode.ASSETS -> AssetsManagementPane(
              workspace = state,
              selectedAssetId = selectedAssetId,
              selectedAssetDetail = selectedAssetDetail,
              searchQuery = assetSearch,
              statusFilter = assetStatusFilter,
              storageManager = storageManager,
              isWide = isWide,
              viewModel = viewModel,
            )
          }
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter),
      )
    }
  }
}
