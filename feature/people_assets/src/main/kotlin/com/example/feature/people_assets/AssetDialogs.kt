package com.example.feature.people_assets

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import com.example.core.database.AssignAssetInput
import com.example.core.database.SaveAssetInput
import com.example.core.database.SaveMaintenanceInput
import com.example.core.designsystem.RayaDateField
import com.example.core.designsystem.RayaSpacing
import com.example.core.model.AssetCategoryItem
import com.example.core.model.AssetItem
import com.example.core.model.AssetStatus
import com.example.core.model.CalendarSystemType
import com.example.core.model.MaintenanceRecordType
import com.example.core.model.MaintenanceStatus
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.TaskItem
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssetEditorDialog(
  initial: AssetItem?,
  categories: List<AssetCategoryItem>,
  people: List<PersonItem>,
  calendarSystem: CalendarSystemType,
  onDismiss: () -> Unit,
  onSave: (SaveAssetInput) -> Unit,
) {
  val key = initial?.id ?: "new_asset"
  var name by rememberSaveable(key) { mutableStateOf(initial?.name.orEmpty()) }
  var assetCode by rememberSaveable(key) {
    mutableStateOf(initial?.assetCode ?: "AST-${(100..999).random()}")
  }
  var serialNumber by rememberSaveable(key) { mutableStateOf(initial?.serialNumber.orEmpty()) }
  var categoryLabel by rememberSaveable(key) { mutableStateOf(initial?.categoryName.orEmpty()) }
  var selectedCategoryId by rememberSaveable(key) { mutableStateOf(initial?.categoryId) }
  var brand by rememberSaveable(key) { mutableStateOf(initial?.brand.orEmpty()) }
  var model by rememberSaveable(key) { mutableStateOf(initial?.model.orEmpty()) }
  var technicalSpecs by rememberSaveable(key) { mutableStateOf(initial?.technicalSpecs.orEmpty()) }
  var purchaseDate by rememberSaveable(key) {
    mutableStateOf(initial?.purchaseOrDeliveryDateIso ?: LocalDate.now().toString())
  }
  var location by rememberSaveable(key) { mutableStateOf(initial?.location.orEmpty()) }
  var custodianPersonId by rememberSaveable(key) { mutableStateOf(initial?.custodianPersonId) }
  var custodianLabel by rememberSaveable(key) { mutableStateOf(initial?.custodianLabel.orEmpty()) }
  var status by rememberSaveable(key) { mutableStateOf(initial?.status ?: AssetStatus.READY) }
  var warrantyInfo by rememberSaveable(key) { mutableStateOf(initial?.warrantyInfo.orEmpty()) }
  var warrantyExpiry by rememberSaveable(key) { mutableStateOf(initial?.warrantyExpiryIso.orEmpty()) }
  var lastServiceDate by rememberSaveable(key) { mutableStateOf(initial?.lastServiceDateIso.orEmpty()) }
  var serviceIntervalText by rememberSaveable(key) {
    mutableStateOf(initial?.serviceIntervalDays?.toString() ?: "90")
  }
  var nextServiceDate by rememberSaveable(key) { mutableStateOf(initial?.nextServiceDateIso.orEmpty()) }
  var notes by rememberSaveable(key) { mutableStateOf(initial?.notes.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "ثبت تجهیز جدید" else "ویرایش مشخصات تجهیز") },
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
          label = { Text("نام تجهیز *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("asset_name_input"),
        )
        OutlinedTextField(
          value = assetCode,
          onValueChange = { assetCode = it },
          label = { Text("شناسه دارایی *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("asset_code_input"),
        )
        OutlinedTextField(
          value = serialNumber,
          onValueChange = { serialNumber = it },
          label = { Text("شماره سریال") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = categoryLabel,
          onValueChange = {
            categoryLabel = it
            selectedCategoryId = null
          },
          label = { Text("دسته‌بندی (مثلاً ابزار دقیق، ماشین‌آلات، IT)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("asset_category_input"),
        )
        if (categories.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            categories.take(6).forEach { cat ->
              FilterChip(
                selected = selectedCategoryId == cat.id,
                onClick = {
                  selectedCategoryId = cat.id
                  categoryLabel = cat.name
                },
                label = { Text(cat.name) },
              )
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          OutlinedTextField(
            value = brand,
            onValueChange = { brand = it },
            label = { Text("برند") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            label = { Text("مدل") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = technicalSpecs,
          onValueChange = { technicalSpecs = it },
          label = { Text("مشخصات فنی") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = location,
          onValueChange = { location = it },
          label = { Text("محل استقرار") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = custodianLabel,
          onValueChange = {
            custodianLabel = it
            custodianPersonId = null
          },
          label = { Text("مسئول تجهیز") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (people.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            people.take(5).forEach { person ->
              FilterChip(
                selected = custodianPersonId == person.id,
                onClick = {
                  custodianPersonId = person.id
                  custodianLabel = person.fullName
                },
                label = { Text(person.fullName) },
              )
            }
          }
        }
        Text("وضعیت تجهیز:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          AssetStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.persianLabel) },
            )
          }
        }
        RayaDateField(
          label = "تاریخ خرید یا تحویل",
          isoDate = purchaseDate,
          calendarSystem = calendarSystem,
          onDateChange = { purchaseDate = it },
        )
        OutlinedTextField(
          value = warrantyInfo,
          onValueChange = { warrantyInfo = it },
          label = { Text("اطلاعات گارانتی") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        RayaDateField(
          label = "پایان گارانتی (اختیاری)",
          isoDate = warrantyExpiry,
          calendarSystem = calendarSystem,
          onDateChange = { warrantyExpiry = it },
        )
        RayaDateField(
          label = "تاریخ آخرین سرویس (اختیاری)",
          isoDate = lastServiceDate,
          calendarSystem = calendarSystem,
          onDateChange = { lastServiceDate = it },
        )
        OutlinedTextField(
          value = serviceIntervalText,
          onValueChange = { serviceIntervalText = it },
          label = { Text("دوره سرویس پیشگیرانه (روز)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        RayaDateField(
          label = "تاریخ سرویس بعدی (هشدار)",
          isoDate = nextServiceDate,
          calendarSystem = calendarSystem,
          onDateChange = { nextServiceDate = it },
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("یادداشت‌ها") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveAssetInput(
              id = initial?.id,
              assetCode = assetCode,
              name = name,
              serialNumber = serialNumber,
              categoryId = selectedCategoryId,
              categoryLabel = categoryLabel,
              brand = brand,
              model = model,
              technicalSpecs = technicalSpecs,
              purchaseOrDeliveryDateIso = purchaseDate,
              location = location,
              custodianPersonId = custodianPersonId,
              custodianLabel = custodianLabel,
              status = status,
              warrantyInfo = warrantyInfo,
              warrantyExpiryIso = warrantyExpiry.takeIf { it.isNotBlank() },
              lastServiceDateIso = lastServiceDate.takeIf { it.isNotBlank() },
              nextServiceDateIso = nextServiceDate.takeIf { it.isNotBlank() },
              serviceIntervalDays = serviceIntervalText.toIntOrNull()?.takeIf { it > 0 },
              notes = notes,
            ),
          )
        },
        enabled = name.isNotBlank() && assetCode.isNotBlank(),
        modifier = Modifier.testTag("save_asset_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignAssetDialog(
  assetId: String,
  projects: List<ProjectItem>,
  tasks: List<TaskItem>,
  people: List<PersonItem>,
  calendarSystem: CalendarSystemType,
  projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
  onDismiss: () -> Unit,
  onConfirm: (AssignAssetInput) -> Unit,
) {
  var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedTaskId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedPersonId by rememberSaveable { mutableStateOf<String?>(null) }
  var personLabel by rememberSaveable { mutableStateOf("") }
  var assignedDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
  var conditionNotes by rememberSaveable { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("تخصیص تجهیز به پروژه / وظیفه") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Text("پروژه مقصد:", style = MaterialTheme.typography.labelMedium)
        if (projects.isEmpty()) {
          Text("پروژه‌ای در شرکت ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            FilterChip(
              selected = selectedProjectId == null,
              onClick = {
                selectedProjectId = null
                selectedTaskId = null
              },
              label = { Text("بدون پروژه") },
            )
            projects.forEach { proj ->
              FilterChip(
                selected = selectedProjectId == proj.id,
                onClick = {
                  selectedProjectId = proj.id
                  selectedTaskId = null
                },
                label = { Text(proj.name) },
                modifier = Modifier.testTag("assign_project_chip_${proj.code}"),
              )
            }
          }
        }

        val projectTasks = tasks.filter { selectedProjectId != null && it.projectId == selectedProjectId }
        if (projectTasks.isNotEmpty()) {
          Text("وظیفه مرتبط (اختیاری):", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            FilterChip(
              selected = selectedTaskId == null,
              onClick = { selectedTaskId = null },
              label = { Text("کل پروژه") },
            )
            projectTasks.take(6).forEach { t ->
              FilterChip(
                selected = selectedTaskId == t.id,
                onClick = { selectedTaskId = t.id },
                label = { Text(t.title) },
              )
            }
          }
        }

        OutlinedTextField(
          value = personLabel,
          onValueChange = {
            personLabel = it
            selectedPersonId = null
          },
          label = { Text("تحویل‌گیرنده") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("assign_person_input"),
        )
        val scopedMembers = selectedProjectId?.let { projectMembersByProjectId[it] }.orEmpty()
        if (scopedMembers.isNotEmpty()) {
          Text(
            text = "انتخاب تحویل‌گیرنده از اعضای همین پروژه:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            scopedMembers.forEach { member ->
              val matchedPerson = people.firstOrNull {
                (member.personId != null && it.id == member.personId) ||
                  it.fullName.equals(member.memberLabel, ignoreCase = true)
              }
              val roleSuffix = member.roleTitle.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
              FilterChip(
                selected = personLabel.trim().equals(member.memberLabel, ignoreCase = true),
                onClick = {
                  selectedPersonId = matchedPerson?.id
                  personLabel = member.memberLabel
                },
                label = { Text("${member.memberLabel}$roleSuffix") },
              )
            }
          }
        }
        if (people.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            people.take(5).forEach { person ->
              FilterChip(
                selected = selectedPersonId == person.id,
                onClick = {
                  selectedPersonId = person.id
                  personLabel = person.fullName
                },
                label = { Text(person.fullName) },
              )
            }
          }
        }
        RayaDateField(
          label = "تاریخ تحویل",
          isoDate = assignedDate,
          calendarSystem = calendarSystem,
          onDateChange = { assignedDate = it },
        )
        OutlinedTextField(
          value = conditionNotes,
          onValueChange = { conditionNotes = it },
          label = { Text("وضعیت ظاهری و یادداشت تحویل") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            AssignAssetInput(
              assetId = assetId,
              projectId = selectedProjectId,
              taskId = selectedTaskId,
              personId = selectedPersonId,
              personLabel = personLabel,
              assignedDateIso = assignedDate,
              conditionNotes = conditionNotes,
            ),
          )
        },
        enabled = selectedProjectId != null || selectedTaskId != null || personLabel.isNotBlank(),
        modifier = Modifier.testTag("confirm_assign_asset_button"),
      ) {
        Text("ثبت تخصیص")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMaintenanceDialog(
  assetId: String,
  people: List<PersonItem>,
  calendarSystem: CalendarSystemType,
  onDismiss: () -> Unit,
  onSave: (SaveMaintenanceInput) -> Unit,
) {
  var recordType by rememberSaveable { mutableStateOf(MaintenanceRecordType.BREAKDOWN) }
  var status by rememberSaveable { mutableStateOf(MaintenanceStatus.IN_PROGRESS) }
  var issueDesc by rememberSaveable { mutableStateOf("") }
  var reportedDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
  var handlerId by rememberSaveable { mutableStateOf<String?>(null) }
  var handlerLabel by rememberSaveable { mutableStateOf("") }
  var actionsTaken by rememberSaveable { mutableStateOf("") }
  var replacedParts by rememberSaveable { mutableStateOf("") }
  var repairStart by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
  var repairEnd by rememberSaveable { mutableStateOf("") }
  var nonFinancialCostNote by rememberSaveable { mutableStateOf("") }
  var nextScheduled by rememberSaveable { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ثبت تعمیر / سرویس تجهیز") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Text("نوع رکورد:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          MaintenanceRecordType.entries.forEach { t ->
            FilterChip(
              selected = recordType == t,
              onClick = { recordType = t },
              label = { Text(t.persianLabel) },
            )
          }
        }
        Text("وضعیت رسیدگی:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          MaintenanceStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.persianLabel) },
            )
          }
        }
        OutlinedTextField(
          value = issueDesc,
          onValueChange = { issueDesc = it },
          label = { Text("شرح خرابی یا سرویس *") },
          modifier = Modifier.fillMaxWidth().testTag("maintenance_desc_input"),
        )
        OutlinedTextField(
          value = handlerLabel,
          onValueChange = {
            handlerLabel = it
            handlerId = null
          },
          label = { Text("مسئول رسیدگی") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (people.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            people.take(5).forEach { person ->
              FilterChip(
                selected = handlerId == person.id,
                onClick = {
                  handlerId = person.id
                  handlerLabel = person.fullName
                },
                label = { Text(person.fullName) },
              )
            }
          }
        }
        OutlinedTextField(
          value = actionsTaken,
          onValueChange = { actionsTaken = it },
          label = { Text("اقدامات انجام‌شده") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = replacedParts,
          onValueChange = { replacedParts = it },
          label = { Text("قطعات تعویض‌شده") },
          modifier = Modifier.fillMaxWidth(),
        )
        RayaDateField("تاریخ گزارش/ثبت", reportedDate, calendarSystem, { reportedDate = it })
        RayaDateField("تاریخ شروع تعمیر", repairStart, calendarSystem, { repairStart = it })
        if (status == MaintenanceStatus.COMPLETED) {
          RayaDateField("تاریخ پایان تعمیر", repairEnd.ifBlank { LocalDate.now().toString() }, calendarSystem, { repairEnd = it })
        }
        RayaDateField("تاریخ سرویس دوره‌ای بعدی (اختیاری)", nextScheduled, calendarSystem, { nextScheduled = it })
        OutlinedTextField(
          value = nonFinancialCostNote,
          onValueChange = { nonFinancialCostNote = it },
          label = { Text("یادداشت غیرمالی هزینه/قطعه (اختیاری)") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveMaintenanceInput(
              assetId = assetId,
              recordType = recordType,
              maintenanceStatus = status,
              issueDescription = issueDesc,
              reportedDateIso = reportedDate,
              handlerPersonId = handlerId,
              handlerLabel = handlerLabel,
              actionsTaken = actionsTaken,
              replacedParts = replacedParts,
              repairStartDateIso = repairStart.takeIf { it.isNotBlank() },
              repairEndDateIso = repairEnd.takeIf { it.isNotBlank() },
              nonFinancialCostNote = nonFinancialCostNote,
              nextScheduledServiceIso = nextScheduled.takeIf { it.isNotBlank() },
            ),
          )
        },
        enabled = issueDesc.isNotBlank(),
        modifier = Modifier.testTag("save_maintenance_button"),
      ) {
        Text("ثبت گزارش")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}
