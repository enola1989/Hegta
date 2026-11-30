package com.example.feature.docs_meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.core.database.SaveMeetingDecisionInput
import com.example.core.database.SaveMeetingInput
import com.example.core.designsystem.RayaDateField
import com.example.core.designsystem.RayaSpacing
import com.example.core.model.AttendanceStatus
import com.example.core.model.CalendarSystemType
import com.example.core.model.DecisionStatus
import com.example.core.model.MeetingDecisionItem
import com.example.core.model.MeetingItem
import com.example.core.model.MeetingStatus
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectRoleItem
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeetingEditorDialog(
  initial: MeetingItem?,
  calendarSystem: CalendarSystemType,
  projects: List<ProjectItem>,
  people: List<PersonItem>,
  projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
  onDismiss: () -> Unit,
  onSave: (SaveMeetingInput) -> Unit,
) {
  var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
  var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
  var meetingDateIso by rememberSaveable(initial?.id) {
    mutableStateOf(initial?.meetingDateIso ?: LocalDate.now().toString())
  }
  var startTime by rememberSaveable(initial?.id) { mutableStateOf(initial?.startTimeLabel ?: "09:00") }
  var endTime by rememberSaveable(initial?.id) { mutableStateOf(initial?.endTimeLabel ?: "10:30") }
  var location by rememberSaveable(initial?.id) { mutableStateOf(initial?.location.orEmpty()) }
  var organizerPersonId by rememberSaveable(initial?.id) { mutableStateOf(initial?.organizerPersonId) }
  var organizerLabel by rememberSaveable(initial?.id) { mutableStateOf(initial?.organizerLabel.orEmpty()) }
  var projectId by rememberSaveable(initial?.id) { mutableStateOf(initial?.projectId) }
  var agendaText by rememberSaveable(initial?.id) { mutableStateOf(initial?.agendaText.orEmpty()) }
  var status by rememberSaveable(initial?.id) { mutableStateOf(initial?.status ?: MeetingStatus.SCHEDULED) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "ثبت جلسه جدید" else "ویرایش مشخصات جلسه") },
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
          label = { Text("عنوان جلسه *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("meeting_title_input"),
        )
        RayaDateField(
          label = "تاریخ برگزاری",
          isoDate = meetingDateIso,
          calendarSystem = calendarSystem,
          onDateChange = { meetingDateIso = it },
          testTag = "meeting_date_field",
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          OutlinedTextField(
            value = startTime,
            onValueChange = { startTime = it },
            label = { Text("ساعت شروع") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("meeting_start_time_input"),
          )
          OutlinedTextField(
            value = endTime,
            onValueChange = { endTime = it },
            label = { Text("ساعت پایان") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("meeting_end_time_input"),
          )
        }
        OutlinedTextField(
          value = location,
          onValueChange = { location = it },
          label = { Text("مکان / لینک جلسه") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("meeting_location_input"),
        )

        val scopedMembers = projectId?.let { projectMembersByProjectId[it] }.orEmpty()
        if (scopedMembers.isNotEmpty()) {
          Text(
            text = "برگزارکننده از اعضای همین پروژه:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            scopedMembers.forEach { member ->
              val matchedPerson = people.firstOrNull {
                (member.personId != null && it.id == member.personId) ||
                  it.fullName.equals(member.memberLabel, ignoreCase = true)
              }
              val roleSuffix = member.roleTitle.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
              FilterChip(
                selected = organizerLabel.trim().equals(member.memberLabel, ignoreCase = true),
                onClick = {
                  organizerPersonId = matchedPerson?.id
                  organizerLabel = member.memberLabel
                },
                label = { Text("${member.memberLabel}$roleSuffix") },
              )
            }
          }
        }
        if (people.isNotEmpty()) {
          Text("برگزارکننده از افراد شرکت", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = organizerPersonId == null,
              onClick = { organizerPersonId = null },
              label = { Text("نام دستی") },
            )
            people.take(6).forEach { person ->
              FilterChip(
                selected = organizerPersonId == person.id,
                onClick = {
                  organizerPersonId = person.id
                  organizerLabel = person.fullName
                },
                label = { Text(person.fullName) },
              )
            }
          }
        }
        OutlinedTextField(
          value = organizerLabel,
          onValueChange = {
            organizerLabel = it
            if (organizerPersonId != null) organizerPersonId = null
          },
          label = { Text("نام برگزارکننده / دبیر جلسه") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("meeting_organizer_input"),
        )

        if (projects.isNotEmpty()) {
          Text("پروژه مرتبط (اختیاری)", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = projectId == null,
              onClick = { projectId = null },
              label = { Text("جلسه عمومی شرکت") },
            )
            projects.take(6).forEach { proj ->
              FilterChip(
                selected = projectId == proj.id,
                onClick = { projectId = proj.id },
                label = { Text(proj.name) },
                modifier = Modifier.testTag("meeting_project_option_${proj.code}"),
              )
            }
          }
        }

        Text("وضعیت جلسه", style = MaterialTheme.typography.labelMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          MeetingStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.persianLabel) },
            )
          }
        }

        OutlinedTextField(
          value = agendaText,
          onValueChange = { agendaText = it },
          label = { Text("دستور جلسه (Agenda)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("meeting_agenda_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("توضیحات تکمیلی") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveMeetingInput(
              id = initial?.id,
              title = title,
              description = description,
              meetingDateIso = meetingDateIso,
              startTimeLabel = startTime,
              endTimeLabel = endTime,
              location = location,
              organizerPersonId = organizerPersonId,
              organizerLabel = organizerLabel,
              projectId = projectId,
              agendaText = agendaText,
              status = status,
            ),
          )
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_meeting_button"),
      ) {
        Text("ذخیره جلسه")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("انصراف")
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeetingAttendeeDialog(
  people: List<PersonItem>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  projectRoles: List<ProjectRoleItem> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (personId: String?, attendeeLabel: String, roleTitle: String, status: AttendanceStatus) -> Unit,
) {
  var selectedPersonId by rememberSaveable { mutableStateOf<String?>(null) }
  var attendeeLabel by rememberSaveable { mutableStateOf("") }
  var roleTitle by rememberSaveable { mutableStateOf("") }
  var status by rememberSaveable { mutableStateOf(AttendanceStatus.PRESENT) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("افزودن شرکت‌کننده جلسه") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        if (projectMembers.isNotEmpty()) {
          Text(
            text = "انتخاب از اعضای همین پروژه:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            projectMembers.forEach { member ->
              val matchedPerson = people.firstOrNull {
                (member.personId != null && it.id == member.personId) ||
                  it.fullName.equals(member.memberLabel, ignoreCase = true)
              }
              val roleSuffix = member.roleTitle.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
              FilterChip(
                selected = attendeeLabel.trim().equals(member.memberLabel, ignoreCase = true),
                onClick = {
                  selectedPersonId = matchedPerson?.id
                  attendeeLabel = member.memberLabel
                  if (member.roleTitle.isNotBlank()) {
                    roleTitle = member.roleTitle
                  }
                },
                label = { Text("${member.memberLabel}$roleSuffix") },
              )
            }
          }
        }
        if (people.isNotEmpty()) {
          Text("انتخاب از پرسنل شرکت", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = selectedPersonId == null,
              onClick = { selectedPersonId = null },
              label = { Text("مهمان / نام دستی") },
            )
            people.take(8).forEach { person ->
              FilterChip(
                selected = selectedPersonId == person.id,
                onClick = {
                  selectedPersonId = person.id
                  attendeeLabel = person.fullName
                  if (roleTitle.isBlank()) roleTitle = person.jobTitle
                },
                label = { Text(person.fullName) },
              )
            }
          }
        }
        OutlinedTextField(
          value = attendeeLabel,
          onValueChange = {
            attendeeLabel = it
            if (selectedPersonId != null) selectedPersonId = null
          },
          label = { Text("نام شرکت‌کننده *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("attendee_name_input"),
        )
        if (projectRoles.isNotEmpty()) {
          Text("انتخاب از نقش‌های ثبت‌شده پروژه:", style = MaterialTheme.typography.labelSmall)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            projectRoles.forEach { role ->
              FilterChip(
                selected = roleTitle.trim().equals(role.title, ignoreCase = true),
                onClick = { roleTitle = role.title },
                label = { Text(role.title) },
              )
            }
          }
        }
        OutlinedTextField(
          value = roleTitle,
          onValueChange = { roleTitle = it },
          label = { Text("نقش در جلسه") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("وضعیت حضور", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          AttendanceStatus.entries.forEach { st ->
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
        onClick = { onSave(selectedPersonId, attendeeLabel, roleTitle, status) },
        enabled = attendeeLabel.isNotBlank(),
        modifier = Modifier.testTag("save_attendee_button"),
      ) {
        Text("افزودن")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeetingDecisionDialog(
  meetingId: String,
  initial: MeetingDecisionItem?,
  calendarSystem: CalendarSystemType,
  people: List<PersonItem>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (SaveMeetingDecisionInput) -> Unit,
) {
  var decisionText by rememberSaveable(initial?.id) { mutableStateOf(initial?.decisionText.orEmpty()) }
  var actionItemTitle by rememberSaveable(initial?.id) { mutableStateOf(initial?.actionItemTitle.orEmpty()) }
  var responsiblePersonId by rememberSaveable(initial?.id) { mutableStateOf(initial?.responsiblePersonId) }
  var responsibleLabel by rememberSaveable(initial?.id) { mutableStateOf(initial?.responsibleLabel.orEmpty()) }
  var hasDueDate by rememberSaveable(initial?.id) { mutableStateOf(initial?.dueDateIso != null) }
  var dueDateIso by rememberSaveable(initial?.id) {
    mutableStateOf(initial?.dueDateIso ?: LocalDate.now().plusDays(7).toString())
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "ثبت مصوبه و مورد پیگیری" else "ویرایش مصوبه") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = decisionText,
          onValueChange = { decisionText = it },
          label = { Text("شرح مصوبه / تصمیم *") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("decision_text_input"),
        )
        OutlinedTextField(
          value = actionItemTitle,
          onValueChange = { actionItemTitle = it },
          label = { Text("عنوان اقدام / وظیفه پیشنهادی") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("decision_action_title_input"),
        )

        if (projectMembers.isNotEmpty()) {
          Text(
            text = "مسئول پیگیری از اعضای همین پروژه:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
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
          Text("مسئول پیگیری از پرسنل", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = responsiblePersonId == null,
              onClick = { responsiblePersonId = null },
              label = { Text("نام دستی") },
            )
            people.take(6).forEach { person ->
              FilterChip(
                selected = responsiblePersonId == person.id,
                onClick = {
                  responsiblePersonId = person.id
                  responsibleLabel = person.fullName
                },
                label = { Text(person.fullName) },
              )
            }
          }
        }
        OutlinedTextField(
          value = responsibleLabel,
          onValueChange = {
            responsibleLabel = it
            if (responsiblePersonId != null) responsiblePersonId = null
          },
          label = { Text("نام مسئول پیگیری") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("decision_responsible_input"),
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Checkbox(
            checked = hasDueDate,
            onCheckedChange = { hasDueDate = it },
          )
          Text("تعیین سررسید پیگیری")
        }
        if (hasDueDate) {
          RayaDateField(
            label = "مهلت اجرا",
            isoDate = dueDateIso,
            calendarSystem = calendarSystem,
            onDateChange = { dueDateIso = it },
            testTag = "decision_due_date_field",
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveMeetingDecisionInput(
              id = initial?.id,
              meetingId = meetingId,
              decisionText = decisionText,
              actionItemTitle = actionItemTitle,
              responsiblePersonId = responsiblePersonId,
              responsibleLabel = responsibleLabel,
              dueDateIso = if (hasDueDate) dueDateIso else null,
              status = initial?.status ?: DecisionStatus.PENDING,
            ),
          )
        },
        enabled = decisionText.isNotBlank(),
        modifier = Modifier.testTag("save_decision_button"),
      ) {
        Text("ذخیره مصوبه")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConvertDecisionProjectDialog(
  decision: MeetingDecisionItem,
  projects: List<ProjectItem>,
  onDismiss: () -> Unit,
  onConfirmConvert: (projectId: String) -> Unit,
) {
  var selectedProjectId by rememberSaveable(decision.id) { mutableStateOf(projects.firstOrNull()?.id) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("انتخاب پروژه برای ایجاد وظیفه") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm)) {
        Text(
          "این جلسه به پروژه‌ای متصل نیست. پروژه مقصد را برای ایجاد وظیفه از مصوبه «${
            decision.actionItemTitle.ifBlank { decision.decisionText }
          }» انتخاب کنید:",
          style = MaterialTheme.typography.bodySmall,
        )
        if (projects.isEmpty()) {
          Text(
            "هیچ پروژه‌ای در این شرکت تعریف نشده است. ابتدا در بخش پروژه‌ها یک پروژه ایجاد کنید.",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        } else {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            projects.forEach { proj ->
              FilterChip(
                selected = selectedProjectId == proj.id,
                onClick = { selectedProjectId = proj.id },
                label = { Text(proj.name) },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { selectedProjectId?.let(onConfirmConvert) },
        enabled = selectedProjectId != null,
        modifier = Modifier.testTag("confirm_convert_decision_project_button"),
      ) {
        Text("ایجاد وظیفه")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}
