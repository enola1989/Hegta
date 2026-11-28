package com.example.feature.company

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.common.PersianFormatters
import com.example.core.designsystem.AppStrings
import com.example.core.designsystem.LocalAppStrings
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.MetricTile
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.DashboardWidgetConfig
import com.example.core.model.DashboardWidgetType
import kotlin.math.roundToInt

@Composable
internal fun OverviewTab(
  workspace: CompanyWorkspaceData,
  isWide: Boolean,
  widgets: List<DashboardWidgetConfig>,
  onEditProfile: () -> Unit,
  onPickLogo: () -> Unit,
  onSelectSection: (WorkspaceSection) -> Unit,
  onSaveWidgets: (List<DashboardWidgetConfig>) -> Unit,
  onResetWidgets: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val numeralMode = LocalNumeralMode.current
  val profile = workspace.profile
  val calendarSys = workspace.calendar?.calendarSystem ?: workspace.context.defaultCalendar
  val storageText = PersianFormatters.formatFileSize(workspace.storageUsedBytes, numeralMode)
  var showCustomizeDialog by rememberSaveable { mutableStateOf(false) }

  val visibleWidgets = remember(widgets) {
    widgets.filter { it.visible }.sortedBy { it.orderIndex }
  }
  val metricWidgets = remember(visibleWidgets) {
    visibleWidgets.filter { it.type != DashboardWidgetType.RECENT_ACTIVITY }
  }
  val showRecentActivity = remember(visibleWidgets) {
    visibleWidgets.any { it.type == DashboardWidgetType.RECENT_ACTIVITY }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.md),
    contentPadding = PaddingValues(bottom = RayaSpacing.lg),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.dashboardWidgetsTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        OutlinedButton(
          onClick = { showCustomizeDialog = true },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("customize_widgets_button"),
        ) {
          Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.customizeWidgets)
        }
      }
    }

    if (metricWidgets.isNotEmpty()) {
      item {
        val columns = if (isWide) 3 else 2
        val rows = metricWidgets.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          rows.forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            ) {
              rowItems.forEach { config ->
                DashboardMetricWidgetCard(
                  type = config.type,
                  workspace = workspace,
                  strings = strings,
                  onSelectSection = onSelectSection,
                  modifier = Modifier.weight(1f),
                )
              }
              repeat(columns - rowItems.size) {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }
    }

    item {
      RayaCard {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Outlined.Business, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text(strings.companyProfileTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
              OutlinedButton(
                onClick = onPickLogo,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("pick_company_logo_button"),
              ) {
                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.changeLogo)
              }
              Button(
                onClick = onEditProfile,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_company_profile_button"),
              ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.edit)
              }
            }
          }
          HorizontalDivider()
          if (profile != null) {
            ProfileInfoRow("Name / نام شرکت", profile.name)
            ProfileInfoRow("Code / شناسه", PersianFormatters.isolateLtr(profile.internalCode))
            ProfileInfoRow("Industry / حوزه", profile.industry)
            if (profile.managerName.isNotBlank()) ProfileInfoRow("Manager / مدیر", profile.managerName)
            if (profile.phone.isNotBlank()) ProfileInfoRow("Phone / تلفن", formatAppDigits(PersianFormatters.isolateLtr(profile.phone)))
            if (profile.email.isNotBlank()) ProfileInfoRow("Email / ایمیل", PersianFormatters.isolateLtr(profile.email))
            if (profile.address.isNotBlank()) ProfileInfoRow("Address / نشانی", profile.address)
            if (profile.description.isNotBlank()) ProfileInfoRow("About / شرح", profile.description)
            ProfileInfoRow(
              "Vault / مخزن",
              "${PersianFormatters.isolateLtr("${workspace.context.storageDirName}/${workspace.context.dbFileName}")} ($storageText)",
            )
          }
        }
      }
    }

    if (showRecentActivity) {
      item {
        RayaCard(modifier = Modifier.testTag("dashboard_widget_${DashboardWidgetType.RECENT_ACTIVITY.name}")) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(RayaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text(strings.recentActivityTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider()
            if (workspace.activityLogs.isEmpty()) {
              Text("—", style = MaterialTheme.typography.bodySmall)
            } else {
              workspace.activityLogs.take(10).forEach { log ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = log.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(RayaSpacing.sm))
                  Text(
                    text = JalaliCalendarConverter.formatEpochDateTime(log.occurredAtMs, calendarSys, numeralMode = numeralMode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCustomizeDialog) {
    CustomizeWidgetsDialog(
      currentWidgets = widgets,
      strings = strings,
      onSave = { updated ->
        onSaveWidgets(updated)
        showCustomizeDialog = false
      },
      onReset = {
        onResetWidgets()
        showCustomizeDialog = false
      },
      onDismiss = { showCustomizeDialog = false },
    )
  }
}

@Composable
private fun DashboardMetricWidgetCard(
  type: DashboardWidgetType,
  workspace: CompanyWorkspaceData,
  strings: AppStrings,
  onSelectSection: (WorkspaceSection) -> Unit,
  modifier: Modifier = Modifier,
) {
  val snap = workspace.snapshot
  val title = strings.widgetLabel(type)

  when (type) {
    DashboardWidgetType.PROJECTS_ACTIVE -> MetricTile(
      title = title,
      value = "${snap?.activeProjects ?: 0} / ${snap?.totalProjects ?: 0}",
      icon = Icons.Outlined.FolderSpecial,
      accentColor = MaterialTheme.colorScheme.primary,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.PROJECTS) },
    )
    DashboardWidgetType.PROJECTS_COMPLETED -> MetricTile(
      title = title,
      value = "${snap?.completedProjects ?: 0}",
      icon = Icons.Outlined.CheckCircleOutline,
      accentColor = RayaColors.StatusSuccess,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.PROJECTS) },
    )
    DashboardWidgetType.TASKS_OVERDUE -> MetricTile(
      title = title,
      value = "${snap?.overdueTasks ?: 0}",
      icon = Icons.Outlined.WarningAmber,
      accentColor = if ((snap?.overdueTasks ?: 0) > 0) RayaColors.StatusDanger else RayaColors.StatusSuccess,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.PROJECTS) },
    )
    DashboardWidgetType.TASKS_UPCOMING -> MetricTile(
      title = title,
      value = "${snap?.upcomingTasks7Days ?: 0}",
      icon = Icons.Outlined.Schedule,
      accentColor = RayaColors.StatusInfo,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.PROJECTS) },
    )
    DashboardWidgetType.MEETINGS_UPCOMING -> MetricTile(
      title = title,
      value = "${snap?.upcomingMeetings ?: 0}",
      icon = Icons.Outlined.EventAvailable,
      accentColor = MaterialTheme.colorScheme.secondary,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.DOCS_MEETINGS) },
    )
    DashboardWidgetType.ASSETS_SUMMARY -> MetricTile(
      title = title,
      value = "${snap?.totalAssets ?: 0}",
      subtitle = if (snap != null) formatAppDigits("${snap.readyAssets} / ${snap.inUseAssets} / ${snap.maintenanceAssets}") else null,
      icon = Icons.Outlined.PrecisionManufacturing,
      accentColor = RayaColors.StatusInfo,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.RESOURCES) },
    )
    DashboardWidgetType.ASSETS_SERVICE_DUE -> MetricTile(
      title = title,
      value = "${snap?.upcomingServiceAssets ?: 0}",
      icon = Icons.Outlined.Build,
      accentColor = if ((snap?.upcomingServiceAssets ?: 0) > 0) RayaColors.StatusWarning else RayaColors.StatusSuccess,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.RESOURCES) },
    )
    DashboardWidgetType.OBJECTIVES_KPI -> MetricTile(
      title = title,
      value = "${snap?.avgObjectiveProgressPercent?.roundToInt() ?: 0}%",
      subtitle = if (snap != null) formatAppDigits("${snap.achievedObjectives}/${snap.totalObjectives}") else null,
      icon = Icons.Outlined.Flag,
      accentColor = MaterialTheme.colorScheme.primary,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.OPERATIONS) },
    )
    DashboardWidgetType.RISKS_ISSUES_ALERT -> MetricTile(
      title = title,
      value = "${(snap?.highCriticalRisks ?: 0) + (snap?.openIssues ?: 0)}",
      subtitle = if (snap != null) formatAppDigits("${snap.highCriticalRisks} + ${snap.openIssues}") else null,
      icon = Icons.Outlined.WarningAmber,
      accentColor = if ((snap?.highCriticalRisks ?: 0) > 0) RayaColors.StatusDanger else RayaColors.StatusWarning,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.OPERATIONS) },
    )
    DashboardWidgetType.PEOPLE_DEPARTMENTS -> MetricTile(
      title = title,
      value = "${snap?.activePeople ?: 0} / ${snap?.totalDepartments ?: workspace.departments.size}",
      icon = Icons.Outlined.Group,
      accentColor = MaterialTheme.colorScheme.tertiary,
      modifier = modifier.testTag("dashboard_widget_${type.name}"),
      onClick = { onSelectSection(WorkspaceSection.DEPARTMENTS) },
    )
    DashboardWidgetType.RECENT_ACTIVITY -> {
      // Rendered in full-width card below.
    }
  }
}

@Composable
private fun CustomizeWidgetsDialog(
  currentWidgets: List<DashboardWidgetConfig>,
  strings: AppStrings,
  onSave: (List<DashboardWidgetConfig>) -> Unit,
  onReset: () -> Unit,
  onDismiss: () -> Unit,
) {
  var items by remember(currentWidgets) {
    mutableStateOf(
      currentWidgets.sortedBy { it.orderIndex }.mapIndexed { idx, item ->
        item.copy(orderIndex = idx)
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.customizeWidgets) },
    text = {
      Column(
        modifier = Modifier
          .widthIn(max = 520.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        items.forEachIndexed { index, config ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  if (index > 0) {
                    val mutable = items.toMutableList()
                    val swapped = mutable[index - 1]
                    mutable[index - 1] = mutable[index]
                    mutable[index] = swapped
                    items = mutable.mapIndexed { idx, w -> w.copy(orderIndex = idx) }
                  }
                },
                enabled = index > 0,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("widget_move_up_${config.type.name}"),
              ) {
                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
              }
              IconButton(
                onClick = {
                  if (index < items.lastIndex) {
                    val mutable = items.toMutableList()
                    val swapped = mutable[index + 1]
                    mutable[index + 1] = mutable[index]
                    mutable[index] = swapped
                    items = mutable.mapIndexed { idx, w -> w.copy(orderIndex = idx) }
                  }
                },
                enabled = index < items.lastIndex,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("widget_move_down_${config.type.name}"),
              ) {
                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
              }
              Text(
                text = strings.widgetLabel(config.type),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
              )
            }
            Switch(
              checked = config.visible,
              onCheckedChange = { checked ->
                items = items.mapIndexed { idx, item ->
                  if (idx == index) item.copy(visible = checked) else item
                }
              },
              modifier = Modifier.testTag("widget_toggle_${config.type.name}"),
            )
          }
          if (index < items.lastIndex) {
            HorizontalDivider()
          }
        }
        Spacer(Modifier.height(RayaSpacing.xs))
        TextButton(
          onClick = onReset,
          modifier = Modifier.testTag("reset_widgets_button"),
        ) {
          Text(strings.resetDefaults)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(items) },
        modifier = Modifier.testTag("save_widgets_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel)
      }
    },
  )
}
