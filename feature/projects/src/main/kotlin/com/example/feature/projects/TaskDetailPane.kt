package com.example.feature.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SubdirectoryArrowLeft
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.common.PersianFormatters
import com.example.core.database.SaveSubtaskInput
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.CalendarSystemType
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectRoleItem
import com.example.core.model.SubtaskItem
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskDetailBundle
import com.example.core.model.TaskItem
import com.example.core.model.TaskStatusCode
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskDetailPane(
  bundle: TaskDetailBundle,
  allProjectTasks: List<TaskItem>,
  calendarSystem: CalendarSystemType,
  showBackButton: Boolean,
  onBack: () -> Unit,
  onEditTask: () -> Unit,
  onDeleteTask: () -> Unit,
  onStatusChange: (String) -> Unit,
  onSaveDeliverablesAndApproval: (
    blockers: String,
    expected: String,
    delivered: String,
    isApproved: Boolean,
  ) -> Unit,
  onAddAssignee: (String, TaskAssigneeRole, String) -> Unit,
  onRemoveAssignee: (String) -> Unit,
  onSaveSubtask: (SaveSubtaskInput) -> Unit,
  onToggleSubtask: (String) -> Unit,
  onDeleteSubtask: (String) -> Unit,
  onAddDependency: (predecessorId: String, type: TaskDependencyType, lagDays: Int) -> Unit,
  onRemoveDependency: (String) -> Unit,
  onAddChecklist: (String) -> Unit,
  onToggleChecklist: (String, Boolean) -> Unit,
  onDeleteChecklist: (String) -> Unit,
  onAddTimeEntry: (worker: String, dateIso: String, minutes: Int, note: String) -> Unit,
  onDeleteTimeEntry: (String) -> Unit,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  projectRoles: List<ProjectRoleItem> = emptyList(),
  knownPeople: List<String> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val task = bundle.task
  val numeralMode = LocalNumeralMode.current
  val (stBg, stFg) = taskStatusColors(task.statusId)
  val statusEnum = TaskStatusCode.fromCode(task.statusId)

  var showAddSubtaskDialog by rememberSaveable { mutableStateOf(false) }
  var subtaskParentId by rememberSaveable { mutableStateOf<String?>(null) }
  var showAddDepDialog by rememberSaveable { mutableStateOf(false) }

  var blockers by rememberSaveable(task.id, task.blockersText) { mutableStateOf(task.blockersText) }
  var expectedOutput by rememberSaveable(task.id, task.expectedOutput) { mutableStateOf(task.expectedOutput) }
  var deliveredOutput by rememberSaveable(task.id, task.deliveredOutput) { mutableStateOf(task.deliveredOutput) }
  var isApproved by rememberSaveable(task.id, task.isApproved) { mutableStateOf(task.isApproved) }

  var newAssigneeName by rememberSaveable(task.id) { mutableStateOf("") }
  var newAssigneeRole by rememberSaveable(task.id) { mutableStateOf(TaskAssigneeRole.EXECUTOR) }
  var newProjectRoleTitle by rememberSaveable(task.id) { mutableStateOf("") }
  var newChecklistText by rememberSaveable(task.id) { mutableStateOf("") }
  var timeMinutesText by rememberSaveable(task.id) { mutableStateOf("60") }
  var timeWorkerText by rememberSaveable(task.id) { mutableStateOf(task.accountableLabel) }
  var timeNoteText by rememberSaveable(task.id) { mutableStateOf("") }

  // Order subtasks hierarchically DFS so nested levels visually indent below parent
  val orderedSubtasks = remember(bundle.subtasks) { orderSubtasksTree(bundle.subtasks) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
  ) {
    // Header card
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
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (showBackButton) {
              IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت")
              }
            }
            Column {
              Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = formatAppDigits(PersianFormatters.isolateLtr(task.taskCode)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Row {
            IconButton(onClick = onEditTask, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Outlined.Edit, contentDescription = "ویرایش وظیفه")
            }
            IconButton(onClick = onDeleteTask, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف وظیفه", tint = RayaColors.StatusDanger)
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          StatusBadge(statusEnum.persianLabel, stBg, stFg)
          val (prBg, prFg) = priorityColors(task.priority)
          StatusBadge(task.priority.persianLabel, prBg, prFg)
          if (task.isApproved) {
            StatusBadge("تأییدشده", RayaColors.StatusSuccess.copy(alpha = 0.16f), RayaColors.StatusSuccess)
          }
        }

        Spacer(Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("پیشرفت وظیفه", style = MaterialTheme.typography.labelMedium)
          Text(
            text = formatAppDigits(formatPercent(task.progressPercent)),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        LinearProgressIndicator(
          progress = { (task.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp),
        )

        Text(
          text = formatAppDigits(
            "شروع: ${JalaliCalendarConverter.formatIsoDate(task.startDateIso, calendarSystem, numeralMode, false)}  •  " +
              "مهلت: ${JalaliCalendarConverter.formatIsoDate(task.dueDateIso, calendarSystem, numeralMode, false)}",
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (task.description.isNotBlank()) {
          Text(task.description, style = MaterialTheme.typography.bodyMedium)
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text("تغییر سریع وضعیت:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          TaskStatusCode.entries.forEach { st ->
            FilterChip(
              selected = task.statusId == st.code,
              onClick = { onStatusChange(st.code) },
              label = { Text(st.persianLabel) },
              modifier = Modifier.testTag("task_status_chip_${st.code}"),
            )
          }
        }
      }
    }

    // Accountable, Reviewer & Multiple Executors (AC-07)
    RayaCard {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Text("مسئولیت‌ها و مجریان", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          text = "مسئول اصلی و پاسخگو: ${task.accountableLabel.ifBlank { "تعیین نشده" }}",
          style = MaterialTheme.typography.bodyMedium,
        )
        Text(
          text = "ناظر / تأییدکننده: ${task.reviewerLabel.ifBlank { "تعیین نشده" }}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider()
        Text("مجریان و همکاران:", style = MaterialTheme.typography.labelMedium)
        if (bundle.assignees.isEmpty()) {
          Text("مجری اضافه‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            bundle.assignees.forEach { a ->
              val roleLabel = a.projectRoleTitle.ifBlank { a.roleType.persianLabel }
              FilterChip(
                selected = true,
                onClick = { onRemoveAssignee(a.id) },
                label = { Text("${a.assigneeLabel} ($roleLabel) ×") },
                modifier = Modifier.testTag("assigned_chip_${a.assigneeLabel}"),
              )
            }
          }
        }
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = setOf(newAssigneeName.trim()).filter { it.isNotEmpty() }.toSet(),
          tagPrefix = "task_detail_assignee_member",
          onSelectName = { picked ->
            newAssigneeName = picked
            val memberRole = projectMembers.firstOrNull {
              it.memberLabel.equals(picked, ignoreCase = true)
            }?.roleTitle.orEmpty()
            if (memberRole.isNotBlank()) {
              newProjectRoleTitle = memberRole
            }
          },
        )
        if (projectRoles.isNotEmpty()) {
          Text("نقش در پروژه (برای این فرد):", style = MaterialTheme.typography.labelSmall)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            projectRoles.forEach { role ->
              val isRoleSelected = newProjectRoleTitle.trim().equals(role.title, ignoreCase = true)
              FilterChip(
                selected = isRoleSelected,
                onClick = {
                  newProjectRoleTitle = if (isRoleSelected) "" else role.title
                },
                label = { Text(role.title) },
                modifier = Modifier.testTag("assignee_role_chip_${role.title}"),
              )
            }
          }
        }
        OutlinedTextField(
          value = newProjectRoleTitle,
          onValueChange = { newProjectRoleTitle = it },
          label = { Text("نقش فرد در پروژه (اختیاری)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("assignee_project_role_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = newAssigneeName,
            onValueChange = { newAssigneeName = it },
            label = { Text("افزودن مجری / همکار") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("add_assignee_input"),
          )
          FilterChip(
            selected = newAssigneeRole == TaskAssigneeRole.EXECUTOR,
            onClick = {
              newAssigneeRole = if (newAssigneeRole == TaskAssigneeRole.EXECUTOR) {
                TaskAssigneeRole.COLLABORATOR
              } else {
                TaskAssigneeRole.EXECUTOR
              }
            },
            label = { Text(newAssigneeRole.persianLabel) },
          )
          Button(
            onClick = {
              if (newAssigneeName.isNotBlank()) {
                onAddAssignee(newAssigneeName, newAssigneeRole, newProjectRoleTitle)
                newAssigneeName = ""
                newProjectRoleTitle = ""
              }
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_assignee_button"),
          ) {
            Text("افزودن")
          }
        }
      }
    }

    // Multi-level Subtasks (AC-06)
    RayaCard {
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
          Text(
            text = formatAppDigits("زیر‌وظایف چندسطحی (${bundle.subtasks.size})"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          OutlinedButton(
            onClick = {
              subtaskParentId = null
              showAddSubtaskDialog = true
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_subtask_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("افزودن زیر‌وظیفه")
          }
        }
        HorizontalDivider()
        if (orderedSubtasks.isEmpty()) {
          Text("زیر‌وظیفه‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          orderedSubtasks.forEach { sub ->
            val indentDp = ((sub.depthLevel - 1).coerceAtLeast(0) * 18).dp
            val isDone = sub.statusCode == TaskStatusCode.COMPLETED.code
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = indentDp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (sub.depthLevel > 1) {
                Icon(
                  Icons.Outlined.SubdirectoryArrowLeft,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Checkbox(
                checked = isDone,
                onCheckedChange = { onToggleSubtask(sub.id) },
                modifier = Modifier.testTag("subtask_checkbox_${sub.id}"),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = sub.title,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = formatAppDigits(
                    "سطح ${sub.depthLevel} • وزن ${sub.weight} • پیشرفت ${formatPercent(sub.progressPercent)}" +
                      if (sub.assigneeLabel.isNotBlank()) " • ${sub.assigneeLabel}" else "",
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  subtaskParentId = sub.id
                  showAddSubtaskDialog = true
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("add_child_subtask_${sub.id}"),
              ) {
                Icon(Icons.Outlined.Add, contentDescription = "افزودن زیر‌مجموعه")
              }
              IconButton(
                onClick = { onDeleteSubtask(sub.id) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف زیر‌وظیفه", tint = RayaColors.StatusDanger)
              }
            }
          }
        }
      }
    }

    // Dependencies (FS / SS / FF / SF with Cycle Guard)
    RayaCard {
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
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("وابستگی‌های وظیفه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { showAddDepDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_dependency_button"),
          ) {
            Text("افزودن پیش‌نیاز")
          }
        }
        HorizontalDivider()
        if (bundle.dependenciesAsSuccessor.isEmpty() && bundle.dependenciesAsPredecessor.isEmpty()) {
          Text("وابستگی ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.dependenciesAsSuccessor.forEach { dep ->
            val predTitle = allProjectTasks.firstOrNull { it.id == dep.predecessorTaskId }?.let {
              "${it.taskCode}: ${it.title}"
            } ?: dep.predecessorTaskId
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = formatAppDigits("پیش‌نیاز: $predTitle (${dep.dependencyType.shortCode}, تاخیر ${dep.lagDays} روز)"),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { onRemoveDependency(dep.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف وابستگی", tint = RayaColors.StatusDanger)
              }
            }
          }
          bundle.dependenciesAsPredecessor.forEach { dep ->
            val succTitle = allProjectTasks.firstOrNull { it.id == dep.successorTaskId }?.let {
              "${it.taskCode}: ${it.title}"
            } ?: dep.successorTaskId
            Text(
              text = formatAppDigits("وابسته بعدی: $succTitle (${dep.dependencyType.shortCode})"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Checklists
    RayaCard {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Text(
          text = formatAppDigits("چک‌لیست (${bundle.checklists.count { it.isChecked }}/${bundle.checklists.size})"),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        HorizontalDivider()
        bundle.checklists.forEach { item ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = item.isChecked,
              onCheckedChange = { onToggleChecklist(item.id, it) },
            )
            Text(item.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { onDeleteChecklist(item.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف آیتم", tint = RayaColors.StatusDanger)
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = newChecklistText,
            onValueChange = { newChecklistText = it },
            label = { Text("آیتم جدید چک‌لیست") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("add_checklist_input"),
          )
          Button(
            onClick = {
              if (newChecklistText.isNotBlank()) {
                onAddChecklist(newChecklistText)
                newChecklistText = ""
              }
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_checklist_button"),
          ) {
            Text("افزودن")
          }
        }
      }
    }

    // Time tracking
    RayaCard {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = formatAppDigits(
              "زمان تخمینی: ${formatDurationMinutes(task.estimatedMinutes)}  •  " +
                "واقعی: ${formatDurationMinutes(task.actualMinutes)}",
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        HorizontalDivider()
        bundle.timeEntries.forEach { entry ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = formatAppDigits(
                "${formatDurationMinutes(entry.durationMinutes)} • ${entry.workerLabel.ifBlank { "ثبت کارکرد" }} • " +
                  JalaliCalendarConverter.formatIsoDate(entry.workDateIso, calendarSystem, numeralMode, false),
              ),
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onDeleteTimeEntry(entry.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف زمان", tint = RayaColors.StatusDanger)
            }
          }
        }
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = setOf(timeWorkerText.trim()).filter { it.isNotEmpty() }.toSet(),
          tagPrefix = "time_worker_member",
          onSelectName = { timeWorkerText = it },
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = timeMinutesText,
            onValueChange = { timeMinutesText = it },
            label = { Text("دقیقه") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.width(96.dp),
          )
          OutlinedTextField(
            value = timeWorkerText,
            onValueChange = { timeWorkerText = it },
            label = { Text("انجام‌دهنده") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = {
              val mins = timeMinutesText.toIntOrNull() ?: 0
              if (mins > 0) {
                onAddTimeEntry(timeWorkerText, LocalDate.now().toString(), mins, timeNoteText)
                timeNoteText = ""
              }
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_time_entry_button"),
          ) {
            Text("ثبت")
          }
        }
      }
    }

    // Blockers, Expected vs Delivered Output, and Work Approval
    RayaCard {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("موانع، خروجی و تأیید انجام کار", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(
          value = expectedOutput,
          onValueChange = { expectedOutput = it },
          label = { Text("خروجی مورد انتظار") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = deliveredOutput,
          onValueChange = { deliveredOutput = it },
          label = { Text("خروجی تحویل‌شده") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = blockers,
          onValueChange = { blockers = it },
          label = { Text("موانع و مشکلات") },
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("تأیید نهایی انجام کار توسط ناظر", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isApproved, onCheckedChange = { isApproved = it })
        }
        Button(
          onClick = { onSaveDeliverablesAndApproval(blockers, expectedOutput, deliveredOutput, isApproved) },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_task_deliverables_button"),
        ) {
          Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("ذخیره وضعیت تحویل و تأیید")
        }
      }
    }

    if (bundle.relatedAssets.isNotEmpty()) {
      RayaCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PrecisionManufacturing, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              formatAppDigits("تجهیزات مرتبط با این وظیفه (${bundle.relatedAssets.size})"),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          HorizontalDivider()
          bundle.relatedAssets.forEach { asset ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${asset.name} (${PersianFormatters.isolateLtr(asset.assetCode)})", style = MaterialTheme.typography.bodyMedium)
              Text(asset.status.persianLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }

    Spacer(Modifier.height(84.dp))
  }

  if (showAddSubtaskDialog) {
    SubtaskEditorDialog(
      taskId = task.id,
      parentSubtaskId = subtaskParentId,
      existingSubtasks = orderedSubtasks,
      calendarSystem = calendarSystem,
      projectMembers = projectMembers,
      knownPeople = knownPeople,
      onDismiss = { showAddSubtaskDialog = false },
      onSave = { input ->
        onSaveSubtask(input)
        showAddSubtaskDialog = false
      },
    )
  }

  if (showAddDepDialog) {
    AddDependencyDialog(
      currentTaskId = task.id,
      candidateTasks = allProjectTasks,
      onDismiss = { showAddDepDialog = false },
      onConfirm = { predId, type, lag ->
        onAddDependency(predId, type, lag)
        showAddDepDialog = false
      },
    )
  }
}

private fun orderSubtasksTree(subtasks: List<SubtaskItem>): List<SubtaskItem> {
  if (subtasks.isEmpty()) return emptyList()
  val byParent = subtasks.groupBy { it.parentSubtaskId }
  val allIds = subtasks.map { it.id }.toSet()
  val roots = subtasks.filter { it.parentSubtaskId == null || it.parentSubtaskId !in allIds }
    .sortedBy { it.sortOrder }
  val ordered = ArrayList<SubtaskItem>(subtasks.size)
  val visited = HashSet<String>()

  fun dfs(node: SubtaskItem) {
    if (!visited.add(node.id)) return
    ordered.add(node)
    byParent[node.id].orEmpty().sortedBy { it.sortOrder }.forEach(::dfs)
  }

  roots.forEach(::dfs)
  return ordered
}
