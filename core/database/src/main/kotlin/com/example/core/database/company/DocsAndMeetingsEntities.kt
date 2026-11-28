package com.example.core.database.company

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "documents",
  foreignKeys = [
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["project_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["related_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["document_number"], unique = true),
    Index(value = ["project_id"]),
    Index(value = ["related_person_id"]),
    Index(value = ["document_type", "deleted_at"]),
    Index(value = ["doc_date_iso"]),
  ],
)
data class DocumentEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "document_number") val documentNumber: String,
  val title: String,
  @ColumnInfo(name = "document_type") val documentType: String = "GENERAL",
  @ColumnInfo(name = "doc_date_iso") val docDateIso: String,
  val issuer: String = "",
  val recipient: String = "",
  @ColumnInfo(name = "project_id") val projectId: String? = null,
  @ColumnInfo(name = "project_label") val projectLabel: String = "",
  @ColumnInfo(name = "related_person_id") val relatedPersonId: String? = null,
  @ColumnInfo(name = "related_person_label") val relatedPersonLabel: String = "",
  val category: String = "",
  @ColumnInfo(name = "tags_json") val tagsJson: String = "[]",
  val description: String = "",
  @ColumnInfo(name = "current_version_number") val currentVersionNumber: Int = 0,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "document_versions",
  foreignKeys = [
    ForeignKey(
      entity = DocumentEntity::class,
      parentColumns = ["id"],
      childColumns = ["document_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = AttachmentEntity::class,
      parentColumns = ["id"],
      childColumns = ["attachment_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["document_id", "version_number"], unique = true),
    Index(value = ["attachment_id"]),
  ],
)
data class DocumentVersionEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "document_id") val documentId: String,
  @ColumnInfo(name = "version_number") val versionNumber: Int,
  @ColumnInfo(name = "attachment_id") val attachmentId: String? = null,
  @ColumnInfo(name = "change_note") val changeNote: String = "",
  @ColumnInfo(name = "created_by_label") val createdByLabel: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "meetings",
  foreignKeys = [
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["organizer_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["project_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["project_id"]),
    Index(value = ["organizer_person_id"]),
    Index(value = ["meeting_date_iso", "status"]),
    Index(value = ["deleted_at"]),
  ],
)
data class MeetingEntity(
  @PrimaryKey val id: String,
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "meeting_date_iso") val meetingDateIso: String,
  @ColumnInfo(name = "start_time_label") val startTimeLabel: String = "09:00",
  @ColumnInfo(name = "end_time_label") val endTimeLabel: String = "10:00",
  @ColumnInfo(name = "start_time_ms") val startTimeMs: Long = 0L,
  @ColumnInfo(name = "end_time_ms") val endTimeMs: Long = 0L,
  val location: String = "",
  @ColumnInfo(name = "organizer_person_id") val organizerPersonId: String? = null,
  @ColumnInfo(name = "organizer_label") val organizerLabel: String = "",
  @ColumnInfo(name = "project_id") val projectId: String? = null,
  @ColumnInfo(name = "project_label") val projectLabel: String = "",
  @ColumnInfo(name = "agenda_text") val agendaText: String = "",
  val status: String = "SCHEDULED",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "meeting_attendees",
  foreignKeys = [
    ForeignKey(
      entity = MeetingEntity::class,
      parentColumns = ["id"],
      childColumns = ["meeting_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["meeting_id"]),
    Index(value = ["person_id"]),
  ],
)
data class MeetingAttendeeEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "meeting_id") val meetingId: String,
  @ColumnInfo(name = "person_id") val personId: String? = null,
  @ColumnInfo(name = "attendee_label") val attendeeLabel: String,
  @ColumnInfo(name = "role_title") val roleTitle: String = "",
  @ColumnInfo(name = "attendance_status") val attendanceStatus: String = "INVITED",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "meeting_minutes",
  foreignKeys = [
    ForeignKey(
      entity = MeetingEntity::class,
      parentColumns = ["id"],
      childColumns = ["meeting_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["meeting_id"], unique = true),
  ],
)
data class MeetingMinutesEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "meeting_id") val meetingId: String,
  @ColumnInfo(name = "summary_text") val summaryText: String = "",
  @ColumnInfo(name = "is_confirmed") val isConfirmed: Boolean = false,
  @ColumnInfo(name = "confirmed_by_label") val confirmedByLabel: String = "",
  @ColumnInfo(name = "confirmed_at_ms") val confirmedAtMs: Long? = null,
  @ColumnInfo(name = "approval_note") val approvalNote: String = "",
  @ColumnInfo(name = "handwritten_note_id") val handwrittenNoteId: String? = null,
  @ColumnInfo(name = "approval_signature_id") val approvalSignatureId: String? = null,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "meeting_decisions",
  foreignKeys = [
    ForeignKey(
      entity = MeetingEntity::class,
      parentColumns = ["id"],
      childColumns = ["meeting_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["responsible_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["converted_task_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["meeting_id", "created_at"]),
    Index(value = ["responsible_person_id"]),
    Index(value = ["converted_task_id"]),
  ],
)
data class MeetingDecisionEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "meeting_id") val meetingId: String,
  @ColumnInfo(name = "decision_text") val decisionText: String,
  @ColumnInfo(name = "action_item_title") val actionItemTitle: String = "",
  @ColumnInfo(name = "responsible_person_id") val responsiblePersonId: String? = null,
  @ColumnInfo(name = "responsible_label") val responsibleLabel: String = "",
  @ColumnInfo(name = "due_date_iso") val dueDateIso: String? = null,
  @ColumnInfo(name = "converted_task_id") val convertedTaskId: String? = null,
  val status: String = "PENDING",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
