package com.example.feature.operations

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.database.SaveKpiInput
import com.example.core.database.SaveKpiRecordInput
import com.example.core.database.SaveObjectiveInput
import com.example.core.designsystem.AdaptiveTwoPaneLayout
import com.example.core.designsystem.LocalAppStrings
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaSearchField
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.KpiDirection
import com.example.core.model.KpiItem
import com.example.core.model.KpiRecordItem
import com.example.core.model.MeasurementPeriod
import com.example.core.model.ObjectiveDetailBundle
import com.example.core.model.ObjectiveItem
import com.example.core.model.ObjectiveScope
import com.example.core.model.ObjectiveStatus
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectPriority
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun GoalsAndKpisPane(
  workspace: OperationsWorkspaceState,
  selectedObjectiveId: String?,
  selectedDetail: ObjectiveDetailBundle?,
  isWide: Boolean,
  viewModel: OperationsViewModel,
) {
  val strings = LocalAppStrings.current
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var scopeFilter by rememberSaveable { mutableStateOf<ObjectiveScope?>(null) }
  var showObjectiveDialog by rememberSaveable { mutableStateOf(false) }
  var editingObjective by remember { mutableStateOf<ObjectiveItem?>(null) }
  var showKpiDialogForObjectiveId by rememberSaveable { mutableStateOf<String?>(null) }
  var editingKpi by remember { mutableStateOf<KpiItem?>(null) }
  var recordingKpi by remember { mutableStateOf<KpiItem?>(null) }

  val filteredObjectives = remember(workspace.objectives, searchQuery, scopeFilter) {
    workspace.objectives.filter { obj ->
      val matchSearch = searchQuery.isBlank() ||
        obj.title.contains(searchQuery, ignoreCase = true) ||
        obj.ownerLabel.contains(searchQuery, ignoreCase = true)
      val matchScope = scopeFilter == null || obj.scope == scopeFilter
      matchSearch && matchScope
    }
  }

  AdaptiveTwoPaneLayout(
    showDetailOnCompact = selectedObjectiveId != null,
    listPane = {
      Box(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          RayaSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "${strings.tabObjectivesKpis}...",
            testTag = "objectives_search_field",
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = scopeFilter == null,
              onClick = { scopeFilter = null },
              label = { Text(strings.filterAll) },
            )
            ObjectiveScope.entries.forEach { scope ->
              FilterChip(
                selected = scopeFilter == scope,
                onClick = { scopeFilter = scope },
                label = { Text(strings.objectiveScopeLabel(scope)) },
              )
            }
          }

          if (filteredObjectives.isEmpty()) {
            RayaEmptyState(
              title = strings.newObjective,
              description = strings.widgetObjectivesKpi,
              icon = Icons.Outlined.Flag,
              actionLabel = strings.newObjective,
              onAction = { showObjectiveDialog = true },
              actionTestTag = "empty_add_objective_button",
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              contentPadding = PaddingValues(bottom = 84.dp),
            ) {
              items(filteredObjectives, key = { it.id }) { obj ->
                val isSelected = obj.id == selectedObjectiveId
                RayaCard(
                  onClick = { viewModel.selectObjective(obj.id) },
                  accentColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
                  modifier = Modifier.testTag("objective_card_${obj.id}"),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(RayaSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = obj.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      StatusBadge(
                        label = strings.objectiveStatusLabel(obj.status),
                        containerColor = objectiveStatusBg(obj.status),
                        contentColor = objectiveStatusFg(obj.status),
                      )
                    }
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      StatusBadge(
                        label = strings.objectiveScopeLabel(obj.scope),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                      )
                      if (obj.projectName.isNotBlank()) {
                        Text(
                          text = obj.projectName,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                    LinearProgressIndicator(
                      progress = { (obj.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                      modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = formatAppDigits("${obj.progressPercent.roundToInt()}% • ${obj.kpiCount} KPI"),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      if (obj.ownerLabel.isNotBlank()) {
                        Text(
                          text = obj.ownerLabel,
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

        FloatingActionButton(
          onClick = { showObjectiveDialog = true },
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(RayaSpacing.md)
            .testTag("add_objective_fab"),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = strings.newObjective)
        }
      }
    },
    detailPane = {
      if (selectedDetail == null) {
        RayaEmptyState(
          title = strings.tabObjectivesKpis,
          description = strings.widgetObjectivesKpi,
          icon = Icons.Outlined.ShowChart,
        )
      } else {
        ObjectiveDetailPane(
          detail = selectedDetail,
          workspace = workspace,
          isWide = isWide,
          onBack = { viewModel.selectObjective(null) },
          onEditObjective = { editingObjective = selectedDetail.objective },
          onDeleteObjective = { viewModel.deleteObjective(workspace.companyId, selectedDetail.objective.id) },
          onAddKpi = { showKpiDialogForObjectiveId = selectedDetail.objective.id },
          onEditKpi = { editingKpi = it },
          onDeleteKpi = { viewModel.deleteKpi(workspace.companyId, it.id) },
          onRecordKpiValue = { recordingKpi = it },
          onDeleteKpiRecord = { recId, kpiId ->
            viewModel.deleteKpiRecord(workspace.companyId, recId, kpiId)
          },
        )
      }
    },
  )

  if (showObjectiveDialog || editingObjective != null) {
    ObjectiveEditorDialog(
      initial = editingObjective,
      projects = workspace.projects,
      people = workspace.people,
      projectMembersByProjectId = workspace.projectMembersByProjectId,
      onDismiss = {
        showObjectiveDialog = false
        editingObjective = null
      },
      onSave = { input ->
        viewModel.saveObjective(workspace.companyId, input) {
          showObjectiveDialog = false
          editingObjective = null
        }
      },
    )
  }

  if (showKpiDialogForObjectiveId != null || editingKpi != null) {
    val targetObjectiveId = editingKpi?.objectiveId ?: showKpiDialogForObjectiveId!!
    val targetObjective = workspace.objectives.firstOrNull { it.id == targetObjectiveId }
    val scopedProjectMembers = targetObjective?.projectId?.let {
      workspace.projectMembersByProjectId[it]
    }.orEmpty()
    KpiEditorDialog(
      objectiveId = targetObjectiveId,
      initial = editingKpi,
      people = workspace.people,
      projectMembers = scopedProjectMembers,
      onDismiss = {
        showKpiDialogForObjectiveId = null
        editingKpi = null
      },
      onSave = { input ->
        viewModel.saveKpi(workspace.companyId, input) {
          showKpiDialogForObjectiveId = null
          editingKpi = null
        }
      },
    )
  }

  recordingKpi?.let { kpi ->
    KpiRecordDialog(
      kpi = kpi,
      onDismiss = { recordingKpi = null },
      onSave = { input ->
        viewModel.addKpiRecord(workspace.companyId, input) {
          recordingKpi = null
        }
      },
    )
  }
}

@Composable
private fun ObjectiveDetailPane(
  detail: ObjectiveDetailBundle,
  workspace: OperationsWorkspaceState,
  isWide: Boolean,
  onBack: () -> Unit,
  onEditObjective: () -> Unit,
  onDeleteObjective: () -> Unit,
  onAddKpi: () -> Unit,
  onEditKpi: (KpiItem) -> Unit,
  onDeleteKpi: (KpiItem) -> Unit,
  onRecordKpiValue: (KpiItem) -> Unit,
  onDeleteKpiRecord: (recordId: String, kpiId: String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val numeralMode = LocalNumeralMode.current
  val obj = detail.objective

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    contentPadding = PaddingValues(bottom = RayaSpacing.xl),
  ) {
    item {
      RayaCard {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!isWide) {
              IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.cancel)
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(obj.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(
                text = "${strings.objectiveScopeLabel(obj.scope)} • ${
                  JalaliCalendarConverter.formatIsoDate(obj.startDateIso, workspace.calendarSystem, numeralMode)
                } - ${
                  JalaliCalendarConverter.formatIsoDate(obj.dueDateIso, workspace.calendarSystem, numeralMode)
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = onEditObjective, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
            }
            IconButton(onClick = onDeleteObjective, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = RayaColors.StatusDanger)
            }
          }

          if (obj.description.isNotBlank()) {
            Text(obj.description, style = MaterialTheme.typography.bodyMedium)
          }

          LinearProgressIndicator(
            progress = { (obj.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = formatAppDigits("${obj.progressPercent.roundToInt()}%"),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Button(
              onClick = onAddKpi,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("add_kpi_button"),
            ) {
              Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.newKpi)
            }
          }
        }
      }
    }

    if (detail.kpis.isEmpty()) {
      item {
        RayaEmptyState(
          title = strings.newKpi,
          description = strings.widgetObjectivesKpi,
          icon = Icons.Outlined.ShowChart,
          actionLabel = strings.newKpi,
          onAction = onAddKpi,
        )
      }
    } else {
      items(detail.kpis, key = { it.id }) { kpi ->
        val records = detail.recordsByKpiId[kpi.id].orEmpty()
        RayaCard(modifier = Modifier.testTag("kpi_card_${kpi.id}")) {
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
                Text(kpi.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  text = formatAppDigits(
                    "${kpi.currentValue} / ${kpi.targetValue} ${kpi.unit} (${kpi.attainmentPercent.roundToInt()}%)",
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              IconButton(onClick = { onEditKpi(kpi) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
              }
              IconButton(onClick = { onDeleteKpi(kpi) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = RayaColors.StatusDanger)
              }
            }

            LinearProgressIndicator(
              progress = { (kpi.attainmentPercent / 100.0).toFloat().coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth(),
            )

            if (records.isNotEmpty()) {
              KpiTrendChart(
                records = records,
                targetValue = kpi.targetValue,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(110.dp),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              OutlinedButton(
                onClick = { onRecordKpiValue(kpi) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("record_kpi_button_${kpi.id}"),
              ) {
                Icon(Icons.Outlined.ShowChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.recordKpiValue)
              }
            }

            if (records.isNotEmpty()) {
              HorizontalDivider()
              records.takeLast(5).reversed().forEach { rec ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = formatAppDigits("${rec.periodLabel}: ${rec.actualValue} ${kpi.unit}"),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = JalaliCalendarConverter.formatIsoDate(rec.recordedDateIso, workspace.calendarSystem, numeralMode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  IconButton(
                    onClick = { onDeleteKpiRecord(rec.id, kpi.id) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = RayaColors.StatusDanger)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KpiTrendChart(
  records: List<KpiRecordItem>,
  targetValue: Double,
  modifier: Modifier = Modifier,
) {
  val lineColor = MaterialTheme.colorScheme.primary
  val targetColor = RayaColors.StatusSuccess
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

  Canvas(modifier = modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
    val values = records.map { it.actualValue }
    val maxVal = (values + targetValue).maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val minVal = (values + 0.0).minOrNull() ?: 0.0
    val span = (maxVal - minVal).coerceAtLeast(1.0)

    fun yFor(v: Double): Float {
      val norm = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
      return size.height - norm * (size.height - 16f) - 8f
    }

    val targetY = yFor(targetValue)
    drawLine(
      color = targetColor.copy(alpha = 0.65f),
      start = Offset(0f, targetY),
      end = Offset(size.width, targetY),
      strokeWidth = 2.5f,
    )
    drawLine(
      color = gridColor,
      start = Offset(0f, size.height - 8f),
      end = Offset(size.width, size.height - 8f),
      strokeWidth = 1.5f,
    )

    if (records.size == 1) {
      val cy = yFor(records.first().actualValue)
      drawCircle(color = lineColor, radius = 8f, center = Offset(size.width / 2f, cy))
      return@Canvas
    }

    val stepX = size.width / (records.size - 1).coerceAtLeast(1)
    val path = Path()
    records.forEachIndexed { idx, rec ->
      val x = idx * stepX
      val y = yFor(rec.actualValue)
      if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
      path = path,
      color = lineColor,
      style = Stroke(width = 5f, cap = StrokeCap.Round),
    )
    records.forEachIndexed { idx, rec ->
      drawCircle(
        color = lineColor,
        radius = 7f,
        center = Offset(idx * stepX, yFor(rec.actualValue)),
      )
    }
  }
}

@Composable
private fun ObjectiveEditorDialog(
  initial: ObjectiveItem?,
  projects: List<ProjectItem>,
  people: List<PersonItem>,
  projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
  onDismiss: () -> Unit,
  onSave: (SaveObjectiveInput) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
  var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
  var scope by rememberSaveable(initial?.id) { mutableStateOf(initial?.scope ?: ObjectiveScope.COMPANY) }
  var projectId by rememberSaveable(initial?.id) { mutableStateOf(initial?.projectId) }
  var ownerPersonId by rememberSaveable(initial?.id) { mutableStateOf(initial?.ownerPersonId) }
  var ownerLabel by rememberSaveable(initial?.id) { mutableStateOf(initial?.ownerLabel.orEmpty()) }
  var startDate by rememberSaveable(initial?.id) { mutableStateOf(initial?.startDateIso ?: LocalDate.now().toString()) }
  var dueDate by rememberSaveable(initial?.id) { mutableStateOf(initial?.dueDateIso ?: LocalDate.now().plusMonths(3).toString()) }
  var status by rememberSaveable(initial?.id) { mutableStateOf(initial?.status ?: ObjectiveStatus.ACTIVE) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) strings.newObjective else strings.edit) },
    text = {
      Column(
        modifier = Modifier
          .widthIn(max = 500.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("${strings.newObjective} *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("objective_title_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          ObjectiveScope.entries.forEach { s ->
            FilterChip(
              selected = scope == s,
              onClick = { scope = s },
              label = { Text(strings.objectiveScopeLabel(s)) },
            )
          }
        }
        if (scope == ObjectiveScope.PROJECT && projects.isNotEmpty()) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            projects.forEach { p ->
              FilterChip(
                selected = projectId == p.id,
                onClick = { projectId = p.id },
                label = { Text(p.name) },
              )
            }
          }
        }
        val scopedMembers = if (scope == ObjectiveScope.PROJECT && projectId != null) {
          projectMembersByProjectId[projectId].orEmpty()
        } else {
          emptyList()
        }
        if (scopedMembers.isNotEmpty()) {
          Text(
            text = "انتخاب از اعضای همین پروژه:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            scopedMembers.forEach { member ->
              val matchedPerson = people.firstOrNull {
                (member.personId != null && it.id == member.personId) ||
                  it.fullName.equals(member.memberLabel, ignoreCase = true)
              }
              val selected = ownerLabel.trim().equals(member.memberLabel, ignoreCase = true)
              val roleSuffix = member.roleTitle.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
              FilterChip(
                selected = selected,
                onClick = {
                  ownerPersonId = matchedPerson?.id
                  ownerLabel = member.memberLabel
                },
                label = { Text("${member.memberLabel}$roleSuffix") },
              )
            }
          }
        }
        if (people.isNotEmpty()) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            people.forEach { person ->
              FilterChip(
                selected = ownerPersonId == person.id,
                onClick = {
                  ownerPersonId = person.id
                  ownerLabel = person.fullName
                },
                label = { Text(person.fullName) },
              )
            }
          }
        }
        OutlinedTextField(
          value = ownerLabel,
          onValueChange = {
            ownerLabel = it
            ownerPersonId = null
          },
          label = { Text("Owner") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          OutlinedTextField(
            value = startDate,
            onValueChange = { startDate = it },
            label = { Text("Start YYYY-MM-DD") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = dueDate,
            onValueChange = { dueDate = it },
            label = { Text("Due YYYY-MM-DD") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          ObjectiveStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(strings.objectiveStatusLabel(st)) },
            )
          }
        }
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveObjectiveInput(
              id = initial?.id,
              scope = scope,
              projectId = if (scope == ObjectiveScope.PROJECT) projectId else null,
              title = title,
              description = description,
              ownerPersonId = ownerPersonId,
              ownerLabel = ownerLabel,
              startDateIso = startDate,
              dueDateIso = dueDate,
              status = status,
            ),
          )
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_objective_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

@Composable
private fun KpiEditorDialog(
  objectiveId: String,
  initial: KpiItem?,
  people: List<PersonItem>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (SaveKpiInput) -> Unit,
) {
  val strings = LocalAppStrings.current
  var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
  var unit by rememberSaveable(initial?.id) { mutableStateOf(initial?.unit ?: "%") }
  var targetText by rememberSaveable(initial?.id) { mutableStateOf(initial?.targetValue?.toString() ?: "100") }
  var currentText by rememberSaveable(initial?.id) { mutableStateOf(initial?.currentValue?.toString() ?: "0") }
  var direction by rememberSaveable(initial?.id) { mutableStateOf(initial?.direction ?: KpiDirection.HIGHER_BETTER) }
  var period by rememberSaveable(initial?.id) { mutableStateOf(initial?.measurementPeriod ?: MeasurementPeriod.MONTHLY) }
  var ownerPersonId by rememberSaveable(initial?.id) { mutableStateOf(initial?.ownerPersonId) }
  var ownerLabel by rememberSaveable(initial?.id) { mutableStateOf(initial?.ownerLabel.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) strings.newKpi else strings.edit) },
    text = {
      Column(
        modifier = Modifier
          .widthIn(max = 480.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("KPI Name *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("kpi_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          OutlinedTextField(
            value = targetText,
            onValueChange = { targetText = it },
            label = { Text("Target *") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("kpi_target_input"),
          )
          OutlinedTextField(
            value = currentText,
            onValueChange = { currentText = it },
            label = { Text("Current") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("kpi_current_input"),
          )
          OutlinedTextField(
            value = unit,
            onValueChange = { unit = it },
            label = { Text("Unit") },
            singleLine = true,
            modifier = Modifier.weight(0.7f),
          )
        }
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          KpiDirection.entries.forEach { d ->
            FilterChip(
              selected = direction == d,
              onClick = { direction = d },
              label = { Text(d.persianLabel) },
            )
          }
        }
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          MeasurementPeriod.entries.forEach { p ->
            FilterChip(
              selected = period == p,
              onClick = { period = p },
              label = { Text(p.persianLabel) },
            )
          }
        }
        if (projectMembers.isNotEmpty()) {
          Text(
            text = "انتخاب از اعضای این پروژه:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            projectMembers.forEach { member ->
              val matchedPerson = people.firstOrNull {
                (member.personId != null && it.id == member.personId) ||
                  it.fullName.equals(member.memberLabel, ignoreCase = true)
              }
              val roleSuffix = member.roleTitle.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
              FilterChip(
                selected = ownerLabel.trim().equals(member.memberLabel, ignoreCase = true),
                onClick = {
                  ownerPersonId = matchedPerson?.id
                  ownerLabel = member.memberLabel
                },
                label = { Text("${member.memberLabel}$roleSuffix") },
              )
            }
          }
        }
        if (people.isNotEmpty()) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            people.forEach { person ->
              FilterChip(
                selected = ownerPersonId == person.id,
                onClick = {
                  ownerPersonId = person.id
                  ownerLabel = person.fullName
                },
                label = { Text(person.fullName) },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveKpiInput(
              id = initial?.id,
              objectiveId = objectiveId,
              name = name,
              unit = unit,
              targetValue = targetText.toDoubleOrNull() ?: 100.0,
              currentValue = currentText.toDoubleOrNull() ?: 0.0,
              direction = direction,
              measurementPeriod = period,
              ownerPersonId = ownerPersonId,
              ownerLabel = ownerLabel,
            ),
          )
        },
        enabled = name.isNotBlank() && targetText.toDoubleOrNull() != null,
        modifier = Modifier.testTag("save_kpi_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

@Composable
private fun KpiRecordDialog(
  kpi: KpiItem,
  onDismiss: () -> Unit,
  onSave: (SaveKpiRecordInput) -> Unit,
) {
  val strings = LocalAppStrings.current
  var actualText by rememberSaveable(kpi.id) { mutableStateOf(kpi.currentValue.toString()) }
  var periodLabel by rememberSaveable(kpi.id) { mutableStateOf(LocalDate.now().toString().take(7)) }
  var dateIso by rememberSaveable(kpi.id) { mutableStateOf(LocalDate.now().toString()) }
  var note by rememberSaveable(kpi.id) { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${strings.recordKpiValue}: ${kpi.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
        OutlinedTextField(
          value = actualText,
          onValueChange = { actualText = it },
          label = { Text("Actual Value (${kpi.unit}) *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("kpi_record_value_input"),
        )
        OutlinedTextField(
          value = periodLabel,
          onValueChange = { periodLabel = it },
          label = { Text("Period Label") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("kpi_record_period_input"),
        )
        OutlinedTextField(
          value = dateIso,
          onValueChange = { dateIso = it },
          label = { Text("Date YYYY-MM-DD") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Note") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val value = actualText.toDoubleOrNull() ?: return@Button
          onSave(
            SaveKpiRecordInput(
              kpiId = kpi.id,
              recordedDateIso = dateIso,
              periodLabel = periodLabel,
              actualValue = value,
              note = note,
            ),
          )
        },
        enabled = actualText.toDoubleOrNull() != null,
        modifier = Modifier.testTag("save_kpi_record_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

private fun objectiveStatusBg(status: ObjectiveStatus) = when (status) {
  ObjectiveStatus.ACTIVE -> RayaColors.StatusInfoBg
  ObjectiveStatus.AT_RISK -> RayaColors.StatusWarningBg
  ObjectiveStatus.ACHIEVED -> RayaColors.StatusSuccessBg
  ObjectiveStatus.CANCELLED -> RayaColors.StatusNeutralBg
}

private fun objectiveStatusFg(status: ObjectiveStatus) = when (status) {
  ObjectiveStatus.ACTIVE -> RayaColors.StatusInfo
  ObjectiveStatus.AT_RISK -> RayaColors.StatusWarning
  ObjectiveStatus.ACHIEVED -> RayaColors.StatusSuccess
  ObjectiveStatus.CANCELLED -> RayaColors.StatusNeutral
}
