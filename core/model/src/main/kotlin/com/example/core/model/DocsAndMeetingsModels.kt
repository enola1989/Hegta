package com.example.core.model

enum class DocumentType(val persianLabel: String) {
  CONTRACT("قرارداد"),
  LETTER("نامه"),
  REPORT("گزارش"),
  GUIDELINE("دستورالعمل"),
  MINUTES("صورت‌جلسه"),
  BLUEPRINT("نقشه"),
  TECHNICAL("فایل فنی"),
  PDF("PDF"),
  IMAGE("تصویر"),
  GENERAL("فایل عمومی"),
}

enum class MeetingStatus(val persianLabel: String) {
  SCHEDULED("برنامه‌ریزی‌شده"),
  HELD("برگزارشده"),
  CANCELLED("لغوشده"),
}

enum class AttendanceStatus(val persianLabel: String) {
  INVITED("دعوت‌شده"),
  PRESENT("حاضر"),
  ABSENT("غایب"),
}

enum class DecisionStatus(val persianLabel: String) {
  PENDING("در انتظار"),
  CONVERTED_TO_TASK("تبدیل به وظیفه"),
  DONE("اجراشده"),
}

data class DocumentItem(
  val id: String,
  val documentNumber: String,
  val title: String,
  val documentType: DocumentType = DocumentType.GENERAL,
  val docDateIso: String,
  val issuer: String = "",
  val recipient: String = "",
  val projectId: String? = null,
  val projectName: String = "",
  val relatedPersonId: String? = null,
  val relatedPersonLabel: String = "",
  val category: String = "",
  val tags: List<String> = emptyList(),
  val description: String = "",
  val currentVersionNumber: Int = 0,
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
)

data class DocumentVersionItem(
  val id: String,
  val documentId: String,
  val versionNumber: Int,
  val attachmentId: String? = null,
  val attachmentMeta: StoredFileMetadata? = null,
  val changeNote: String = "",
  val createdByLabel: String = "",
  val createdAtMs: Long = 0L,
)

data class DocumentDetailBundle(
  val document: DocumentItem,
  val versions: List<DocumentVersionItem>,
  val attachments: List<StoredFileMetadata>,
)

data class MeetingItem(
  val id: String,
  val title: String,
  val description: String = "",
  val meetingDateIso: String,
  val startTimeLabel: String = "09:00",
  val endTimeLabel: String = "10:00",
  val startTimeMs: Long = 0L,
  val endTimeMs: Long = 0L,
  val location: String = "",
  val organizerPersonId: String? = null,
  val organizerLabel: String = "",
  val projectId: String? = null,
  val projectName: String = "",
  val agendaText: String = "",
  val status: MeetingStatus = MeetingStatus.SCHEDULED,
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
)

data class MeetingAttendeeItem(
  val id: String,
  val meetingId: String,
  val personId: String? = null,
  val attendeeLabel: String,
  val roleTitle: String = "",
  val attendanceStatus: AttendanceStatus = AttendanceStatus.INVITED,
)

data class MeetingMinutesItem(
  val id: String,
  val meetingId: String,
  val summaryText: String = "",
  val isConfirmed: Boolean = false,
  val confirmedByLabel: String = "",
  val confirmedAtMs: Long? = null,
  val approvalNote: String = "",
  val handwrittenNoteId: String? = null,
  val approvalSignatureId: String? = null,
  val updatedAtMs: Long = 0L,
)

data class MeetingDecisionItem(
  val id: String,
  val meetingId: String,
  val decisionText: String,
  val actionItemTitle: String = "",
  val responsiblePersonId: String? = null,
  val responsibleLabel: String = "",
  val dueDateIso: String? = null,
  val convertedTaskId: String? = null,
  val convertedTaskCode: String? = null,
  val convertedTaskTitle: String? = null,
  val status: DecisionStatus = DecisionStatus.PENDING,
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
)

data class MeetingDetailBundle(
  val meeting: MeetingItem,
  val attendees: List<MeetingAttendeeItem>,
  val minutes: MeetingMinutesItem?,
  val decisions: List<MeetingDecisionItem>,
  val attachments: List<StoredFileMetadata>,
)
