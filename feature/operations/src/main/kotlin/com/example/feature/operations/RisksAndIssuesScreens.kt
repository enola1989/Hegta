package com.example.feature.operations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.database.SaveCorrectiveActionInput
import com.example.core.database.SaveIssueInput
import com.example.core.database.SaveRiskInput
import com.example.core.database.computeRiskLevel
import com.example.core.designsystem.LocalAppStrings
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.CorrectiveActionStatus
import com.example.core.model.IssueItem
import com.example.core.model.IssueSeverity
import com.example.core.model.IssueStatus
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.RiskItem
import com.example.core.model.RiskLevel
import com.example.core.model.RiskStatus
import java.time.LocalDate

@Composable
fun RisksAndIssuesPane(
  workspace: OperationsWorkspaceState,
  subMode: RiskIssueSubMode,
  viewModel: OperationsViewModel,
) {
  val strings = LocalAppStrings.current
  var showRiskDialog by rememberSaveable { mutableStateOf(false) }
  var editingRisk by remember { mutableStateOf<RiskItem?>(null) }
  var showIssueDialog by rememberSaveable { mutableStateOf(false) }
  var editingIssue by remember { mutableStateOf<IssueItem?>(null) }
  var convertRiskPicker by remember { mutableStateOf<RiskItem?>(null) }
  var convertIssuePicker by remember { mutableStateOf<IssueItem?>(null) }
  var actionTargetRisk by remember { mutableStateOf<RiskItem?>(null) }
  var actionTargetIssue by remember { mutableStateOf<IssueItem?>(null) }

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        FilterChip(
          selected = subMode == RiskIssueSubMode.RISKS,
          onClick = { viewModel.selectRiskIssueSubMode(RiskIssueSubMode.RISKS) },
          leadingIcon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null) },
          label = { Text(formatAppDigits("${strings.newRisk} (${workspace.risks.size})")) },
          modifier = Modifier.testTag("subtab_risks"),
        )
        FilterChip(
          selected = subMode == RiskIssueSubMode.ISSUES,
          onClick = { viewModel.selectRiskIssueSubMode(RiskIssueSubMode.ISSUES) },
          leadingIcon = { Icon(Icons.Outlined.BugReport, contentDescription = null) },
          label = { Text(formatAppDigits("${strings.newIssue} (${workspace.issues.size})")) },
          modifier = Modifier.testTag("subtab_issues"),
        )
      }

      if (subMode == RiskIssueSubMode.RISKS) {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
          contentPadding = PaddingValues(bottom = 88.dp),
        ) {
          item {
            RiskMatrixCard(risks = workspace.risks)
          }
          if (workspace.risks.isEmpty()) {
            item {
              RayaEmptyState(
                title = strings.newRisk,
                description = strings.riskMatrixTitle,
                icon = Icons.Outlined.WarningAmber,
                actionLabel = strings.newRisk,
                onAction = { showRiskDialog = true },
                actionTestTag = "empty_add_risk_button",
              )
            }
          } else {
            items(workspace.risks, key = { it.id }) { risk ->
              val actions = workspace.correctiveActions.filter { it.riskId == risk.id }
              RayaCard(modifier = Modifier.testTag("risk_card_${risk.id}")) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(RayaSpacing.md),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(risk.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      if (risk.projectName.isNotBlank()) {
                        Text(
                          text = risk.projectName,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                    StatusBadge(
                      label = formatAppDigits("${strings.riskLevelLabel(risk.riskLevel)} (${risk.probabilityScore}×${risk.impactScore})"),
                      containerColor = riskLevelBg(risk.riskLevel),
                      contentColor = riskLevelFg(risk.riskLevel),
                    )
                    IconButton(onClick = { editingRisk = risk }, modifier = Modifier.minimumInteractiveComponentSize()) {
                      Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
                    }
                    IconButton(
                      onClick = { viewModel.deleteRisk(workspace.companyId, risk.id) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = RayaColors.StatusDanger)
                    }
                  }
                  if (risk.mitigationPlan.isNotBlank()) {
                    Text(risk.mitigationPlan, style = MaterialTheme.typography.bodySmall)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    StatusBadge(
                      label = strings.riskStatusLabel(risk.status),
                      containerColor = MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!risk.convertedTaskCode.isNullOrBlank()) {
                      StatusBadge(
                        label = "${strings.convertedToTaskPrefix} ${risk.convertedTaskCode}",
                        containerColor = RayaColors.StatusSuccessBg,
                        contentColor = RayaColors.StatusSuccess,
                      )
                    } else if (workspace.projects.isNotEmpty()) {
                      OutlinedButton(
                        onClick = {
                          if (risk.projectId != null) {
                            viewModel.convertRiskToTask(workspace.companyId, risk.id, risk.projectId)
                          } else {
                            convertRiskPicker = risk
                          }
                        },
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .testTag("convert_risk_button_${risk.id}"),
                      ) {
                        Icon(Icons.Outlined.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.convertToTask)
                      }
                    }
                    TextButton(
                      onClick = { actionTargetRisk = risk },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Text("+ ${strings.addCorrectiveAction}")
                    }
                  }
                  if (actions.isNotEmpty()) {
                    HorizontalDivider()
                    actions.forEach { act ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = "• ${act.title} (${act.status.persianLabel})",
                          style = MaterialTheme.typography.bodySmall,
                          modifier = Modifier.weight(1f),
                        )
                        IconButton(
                          onClick = { viewModel.deleteCorrectiveAction(workspace.companyId, act.id) },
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
      } else {
        if (workspace.issues.isEmpty()) {
          RayaEmptyState(
            title = strings.newIssue,
            description = strings.correctiveActionsTitle,
            icon = Icons.Outlined.BugReport,
            actionLabel = strings.newIssue,
            onAction = { showIssueDialog = true },
            actionTestTag = "empty_add_issue_button",
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
            contentPadding = PaddingValues(bottom = 88.dp),
          ) {
            items(workspace.issues, key = { it.id }) { issue ->
              val actions = workspace.correctiveActions.filter { it.issueId == issue.id }
              RayaCard(modifier = Modifier.testTag("issue_card_${issue.id}")) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(RayaSpacing.md),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(issue.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      if (issue.projectName.isNotBlank()) {
                        Text(
                          text = issue.projectName,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                    StatusBadge(
                      label = strings.issueSeverityLabel(issue.severity),
                      containerColor = issueSeverityBg(issue.severity),
                      contentColor = issueSeverityFg(issue.severity),
                    )
                    IconButton(onClick = { editingIssue = issue }, modifier = Modifier.minimumInteractiveComponentSize()) {
                      Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
                    }
                    IconButton(
                      onClick = { viewModel.deleteIssue(workspace.companyId, issue.id) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = RayaColors.StatusDanger)
                    }
                  }
                  if (issue.description.isNotBlank()) {
                    Text(issue.description, style = MaterialTheme.typography.bodySmall)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    StatusBadge(
                      label = strings.issueStatusLabel(issue.status),
                      containerColor = MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!issue.convertedTaskCode.isNullOrBlank()) {
                      StatusBadge(
                        label = "${strings.convertedToTaskPrefix} ${issue.convertedTaskCode}",
                        containerColor = RayaColors.StatusSuccessBg,
                        contentColor = RayaColors.StatusSuccess,
                      )
                    } else if (workspace.projects.isNotEmpty()) {
                      OutlinedButton(
                        onClick = {
                          if (issue.projectId != null) {
                            viewModel.convertIssueToTask(workspace.companyId, issue.id, issue.projectId)
                          } else {
                            convertIssuePicker = issue
                          }
                        },
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .testTag("convert_issue_button_${issue.id}"),
                      ) {
                        Icon(Icons.Outlined.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.convertToTask)
                      }
                    }
                    TextButton(
                      onClick = { actionTargetIssue = issue },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Text("+ ${strings.addCorrectiveAction}")
                    }
                  }
                  if (actions.isNotEmpty()) {
                    HorizontalDivider()
                    actions.forEach { act ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = "• ${act.title} (${act.status.persianLabel})",
                          style = MaterialTheme.typography.bodySmall,
                          modifier = Modifier.weight(1f),
                        )
                        IconButton(
                          onClick = { viewModel.deleteCorrectiveAction(workspace.companyId, act.id) },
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
    }

    FloatingActionButton(
      onClick = {
        if (subMode == RiskIssueSubMode.RISKS) showRiskDialog = true else showIssueDialog = true
      },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(RayaSpacing.md)
        .testTag(if (subMode == RiskIssueSubMode.RISKS) "add_risk_fab" else "add_issue_fab"),
    ) {
      Icon(Icons.Outlined.Add, contentDescription = strings.newRisk)
    }
  }

  if (showRiskDialog || editingRisk != null) {
    RiskEditorDialog(
      initial = editingRisk,
      projects = workspace.projects,
      people = workspace.people,
      projectMembersByProjectId = workspace.projectMembersByProjectId,
      onDismiss = {
        showRiskDialog = false
        editingRisk = null
      },
      onSave = { input ->
        viewModel.saveRisk(workspace.companyId, input) {
          showRiskDialog = false
          editingRisk = null
        }
      },
    )
  }

  if (showIssueDialog || editingIssue != null) {
    IssueEditorDialog(
      initial = editingIssue,
      projects = workspace.projects,
      people = workspace.people,
      projectMembersByProjectId = workspace.projectMembersByProjectId,
      onDismiss = {
        showIssueDialog = false
        editingIssue = null
      },
      onSave = { input ->
        viewModel.saveIssue(workspace.companyId, input) {
          showIssueDialog = false
          editingIssue = null
        }
      },
    )
  }

  convertRiskPicker?.let { risk ->
    ProjectPickerDialog(
      title = strings.convertToTask,
      projects = workspace.projects,
      onDismiss = { convertRiskPicker = null },
      onSelect = { projectId ->
        viewModel.convertRiskToTask(workspace.companyId, risk.id, projectId)
        convertRiskPicker = null
      },
    )
  }

  convertIssuePicker?.let { issue ->
    ProjectPickerDialog(
      title = strings.convertToTask,
      projects = workspace.projects,
      onDismiss = { convertIssuePicker = null },
      onSelect = { projectId ->
        viewModel.convertIssueToTask(workspace.companyId, issue.id, projectId)
        convertIssuePicker = null
      },
    )
  }

  if (actionTargetRisk != null || actionTargetIssue != null) {
    val linkedProjectId = actionTargetRisk?.projectId ?: actionTargetIssue?.projectId
    CorrectiveActionDialog(
      riskId = actionTargetRisk?.id,
      issueId = actionTargetIssue?.id,
      people = workspace.people,
      projectMembers = linkedProjectId?.let { workspace.projectMembersByProjectId[it] }.orEmpty(),
      onDismiss = {
        actionTargetRisk = null
        actionTargetIssue = null
      },
      onSave = { input ->
        viewModel.saveCorrectiveAction(workspace.companyId, input) {
          actionTargetRisk = null
          actionTargetIssue = null
        }
      },
    )
  }
}

@Composable
private fun RiskMatrixCard(risks: List<RiskItem>) {
  val strings = LocalAppStrings.current
  val counts = remember(risks) {
    risks.filter { it.status != RiskStatus.CLOSED }
      .groupingBy { it.probabilityScore.coerceIn(1, 5) to it.impactScore.coerceIn(1, 5) }
      .eachCount()
  }

  RayaCard {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(RayaSpacing.md),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(strings.riskMatrixTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      for (prob in 5 downTo 1) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = formatAppDigits("P$prob"),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(28.dp),
          )
          for (impact in 1..5) {
            val level = computeRiskLevel(prob, impact)
            val count = counts[prob to impact] ?: 0
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(riskLevelBg(level))
                .border(0.5.dp, riskLevelFg(level).copy(alpha = 0.4f), MaterialTheme.shapes.extraSmall)
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = formatAppDigits(if (count > 0) "$count" else "·"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (count > 0) FontWeight.Bold else FontWeight.Normal,
                color = riskLevelFg(level),
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Spacer(Modifier.width(28.dp))
        for (impact in 1..5) {
          Text(
            text = formatAppDigits("I$impact"),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun RiskEditorDialog(
  initial: RiskItem?,
  projects: List<ProjectItem>,
  people: List<PersonItem>,
  projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
  onDismiss: () -> Unit,
  onSave: (SaveRiskInput) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
  var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
  var probability by rememberSaveable(initial?.id) { mutableIntStateOf(initial?.probabilityScore ?: 3) }
  var impact by rememberSaveable(initial?.id) { mutableIntStateOf(initial?.impactScore ?: 3) }
  var projectId by rememberSaveable(initial?.id) { mutableStateOf(initial?.projectId) }
  var ownerPersonId by rememberSaveable(initial?.id) { mutableStateOf(initial?.ownerPersonId) }
  var ownerLabel by rememberSaveable(initial?.id) { mutableStateOf(initial?.ownerLabel.orEmpty()) }
  var mitigationPlan by rememberSaveable(initial?.id) { mutableStateOf(initial?.mitigationPlan.orEmpty()) }
  var status by rememberSaveable(initial?.id) { mutableStateOf(initial?.status ?: RiskStatus.IDENTIFIED) }
  var identifiedDate by rememberSaveable(initial?.id) { mutableStateOf(initial?.identifiedDateIso ?: LocalDate.now().toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) strings.newRisk else strings.edit) },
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
          label = { Text("${strings.newRisk} *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("risk_title_input"),
        )
        Text(strings.probabilityLabel, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          (1..5).forEach { score ->
            FilterChip(
              selected = probability == score,
              onClick = { probability = score },
              label = { Text(formatAppDigits("$score")) },
              modifier = Modifier.testTag("risk_prob_$score"),
            )
          }
        }
        Text(strings.impactLabel, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          (1..5).forEach { score ->
            FilterChip(
              selected = impact == score,
              onClick = { impact = score },
              label = { Text(formatAppDigits("$score")) },
              modifier = Modifier.testTag("risk_impact_$score"),
            )
          }
        }
        if (projects.isNotEmpty()) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = projectId == null,
              onClick = { projectId = null },
              label = { Text(strings.allProjects) },
            )
            projects.forEach { p ->
              FilterChip(
                selected = projectId == p.id,
                onClick = { projectId = p.id },
                label = { Text(p.name) },
              )
            }
          }
        }
        val scopedMembers = projectId?.let { projectMembersByProjectId[it] }.orEmpty()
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
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          RiskStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(strings.riskStatusLabel(st)) },
            )
          }
        }
        OutlinedTextField(
          value = mitigationPlan,
          onValueChange = { mitigationPlan = it },
          label = { Text("Mitigation Plan") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveRiskInput(
              id = initial?.id,
              projectId = projectId,
              title = title,
              description = description,
              probabilityScore = probability,
              impactScore = impact,
              ownerPersonId = ownerPersonId,
              ownerLabel = ownerLabel,
              mitigationPlan = mitigationPlan,
              status = status,
              identifiedDateIso = identifiedDate,
            ),
          )
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_risk_button"),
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
private fun IssueEditorDialog(
  initial: IssueItem?,
  projects: List<ProjectItem>,
  people: List<PersonItem>,
  projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
  onDismiss: () -> Unit,
  onSave: (SaveIssueInput) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
  var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
  var severity by rememberSaveable(initial?.id) { mutableStateOf(initial?.severity ?: IssueSeverity.MEDIUM) }
  var status by rememberSaveable(initial?.id) { mutableStateOf(initial?.status ?: IssueStatus.OPEN) }
  var projectId by rememberSaveable(initial?.id) { mutableStateOf(initial?.projectId) }
  var ownerPersonId by rememberSaveable(initial?.id) { mutableStateOf(initial?.ownerPersonId) }
  var ownerLabel by rememberSaveable(initial?.id) { mutableStateOf(initial?.ownerLabel.orEmpty()) }
  var reportedDate by rememberSaveable(initial?.id) { mutableStateOf(initial?.reportedDateIso ?: LocalDate.now().toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) strings.newIssue else strings.edit) },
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
          label = { Text("${strings.newIssue} *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("issue_title_input"),
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          IssueSeverity.entries.forEach { sev ->
            FilterChip(
              selected = severity == sev,
              onClick = { severity = sev },
              label = { Text(strings.issueSeverityLabel(sev)) },
            )
          }
        }
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          IssueStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(strings.issueStatusLabel(st)) },
            )
          }
        }
        if (projects.isNotEmpty()) {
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
        val scopedMembers = projectId?.let { projectMembersByProjectId[it] }.orEmpty()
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
            SaveIssueInput(
              id = initial?.id,
              projectId = projectId,
              title = title,
              description = description,
              reportedDateIso = reportedDate,
              ownerPersonId = ownerPersonId,
              ownerLabel = ownerLabel,
              severity = severity,
              status = status,
            ),
          )
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_issue_button"),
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
private fun CorrectiveActionDialog(
  riskId: String?,
  issueId: String?,
  people: List<PersonItem>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (SaveCorrectiveActionInput) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by rememberSaveable { mutableStateOf("") }
  var responsiblePersonId by rememberSaveable { mutableStateOf<String?>(null) }
  var responsibleLabel by rememberSaveable { mutableStateOf("") }
  var status by rememberSaveable { mutableStateOf(CorrectiveActionStatus.OPEN) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.addCorrectiveAction) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Action Title *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (projectMembers.isNotEmpty()) {
          Text(
            text = "انتخاب از اعضای همین پروژه:",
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
                selected = responsibleLabel.trim().equals(member.memberLabel, ignoreCase = true),
                onClick = {
                  responsiblePersonId = matchedPerson?.id
                  responsibleLabel = member.memberLabel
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
            people.forEach { p ->
              FilterChip(
                selected = responsiblePersonId == p.id,
                onClick = {
                  responsiblePersonId = p.id
                  responsibleLabel = p.fullName
                },
                label = { Text(p.fullName) },
              )
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          CorrectiveActionStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.persianLabel) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveCorrectiveActionInput(
              riskId = riskId,
              issueId = issueId,
              title = title,
              responsiblePersonId = responsiblePersonId,
              responsibleLabel = responsibleLabel,
              status = status,
            ),
          )
        },
        enabled = title.isNotBlank(),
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
private fun ProjectPickerDialog(
  title: String,
  projects: List<ProjectItem>,
  onDismiss: () -> Unit,
  onSelect: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
        projects.forEach { p ->
          OutlinedButton(
            onClick = { onSelect(p.id) },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          ) {
            Text(p.name)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

private fun riskLevelBg(level: RiskLevel) = when (level) {
  RiskLevel.LOW -> RayaColors.StatusSuccessBg
  RiskLevel.MEDIUM -> RayaColors.StatusWarningBg
  RiskLevel.HIGH -> RayaColors.SecondaryContainerLight
  RiskLevel.CRITICAL -> RayaColors.StatusDangerBg
}

private fun riskLevelFg(level: RiskLevel) = when (level) {
  RiskLevel.LOW -> RayaColors.StatusSuccess
  RiskLevel.MEDIUM -> RayaColors.StatusWarning
  RiskLevel.HIGH -> RayaColors.SecondaryLight
  RiskLevel.CRITICAL -> RayaColors.StatusDanger
}

private fun issueSeverityBg(sev: IssueSeverity) = when (sev) {
  IssueSeverity.LOW -> RayaColors.StatusSuccessBg
  IssueSeverity.MEDIUM -> RayaColors.StatusWarningBg
  IssueSeverity.HIGH -> RayaColors.SecondaryContainerLight
  IssueSeverity.BLOCKER -> RayaColors.StatusDangerBg
}

private fun issueSeverityFg(sev: IssueSeverity) = when (sev) {
  IssueSeverity.LOW -> RayaColors.StatusSuccess
  IssueSeverity.MEDIUM -> RayaColors.StatusWarning
  IssueSeverity.HIGH -> RayaColors.SecondaryLight
  IssueSeverity.BLOCKER -> RayaColors.StatusDanger
}
