package com.example.feature.projects

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.common.PersianFormatters
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.MetricTile
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaSearchField
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.CalendarSystemType
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectStatus
import com.example.core.model.TaskItem
import com.example.core.model.TaskStatusCode
import java.time.LocalDate

@Composable
fun ProjectsPortfolioScreen(
  state: ProjectsPortfolioState,
  searchQuery: String,
  statusFilter: ProjectStatus?,
  isWide: Boolean,
  onSearchQueryChange: (String) -> Unit,
  onStatusFilterChange: (ProjectStatus?) -> Unit,
  onOpenProject: (String) -> Unit,
  onSaveProject: (com.example.core.database.SaveProjectInput) -> Unit,
  onDeleteProject: (String) -> Unit,
) {
  var showCreateDialog by rememberSaveable { mutableStateOf(false) }
  var editingProject by remember { mutableStateOf<ProjectItem?>(null) }

  val filteredProjects = remember(state.projects, searchQuery, statusFilter) {
    state.projects.filter { p ->
      val matchesQuery = searchQuery.isBlank() ||
        p.name.contains(searchQuery, ignoreCase = true) ||
        p.code.contains(searchQuery, ignoreCase = true) ||
        p.managerLabel.contains(searchQuery, ignoreCase = true)
      val matchesStatus = statusFilter == null || p.status == statusFilter
      matchesQuery && matchesStatus
    }
  }

  val todayIso = remember { LocalDate.now().toString() }
  val activeCount = state.projects.count { it.status == ProjectStatus.ACTIVE }
  val completedTasksCount = state.allTasks.count { it.statusId == TaskStatusCode.COMPLETED.code }
  val overdueTasksCount = state.allTasks.count {
    it.statusId != TaskStatusCode.COMPLETED.code &&
      it.statusId != TaskStatusCode.CANCELLED.code &&
      it.dueDateIso < todayIso
  }
  val avgProgress = if (state.projects.isEmpty()) 0.0 else state.projects.map { it.progressPercent }.average()

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    ) {
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        ) {
          MetricTile(
            title = "کل پروژه‌ها",
            value = state.projects.size.toString(),
            subtitle = "$activeCount فعال",
            icon = Icons.Outlined.FolderSpecial,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "میانگین پیشرفت",
            value = formatPercent(avgProgress),
            icon = Icons.Outlined.TrendingUp,
            accentColor = RayaColors.StatusInfo,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "وظایف تکمیل‌شده",
            value = completedTasksCount.toString(),
            subtitle = "از ${state.allTasks.size} وظیفه",
            icon = Icons.Outlined.AssignmentTurnedIn,
            accentColor = RayaColors.StatusSuccess,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "وظایف عقب‌افتاده",
            value = overdueTasksCount.toString(),
            icon = Icons.Outlined.WarningAmber,
            accentColor = if (overdueTasksCount > 0) RayaColors.StatusDanger else RayaColors.StatusNeutral,
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          MetricTile(
            title = "پروژه‌ها",
            value = state.projects.size.toString(),
            icon = Icons.Outlined.FolderSpecial,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "عقب‌افتاده",
            value = overdueTasksCount.toString(),
            icon = Icons.Outlined.WarningAmber,
            accentColor = if (overdueTasksCount > 0) RayaColors.StatusDanger else RayaColors.StatusSuccess,
            modifier = Modifier.weight(1f),
          )
        }
      }

      RayaSearchField(
        query = searchQuery,
        onQueryChange = onSearchQueryChange,
        placeholder = "جست‌وجوی پروژه بر اساس نام، کد یا مدیر...",
        testTag = "projects_search_input",
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        FilterChip(
          selected = statusFilter == null,
          onClick = { onStatusFilterChange(null) },
          label = { Text("همه (${formatAppDigits(state.projects.size.toString())})") },
        )
        ProjectStatus.entries.forEach { st ->
          FilterChip(
            selected = statusFilter == st,
            onClick = { onStatusFilterChange(if (statusFilter == st) null else st) },
            label = { Text(st.persianLabel) },
          )
        }
      }

      if (filteredProjects.isEmpty()) {
        RayaEmptyState(
          title = if (state.projects.isEmpty()) "پروژه‌ای در این شرکت ثبت نشده است" else "پروژه‌ای با این فیلتر یافت نشد",
          description = "پروژه‌های مستقل این شرکت را با فازها، بسته‌های کاری، وظایف چندسطحی و نمودار گانت مدیریت کنید.",
          icon = Icons.Outlined.FolderSpecial,
          actionLabel = if (state.projects.isEmpty()) "ایجاد اولین پروژه" else null,
          onAction = if (state.projects.isEmpty()) { { showCreateDialog = true } } else null,
          actionTestTag = "empty_create_project_button",
          modifier = Modifier.weight(1f),
        )
      } else if (isWide) {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 360.dp),
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
          contentPadding = PaddingValues(bottom = 84.dp),
        ) {
          items(filteredProjects, key = { it.id }) { project ->
            val projectTasks = state.allTasks.filter { it.projectId == project.id }
            ProjectPortfolioCard(
              project = project,
              tasks = projectTasks,
              calendarSystem = state.calendarSystem,
              onOpen = { onOpenProject(project.id) },
              onEdit = { editingProject = project },
              onDelete = { onDeleteProject(project.id) },
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
          contentPadding = PaddingValues(bottom = 84.dp),
        ) {
          items(filteredProjects, key = { it.id }) { project ->
            val projectTasks = state.allTasks.filter { it.projectId == project.id }
            ProjectPortfolioCard(
              project = project,
              tasks = projectTasks,
              calendarSystem = state.calendarSystem,
              onOpen = { onOpenProject(project.id) },
              onEdit = { editingProject = project },
              onDelete = { onDeleteProject(project.id) },
            )
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showCreateDialog = true },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(RayaSpacing.md)
        .testTag("add_project_fab"),
    ) {
      Icon(Icons.Outlined.Add, contentDescription = "پروژه جدید")
    }
  }

  if (showCreateDialog || editingProject != null) {
    ProjectEditorDialog(
      initial = editingProject,
      calendarSystem = state.calendarSystem,
      defaultCalendarId = state.defaultCalendarId,
      knownPeople = state.knownPeople,
      projectMembers = editingProject?.let { state.projectMembersByProjectId[it.id].orEmpty() }.orEmpty(),
      onDismiss = {
        showCreateDialog = false
        editingProject = null
      },
      onSave = { input ->
        onSaveProject(input)
        showCreateDialog = false
        editingProject = null
      },
    )
  }
}

@Composable
private fun ProjectPortfolioCard(
  project: ProjectItem,
  tasks: List<TaskItem>,
  calendarSystem: CalendarSystemType,
  onOpen: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  val (statusBg, statusFg) = projectStatusColors(project.status)
  val (prioBg, prioFg) = priorityColors(project.priority)
  val completedTasks = tasks.count { it.statusId == TaskStatusCode.COMPLETED.code }

  RayaCard(
    onClick = onOpen,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("project_card_${project.code}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(RayaSpacing.md),
      verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = project.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = formatAppDigits(PersianFormatters.isolateLtr(project.code)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row {
          IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Outlined.Edit, contentDescription = "ویرایش پروژه")
          }
          IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف پروژه", tint = RayaColors.StatusDanger)
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
        StatusBadge(project.status.persianLabel, statusBg, statusFg)
        StatusBadge(project.priority.persianLabel, prioBg, prioFg)
        if (project.isTemplate) {
          StatusBadge("قالب آماده", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
        }
      }

      if (project.description.isNotBlank()) {
        Text(
          text = project.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(Modifier.height(2.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "پیشرفت کل (${project.progressMode.persianLabel})",
          style = MaterialTheme.typography.labelMedium,
        )
        Text(
          text = formatAppDigits(formatPercent(project.progressPercent)),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      LinearProgressIndicator(
        progress = { (project.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (project.managerLabel.isNotBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(project.managerLabel, style = MaterialTheme.typography.bodySmall)
          }
        } else {
          Spacer(Modifier.width(1.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text = formatAppDigits(
              "پایان: ${JalaliCalendarConverter.formatIsoDate(project.plannedEndDateIso, calendarSystem, numeralMode, includeMonthName = false)}",
            ),
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      Text(
        text = formatAppDigits("وظایف: $completedTasks از ${tasks.size} تکمیل‌شده"),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
