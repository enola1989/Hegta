package com.example.feature.docs_meetings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventNote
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.LocalAppStrings
import com.example.core.designsystem.RayaLoadingState
import com.example.core.designsystem.RayaSpacing

@Composable
fun DocsAndMeetingsRootScreen(
  viewModel: DocsAndMeetingsViewModel,
  isWide: Boolean,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val workspace by viewModel.workspaceState.collectAsStateWithLifecycle()
  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val selectedDocumentId by viewModel.selectedDocumentId.collectAsStateWithLifecycle()
  val selectedDocumentDetail by viewModel.selectedDocumentDetail.collectAsStateWithLifecycle()
  val selectedMeetingId by viewModel.selectedMeetingId.collectAsStateWithLifecycle()
  val selectedMeetingDetail by viewModel.selectedMeetingDetail.collectAsStateWithLifecycle()
  val docSearch by viewModel.docSearch.collectAsStateWithLifecycle()
  val docTypeFilter by viewModel.docTypeFilter.collectAsStateWithLifecycle()
  val docProjectFilterId by viewModel.docProjectFilterId.collectAsStateWithLifecycle()
  val meetingSearch by viewModel.meetingSearch.collectAsStateWithLifecycle()
  val meetingStatusFilter by viewModel.meetingStatusFilter.collectAsStateWithLifecycle()
  val meetingProjectFilterId by viewModel.meetingProjectFilterId.collectAsStateWithLifecycle()
  val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(feedback) {
    feedback?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearFeedback()
    }
  }

  BackHandler(
    enabled = !isWide && (
      (activeTab == DocsMeetingsTabMode.DOCUMENTS && selectedDocumentId != null) ||
        (activeTab == DocsMeetingsTabMode.MEETINGS && selectedMeetingId != null)
      ),
  ) {
    if (activeTab == DocsMeetingsTabMode.DOCUMENTS) {
      viewModel.selectDocument(null)
    } else {
      viewModel.selectMeeting(null)
    }
  }

  val state = workspace
  if (state == null) {
    RayaLoadingState("در حال بارگذاری اسناد و جلسات...")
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
            selected = activeTab == DocsMeetingsTabMode.DOCUMENTS,
            onClick = { viewModel.selectTab(DocsMeetingsTabMode.DOCUMENTS) },
            leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
            label = { Text(strings.tabDocuments) },
            modifier = Modifier.testTag("tab_documents_section"),
          )
          FilterChip(
            selected = activeTab == DocsMeetingsTabMode.MEETINGS,
            onClick = { viewModel.selectTab(DocsMeetingsTabMode.MEETINGS) },
            leadingIcon = { Icon(Icons.Outlined.EventNote, contentDescription = null) },
            label = { Text(strings.tabMeetings) },
            modifier = Modifier.testTag("tab_meetings_section"),
          )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when (activeTab) {
            DocsMeetingsTabMode.DOCUMENTS -> DocumentsManagementPane(
              workspace = state,
              selectedDocumentId = selectedDocumentId,
              selectedDocumentDetail = selectedDocumentDetail,
              searchQuery = docSearch,
              typeFilter = docTypeFilter,
              projectFilterId = docProjectFilterId,
              isWide = isWide,
              viewModel = viewModel,
            )
            DocsMeetingsTabMode.MEETINGS -> MeetingsManagementPane(
              workspace = state,
              selectedMeetingId = selectedMeetingId,
              selectedMeetingDetail = selectedMeetingDetail,
              searchQuery = meetingSearch,
              statusFilter = meetingStatusFilter,
              projectFilterId = meetingProjectFilterId,
              isWide = isWide,
              viewModel = viewModel,
            )
          }
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.TopCenter),
      )
    }
  }
}
