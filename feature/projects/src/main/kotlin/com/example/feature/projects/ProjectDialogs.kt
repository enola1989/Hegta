package com.example.feature.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.database.SavePhaseInput
import com.example.core.database.SaveProjectInput
import com.example.core.database.SaveSubtaskInput
import com.example.core.database.SaveTaskInput
import com.example.core.database.SaveWorkPackageInput
import com.example.core.designsystem.RayaDateField
import com.example.core.designsystem.RayaSpacing
import com.example.core.model.CalendarSystemType
import com.example.core.model.PhaseItem
import com.example.core.model.ProgressCalculationMode
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectPriority
import com.example.core.model.ProjectRoleItem
import com.example.core.model.ProjectStatus
import com.example.core.model.SubtaskItem
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskItem
import com.example.core.model.TaskStatusCode
import com.example.core.model.WorkPackageItem
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectMemberQuickPicker(
  projectMembers: List<ProjectMemberItem>,
  fallbackKnownPeople: List<String>,
  selectedNames: Set<String>,
  tagPrefix: String,
  onSelectName: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showOrgFallback by rememberSaveable(tagPrefix) { mutableStateOf(false) }

  if (projectMembers.isNotEmpty()) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "انتخاب از اعضای همین پروژه:",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        projectMembers.forEach { member ->
          val isSelected = selectedNames.any { it.equals(member.memberLabel, ignoreCase = true) }
          val roleSuffix = member.roleTitle.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
          FilterChip(
            selected = isSelected,
            onClick = { onSelectName(member.memberLabel) },
            label = { Text("${member.memberLabel}$roleSuffix") },
            modifier = Modifier.testTag("${tagPrefix}_${member.memberLabel}"),
          )
        }
      }
      val nonMemberPeople = fallbackKnownPeople.filter { orgPerson ->
        projectMembers.none { it.memberLabel.equals(orgPerson, ignoreCase = true) }
      }
      if (nonMemberPeople.isNotEmpty()) {
        TextButton(
          onClick = { showOrgFallback = !showOrgFallback },
          modifier = Modifier.testTag("${tagPrefix}_org_toggle"),
        ) {
          Text(
            if (showOrgFallback) "بستن فهرست سایر افراد شرکت"
            else "نمایش سایر افراد شرکت (${nonMemberPeople.size})",
          )
        }
        if (showOrgFallback) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            nonMemberPeople.forEach { person ->
              val isSelected = selectedNames.any { it.equals(person, ignoreCase = true) }
              FilterChip(
                selected = isSelected,
                onClick = { onSelectName(person) },
                label = { Text(person) },
              )
            }
          }
        }
      }
    }
  } else if (fallbackKnownPeople.isNotEmpty()) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "عضو پروژه تعریف نشده؛ انتخاب از افراد سازمان:",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        fallbackKnownPeople.take(8).forEach { person ->
          val isSelected = selectedNames.any { it.equals(person, ignoreCase = true) }
          FilterChip(
            selected = isSelected,
            onClick = { onSelectName(person) },
            label = { Text(person) },
            modifier = Modifier.testTag("${tagPrefix}_$person"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectEditorDialog(
  initial: ProjectItem?,
  calendarSystem: CalendarSystemType,
  defaultCalendarId: String?,
  knownPeople: List<String>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (SaveProjectInput) -> Unit,
) {
  val key = initial?.id ?: "new_project"
  var name by rememberSaveable(key) { mutableStateOf(initial?.name.orEmpty()) }
  var code by rememberSaveable(key) {
    mutableStateOf(initial?.code ?: "PRJ-${(100..999).random()}")
  }
  var manager by rememberSaveable(key) { mutableStateOf(initial?.managerLabel.orEmpty()) }
  var description by rememberSaveable(key) { mutableStateOf(initial?.description.orEmpty()) }
  var startDate by rememberSaveable(key) {
    mutableStateOf(initial?.startDateIso ?: LocalDate.now().toString())
  }
  var endDate by rememberSaveable(key) {
    mutableStateOf(initial?.plannedEndDateIso ?: LocalDate.now().plusDays(30).toString())
  }
  var priority by rememberSaveable(key) { mutableStateOf(initial?.priority ?: ProjectPriority.MEDIUM) }
  var status by rememberSaveable(key) { mutableStateOf(initial?.status ?: ProjectStatus.ACTIVE) }
  var progressMode by rememberSaveable(key) {
    mutableStateOf(initial?.progressMode ?: ProgressCalculationMode.WEIGHTED_AUTO)
  }
  var manualProgressText by rememberSaveable(key) {
    mutableStateOf((initial?.progressPercent ?: 0.0).toInt().toString())
  }
  var isTemplate by rememberSaveable(key) { mutableStateOf(initial?.isTemplate ?: false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "ایجاد پروژه جدید" else "ویرایش پروژه") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("نام پروژه *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("project_name_input"),
        )
        OutlinedTextField(
          value = code,
          onValueChange = { code = it },
          label = { Text("کد پروژه *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("project_code_input"),
        )
        OutlinedTextField(
          value = manager,
          onValueChange = { manager = it },
          label = { Text("مدیر پروژه") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("project_manager_input"),
        )
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = setOf(manager.trim()).filter { it.isNotEmpty() }.toSet(),
          tagPrefix = "project_manager_member",
          onSelectName = { manager = it },
        )
        RayaDateField(
          label = "تاریخ شروع",
          isoDate = startDate,
          calendarSystem = calendarSystem,
          onDateChange = { startDate = it },
          testTag = "project_start_date",
        )
        RayaDateField(
          label = "تاریخ پایان برنامه‌ریزی‌شده",
          isoDate = endDate,
          calendarSystem = calendarSystem,
          onDateChange = { endDate = it },
          testTag = "project_end_date",
        )
        Text("اولویت", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          ProjectPriority.entries.forEach { p ->
            FilterChip(
              selected = priority == p,
              onClick = { priority = p },
              label = { Text(p.persianLabel) },
            )
          }
        }
        Text("وضعیت", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          ProjectStatus.entries.forEach { s ->
            FilterChip(
              selected = status == s,
              onClick = { status = s },
              label = { Text(s.persianLabel) },
            )
          }
        }
        Text("روش محاسبه پیشرفت", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          ProgressCalculationMode.entries.forEach { m ->
            FilterChip(
              selected = progressMode == m,
              onClick = { progressMode = m },
              label = { Text(m.persianLabel) },
            )
          }
        }
        if (progressMode == ProgressCalculationMode.MANUAL) {
          OutlinedTextField(
            value = manualProgressText,
            onValueChange = { manualProgressText = it },
            label = { Text("درصد پیشرفت دستی (۰ تا ۱۰۰)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("شرح پروژه") },
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("ذخیره به‌عنوان قالب آماده پروژه", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isTemplate, onCheckedChange = { isTemplate = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveProjectInput(
              id = initial?.id,
              code = code,
              name = name,
              description = description,
              managerLabel = manager,
              calendarId = initial?.calendarId ?: defaultCalendarId,
              startDateIso = startDate,
              plannedEndDateIso = endDate,
              priority = priority,
              status = status,
              progressPercent = manualProgressText.toDoubleOrNull()?.coerceIn(0.0, 100.0)
                ?: (initial?.progressPercent ?: 0.0),
              progressMode = progressMode,
              isTemplate = isTemplate,
            ),
          )
        },
        enabled = name.isNotBlank() && code.isNotBlank() && endDate >= startDate,
        modifier = Modifier.testTag("save_project_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhaseEditorDialog(
  projectId: String,
  initial: PhaseItem?,
  existingPhases: List<PhaseItem>,
  calendarSystem: CalendarSystemType,
  knownPeople: List<String>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (SavePhaseInput) -> Unit,
) {
  val key = initial?.id ?: "new_phase"
  var title by rememberSaveable(key) { mutableStateOf(initial?.title.orEmpty()) }
  var description by rememberSaveable(key) { mutableStateOf(initial?.description.orEmpty()) }
  var owner by rememberSaveable(key) { mutableStateOf(initial?.ownerLabel.orEmpty()) }
  var startDate by rememberSaveable(key) { mutableStateOf(initial?.startDateIso ?: LocalDate.now().toString()) }
  var endDate by rememberSaveable(key) { mutableStateOf(initial?.endDateIso ?: LocalDate.now().plusDays(14).toString()) }
  var weightText by rememberSaveable(key) { mutableStateOf((initial?.weight ?: 1.0).toString()) }
  var status by rememberSaveable(key) { mutableStateOf(initial?.status ?: ProjectStatus.ACTIVE) }
  var predecessorId by rememberSaveable(key) { mutableStateOf(initial?.predecessorPhaseId) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "افزودن فاز پروژه" else "ویرایش فاز") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان فاز *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("phase_title_input"),
        )
        OutlinedTextField(
          value = owner,
          onValueChange = { owner = it },
          label = { Text("مسئول فاز") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("phase_owner_input"),
        )
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = setOf(owner.trim()).filter { it.isNotEmpty() }.toSet(),
          tagPrefix = "phase_owner_member",
          onSelectName = { owner = it },
        )
        OutlinedTextField(
          value = weightText,
          onValueChange = { weightText = it },
          label = { Text("وزن در پیشرفت پروژه *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("phase_weight_input"),
        )
        RayaDateField("تاریخ شروع", startDate, calendarSystem, { startDate = it })
        RayaDateField("تاریخ پایان", endDate, calendarSystem, { endDate = it })
        Text("وضعیت فاز", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          ProjectStatus.entries.forEach { s ->
            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.persianLabel) })
          }
        }
        val otherPhases = existingPhases.filter { it.id != initial?.id }
        if (otherPhases.isNotEmpty()) {
          Text("وابسته به فاز قبلی (اختیاری):", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            FilterChip(
              selected = predecessorId == null,
              onClick = { predecessorId = null },
              label = { Text("بدون وابستگی") },
            )
            otherPhases.forEach { ph ->
              FilterChip(
                selected = predecessorId == ph.id,
                onClick = { predecessorId = ph.id },
                label = { Text(ph.title) },
              )
            }
          }
        }
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("شرح فاز") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SavePhaseInput(
              id = initial?.id,
              projectId = projectId,
              title = title,
              description = description,
              ownerLabel = owner,
              startDateIso = startDate,
              endDateIso = endDate,
              status = status,
              weight = weightText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0,
              progressPercent = initial?.progressPercent ?: 0.0,
              sortOrder = initial?.sortOrder ?: (existingPhases.size + 1),
              predecessorPhaseId = predecessorId,
            ),
          )
        },
        enabled = title.isNotBlank() && endDate >= startDate && (weightText.toDoubleOrNull() ?: 0.0) > 0.0,
        modifier = Modifier.testTag("save_phase_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkPackageEditorDialog(
  projectId: String,
  phaseId: String,
  initial: WorkPackageItem?,
  calendarSystem: CalendarSystemType,
  knownPeople: List<String>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (SaveWorkPackageInput) -> Unit,
) {
  val key = initial?.id ?: "new_wp_$phaseId"
  var title by rememberSaveable(key) { mutableStateOf(initial?.title.orEmpty()) }
  var owner by rememberSaveable(key) { mutableStateOf(initial?.ownerLabel.orEmpty()) }
  var description by rememberSaveable(key) { mutableStateOf(initial?.description.orEmpty()) }
  var startDate by rememberSaveable(key) { mutableStateOf(initial?.startDateIso ?: LocalDate.now().toString()) }
  var dueDate by rememberSaveable(key) { mutableStateOf(initial?.dueDateIso ?: LocalDate.now().plusDays(10).toString()) }
  var weightText by rememberSaveable(key) { mutableStateOf((initial?.weight ?: 1.0).toString()) }
  var priority by rememberSaveable(key) { mutableStateOf(initial?.priority ?: ProjectPriority.MEDIUM) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "افزودن بسته کاری (Work Package)" else "ویرایش بسته کاری") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان بسته کاری *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("wp_title_input"),
        )
        OutlinedTextField(
          value = owner,
          onValueChange = { owner = it },
          label = { Text("مسئول بسته کاری") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("wp_owner_input"),
        )
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = setOf(owner.trim()).filter { it.isNotEmpty() }.toSet(),
          tagPrefix = "wp_owner_member",
          onSelectName = { owner = it },
        )
        OutlinedTextField(
          value = weightText,
          onValueChange = { weightText = it },
          label = { Text("وزن *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("wp_weight_input"),
        )
        RayaDateField("تاریخ شروع", startDate, calendarSystem, { startDate = it })
        RayaDateField("مهلت انجام", dueDate, calendarSystem, { dueDate = it })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          ProjectPriority.entries.forEach { p ->
            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.persianLabel) })
          }
        }
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("توضیحات") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveWorkPackageInput(
              id = initial?.id,
              projectId = projectId,
              phaseId = phaseId,
              title = title,
              description = description,
              ownerLabel = owner,
              startDateIso = startDate,
              dueDateIso = dueDate,
              priority = priority,
              status = initial?.status ?: ProjectStatus.ACTIVE,
              weight = weightText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0,
              progressPercent = initial?.progressPercent ?: 0.0,
            ),
          )
        },
        enabled = title.isNotBlank() && dueDate >= startDate && (weightText.toDoubleOrNull() ?: 0.0) > 0.0,
        modifier = Modifier.testTag("save_wp_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
  projectId: String,
  initial: TaskItem?,
  initialExecutors: List<String>,
  phases: List<PhaseItem>,
  workPackages: List<WorkPackageItem>,
  calendarSystem: CalendarSystemType,
  knownPeople: List<String>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (SaveTaskInput) -> Unit,
) {
  val key = initial?.id ?: "new_task"
  var title by rememberSaveable(key) { mutableStateOf(initial?.title.orEmpty()) }
  var code by rememberSaveable(key) { mutableStateOf(initial?.taskCode ?: "TSK-${(1000..9999).random()}") }
  var description by rememberSaveable(key) { mutableStateOf(initial?.description.orEmpty()) }
  var selectedPhaseId by rememberSaveable(key) { mutableStateOf(initial?.phaseId ?: phases.firstOrNull()?.id) }
  var selectedWpId by rememberSaveable(key) { mutableStateOf(initial?.workPackageId) }
  var accountable by rememberSaveable(key) { mutableStateOf(initial?.accountableLabel.orEmpty()) }
  var reviewer by rememberSaveable(key) { mutableStateOf(initial?.reviewerLabel.orEmpty()) }
  var executorsText by rememberSaveable(key) { mutableStateOf(initialExecutors.joinToString("، ")) }
  var startDate by rememberSaveable(key) { mutableStateOf(initial?.startDateIso ?: LocalDate.now().toString()) }
  var dueDate by rememberSaveable(key) { mutableStateOf(initial?.dueDateIso ?: LocalDate.now().plusDays(7).toString()) }
  var priority by rememberSaveable(key) { mutableStateOf(initial?.priority ?: ProjectPriority.MEDIUM) }
  var statusCode by rememberSaveable(key) { mutableStateOf(initial?.statusId ?: TaskStatusCode.NEW.code) }
  var weightText by rememberSaveable(key) { mutableStateOf((initial?.weight ?: 1.0).toString()) }
  var estimatedMinutesText by rememberSaveable(key) { mutableStateOf((initial?.estimatedMinutes ?: 60).toString()) }
  var expectedOutput by rememberSaveable(key) { mutableStateOf(initial?.expectedOutput.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "ایجاد وظیفه جدید" else "ویرایش وظیفه") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان وظیفه *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
        )
        OutlinedTextField(
          value = code,
          onValueChange = { code = it },
          label = { Text("کد یکتای وظیفه *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("task_code_input"),
        )
        if (phases.isNotEmpty()) {
          Text("فاز پروژه:", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            FilterChip(
              selected = selectedPhaseId == null,
              onClick = { selectedPhaseId = null; selectedWpId = null },
              label = { Text("مستقیم در پروژه") },
            )
            phases.forEach { ph ->
              FilterChip(
                selected = selectedPhaseId == ph.id,
                onClick = {
                  selectedPhaseId = ph.id
                  if (workPackages.none { it.id == selectedWpId && it.phaseId == ph.id }) {
                    selectedWpId = null
                  }
                },
                label = { Text(ph.title) },
              )
            }
          }
        }
        val phaseWps = workPackages.filter { selectedPhaseId != null && it.phaseId == selectedPhaseId }
        if (phaseWps.isNotEmpty()) {
          Text("بسته کاری (Work Package):", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            FilterChip(
              selected = selectedWpId == null,
              onClick = { selectedWpId = null },
              label = { Text("بدون بسته کاری") },
            )
            phaseWps.forEach { wp ->
              FilterChip(
                selected = selectedWpId == wp.id,
                onClick = { selectedWpId = wp.id },
                label = { Text(wp.title) },
              )
            }
          }
        }
        OutlinedTextField(
          value = accountable,
          onValueChange = { accountable = it },
          label = { Text("مسئول اصلی و پاسخگو") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("task_accountable_input"),
        )
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = setOf(accountable.trim()).filter { it.isNotEmpty() }.toSet(),
          tagPrefix = "task_accountable_member",
          onSelectName = { accountable = it },
        )
        OutlinedTextField(
          value = executorsText,
          onValueChange = { executorsText = it },
          label = { Text("مجریان متعدد (با ویرگول جدا کنید)") },
          modifier = Modifier.fillMaxWidth().testTag("task_executors_input"),
        )
        val currentExecutorsList = executorsText.split("،", ",").map { it.trim() }.filter { it.isNotEmpty() }
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = currentExecutorsList.toSet(),
          tagPrefix = "task_executor_member",
          onSelectName = { person ->
            val updated = if (currentExecutorsList.any { it.equals(person, ignoreCase = true) }) {
              currentExecutorsList.filterNot { it.equals(person, ignoreCase = true) }
            } else {
              currentExecutorsList + person
            }
            executorsText = updated.joinToString("، ")
          },
        )
        OutlinedTextField(
          value = reviewer,
          onValueChange = { reviewer = it },
          label = { Text("ناظر / تأییدکننده") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("task_reviewer_input"),
        )
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = setOf(reviewer.trim()).filter { it.isNotEmpty() }.toSet(),
          tagPrefix = "task_reviewer_member",
          onSelectName = { reviewer = it },
        )
        RayaDateField("تاریخ شروع", startDate, calendarSystem, { startDate = it })
        RayaDateField("مهلت انجام", dueDate, calendarSystem, { dueDate = it })
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          OutlinedTextField(
            value = weightText,
            onValueChange = { weightText = it },
            label = { Text("وزن") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = estimatedMinutesText,
            onValueChange = { estimatedMinutesText = it },
            label = { Text("تخمین (دقیقه)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Text("اولویت:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          ProjectPriority.entries.forEach { p ->
            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.persianLabel) })
          }
        }
        Text("وضعیت:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          TaskStatusCode.entries.forEach { st ->
            FilterChip(selected = statusCode == st.code, onClick = { statusCode = st.code }, label = { Text(st.persianLabel) })
          }
        }
        OutlinedTextField(
          value = expectedOutput,
          onValueChange = { expectedOutput = it },
          label = { Text("خروجی مورد انتظار") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("شرح کامل وظیفه") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val executors = executorsText.split("،", ",").map { it.trim() }.filter { it.isNotEmpty() }
          onSave(
            SaveTaskInput(
              id = initial?.id,
              taskCode = code,
              projectId = projectId,
              phaseId = selectedPhaseId,
              workPackageId = selectedWpId,
              title = title,
              description = description,
              accountableLabel = accountable,
              reviewerLabel = reviewer,
              executorNames = executors,
              startDateIso = startDate,
              dueDateIso = dueDate,
              priority = priority,
              statusId = statusCode,
              progressPercent = initial?.progressPercent ?: 0.0,
              weight = weightText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0,
              estimatedMinutes = estimatedMinutesText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
              blockersText = initial?.blockersText.orEmpty(),
              expectedOutput = expectedOutput,
              deliveredOutput = initial?.deliveredOutput.orEmpty(),
            ),
          )
        },
        enabled = title.isNotBlank() && code.isNotBlank() && dueDate >= startDate,
        modifier = Modifier.testTag("save_task_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@Composable
fun SubtaskEditorDialog(
  taskId: String,
  parentSubtaskId: String?,
  existingSubtasks: List<SubtaskItem>,
  calendarSystem: CalendarSystemType,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  knownPeople: List<String> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (SaveSubtaskInput) -> Unit,
) {
  var title by rememberSaveable { mutableStateOf("") }
  var assignee by rememberSaveable { mutableStateOf("") }
  var weightText by rememberSaveable { mutableStateOf("1.0") }
  var dueDate by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(3).toString()) }
  var chosenParentId by rememberSaveable { mutableStateOf(parentSubtaskId) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("افزودن زیر‌وظیفه") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان زیر‌وظیفه *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("subtask_title_input"),
        )
        OutlinedTextField(
          value = assignee,
          onValueChange = { assignee = it },
          label = { Text("مجری زیر‌وظیفه") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("subtask_assignee_input"),
        )
        ProjectMemberQuickPicker(
          projectMembers = projectMembers,
          fallbackKnownPeople = knownPeople,
          selectedNames = setOf(assignee.trim()).filter { it.isNotEmpty() }.toSet(),
          tagPrefix = "subtask_assignee_member",
          onSelectName = { assignee = it },
        )
        OutlinedTextField(
          value = weightText,
          onValueChange = { weightText = it },
          label = { Text("وزن در پیشرفت وظیفه") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        RayaDateField("مهلت زیر‌وظیفه", dueDate, calendarSystem, { dueDate = it })
        if (existingSubtasks.isNotEmpty()) {
          Text("والد زیر‌وظیفه (چندسطحی):", style = MaterialTheme.typography.labelMedium)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(
              selected = chosenParentId == null,
              onClick = { chosenParentId = null },
              label = { Text("سطح اول (مستقیم زیر وظیفه)") },
            )
            existingSubtasks.take(6).forEach { sub ->
              FilterChip(
                selected = chosenParentId == sub.id,
                onClick = { chosenParentId = sub.id },
                label = { Text("سطح ${sub.depthLevel + 1} زیر: ${sub.title}") },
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
            SaveSubtaskInput(
              taskId = taskId,
              parentSubtaskId = chosenParentId,
              title = title,
              assigneeLabel = assignee,
              weight = weightText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0,
              dueDateIso = dueDate,
            ),
          )
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_subtask_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddDependencyDialog(
  currentTaskId: String,
  candidateTasks: List<TaskItem>,
  onDismiss: () -> Unit,
  onConfirm: (predecessorId: String, type: TaskDependencyType, lagDays: Int) -> Unit,
) {
  val candidates = candidateTasks.filter { it.id != currentTaskId }
  var selectedPredecessorId by rememberSaveable { mutableStateOf(candidates.firstOrNull()?.id.orEmpty()) }
  var selectedType by rememberSaveable { mutableStateOf(TaskDependencyType.FS) }
  var lagText by rememberSaveable { mutableStateOf("0") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("افزودن پیش‌نیاز / وابستگی") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        if (candidates.isEmpty()) {
          Text("وظیفه دیگری در این پروژه برای ایجاد وابستگی وجود ندارد.")
        } else {
          Text("وظیفه پیش‌نیاز:", style = MaterialTheme.typography.labelMedium)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            candidates.forEach { t ->
              FilterChip(
                selected = selectedPredecessorId == t.id,
                onClick = { selectedPredecessorId = t.id },
                label = { Text("${t.taskCode}: ${t.title}") },
              )
            }
          }
          Text("نوع وابستگی:", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            TaskDependencyType.entries.forEach { type ->
              FilterChip(
                selected = selectedType == type,
                onClick = { selectedType = type },
                label = { Text(type.persianLabel) },
              )
            }
          }
          OutlinedTextField(
            value = lagText,
            onValueChange = { lagText = it },
            label = { Text("تأخیر / تقدم (روز)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(selectedPredecessorId, selectedType, lagText.toIntOrNull() ?: 0)
        },
        enabled = candidates.isNotEmpty() && selectedPredecessorId.isNotBlank(),
        modifier = Modifier.testTag("save_dependency_button"),
      ) {
        Text("ثبت وابستگی")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProjectMemberDialog(
  member: ProjectMemberItem,
  projectRoles: List<ProjectRoleItem>,
  onDismiss: () -> Unit,
  onSave: (roleTitle: String, allocationPercent: Int) -> Unit,
) {
  var roleTitle by rememberSaveable(member.id) { mutableStateOf(member.roleTitle) }
  var allocationText by rememberSaveable(member.id) { mutableStateOf(member.allocationPercent.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("تغییر نقش «${member.memberLabel}»") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        if (projectRoles.isNotEmpty()) {
          Text("انتخاب از نقش‌های ثبت‌شده پروژه:", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            projectRoles.forEach { role ->
              FilterChip(
                selected = roleTitle.trim().equals(role.title, ignoreCase = true),
                onClick = { roleTitle = role.title },
                label = { Text(role.title) },
                modifier = Modifier.testTag("edit_member_role_chip_${role.title}"),
              )
            }
          }
        }
        OutlinedTextField(
          value = roleTitle,
          onValueChange = { roleTitle = it },
          label = { Text("عنوان نقش در پروژه") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("edit_member_role_input"),
        )
        OutlinedTextField(
          value = allocationText,
          onValueChange = { allocationText = it },
          label = { Text("درصد تخصیص (۵ تا ۱۰۰)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("edit_member_allocation_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(roleTitle, (allocationText.toIntOrNull() ?: member.allocationPercent).coerceIn(5, 100))
        },
        modifier = Modifier.testTag("save_edit_member_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}
