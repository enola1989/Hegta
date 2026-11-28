package com.example.core.database

import com.example.core.database.company.AttachmentEntity
import com.example.core.database.company.DocumentEntity
import com.example.core.database.company.DocumentVersionEntity
import com.example.core.database.company.MeetingAttendeeEntity
import com.example.core.database.company.MeetingDecisionEntity
import com.example.core.database.company.MeetingEntity
import com.example.core.database.company.MeetingMinutesEntity
import com.example.core.database.company.TaskEntity
import com.example.core.model.AttendanceStatus
import com.example.core.model.DecisionStatus
import com.example.core.model.DocumentItem
import com.example.core.model.DocumentType
import com.example.core.model.DocumentVersionItem
import com.example.core.model.MeetingAttendeeItem
import com.example.core.model.MeetingDecisionItem
import com.example.core.model.MeetingItem
import com.example.core.model.MeetingMinutesItem
import com.example.core.model.MeetingStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal val docsJson = Json { ignoreUnknownKeys = true }

internal fun encodeTags(tags: List<String>): String =
  docsJson.encodeToString(tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct())

internal fun decodeTags(raw: String): List<String> =
  runCatching { docsJson.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())

internal fun DocumentEntity.toDomain(resolvedProjectName: String? = null): DocumentItem = DocumentItem(
  id = id,
  documentNumber = documentNumber,
  title = title,
  documentType = runCatching { DocumentType.valueOf(documentType) }.getOrDefault(DocumentType.GENERAL),
  docDateIso = docDateIso,
  issuer = issuer,
  recipient = recipient,
  projectId = projectId,
  projectName = resolvedProjectName ?: projectLabel,
  relatedPersonId = relatedPersonId,
  relatedPersonLabel = relatedPersonLabel,
  category = category,
  tags = decodeTags(tagsJson),
  description = description,
  currentVersionNumber = currentVersionNumber,
  createdAtMs = createdAt,
  updatedAtMs = updatedAt,
)

internal fun DocumentVersionEntity.toDomain(attachment: AttachmentEntity?): DocumentVersionItem = DocumentVersionItem(
  id = id,
  documentId = documentId,
  versionNumber = versionNumber,
  attachmentId = attachmentId,
  attachmentMeta = attachment?.toStoredFileDomain(),
  changeNote = changeNote,
  createdByLabel = createdByLabel,
  createdAtMs = createdAt,
)

internal fun MeetingEntity.toDomain(resolvedProjectName: String? = null): MeetingItem = MeetingItem(
  id = id,
  title = title,
  description = description,
  meetingDateIso = meetingDateIso,
  startTimeLabel = startTimeLabel,
  endTimeLabel = endTimeLabel,
  startTimeMs = startTimeMs,
  endTimeMs = endTimeMs,
  location = location,
  organizerPersonId = organizerPersonId,
  organizerLabel = organizerLabel,
  projectId = projectId,
  projectName = resolvedProjectName ?: projectLabel,
  agendaText = agendaText,
  status = runCatching { MeetingStatus.valueOf(status) }.getOrDefault(MeetingStatus.SCHEDULED),
  createdAtMs = createdAt,
  updatedAtMs = updatedAt,
)

internal fun MeetingAttendeeEntity.toDomain(): MeetingAttendeeItem = MeetingAttendeeItem(
  id = id,
  meetingId = meetingId,
  personId = personId,
  attendeeLabel = attendeeLabel,
  roleTitle = roleTitle,
  attendanceStatus = runCatching { AttendanceStatus.valueOf(attendanceStatus) }
    .getOrDefault(AttendanceStatus.INVITED),
)

internal fun MeetingMinutesEntity.toDomain(): MeetingMinutesItem = MeetingMinutesItem(
  id = id,
  meetingId = meetingId,
  summaryText = summaryText,
  isConfirmed = isConfirmed,
  confirmedByLabel = confirmedByLabel,
  confirmedAtMs = confirmedAtMs,
  approvalNote = approvalNote,
  handwrittenNoteId = handwrittenNoteId,
  approvalSignatureId = approvalSignatureId,
  updatedAtMs = updatedAt,
)

internal fun MeetingDecisionEntity.toDomain(linkedTask: TaskEntity? = null): MeetingDecisionItem = MeetingDecisionItem(
  id = id,
  meetingId = meetingId,
  decisionText = decisionText,
  actionItemTitle = actionItemTitle,
  responsiblePersonId = responsiblePersonId,
  responsibleLabel = responsibleLabel,
  dueDateIso = dueDateIso,
  convertedTaskId = convertedTaskId,
  convertedTaskCode = linkedTask?.taskCode,
  convertedTaskTitle = linkedTask?.title,
  status = runCatching { DecisionStatus.valueOf(status) }.getOrDefault(DecisionStatus.PENDING),
  createdAtMs = createdAt,
  updatedAtMs = updatedAt,
)
