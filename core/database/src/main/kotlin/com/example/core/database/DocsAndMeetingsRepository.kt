package com.example.core.database

import android.net.Uri
import androidx.room.withTransaction
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.common.UuidGenerator
import com.example.core.common.WeightedProgressCalculator
import com.example.core.database.company.ActivityLogEntity
import com.example.core.database.company.AttachmentEntity
import com.example.core.database.company.CompanyDatabase
import com.example.core.database.company.DocumentEntity
import com.example.core.database.company.DocumentVersionEntity
import com.example.core.database.company.MeetingAttendeeEntity
import com.example.core.database.company.MeetingDecisionEntity
import com.example.core.database.company.MeetingEntity
import com.example.core.database.company.MeetingMinutesEntity
import com.example.core.database.company.TaskAssigneeEntity
import com.example.core.database.company.TaskEntity
import com.example.core.model.AttendanceStatus
import com.example.core.model.CompanyStorageFolder
import com.example.core.model.DecisionStatus
import com.example.core.model.DocumentDetailBundle
import com.example.core.model.DocumentItem
import com.example.core.model.DocumentType
import com.example.core.model.DocumentVersionItem
import com.example.core.model.EntityOwnerType
import com.example.core.model.MeetingDetailBundle
import com.example.core.model.MeetingItem
import com.example.core.model.MeetingStatus
import com.example.core.model.ProjectPriority
import com.example.core.model.StoredFileMetadata
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskStatusCode
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class SaveDocumentInput(
  val id: String? = null,
  val documentNumber: String,
  val title: String,
  val documentType: DocumentType = DocumentType.GENERAL,
  val docDateIso: String,
  val issuer: String = "",
  val recipient: String = "",
  val projectId: String? = null,
  val relatedPersonId: String? = null,
  val relatedPersonLabel: String = "",
  val category: String = "",
  val tags: List<String> = emptyList(),
  val description: String = "",
)

data class SaveMeetingInput(
  val id: String? = null,
  val title: String,
  val description: String = "",
  val meetingDateIso: String,
  val startTimeLabel: String = "09:00",
  val endTimeLabel: String = "10:00",
  val location: String = "",
  val organizerPersonId: String? = null,
  val organizerLabel: String = "",
  val projectId: String? = null,
  val agendaText: String = "",
  val status: MeetingStatus = MeetingStatus.SCHEDULED,
)

data class SaveMeetingDecisionInput(
  val id: String? = null,
  val meetingId: String,
  val decisionText: String,
  val actionItemTitle: String = "",
  val responsiblePersonId: String? = null,
  val responsibleLabel: String = "",
  val dueDateIso: String? = null,
  val status: DecisionStatus = DecisionStatus.PENDING,
)

class DocsAndMeetingsRepository(
  private val sessionManager: CompanySessionManager,
  private val storageManager: ScopedStorageManager,
  private val dispatchers: DispatcherProvider,
) {

  // region Documents

  fun observeDocuments(companyId: String): Flow<List<DocumentItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.documentDao().observeAll(),
      db.projectDao().observeAll(),
    ) { docs, projects ->
      val projectMap = projects.associate { it.id to it.name }
      docs.map { doc -> doc.toDomain(doc.projectId?.let { projectMap[it] }) }
    }
  }

  fun observeDocumentDetail(companyId: String, documentId: String): Flow<DocumentDetailBundle?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.documentDao().observeById(documentId),
      db.documentVersionDao().observeByDocument(documentId),
      db.attachmentDao().observeForOwner(EntityOwnerType.DOCUMENT.name, documentId),
      db.projectDao().observeAll(),
    ) { docEntity, versions, attachments, projects ->
      if (docEntity == null) return@combine null
      val projectMap = projects.associate { it.id to it.name }
      val attachmentMap = attachments.associateBy { it.id }
      val versionAttachmentIds = versions.mapNotNull { it.attachmentId }.toSet()
      DocumentDetailBundle(
        document = docEntity.toDomain(docEntity.projectId?.let { projectMap[it] }),
        versions = versions.map { ver ->
          ver.toDomain(ver.attachmentId?.let { attachmentMap[it] })
        },
        attachments = attachments
          .filter { it.id !in versionAttachmentIds }
          .map { it.toStoredFileDomain() },
      )
    }
  }

  suspend fun saveDocument(companyId: String, input: SaveDocumentInput): AppResult<String> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        val cleanNumber = input.documentNumber.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان سند الزامی است")
        if (cleanNumber.isBlank()) return@withContext AppResult.Error("شماره یا کد سند الزامی است")

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        if (db.documentDao().countByDocumentNumber(cleanNumber, targetId) > 0) {
          return@withContext AppResult.Error("شماره سند تکراری است")
        }

        val resolvedProjectName = input.projectId?.let { db.projectDao().getById(it)?.name }.orEmpty()
        val resolvedPersonName = input.relatedPersonId?.let { db.personDao().getById(it)?.fullName }
          ?: input.relatedPersonLabel.trim()
        val now = System.currentTimeMillis()
        val tagsSerialized = encodeTags(input.tags)

        db.withTransaction {
          if (input.id == null) {
            db.documentDao().insert(
              DocumentEntity(
                id = targetId,
                documentNumber = cleanNumber,
                title = cleanTitle,
                documentType = input.documentType.name,
                docDateIso = input.docDateIso.ifBlank { LocalDate.now().toString() },
                issuer = input.issuer.trim(),
                recipient = input.recipient.trim(),
                projectId = input.projectId,
                projectLabel = resolvedProjectName,
                relatedPersonId = input.relatedPersonId,
                relatedPersonLabel = resolvedPersonName,
                category = input.category.trim(),
                tagsJson = tagsSerialized,
                description = input.description.trim(),
                currentVersionNumber = 0,
                createdAt = now,
                updatedAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "DOCUMENT",
                entityId = targetId,
                action = "CREATE",
                summary = "ثبت سند «$cleanTitle» ($cleanNumber)",
                occurredAtMs = now,
              ),
            )
          } else {
            val existing = db.documentDao().getById(targetId)
              ?: throw IllegalStateException("سند یافت نشد")
            db.documentDao().update(
              existing.copy(
                documentNumber = cleanNumber,
                title = cleanTitle,
                documentType = input.documentType.name,
                docDateIso = input.docDateIso.ifBlank { existing.docDateIso },
                issuer = input.issuer.trim(),
                recipient = input.recipient.trim(),
                projectId = input.projectId,
                projectLabel = resolvedProjectName,
                relatedPersonId = input.relatedPersonId,
                relatedPersonLabel = resolvedPersonName,
                category = input.category.trim(),
                tagsJson = tagsSerialized,
                description = input.description.trim(),
                updatedAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "DOCUMENT",
                entityId = targetId,
                action = "UPDATE",
                summary = "ویرایش سند «$cleanTitle»",
                occurredAtMs = now,
              ),
            )
          }
        }
        AppResult.Success(targetId)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره سند", e)
      }
    }

  suspend fun deleteDocument(companyId: String, documentId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          val existing = db.documentDao().getById(documentId)
          db.documentDao().softDelete(documentId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "DOCUMENT",
              entityId = documentId,
              action = "DELETE",
              summary = "حذف سند «${existing?.title.orEmpty()}»",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف سند", e)
      }
    }

  suspend fun importDocumentVersion(
    companyId: String,
    documentId: String,
    sourceUri: Uri,
    changeNote: String = "",
    createdByLabel: String = "",
  ): AppResult<DocumentVersionItem> = withContext(dispatchers.io) {
    try {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val doc = db.documentDao().getById(documentId)
        ?: return@withContext AppResult.Error("سند یافت نشد")

      val importRes = storageManager.importFromContentUri(
        storageDirName = ctx.storageDirName,
        folder = CompanyStorageFolder.DOCUMENTS,
        sourceUri = sourceUri,
        ownerEntityType = EntityOwnerType.DOCUMENT,
        ownerEntityId = documentId,
        category = doc.documentType,
      )
      if (importRes is AppResult.Error) return@withContext importRes
      val meta = (importRes as AppResult.Success).data
      val now = System.currentTimeMillis()
      val versionId = UuidGenerator.newId()
      var createdVersion: DocumentVersionEntity? = null
      var createdAttachment: AttachmentEntity? = null

      db.withTransaction {
        val nextVer = db.documentVersionDao().getMaxVersionNumber(documentId) + 1
        val attachment = AttachmentEntity(
          id = meta.id,
          ownerEntityType = EntityOwnerType.DOCUMENT.name,
          ownerEntityId = documentId,
          originalName = meta.originalName,
          storedName = meta.storedName,
          relativePath = meta.relativePath,
          mimeType = meta.mimeType,
          sizeBytes = meta.sizeBytes,
          sha256Hash = meta.sha256Hash,
          versionNumber = nextVer,
          category = doc.documentType,
          createdAt = now,
          updatedAt = now,
        )
        db.attachmentDao().insert(attachment)
        val version = DocumentVersionEntity(
          id = versionId,
          documentId = documentId,
          versionNumber = nextVer,
          attachmentId = attachment.id,
          changeNote = changeNote.trim(),
          createdByLabel = createdByLabel.trim(),
          createdAt = now,
        )
        db.documentVersionDao().insert(version)
        db.documentDao().updateCurrentVersion(documentId, nextVer, now)
        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = "DOCUMENT",
            entityId = documentId,
            action = "VERSION",
            summary = "ثبت نسخه $nextVer برای سند «${doc.title}» (${meta.originalName})",
            occurredAtMs = now,
          ),
        )
        createdVersion = version
        createdAttachment = attachment
      }
      AppResult.Success(createdVersion!!.toDomain(createdAttachment))
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در افزودن نسخه جدید سند", e)
    }
  }

  suspend fun importEntityAttachment(
    companyId: String,
    ownerType: EntityOwnerType,
    ownerId: String,
    sourceUri: Uri,
    category: String = "پیوست",
  ): AppResult<StoredFileMetadata> = withContext(dispatchers.io) {
    try {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val importRes = storageManager.importFromContentUri(
        storageDirName = ctx.storageDirName,
        folder = CompanyStorageFolder.DOCUMENTS,
        sourceUri = sourceUri,
        ownerEntityType = ownerType,
        ownerEntityId = ownerId,
        category = category,
      )
      if (importRes is AppResult.Error) return@withContext importRes
      val meta = (importRes as AppResult.Success).data
      val now = System.currentTimeMillis()
      db.withTransaction {
        db.attachmentDao().insert(
          AttachmentEntity(
            id = meta.id,
            ownerEntityType = ownerType.name,
            ownerEntityId = ownerId,
            originalName = meta.originalName,
            storedName = meta.storedName,
            relativePath = meta.relativePath,
            mimeType = meta.mimeType,
            sizeBytes = meta.sizeBytes,
            sha256Hash = meta.sha256Hash,
            versionNumber = 1,
            category = category,
            createdAt = now,
            updatedAt = now,
          ),
        )
        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = ownerType.name,
            entityId = ownerId,
            action = "ATTACH",
            summary = "افزودن پیوست «${meta.originalName}»",
            occurredAtMs = now,
          ),
        )
      }
      AppResult.Success(meta)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در افزودن پیوست", e)
    }
  }

  // endregion

  // region Meetings, Minutes & Decisions

  fun observeMeetings(companyId: String): Flow<List<MeetingItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.meetingDao().observeAll(),
      db.projectDao().observeAll(),
    ) { meetings, projects ->
      val projectMap = projects.associate { it.id to it.name }
      meetings.map { m -> m.toDomain(m.projectId?.let { projectMap[it] }) }
    }
  }

  fun observeMeetingDetail(companyId: String, meetingId: String): Flow<MeetingDetailBundle?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    val baseFlow = combine(
      db.meetingDao().observeById(meetingId),
      db.meetingAttendeeDao().observeByMeeting(meetingId),
      db.meetingMinutesDao().observeByMeeting(meetingId),
      db.meetingDecisionDao().observeByMeeting(meetingId),
      db.attachmentDao().observeForOwner(EntityOwnerType.MEETING.name, meetingId),
    ) { meeting, attendees, minutes, decisions, attachments ->
      if (meeting == null) return@combine null
      MeetingDetailBundle(
        meeting = meeting.toDomain(),
        attendees = attendees.map { it.toDomain() },
        minutes = minutes?.toDomain(),
        decisions = decisions.map { it.toDomain() },
        attachments = attachments.map { it.toStoredFileDomain() },
      )
    }
    return combine(baseFlow, db.projectDao().observeAll(), db.taskDao().observeAll()) { bundle, projects, tasks ->
      if (bundle == null) return@combine null
      val projectMap = projects.associate { it.id to it.name }
      val taskMap = tasks.associateBy { it.id }
      val resolvedProjectName = bundle.meeting.projectId?.let { projectMap[it] } ?: bundle.meeting.projectName
      bundle.copy(
        meeting = bundle.meeting.copy(projectName = resolvedProjectName),
        decisions = bundle.decisions.map { dec ->
          val linkedTask = dec.convertedTaskId?.let { taskMap[it] }
          dec.copy(
            convertedTaskCode = linkedTask?.taskCode,
            convertedTaskTitle = linkedTask?.title,
          )
        },
      )
    }
  }

  suspend fun saveMeeting(companyId: String, input: SaveMeetingInput): AppResult<String> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان جلسه الزامی است")
        val dateIso = input.meetingDateIso.ifBlank { LocalDate.now().toString() }
        val startLabel = input.startTimeLabel.ifBlank { "09:00" }
        val endLabel = input.endTimeLabel.ifBlank { "10:00" }
        val startMs = computeDateTimeEpochMs(dateIso, startLabel)
        val endMs = computeDateTimeEpochMs(dateIso, endLabel)

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        val resolvedProjectName = input.projectId?.let { db.projectDao().getById(it)?.name }.orEmpty()
        val resolvedOrganizer = input.organizerPersonId?.let { db.personDao().getById(it)?.fullName }
          ?: input.organizerLabel.trim()
        val now = System.currentTimeMillis()

        db.withTransaction {
          if (input.id == null) {
            db.meetingDao().insert(
              MeetingEntity(
                id = targetId,
                title = cleanTitle,
                description = input.description.trim(),
                meetingDateIso = dateIso,
                startTimeLabel = startLabel,
                endTimeLabel = endLabel,
                startTimeMs = startMs,
                endTimeMs = endMs,
                location = input.location.trim(),
                organizerPersonId = input.organizerPersonId,
                organizerLabel = resolvedOrganizer,
                projectId = input.projectId,
                projectLabel = resolvedProjectName,
                agendaText = input.agendaText.trim(),
                status = input.status.name,
                createdAt = now,
                updatedAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "MEETING",
                entityId = targetId,
                action = "CREATE",
                summary = "ثبت جلسه «$cleanTitle»",
                occurredAtMs = now,
              ),
            )
          } else {
            val existing = db.meetingDao().getById(targetId)
              ?: throw IllegalStateException("جلسه یافت نشد")
            db.meetingDao().update(
              existing.copy(
                title = cleanTitle,
                description = input.description.trim(),
                meetingDateIso = dateIso,
                startTimeLabel = startLabel,
                endTimeLabel = endLabel,
                startTimeMs = startMs,
                endTimeMs = endMs,
                location = input.location.trim(),
                organizerPersonId = input.organizerPersonId,
                organizerLabel = resolvedOrganizer,
                projectId = input.projectId,
                projectLabel = resolvedProjectName,
                agendaText = input.agendaText.trim(),
                status = input.status.name,
                updatedAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "MEETING",
                entityId = targetId,
                action = "UPDATE",
                summary = "ویرایش جلسه «$cleanTitle»",
                occurredAtMs = now,
              ),
            )
          }
        }
        AppResult.Success(targetId)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره جلسه", e)
      }
    }

  suspend fun updateMeetingStatus(
    companyId: String,
    meetingId: String,
    status: MeetingStatus,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.meetingDao().updateStatus(meetingId, status.name, now)
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در تغییر وضعیت جلسه", e)
    }
  }

  suspend fun deleteMeeting(companyId: String, meetingId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          val existing = db.meetingDao().getById(meetingId)
          db.meetingDao().softDelete(meetingId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "MEETING",
              entityId = meetingId,
              action = "DELETE",
              summary = "حذف جلسه «${existing?.title.orEmpty()}»",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف جلسه", e)
      }
    }

  suspend fun addMeetingAttendee(
    companyId: String,
    meetingId: String,
    personId: String?,
    attendeeLabel: String,
    roleTitle: String = "",
    status: AttendanceStatus = AttendanceStatus.INVITED,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val resolvedName = personId?.let { db.personDao().getById(it)?.fullName }
        ?: attendeeLabel.trim()
      if (resolvedName.isBlank()) return@withContext AppResult.Error("نام شرکت‌کننده الزامی است")
      val now = System.currentTimeMillis()
      db.meetingAttendeeDao().upsert(
        MeetingAttendeeEntity(
          id = UuidGenerator.newId(),
          meetingId = meetingId,
          personId = personId,
          attendeeLabel = resolvedName,
          roleTitle = roleTitle.trim(),
          attendanceStatus = status.name,
          createdAt = now,
        ),
      )
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در افزودن شرکت‌کننده", e)
    }
  }

  suspend fun updateAttendeeStatus(
    companyId: String,
    attendeeId: String,
    status: AttendanceStatus,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      db.meetingAttendeeDao().updateStatus(attendeeId, status.name)
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در به‌روزرسانی حضور و غیاب", e)
    }
  }

  suspend fun removeMeetingAttendee(companyId: String, attendeeId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.meetingAttendeeDao().deleteById(attendeeId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف شرکت‌کننده", e)
      }
    }

  suspend fun saveMeetingMinutes(
    companyId: String,
    meetingId: String,
    summaryText: String,
    isConfirmed: Boolean,
    confirmedByLabel: String = "",
    approvalNote: String = "",
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      val existing = db.meetingMinutesDao().getByMeeting(meetingId)
      db.withTransaction {
        db.meetingMinutesDao().upsert(
          MeetingMinutesEntity(
            id = existing?.id ?: UuidGenerator.newId(),
            meetingId = meetingId,
            summaryText = summaryText.trim(),
            isConfirmed = isConfirmed,
            confirmedByLabel = confirmedByLabel.trim(),
            confirmedAtMs = if (isConfirmed) (existing?.confirmedAtMs ?: now) else null,
            approvalNote = approvalNote.trim(),
            handwrittenNoteId = existing?.handwrittenNoteId,
            approvalSignatureId = existing?.approvalSignatureId,
            updatedAt = now,
          ),
        )
        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = "MEETING",
            entityId = meetingId,
            action = if (isConfirmed) "CONFIRM_MINUTES" else "SAVE_MINUTES",
            summary = if (isConfirmed) "تایید داخلی صورت‌جلسه" else "ذخیره صورت‌جلسه",
            occurredAtMs = now,
          ),
        )
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در ذخیره صورت‌جلسه", e)
    }
  }

  suspend fun saveMeetingDecision(
    companyId: String,
    input: SaveMeetingDecisionInput,
  ): AppResult<String> = withContext(dispatchers.io) {
    try {
      val cleanDecision = input.decisionText.trim()
      if (cleanDecision.isBlank()) return@withContext AppResult.Error("متن مصوبه الزامی است")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val resolvedResp = input.responsiblePersonId?.let { db.personDao().getById(it)?.fullName }
        ?: input.responsibleLabel.trim()
      val targetId = input.id ?: UuidGenerator.newId()
      val now = System.currentTimeMillis()
      db.withTransaction {
        if (input.id == null) {
          db.meetingDecisionDao().insert(
            MeetingDecisionEntity(
              id = targetId,
              meetingId = input.meetingId,
              decisionText = cleanDecision,
              actionItemTitle = input.actionItemTitle.trim(),
              responsiblePersonId = input.responsiblePersonId,
              responsibleLabel = resolvedResp,
              dueDateIso = input.dueDateIso?.takeIf { it.isNotBlank() },
              convertedTaskId = null,
              status = input.status.name,
              createdAt = now,
              updatedAt = now,
            ),
          )
        } else {
          val existing = db.meetingDecisionDao().getById(targetId)
            ?: throw IllegalStateException("مصوبه یافت نشد")
          db.meetingDecisionDao().update(
            existing.copy(
              decisionText = cleanDecision,
              actionItemTitle = input.actionItemTitle.trim(),
              responsiblePersonId = input.responsiblePersonId,
              responsibleLabel = resolvedResp,
              dueDateIso = input.dueDateIso?.takeIf { it.isNotBlank() },
              status = if (existing.convertedTaskId != null && input.status == DecisionStatus.PENDING) {
                DecisionStatus.CONVERTED_TO_TASK.name
              } else {
                input.status.name
              },
              updatedAt = now,
            ),
          )
        }
      }
      AppResult.Success(targetId)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ذخیره مصوبه", e)
    }
  }

  suspend fun deleteMeetingDecision(companyId: String, decisionId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.meetingDecisionDao().deleteById(decisionId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف مصوبه", e)
      }
    }

  /**
   * Atomically converts a meeting decision/action item into a real Project Task inside [tasks]
   * and links [MeetingDecisionEntity.convertedTaskId].
   */
  suspend fun convertDecisionToTask(
    companyId: String,
    decisionId: String,
    overrideProjectId: String? = null,
    overrideDueDateIso: String? = null,
  ): AppResult<String> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val decision = db.meetingDecisionDao().getById(decisionId)
        ?: return@withContext AppResult.Error("مصوبه یافت نشد")
      val meeting = db.meetingDao().getById(decision.meetingId)
        ?: return@withContext AppResult.Error("جلسه مرتبط یافت نشد")

      if (decision.convertedTaskId != null) {
        val existingTask = db.taskDao().getById(decision.convertedTaskId)
        if (existingTask != null) {
          return@withContext AppResult.Error("این مصوبه قبلاً به وظیفه (${existingTask.taskCode}) تبدیل شده است")
        }
      }

      val targetProjectId = overrideProjectId ?: meeting.projectId
        ?: return@withContext AppResult.Error("برای تبدیل مصوبه به وظیفه، ابتدا پروژه مرتبط را انتخاب کنید")
      val project = db.projectDao().getById(targetProjectId)
        ?: return@withContext AppResult.Error("پروژه انتخاب‌شده یافت نشد")

      val now = System.currentTimeMillis()
      val taskId = UuidGenerator.newId()
      val taskTitle = decision.actionItemTitle.ifBlank { decision.decisionText.take(80) }
      val dueIso = overrideDueDateIso?.takeIf { it.isNotBlank() }
        ?: decision.dueDateIso?.takeIf { it.isNotBlank() }
        ?: meeting.meetingDateIso
      val startIso = if (meeting.meetingDateIso <= dueIso) meeting.meetingDateIso else dueIso
      val responsibleName = decision.responsibleLabel.ifBlank { meeting.organizerLabel }

      db.withTransaction {
        val existingCount = db.taskDao().getByProject(targetProjectId).size
        var candidateCode = "MTG-${existingCount + 1}"
        var suffix = existingCount + 1
        while (db.taskDao().countByCode(candidateCode, "") > 0) {
          suffix += 1
          candidateCode = "MTG-$suffix"
        }

        val taskEntity = TaskEntity(
          id = taskId,
          taskCode = candidateCode,
          projectId = project.id,
          phaseId = null,
          workPackageId = null,
          title = taskTitle,
          description = "مصوبه جلسه «${meeting.title}» (${meeting.meetingDateIso}):\n${decision.decisionText}",
          accountablePersonId = decision.responsiblePersonId,
          accountableLabel = responsibleName,
          reviewerPersonId = meeting.organizerPersonId,
          reviewerLabel = meeting.organizerLabel,
          startDateIso = startIso,
          dueDateIso = dueIso,
          priority = ProjectPriority.MEDIUM.name,
          statusId = TaskStatusCode.NEW.code,
          progressPercent = 0.0,
          weight = 1.0,
          estimatedMinutes = 60,
          actualMinutes = 0,
          expectedOutput = decision.decisionText,
          createdAt = now,
          updatedAt = now,
        )
        db.taskDao().insert(taskEntity)

        if (!responsibleName.isBlank()) {
          val personKey = decision.responsiblePersonId ?: "person:${responsibleName.trim().lowercase()}"
          db.taskAssigneeDao().upsert(
            TaskAssigneeEntity(
              id = UuidGenerator.newId(),
              taskId = taskId,
              personId = personKey,
              assigneeLabel = responsibleName,
              roleType = TaskAssigneeRole.EXECUTOR.name,
              createdAt = now,
            ),
          )
        }

        db.meetingDecisionDao().update(
          decision.copy(
            convertedTaskId = taskId,
            status = DecisionStatus.CONVERTED_TO_TASK.name,
            updatedAt = now,
          ),
        )

        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = "MEETING_DECISION",
            entityId = decisionId,
            action = "CONVERT_TO_TASK",
            summary = "تبدیل مصوبه جلسه «${meeting.title}» به وظیفه پروژه «${project.name}» ($candidateCode)",
            occurredAtMs = now,
          ),
        )

        recalculateProjectHierarchyLocked(db, project.id, now)
      }
      AppResult.Success(taskId)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در تبدیل مصوبه به وظیفه", e)
    }
  }

  // endregion

  // region File Helpers

  suspend fun exportStoredFile(
    companyId: String,
    relativePath: String,
    targetUri: Uri,
  ): AppResult<Unit> {
    val (ctx, _) = sessionManager.requireActiveDatabase(companyId)
    return storageManager.exportToContentUri(ctx.storageDirName, relativePath, targetUri)
  }

  suspend fun deleteAttachment(
    companyId: String,
    attachmentId: String,
    relativePath: String,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.withTransaction {
        db.attachmentDao().softDelete(attachmentId, now)
      }
      storageManager.deleteCompanyFile(ctx.storageDirName, relativePath)
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در حذف پیوست", e)
    }
  }

  fun resolveStoredFile(companyId: String, relativePath: String): File? {
    val (ctx, _) = sessionManager.requireActiveDatabase(companyId)
    return runCatching { storageManager.resolveCompanyFile(ctx.storageDirName, relativePath) }.getOrNull()
  }

  // endregion

  private suspend fun recalculateProjectHierarchyLocked(db: CompanyDatabase, projectId: String, now: Long) {
    val project = db.projectDao().getById(projectId)?.toDomain() ?: return
    val phases = db.phaseDao().getByProject(projectId).map { it.toDomain() }
    val wps = db.workPackageDao().getByProject(projectId).map { it.toDomain() }
    val tasks = db.taskDao().getByProject(projectId).map { it.toDomain() }
    val subtasks = db.subtaskDao().getByProject(projectId).map { it.toDomain() }.groupBy { it.taskId }
    val checklists = db.taskChecklistDao().getByProject(projectId).map { it.toDomain() }.groupBy { it.taskId }

    val result = WeightedProgressCalculator.calculateProjectHierarchy(
      project = project,
      phases = phases,
      workPackages = wps,
      tasks = tasks,
      subtasksByTaskId = subtasks,
      checklistsByTaskId = checklists,
    )
    result.updatedSubtasks.forEach { (subId, p) -> db.subtaskDao().updateProgress(subId, p, now) }
    result.updatedTasks.forEach { (taskId, p) -> db.taskDao().updateProgress(taskId, p, now) }
    result.updatedWorkPackages.forEach { (wpId, p) -> db.workPackageDao().updateProgress(wpId, p, now) }
    result.updatedPhases.forEach { (phaseId, p) -> db.phaseDao().updateProgress(phaseId, p, now) }
    db.projectDao().updateProgress(projectId, result.projectProgressPercent, now)
  }

  private fun computeDateTimeEpochMs(dateIso: String, timeLabel: String): Long =
    runCatching {
      val date = LocalDate.parse(dateIso)
      val parts = timeLabel.split(":")
      val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
      val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
      date.atTime(LocalTime.of(hour, minute))
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    }.getOrDefault(0L)
}
