package com.example.feature.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.SaveSubtaskInput
import com.example.core.designsystem.RayaLoadingState
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.ProjectDetailBundle
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskItem

@Composable
fun ProjectsRootScreen(
  viewModel: ProjectsViewModel,
  isWide: Boolean,
  modifier: Modifier = Modifier,
) {
  val portfolio by viewModel.portfolioState.collectAsStateWithLifecycle()
  val projectDetail by viewModel.selectedProjectDetail.collectAsStateWithLifecycle()
  val taskDetail by viewModel.selectedTaskDetail.collectAsStateWithLifecycle()
  val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()
  val selectedTaskId by viewModel.selectedTaskId.collectAsStateWithLifecycle()
  val viewMode by viewModel.selectedViewMode.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
  val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(feedback) {
    feedback?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearFeedback()
    }
  }

  BackHandler(enabled = selectedProjectId != null || selectedTaskId != null) {
    when {
      selectedTaskId != null -> viewModel.selectTask(null)
      selectedProjectId != null -> viewModel.closeProject()
    }
  }

  val state = portfolio
  if (state == null) {
    RayaLoadingState("در حال بارگذاری پروژه‌های شرکت...")
    return
  }

  val companyId = state.context.companyId

  Box(modifier = modifier.fillMaxSize()) {
    val activeBundle = projectDetail
    if (selectedProjectId == null || activeBundle == null) {
      ProjectsPortfolioScreen(
        state = state,
        searchQuery = searchQuery,
        statusFilter = statusFilter,
        isWide = isWide,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onStatusFilterChange = viewModel::setStatusFilter,
        onOpenProject = viewModel::openProject,
        onSaveProject = { input -> viewModel.saveProject(companyId, input) },
        onDeleteProject = { projectId -> viewModel.deleteProject(companyId, projectId) },
      )
    } else {
      ProjectWorkspacePane(
        companyId = companyId,
        portfolio = state,
        bundle = activeBundle,
        viewMode = viewMode,
        selectedTaskId = selectedTaskId,
        selectedTaskDetail = taskDetail,
        isWide = isWide,
        onBackToPortfolio = viewModel::closeProject,
        onSelectViewMode = viewModel::selectViewMode,
        onSelectTask = { tId ->
          viewModel.selectTask(tId)
          if (tId != null && viewMode != ProjectViewMode.LIST) {
            viewModel.selectViewMode(ProjectViewMode.LIST)
          }
        },
        viewModel = viewModel,
      )
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier.align(Alignment.BottomCenter),
    )
  }
}

@Composable
private fun ProjectWorkspacePane(
  companyId: String,
  portfolio: ProjectsPortfolioState,
  bundle: ProjectDetailBundle,
  viewMode: ProjectViewMode,
  selectedTaskId: String?,
  selectedTaskDetail: com.example.core.model.TaskDetailBundle?,
  isWide: Boolean,
  onBackToPortfolio: () -> Unit,
  onSelectViewMode: (ProjectViewMode) -> Unit,
  onSelectTask: (String?) -> Unit,
  viewModel: ProjectsViewModel,
) {
  var showTaskDialog by rememberSaveable { mutableStateOf(false) }
  var editingTask by remember { mutableStateOf<TaskItem?>(null) }

  val taskCallbacks = remember(companyId, bundle.project.id) {
    TaskDetailCallbacks(
      onDeleteTask = { tId -> viewModel.deleteTask(companyId, bundle.project.id, tId) },
      onStatusChange = { tId, st -> viewModel.updateTaskStatus(companyId, tId, st) },
      onSaveDeliverablesAndApproval = { tId, b, e, d, app ->
        viewModel.updateTaskDetailsAndApproval(companyId, tId, b, e, d, app)
      },
      onAddAssignee = { tId, n, r, pr -> viewModel.addTaskAssignee(companyId, tId, n, r, pr) },
      onRemoveAssignee = { aId -> viewModel.removeTaskAssignee(companyId, aId) },
      onSaveSubtask = { input -> viewModel.saveSubtask(companyId, input) },
      onToggleSubtask = { sId -> viewModel.toggleSubtask(companyId, sId) },
      onDeleteSubtask = { sId -> viewModel.deleteSubtask(companyId, sId) },
      onAddDependency = { pred, succ, type, lag ->
        viewModel.addDependency(companyId, pred, succ, type, lag)
      },
      onRemoveDependency = { dId -> viewModel.removeDependency(companyId, dId) },
      onAddChecklist = { tId, title -> viewModel.addChecklist(companyId, tId, title) },
      onToggleChecklist = { tId, iId, chk -> viewModel.toggleChecklist(companyId, tId, iId, chk) },
      onDeleteChecklist = { tId, iId -> viewModel.deleteChecklist(companyId, tId, iId) },
      onAddTimeEntry = { tId, w, d, m, n -> viewModel.addTimeEntry(companyId, tId, w, d, m, n) },
      onDeleteTimeEntry = { tId, eId -> viewModel.deleteTimeEntry(companyId, tId, eId) },
    )
  }

  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shape = MaterialTheme.shapes.medium,
      tonalElevation = 1.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(RayaSpacing.sm)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(
              onClick = onBackToPortfolio,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("project_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت به فهرست پروژه‌ها")
            }
            Spacer(Modifier.width(4.dp))
            Column {
              Text(bundle.project.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = formatAppDigits("${bundle.project.code} • پیشرفت کل: ${formatPercent(bundle.project.progressPercent)}"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          val (stBg, stFg) = projectStatusColors(bundle.project.status)
          StatusBadge(bundle.project.status.persianLabel, stBg, stFg)
        }

        Spacer(Modifier.height(4.dp))
        HorizontalDivider()
        Spacer(Modifier.height(4.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          ProjectViewMode.entries.forEach { mode ->
            FilterChip(
              selected = viewMode == mode,
              onClick = { onSelectViewMode(mode) },
              label = { Text(mode.title) },
              modifier = Modifier.testTag("project_view_chip_${mode.name}"),
            )
          }
        }
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (viewMode) {
        ProjectViewMode.OVERVIEW -> ProjectOverviewTab(
          bundle = bundle,
          calendarSystem = portfolio.calendarSystem,
          knownPeople = portfolio.knownPeople,
          isWide = isWide,
          onSavePhase = { input -> viewModel.savePhase(companyId, input) },
          onDeletePhase = { phId -> viewModel.deletePhase(companyId, bundle.project.id, phId) },
          onSaveWorkPackage = { input -> viewModel.saveWorkPackage(companyId, input) },
          onDeleteWorkPackage = { wpId -> viewModel.deleteWorkPackage(companyId, bundle.project.id, wpId) },
          onAddMember = { n, r, alloc -> viewModel.addProjectMember(companyId, bundle.project.id, n, r, alloc) },
          onRemoveMember = { mId -> viewModel.removeProjectMember(companyId, mId) },
          onUpdateMember = { mId, r, alloc -> viewModel.updateProjectMember(companyId, mId, r, alloc) },
          onSaveRole = { title -> viewModel.saveProjectRole(companyId, bundle.project.id, title) },
          onDeleteRole = { rId -> viewModel.deleteProjectRole(companyId, rId) },
        )
        ProjectViewMode.LIST -> ProjectListTab(
          bundle = bundle,
          selectedTaskId = selectedTaskId,
          selectedTaskDetail = selectedTaskDetail,
          calendarSystem = portfolio.calendarSystem,
          knownPeople = portfolio.knownPeople,
          onSelectTask = { onSelectTask(it) },
          onOpenNewTaskDialog = { showTaskDialog = true },
          onEditTask = { editingTask = it },
          taskDetailCallbacks = taskCallbacks,
        )
        ProjectViewMode.KANBAN -> ProjectKanbanTab(
          bundle = bundle,
          calendarSystem = portfolio.calendarSystem,
          onSelectTask = { tId -> onSelectTask(tId) },
          onMoveTaskStatus = { tId, st -> viewModel.updateTaskStatus(companyId, tId, st) },
          onOpenNewTaskDialog = { showTaskDialog = true },
        )
        ProjectViewMode.GANTT -> ProjectGanttTab(
          bundle = bundle,
          calendarSystem = portfolio.calendarSystem,
          onSelectTask = { tId -> onSelectTask(tId) },
        )
        ProjectViewMode.TIMELINE -> ProjectTimelineTab(
          bundle = bundle,
          calendarSystem = portfolio.calendarSystem,
          onSelectTask = { tId -> onSelectTask(tId) },
        )
        ProjectViewMode.CALENDAR -> ProjectCalendarTab(
          bundle = bundle,
          calendarSystem = portfolio.calendarSystem,
          holidays = portfolio.holidays,
          workSchedules = portfolio.workSchedules,
          onSelectTask = { tId -> onSelectTask(tId) },
        )
        ProjectViewMode.WORKLOAD -> ProjectWorkloadTab(
          workload = portfolio.workload,
        )
      }
    }
  }

  if (showTaskDialog || editingTask != null) {
    val editTarget = editingTask
    val initialExecs = editTarget?.let { t ->
      bundle.assigneesByTaskId[t.id].orEmpty().map { it.assigneeLabel }
    }.orEmpty()
    TaskEditorDialog(
      projectId = bundle.project.id,
      initial = editTarget,
      initialExecutors = initialExecs,
      phases = bundle.phases,
      workPackages = bundle.workPackages,
      calendarSystem = portfolio.calendarSystem,
      knownPeople = portfolio.knownPeople,
      projectMembers = bundle.members,
      onDismiss = {
        showTaskDialog = false
        editingTask = null
      },
      onSave = { input ->
        viewModel.saveTask(companyId, input)
        showTaskDialog = false
        editingTask = null
      },
    )
  }
}
