package com.example.feature.operations

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.WarningAmber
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
fun OperationsRootScreen(
  viewModel: OperationsViewModel,
  isWide: Boolean,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val workspace by viewModel.workspaceState.collectAsStateWithLifecycle()
  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val riskIssueSubMode by viewModel.riskIssueSubMode.collectAsStateWithLifecycle()
  val selectedObjectiveId by viewModel.selectedObjectiveId.collectAsStateWithLifecycle()
  val selectedObjectiveDetail by viewModel.selectedObjectiveDetail.collectAsStateWithLifecycle()
  val selectedReportType by viewModel.selectedReportType.collectAsStateWithLifecycle()
  val generatedReport by viewModel.generatedReport.collectAsStateWithLifecycle()
  val isGeneratingReport by viewModel.isGeneratingReport.collectAsStateWithLifecycle()
  val reportProjectFilterId by viewModel.reportProjectFilterId.collectAsStateWithLifecycle()
  val reportFromDate by viewModel.reportFromDate.collectAsStateWithLifecycle()
  val reportToDate by viewModel.reportToDate.collectAsStateWithLifecycle()
  val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(feedback) {
    feedback?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearFeedback()
    }
  }

  BackHandler(
    enabled = !isWide && activeTab == OperationsTabMode.OBJECTIVES_KPIS && selectedObjectiveId != null,
  ) {
    viewModel.selectObjective(null)
  }

  val state = workspace
  if (state == null) {
    RayaLoadingState()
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
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          FilterChip(
            selected = activeTab == OperationsTabMode.OBJECTIVES_KPIS,
            onClick = { viewModel.selectTab(OperationsTabMode.OBJECTIVES_KPIS) },
            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
            label = { Text(strings.tabObjectivesKpis) },
            modifier = Modifier.testTag("tab_objectives_kpis"),
          )
          FilterChip(
            selected = activeTab == OperationsTabMode.RISKS_ISSUES,
            onClick = { viewModel.selectTab(OperationsTabMode.RISKS_ISSUES) },
            leadingIcon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null) },
            label = { Text(strings.tabRisksIssues) },
            modifier = Modifier.testTag("tab_risks_issues"),
          )
          FilterChip(
            selected = activeTab == OperationsTabMode.REPORTS,
            onClick = { viewModel.selectTab(OperationsTabMode.REPORTS) },
            leadingIcon = { Icon(Icons.Outlined.Assessment, contentDescription = null) },
            label = { Text(strings.tabReports) },
            modifier = Modifier.testTag("tab_reports_analytics"),
          )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when (activeTab) {
            OperationsTabMode.OBJECTIVES_KPIS -> GoalsAndKpisPane(
              workspace = state,
              selectedObjectiveId = selectedObjectiveId,
              selectedDetail = selectedObjectiveDetail,
              isWide = isWide,
              viewModel = viewModel,
            )
            OperationsTabMode.RISKS_ISSUES -> RisksAndIssuesPane(
              workspace = state,
              subMode = riskIssueSubMode,
              viewModel = viewModel,
            )
            OperationsTabMode.REPORTS -> ReportsAnalyticsPane(
              workspace = state,
              selectedType = selectedReportType,
              report = generatedReport,
              isGenerating = isGeneratingReport,
              projectFilterId = reportProjectFilterId,
              fromDate = reportFromDate,
              toDate = reportToDate,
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
