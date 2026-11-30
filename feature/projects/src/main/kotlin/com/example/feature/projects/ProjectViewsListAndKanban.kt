package com.example.feature.projects

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.core.database.SavePhaseInput
import com.example.core.database.SaveSubtaskInput
import com.example.core.database.SaveTaskInput
import com.example.core.database.SaveWorkPackageInput
import com.example.core.designsystem.AdaptiveTwoPaneLayout
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.MetricTile
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.CalendarSystemType
import com.example.core.model.PhaseItem
import com.example.core.model.ProjectDetailBundle
import com.example.core.model.ProjectMemberItem
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskDetailBundle
import com.example.core.model.TaskItem
import com.example.core.model.TaskStatusCode
import com.example.core.model.WorkPackageItem
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectOverviewTab(
  bundle: ProjectDetailBundle,
  calendarSystem: CalendarSystemType,
  knownPeople: List<String>,
  isWide: Boolean,
  onSavePhase: (SavePhaseInput) -> Unit,
  onDeletePhase: (String) -> Unit,
  onSaveWorkPackage: (SaveWorkPackageInput) -> Unit,
  onDeleteWorkPackage: (String) -> Unit,
  onAddMember: (name: String, role: String, allocation: Int) -> Unit,
  onRemoveMember: (String) -> Unit,
  onUpdateMember: (memberId: String, role: String, allocation: Int) -> Unit = { _, _, _ -> },
  onSaveRole: (title: String) -> Unit = {},
  onDeleteRole: (roleId: String) -> Unit = {},
) {
  val numeralMode = LocalNumeralMode.current
  val project = bundle.project
  val todayIso = remember { LocalDate.now().toString() }
  val completedTasks = bundle.tasks.count { it.statusId == TaskStatusCode.COMPLETED.code }
  val overdueTasks = bundle.tasks.count {
    it.statusId != TaskStatusCode.COMPLETED.code &&
      it.statusId != TaskStatusCode.CANCELLED.code &&
      it.dueDateIso < todayIso
  }

  var showPhaseDialog by rememberSaveable { mutableStateOf(false) }
  var editingPhase by remember { mutableStateOf<PhaseItem?>(null) }
  var wpTargetPhaseId by rememberSaveable { mutableStateOf<String?>(null) }
  var editingWp by remember { mutableStateOf<WorkPackageItem?>(null) }
  var expandedPhaseIds by rememberSaveable(project.id) { mutableStateOf(setOf<String>()) }
  var editingMember by remember { mutableStateOf<ProjectMemberItem?>(null) }

  var newMemberName by rememberSaveable(project.id) { mutableStateOf("") }
  var newMemberRole by rememberSaveable(project.id) { mutableStateOf("") }
  var newRoleTitle by rememberSaveable(project.id) { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.md),
    contentPadding = PaddingValues(bottom = 84.dp),
  ) {
    item {
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        ) {
          MetricTile("فازها", bundle.phases.size.toString(), Icons.Outlined.Layers, modifier = Modifier.weight(1f))
          MetricTile("بسته‌های کاری", bundle.workPackages.size.toString(), Icons.Outlined.ViewKanban, RayaColors.StatusInfo, modifier = Modifier.weight(1f))
          MetricTile("وظایف تکمیل‌شده", "$completedTasks/${bundle.tasks.size}", Icons.Outlined.TaskAlt, RayaColors.StatusSuccess, modifier = Modifier.weight(1f))
          MetricTile("عقب‌افتاده", overdueTasks.toString(), Icons.Outlined.CheckCircle, if (overdueTasks > 0) RayaColors.StatusDanger else RayaColors.StatusNeutral, modifier = Modifier.weight(1f))
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            MetricTile("فازها", bundle.phases.size.toString(), Icons.Outlined.Layers, modifier = Modifier.weight(1f))
            MetricTile("بسته‌های کاری", bundle.workPackages.size.toString(), Icons.Outlined.ViewKanban, RayaColors.StatusInfo, modifier = Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            MetricTile("وظایف تکمیل‌شده", "$completedTasks/${bundle.tasks.size}", Icons.Outlined.TaskAlt, RayaColors.StatusSuccess, modifier = Modifier.weight(1f))
            MetricTile("عقب‌افتاده", overdueTasks.toString(), Icons.Outlined.CheckCircle, if (overdueTasks > 0) RayaColors.StatusDanger else RayaColors.StatusNeutral, modifier = Modifier.weight(1f))
          }
        }
      }
    }

    // Phases & Work Packages section (AC-05, AC-08)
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
            Text("فازها و بسته‌های کاری پروژه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(
              onClick = { showPhaseDialog = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("add_phase_button"),
            ) {
              Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("افزودن فاز")
            }
          }
          HorizontalDivider()
          if (bundle.phases.isEmpty()) {
            Text("هنوز فازی تعریف نشده است. برای ساختاردهی سلسله‌مراتبی پروژه، اولین فاز را اضافه کنید.", style = MaterialTheme.typography.bodySmall)
          } else {
            bundle.phases.forEach { phase ->
              val phaseWps = bundle.workPackages.filter { it.phaseId == phase.id }
              val (pBg, pFg) = projectStatusColors(phase.status)
              val isExpanded = phase.id in expandedPhaseIds
              val togglePhaseExpand = {
                expandedPhaseIds = if (isExpanded) {
                  expandedPhaseIds - phase.id
                } else {
                  expandedPhaseIds + phase.id
                }
              }
              RayaCard(
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth().testTag("phase_card_${phase.title}"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(RayaSpacing.sm),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable(onClick = togglePhaseExpand)
                      .testTag("phase_header_${phase.title}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(phase.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text(
                        text = formatAppDigits(
                          "وزن: ${phase.weight} • پیشرفت: ${formatPercent(phase.progressPercent)} • ${phaseWps.size} بسته کاری • " +
                            "${JalaliCalendarConverter.formatIsoDate(phase.startDateIso, calendarSystem, numeralMode, false)} تا " +
                            JalaliCalendarConverter.formatIsoDate(phase.endDateIso, calendarSystem, numeralMode, false),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      StatusBadge(phase.status.persianLabel, pBg, pFg)
                      IconButton(onClick = { editingPhase = phase }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Outlined.Edit, contentDescription = "ویرایش فاز")
                      }
                      IconButton(onClick = { onDeletePhase(phase.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف فاز", tint = RayaColors.StatusDanger)
                      }
                      IconButton(
                        onClick = togglePhaseExpand,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("phase_expand_toggle_${phase.title}"),
                      ) {
                        Icon(
                          imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                          contentDescription = if (isExpanded) "بستن فاز" else "باز کردن فاز",
                        )
                      }
                    }
                  }
                  LinearProgressIndicator(
                    progress = { (phase.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                  )

                  AnimatedVisibility(visible = isExpanded) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      if (phase.ownerLabel.isNotBlank()) {
                        Text(
                          text = "مسئول فاز: ${phase.ownerLabel}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                      if (phase.description.isNotBlank()) {
                        Text(
                          text = phase.description,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }

                      if (phaseWps.isEmpty()) {
                        Text(
                          text = "بسته کاری در این فاز ثبت نشده است.",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      } else {
                        phaseWps.forEach { wp ->
                          Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                          ) {
                            Row(
                              modifier = Modifier.fillMaxWidth().padding(horizontal = RayaSpacing.sm, vertical = 6.dp),
                              horizontalArrangement = Arrangement.SpaceBetween,
                              verticalAlignment = Alignment.CenterVertically,
                            ) {
                              Column(modifier = Modifier.weight(1f)) {
                                Text("بسته کاری: ${wp.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                  text = formatAppDigits(
                                    "وزن: ${wp.weight} • پیشرفت: ${formatPercent(wp.progressPercent)}" +
                                      if (wp.ownerLabel.isNotBlank()) " • مسئول: ${wp.ownerLabel}" else "",
                                  ),
                                  style = MaterialTheme.typography.bodySmall,
                                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                              }
                              Row {
                                IconButton(onClick = { editingWp = wp }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                  Icon(Icons.Outlined.Edit, contentDescription = "ویرایش بسته کاری", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteWorkPackage(wp.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف بسته کاری", tint = RayaColors.StatusDanger, modifier = Modifier.size(18.dp))
                                }
                              }
                            }
                          }
                        }
                      }

                      OutlinedButton(
                        onClick = { wpTargetPhaseId = phase.id },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("add_wp_button_${phase.title}"),
                      ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("افزودن بسته کاری به این فاز")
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

    // Project Members & Registered Roles section
    item {
      RayaCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text("اعضا و نقش‌های پروژه (${formatAppDigits(bundle.members.size.toString())})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          HorizontalDivider()

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(4.dp))
            Text(
              text = formatAppDigits("نقش‌های ثبت‌شده در این پروژه (${bundle.roles.size})"),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
          if (bundle.roles.isEmpty()) {
            Text(
              text = "با افزودن عضو یا ثبت مستقیم نقش، نقش‌های مجاز این پروژه برای انتخاب ذخیره می‌شوند.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              bundle.roles.forEach { role ->
                FilterChip(
                  selected = newMemberRole.trim().equals(role.title, ignoreCase = true),
                  onClick = { newMemberRole = role.title },
                  label = { Text(role.title) },
                  trailingIcon = {
                    IconButton(
                      onClick = { onDeleteRole(role.id) },
                      modifier = Modifier.size(20.dp).testTag("delete_role_${role.title}"),
                    ) {
                      Icon(Icons.Outlined.Close, contentDescription = "حذف نقش ${role.title}", modifier = Modifier.size(14.dp))
                    }
                  },
                  modifier = Modifier.testTag("registered_role_chip_${role.title}"),
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = newRoleTitle,
              onValueChange = { newRoleTitle = it },
              label = { Text("تعریف نقش جدید برای پروژه") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("new_project_role_input"),
            )
            OutlinedButton(
              onClick = {
                if (newRoleTitle.isNotBlank()) {
                  onSaveRole(newRoleTitle)
                  newRoleTitle = ""
                }
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("add_project_role_button"),
            ) {
              Text("ثبت نقش")
            }
          }

          HorizontalDivider()
          bundle.members.forEach { member ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = formatAppDigits("${member.memberLabel} — ${member.roleTitle} (${member.allocationPercent}%)"),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
              )
              Row {
                IconButton(
                  onClick = { editingMember = member },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_member_${member.memberLabel}"),
                ) {
                  Icon(Icons.Outlined.Edit, contentDescription = "ویرایش نقش عضو")
                }
                IconButton(onClick = { onRemoveMember(member.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف عضو", tint = RayaColors.StatusDanger)
                }
              }
            }
          }

          val candidateOrgPeople = knownPeople.filter { orgPerson ->
            bundle.members.none { it.memberLabel.equals(orgPerson, ignoreCase = true) }
          }
          if (candidateOrgPeople.isNotEmpty()) {
            Text("انتخاب سریع از افراد سازمان:", style = MaterialTheme.typography.labelSmall)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              candidateOrgPeople.take(10).forEach { person ->
                FilterChip(
                  selected = newMemberName.trim().equals(person, ignoreCase = true),
                  onClick = { newMemberName = person },
                  label = { Text(person) },
                  modifier = Modifier.testTag("org_person_chip_$person"),
                )
              }
            }
          }

          if (bundle.roles.isNotEmpty()) {
            Text("انتخاب سریع نقش از فهرست پروژه:", style = MaterialTheme.typography.labelSmall)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              bundle.roles.forEach { role ->
                FilterChip(
                  selected = newMemberRole.trim().equals(role.title, ignoreCase = true),
                  onClick = { newMemberRole = role.title },
                  label = { Text(role.title) },
                  modifier = Modifier.testTag("member_role_pick_${role.title}"),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = newMemberName,
              onValueChange = { newMemberName = it },
              label = { Text("نام عضو") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("member_name_input"),
            )
            OutlinedTextField(
              value = newMemberRole,
              onValueChange = { newMemberRole = it },
              label = { Text("نقش در پروژه") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("member_role_input"),
            )
            Button(
              onClick = {
                if (newMemberName.isNotBlank()) {
                  onAddMember(newMemberName, newMemberRole, 100)
                  newMemberName = ""
                  newMemberRole = ""
                }
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("add_member_button"),
            ) {
              Text("افزودن")
            }
          }
        }
      }
    }

    if (bundle.assignedAssets.isNotEmpty()) {
      item {
        RayaCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.PrecisionManufacturing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(6.dp))
              Text(
                formatAppDigits("تجهیزات اختصاص‌یافته به این پروژه (${bundle.assignedAssets.size})"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            HorizontalDivider()
            bundle.assignedAssets.forEach { asset ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${asset.name} (${PersianFormatters.isolateLtr(asset.assetCode)})",
                  style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                  text = listOfNotNull(
                    asset.status.persianLabel,
                    asset.custodianLabel.takeIf { it.isNotBlank() },
                  ).joinToString(" • "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }

    if (bundle.relatedDocuments.isNotEmpty() || bundle.relatedMeetings.isNotEmpty()) {
      item {
        RayaCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(6.dp))
              Text(
                formatAppDigits("اسناد (${bundle.relatedDocuments.size}) و جلسات (${bundle.relatedMeetings.size}) مرتبط با پروژه"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            HorizontalDivider()
            bundle.relatedDocuments.take(5).forEach { doc ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${doc.title} (${PersianFormatters.isolateLtr(doc.documentNumber)})",
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = doc.documentType.persianLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            bundle.relatedMeetings.take(5).forEach { meeting ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Outlined.EventNote, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = meeting.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text = formatAppDigits(
                    "${JalaliCalendarConverter.formatIsoDate(meeting.meetingDateIso, calendarSystem, numeralMode, false)} • ${meeting.status.persianLabel}",
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showPhaseDialog || editingPhase != null) {
    PhaseEditorDialog(
      projectId = project.id,
      initial = editingPhase,
      existingPhases = bundle.phases,
      calendarSystem = calendarSystem,
      knownPeople = knownPeople,
      projectMembers = bundle.members,
      onDismiss = { showPhaseDialog = false; editingPhase = null },
      onSave = { input ->
        onSavePhase(input)
        showPhaseDialog = false
        editingPhase = null
      },
    )
  }

  if (wpTargetPhaseId != null || editingWp != null) {
    val phaseId = editingWp?.phaseId ?: wpTargetPhaseId!!
    WorkPackageEditorDialog(
      projectId = project.id,
      phaseId = phaseId,
      initial = editingWp,
      calendarSystem = calendarSystem,
      knownPeople = knownPeople,
      projectMembers = bundle.members,
      onDismiss = { wpTargetPhaseId = null; editingWp = null },
      onSave = { input ->
        onSaveWorkPackage(input)
        wpTargetPhaseId = null
        editingWp = null
      },
    )
  }

  val memberToEdit = editingMember
  if (memberToEdit != null) {
    EditProjectMemberDialog(
      member = memberToEdit,
      projectRoles = bundle.roles,
      onDismiss = { editingMember = null },
      onSave = { roleTitle, allocation ->
        onUpdateMember(memberToEdit.id, roleTitle, allocation)
        editingMember = null
      },
    )
  }
}

@Composable
fun ProjectListTab(
  bundle: ProjectDetailBundle,
  selectedTaskId: String?,
  selectedTaskDetail: TaskDetailBundle?,
  calendarSystem: CalendarSystemType,
  knownPeople: List<String>,
  onSelectTask: (String?) -> Unit,
  onOpenNewTaskDialog: () -> Unit,
  onEditTask: (TaskItem) -> Unit,
  taskDetailCallbacks: TaskDetailCallbacks,
) {
  val numeralMode = LocalNumeralMode.current
  val phaseNameById = remember(bundle.phases) { bundle.phases.associate { it.id to it.title } }
  val wpNameById = remember(bundle.workPackages) { bundle.workPackages.associate { it.id to it.title } }

  AdaptiveTwoPaneLayout(
    showDetailOnCompact = selectedTaskId != null && selectedTaskDetail != null,
    listPane = {
      Box(modifier = Modifier.fillMaxSize()) {
        if (bundle.tasks.isEmpty()) {
          RayaEmptyState(
            title = "وظیفه‌ای در این پروژه ثبت نشده است",
            description = "وظایف پروژه را همراه با مسئول اصلی، مجریان متعدد، زیر‌وظایف چندسطحی و وابستگی‌ها تعریف کنید.",
            icon = Icons.Outlined.TaskAlt,
            actionLabel = "ایجاد اولین وظیفه",
            onAction = onOpenNewTaskDialog,
            actionTestTag = "empty_create_task_button",
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            contentPadding = PaddingValues(bottom = 84.dp),
          ) {
            items(bundle.tasks, key = { it.id }) { task ->
              val isSelected = task.id == selectedTaskId
              val (stBg, stFg) = taskStatusColors(task.statusId)
              val statusEnum = TaskStatusCode.fromCode(task.statusId)
              val executors = bundle.assigneesByTaskId[task.id].orEmpty()
              val subtasks = bundle.subtasksByTaskId[task.id].orEmpty()
              val phaseTitle = task.phaseId?.let { phaseNameById[it] }
              val wpTitle = task.workPackageId?.let { wpNameById[it] }

              RayaCard(
                onClick = { onSelectTask(task.id) },
                accentColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("task_card_${task.taskCode}"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = task.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.weight(1f),
                    )
                    StatusBadge(statusEnum.persianLabel, stBg, stFg)
                  }
                  Text(
                    text = buildString {
                      append(formatAppDigits(PersianFormatters.isolateLtr(task.taskCode)))
                      if (!phaseTitle.isNullOrBlank()) append(" • فاز: $phaseTitle")
                      if (!wpTitle.isNullOrBlank()) append(" • بسته: $wpTitle")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = formatAppDigits(
                        "مسئول: ${task.accountableLabel.ifBlank { "-" }} • مجریان: ${executors.size} • زیر‌وظیفه: ${subtasks.size}",
                      ),
                      style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                      text = formatAppDigits(formatPercent(task.progressPercent)),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { (task.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                  )
                  Text(
                    text = formatAppDigits(
                      "مهلت: ${JalaliCalendarConverter.formatIsoDate(task.dueDateIso, calendarSystem, numeralMode, false)}",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        FloatingActionButton(
          onClick = onOpenNewTaskDialog,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(RayaSpacing.md)
            .testTag("add_task_fab"),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = "افزودن وظیفه")
        }
      }
    },
    detailPane = {
      if (selectedTaskDetail != null) {
        TaskDetailPane(
          bundle = selectedTaskDetail,
          allProjectTasks = bundle.tasks,
          calendarSystem = calendarSystem,
          projectMembers = bundle.members,
          projectRoles = bundle.roles,
          knownPeople = knownPeople,
          showBackButton = true,
          onBack = { onSelectTask(null) },
          onEditTask = { onEditTask(selectedTaskDetail.task) },
          onDeleteTask = { taskDetailCallbacks.onDeleteTask(selectedTaskDetail.task.id) },
          onStatusChange = { st -> taskDetailCallbacks.onStatusChange(selectedTaskDetail.task.id, st) },
          onSaveDeliverablesAndApproval = { b, e, d, app ->
            taskDetailCallbacks.onSaveDeliverablesAndApproval(selectedTaskDetail.task.id, b, e, d, app)
          },
          onAddAssignee = { n, r, pr -> taskDetailCallbacks.onAddAssignee(selectedTaskDetail.task.id, n, r, pr) },
          onRemoveAssignee = taskDetailCallbacks.onRemoveAssignee,
          onSaveSubtask = taskDetailCallbacks.onSaveSubtask,
          onToggleSubtask = taskDetailCallbacks.onToggleSubtask,
          onDeleteSubtask = taskDetailCallbacks.onDeleteSubtask,
          onAddDependency = { pred, type, lag ->
            taskDetailCallbacks.onAddDependency(pred, selectedTaskDetail.task.id, type, lag)
          },
          onRemoveDependency = taskDetailCallbacks.onRemoveDependency,
          onAddChecklist = { title -> taskDetailCallbacks.onAddChecklist(selectedTaskDetail.task.id, title) },
          onToggleChecklist = { itemId, chk ->
            taskDetailCallbacks.onToggleChecklist(selectedTaskDetail.task.id, itemId, chk)
          },
          onDeleteChecklist = { itemId ->
            taskDetailCallbacks.onDeleteChecklist(selectedTaskDetail.task.id, itemId)
          },
          onAddTimeEntry = { w, d, m, n ->
            taskDetailCallbacks.onAddTimeEntry(selectedTaskDetail.task.id, w, d, m, n)
          },
          onDeleteTimeEntry = { eId ->
            taskDetailCallbacks.onDeleteTimeEntry(selectedTaskDetail.task.id, eId)
          },
        )
      } else {
        RayaEmptyState(
          title = "جزئیات وظیفه",
          description = "برای مشاهده زیر‌وظایف، چک‌لیست، وابستگی‌ها و ثبت زمان، یک وظیفه را از فهرست انتخاب کنید.",
          icon = Icons.Outlined.TaskAlt,
        )
      }
    },
  )
}

@Composable
fun ProjectKanbanTab(
  bundle: ProjectDetailBundle,
  calendarSystem: CalendarSystemType,
  onSelectTask: (String) -> Unit,
  onMoveTaskStatus: (taskId: String, newStatus: String) -> Unit,
  onOpenNewTaskDialog: () -> Unit,
) {
  val statuses = TaskStatusCode.entries
  val numeralMode = LocalNumeralMode.current

  Box(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    ) {
      statuses.forEachIndexed { idx, columnStatus ->
        val columnTasks = bundle.tasks.filter { it.statusId == columnStatus.code }
        val (colBg, colFg) = taskStatusColors(columnStatus.code)

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .width(290.dp)
            .fillMaxHeight()
            .testTag("kanban_col_${columnStatus.code}"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(RayaSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusBadge(columnStatus.persianLabel, colBg, colFg)
              Text(
                text = formatAppDigits(columnTasks.size.toString()),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
            HorizontalDivider()

            LazyColumn(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              contentPadding = PaddingValues(bottom = 64.dp),
            ) {
              items(columnTasks, key = { it.id }) { task ->
                var showMoveMenu by remember { mutableStateOf(false) }
                RayaCard(
                  onClick = { onSelectTask(task.id) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kanban_card_${task.taskCode}"),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(RayaSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = task.title,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = formatAppDigits(
                        "${PersianFormatters.isolateLtr(task.taskCode)} • ${formatPercent(task.progressPercent)}",
                      ),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (task.accountableLabel.isNotBlank()) {
                      Text(
                        text = "مسئول: ${task.accountableLabel}",
                        style = MaterialTheme.typography.bodySmall,
                      )
                    }
                    LinearProgressIndicator(
                      progress = { (task.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                      modifier = Modifier.fillMaxWidth().height(4.dp),
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = formatAppDigits(
                          JalaliCalendarConverter.formatIsoDate(task.dueDateIso, calendarSystem, numeralMode, false),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                      )
                      Row {
                        if (idx > 0) {
                          IconButton(
                            onClick = { onMoveTaskStatus(task.id, statuses[idx - 1].code) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("kanban_prev_${task.taskCode}"),
                          ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ستون قبلی", modifier = Modifier.size(18.dp))
                          }
                        }
                        if (idx < statuses.lastIndex) {
                          IconButton(
                            onClick = { onMoveTaskStatus(task.id, statuses[idx + 1].code) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("kanban_next_${task.taskCode}"),
                          ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "ستون بعدی", modifier = Modifier.size(18.dp))
                          }
                        }
                        Box {
                          OutlinedButton(
                            onClick = { showMoveMenu = true },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Text("انتقال", style = MaterialTheme.typography.labelSmall)
                          }
                          DropdownMenu(
                            expanded = showMoveMenu,
                            onDismissRequest = { showMoveMenu = false },
                          ) {
                            statuses.forEach { target ->
                              DropdownMenuItem(
                                text = { Text(target.persianLabel) },
                                onClick = {
                                  showMoveMenu = false
                                  onMoveTaskStatus(task.id, target.code)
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
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = onOpenNewTaskDialog,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(RayaSpacing.md)
        .testTag("kanban_add_task_fab"),
    ) {
      Icon(Icons.Outlined.Add, contentDescription = "افزودن وظیفه")
    }
  }
}

data class TaskDetailCallbacks(
  val onDeleteTask: (String) -> Unit,
  val onStatusChange: (String, String) -> Unit,
  val onSaveDeliverablesAndApproval: (String, String, String, String, Boolean) -> Unit,
  val onAddAssignee: (String, String, TaskAssigneeRole, String) -> Unit,
  val onRemoveAssignee: (String) -> Unit,
  val onSaveSubtask: (SaveSubtaskInput) -> Unit,
  val onToggleSubtask: (String) -> Unit,
  val onDeleteSubtask: (String) -> Unit,
  val onAddDependency: (String, String, TaskDependencyType, Int) -> Unit,
  val onRemoveDependency: (String) -> Unit,
  val onAddChecklist: (String, String) -> Unit,
  val onToggleChecklist: (String, String, Boolean) -> Unit,
  val onDeleteChecklist: (String, String) -> Unit,
  val onAddTimeEntry: (String, String, String, Int, String) -> Unit,
  val onDeleteTimeEntry: (String, String) -> Unit,
)
