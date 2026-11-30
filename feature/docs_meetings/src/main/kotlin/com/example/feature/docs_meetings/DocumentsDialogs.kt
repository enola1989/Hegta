package com.example.feature.docs_meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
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
import com.example.core.database.SaveDocumentInput
import com.example.core.designsystem.RayaDateField
import com.example.core.designsystem.RayaSpacing
import com.example.core.model.CalendarSystemType
import com.example.core.model.DocumentItem
import com.example.core.model.DocumentType
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentEditorDialog(
  initial: DocumentItem?,
  calendarSystem: CalendarSystemType,
  projects: List<ProjectItem>,
  people: List<PersonItem>,
  projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
  onDismiss: () -> Unit,
  onSave: (SaveDocumentInput) -> Unit,
) {
  var documentNumber by rememberSaveable(initial?.id) {
    mutableStateOf(initial?.documentNumber ?: "DOC-${(100..999).random()}")
  }
  var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
  var docType by rememberSaveable(initial?.id) {
    mutableStateOf(initial?.documentType ?: DocumentType.GENERAL)
  }
  var docDateIso by rememberSaveable(initial?.id) {
    mutableStateOf(initial?.docDateIso ?: LocalDate.now().toString())
  }
  var issuer by rememberSaveable(initial?.id) { mutableStateOf(initial?.issuer.orEmpty()) }
  var recipient by rememberSaveable(initial?.id) { mutableStateOf(initial?.recipient.orEmpty()) }
  var projectId by rememberSaveable(initial?.id) { mutableStateOf(initial?.projectId) }
  var relatedPersonId by rememberSaveable(initial?.id) { mutableStateOf(initial?.relatedPersonId) }
  var category by rememberSaveable(initial?.id) { mutableStateOf(initial?.category.orEmpty()) }
  var tagsText by rememberSaveable(initial?.id) {
    mutableStateOf(initial?.tags?.joinToString("، ").orEmpty())
  }
  var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "ثبت سند جدید" else "ویرایش مشخصات سند") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = documentNumber,
          onValueChange = { documentNumber = it },
          label = { Text("شماره / کد سند *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("doc_number_input"),
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان سند *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("doc_title_input"),
        )

        Text("نوع سند", style = MaterialTheme.typography.labelMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          DocumentType.entries.forEach { type ->
            FilterChip(
              selected = docType == type,
              onClick = { docType = type },
              label = { Text(type.persianLabel) },
              modifier = Modifier.testTag("doc_type_option_${type.name}"),
            )
          }
        }

        RayaDateField(
          label = "تاریخ سند",
          isoDate = docDateIso,
          calendarSystem = calendarSystem,
          onDateChange = { docDateIso = it },
          testTag = "doc_date_field",
        )

        OutlinedTextField(
          value = issuer,
          onValueChange = { issuer = it },
          label = { Text("صادرکننده / فرستنده") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("doc_issuer_input"),
        )
        OutlinedTextField(
          value = recipient,
          onValueChange = { recipient = it },
          label = { Text("گیرنده / مخاطب") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("doc_recipient_input"),
        )
        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("دسته‌بندی موضوعی") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = tagsText,
          onValueChange = { tagsText = it },
          label = { Text("برچسب‌ها (جدا شده با کاما یا ،)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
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
              label = { Text("عمومی شرکت") },
            )
            projects.take(6).forEach { proj ->
              FilterChip(
                selected = projectId == proj.id,
                onClick = { projectId = proj.id },
                label = { Text(proj.name) },
              )
            }
          }
        }

        val scopedMembers = projectId?.let { projectMembersByProjectId[it] }.orEmpty()
        if (scopedMembers.isNotEmpty()) {
          Text(
            text = "انتخاب مخاطب / عضو از همین پروژه:",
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
              val isSelected = (matchedPerson != null && relatedPersonId == matchedPerson.id) ||
                recipient.trim().equals(member.memberLabel, ignoreCase = true)
              FilterChip(
                selected = isSelected,
                onClick = {
                  relatedPersonId = matchedPerson?.id
                  if (recipient.isBlank() || matchedPerson == null) {
                    recipient = member.memberLabel
                  }
                },
                label = { Text("${member.memberLabel}$roleSuffix") },
              )
            }
          }
        }

        if (people.isNotEmpty()) {
          Text("شخص مرتبط (اختیاری)", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = relatedPersonId == null,
              onClick = { relatedPersonId = null },
              label = { Text("بدون شخص") },
            )
            people.take(6).forEach { person ->
              FilterChip(
                selected = relatedPersonId == person.id,
                onClick = { relatedPersonId = person.id },
                label = { Text(person.fullName) },
              )
            }
          }
        }

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("توضیحات") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("doc_desc_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedTags = tagsText.split(",", "،", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
          onSave(
            SaveDocumentInput(
              id = initial?.id,
              documentNumber = documentNumber,
              title = title,
              documentType = docType,
              docDateIso = docDateIso,
              issuer = issuer,
              recipient = recipient,
              projectId = projectId,
              relatedPersonId = relatedPersonId,
              category = category,
              tags = parsedTags,
              description = description,
            ),
          )
        },
        enabled = title.isNotBlank() && documentNumber.isNotBlank(),
        modifier = Modifier.testTag("save_document_button"),
      ) {
        Text("ذخیره سند")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("انصراف")
      }
    },
  )
}

@Composable
fun DocumentVersionUploadDialog(
  documentTitle: String,
  nextVersionNumber: Int,
  onDismiss: () -> Unit,
  onPickFileAndUpload: (changeNote: String, createdByLabel: String) -> Unit,
) {
  var changeNote by rememberSaveable { mutableStateOf("") }
  var createdByLabel by rememberSaveable { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ثبت نسخه $nextVersionNumber برای «$documentTitle»") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Text(
          "فایل انتخاب‌شده از طریق Storage Access Framework در پوشه ایزوله اسناد شرکت کپی و نسخه‌گذاری می‌شود.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = changeNote,
          onValueChange = { changeNote = it },
          label = { Text("توضیح تغییرات این نسخه") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("version_change_note_input"),
        )
        OutlinedTextField(
          value = createdByLabel,
          onValueChange = { createdByLabel = it },
          label = { Text("ایجادکننده / ویرایشگر") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("version_creator_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onPickFileAndUpload(changeNote, createdByLabel) },
        modifier = Modifier.testTag("pick_version_file_button"),
      ) {
        Text("انتخاب فایل و ثبت نسخه")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("انصراف")
      }
    },
  )
}
