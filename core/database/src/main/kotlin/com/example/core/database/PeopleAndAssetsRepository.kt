package com.example.core.database

import android.net.Uri
import androidx.room.withTransaction
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.common.UuidGenerator
import com.example.core.database.company.ActivityLogEntity
import com.example.core.database.company.AssetAssignmentEntity
import com.example.core.database.company.AssetCategoryEntity
import com.example.core.database.company.AssetEntity
import com.example.core.database.company.AssetHistoryEntity
import com.example.core.database.company.AssetMaintenanceEntity
import com.example.core.database.company.AttachmentEntity
import com.example.core.database.company.PerformanceReviewEntity
import com.example.core.database.company.PersonEntity
import com.example.core.database.company.PersonSkillEntity
import com.example.core.database.company.QualificationEntity
import com.example.core.database.company.SkillEntity
import com.example.core.database.company.WorkHistoryEntity
import com.example.core.model.AssetCategoryItem
import com.example.core.model.AssetDetailBundle
import com.example.core.model.AssetItem
import com.example.core.model.AssetStatus
import com.example.core.model.CollaborationStatus
import com.example.core.model.CompanyStorageFolder
import com.example.core.model.EntityOwnerType
import com.example.core.model.MaintenanceRecordType
import com.example.core.model.MaintenanceStatus
import com.example.core.model.PerformanceCriterionScore
import com.example.core.model.PerformanceReviewItem
import com.example.core.model.PersonDetailBundle
import com.example.core.model.PersonItem
import com.example.core.model.PersonProjectTaskMetrics
import com.example.core.model.SkillItem
import com.example.core.model.StoredFileMetadata
import com.example.core.model.TaskStatusCode
import com.example.core.model.WorkHistoryEventType
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

data class SavePersonInput(
  val id: String? = null,
  val internalCode: String,
  val fullName: String,
  val jobTitle: String = "",
  val departmentId: String? = null,
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val hireDateIso: String,
  val endDateIso: String? = null,
  val collaborationStatus: CollaborationStatus = CollaborationStatus.ACTIVE,
  val specialtiesText: String = "",
  val jobDescription: String = "",
  val directManagerPersonId: String? = null,
  val directManagerLabel: String = "",
  val notes: String = "",
)

data class SaveQualificationInput(
  val id: String? = null,
  val personId: String,
  val title: String,
  val issuer: String = "",
  val obtainedDateIso: String,
  val expiryDateIso: String? = null,
  val certificateCode: String = "",
  val notes: String = "",
)

data class SaveWorkHistoryInput(
  val id: String? = null,
  val personId: String,
  val eventType: WorkHistoryEventType = WorkHistoryEventType.OTHER,
  val title: String,
  val roleOrDepartment: String = "",
  val relatedProjectId: String? = null,
  val eventDateIso: String,
  val endDateIso: String? = null,
  val details: String = "",
)

data class SavePerformanceReviewInput(
  val id: String? = null,
  val personId: String,
  val periodLabel: String,
  val reviewDateIso: String,
  val reviewerLabel: String = "",
  val criteriaScores: List<PerformanceCriterionScore>,
  val strengths: String = "",
  val improvements: String = "",
  val summaryNotes: String = "",
)

data class SaveAssetInput(
  val id: String? = null,
  val assetCode: String,
  val name: String,
  val serialNumber: String = "",
  val categoryId: String? = null,
  val categoryLabel: String = "",
  val brand: String = "",
  val model: String = "",
  val technicalSpecs: String = "",
  val purchaseOrDeliveryDateIso: String = "",
  val location: String = "",
  val custodianPersonId: String? = null,
  val custodianLabel: String = "",
  val status: AssetStatus = AssetStatus.READY,
  val warrantyInfo: String = "",
  val warrantyExpiryIso: String? = null,
  val lastServiceDateIso: String? = null,
  val nextServiceDateIso: String? = null,
  val serviceIntervalDays: Int? = null,
  val notes: String = "",
)

data class AssignAssetInput(
  val assetId: String,
  val projectId: String? = null,
  val taskId: String? = null,
  val personId: String? = null,
  val personLabel: String = "",
  val assignedDateIso: String,
  val conditionNotes: String = "",
)

data class SaveMaintenanceInput(
  val id: String? = null,
  val assetId: String,
  val recordType: MaintenanceRecordType = MaintenanceRecordType.BREAKDOWN,
  val maintenanceStatus: MaintenanceStatus = MaintenanceStatus.OPEN,
  val issueDescription: String,
  val reportedDateIso: String,
  val handlerPersonId: String? = null,
  val handlerLabel: String = "",
  val actionsTaken: String = "",
  val replacedParts: String = "",
  val repairStartDateIso: String? = null,
  val repairEndDateIso: String? = null,
  val nonFinancialCostNote: String = "",
  val nextScheduledServiceIso: String? = null,
)

class PeopleAndAssetsRepository(
  private val sessionManager: CompanySessionManager,
  private val storageManager: ScopedStorageManager,
  private val dispatchers: DispatcherProvider,
) {

  // --- People Observations ---

  fun observePeople(companyId: String): Flow<List<PersonItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.personDao().observeAll().map { list -> list.map { it.toDomain() } }
  }

  fun observeSkills(companyId: String): Flow<List<SkillItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.skillDao().observeAll().map { list -> list.map { it.toDomain() } }
  }

  fun observePersonDetail(
    companyId: String,
    personId: String,
    todayIso: String = LocalDate.now().toString(),
  ): Flow<PersonDetailBundle?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    val baseFlow = combine(
      db.personDao().observeById(personId),
      db.personSkillDao().observeByPerson(personId),
      db.skillDao().observeAll(),
      db.qualificationDao().observeByPerson(personId),
      db.workHistoryDao().observeByPerson(personId),
      db.performanceReviewDao().observeByPerson(personId),
    ) { values ->
      val person = values[0] as com.example.core.database.company.PersonEntity? ?: return@combine null
      @Suppress("UNCHECKED_CAST")
      val personSkills = values[1] as List<com.example.core.database.company.PersonSkillEntity>
      @Suppress("UNCHECKED_CAST")
      val allSkills = (values[2] as List<SkillEntity>).associateBy { it.id }
      @Suppress("UNCHECKED_CAST")
      val qualifications = (values[3] as List<com.example.core.database.company.QualificationEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val history = (values[4] as List<com.example.core.database.company.WorkHistoryEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val reviews = (values[5] as List<PerformanceReviewEntity>).map { it.toDomain() }

      PersonBaseParts(
        person = person.toDomain(),
        skills = personSkills.map { it.toDomain(allSkills[it.skillId]) },
        qualifications = qualifications,
        workHistory = history,
        reviews = reviews,
      )
    }

    val projectMetricsFlow = combine(
      db.projectDao().observeAll(),
      db.projectMemberDao().observeAll(),
      db.taskDao().observeAll(),
      db.taskAssigneeDao().observeAll(),
      db.assetDao().observeByCustodian(personId),
      db.attachmentDao().observeForOwner(EntityOwnerType.PERSON.name, personId),
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val projects = values[0] as List<com.example.core.database.company.ProjectEntity>
      @Suppress("UNCHECKED_CAST")
      val members = values[1] as List<com.example.core.database.company.ProjectMemberEntity>
      @Suppress("UNCHECKED_CAST")
      val tasks = values[2] as List<com.example.core.database.company.TaskEntity>
      @Suppress("UNCHECKED_CAST")
      val assignees = values[3] as List<com.example.core.database.company.TaskAssigneeEntity>
      @Suppress("UNCHECKED_CAST")
      val assets = (values[4] as List<AssetEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val files = (values[5] as List<AttachmentEntity>).map { it.toStoredFileDomain() }

      ProjectAndAssetParts(
        projects = projects,
        members = members,
        tasks = tasks,
        assignees = assignees,
        assets = assets,
        files = files,
      )
    }

    return combine(baseFlow, projectMetricsFlow) { base, proj ->
      if (base == null) return@combine null
      val normalizedName = base.person.fullName.trim()
      val involvedTaskIds = proj.assignees
        .filter { it.personId == personId || it.assigneeLabel.trim() == normalizedName }
        .map { it.taskId }
        .toSet()

      val personTasks = proj.tasks.filter { t ->
        t.id in involvedTaskIds ||
          t.accountablePersonId == personId ||
          t.accountableLabel.trim() == normalizedName ||
          t.reviewerPersonId == personId ||
          t.reviewerLabel.trim() == normalizedName
      }

      val completedCount = personTasks.count { it.statusId == TaskStatusCode.COMPLETED.code }
      val overdueCount = personTasks.count {
        it.statusId != TaskStatusCode.COMPLETED.code &&
          it.statusId != TaskStatusCode.CANCELLED.code &&
          it.dueDateIso < todayIso
      }
      val totalActualMinutes = personTasks.sumOf { it.actualMinutes }

      val projectIdsFromTasks = personTasks.map { it.projectId }.toSet()
      val projectIdsFromMembers = proj.members
        .filter { it.personId == personId || it.memberLabel.trim() == normalizedName }
        .map { it.projectId }
        .toSet()
      val participatedProjects = proj.projects.filter { p ->
        p.id in projectIdsFromTasks ||
          p.id in projectIdsFromMembers ||
          p.managerPersonId == personId ||
          p.managerLabel.trim() == normalizedName
      }

      PersonDetailBundle(
        person = base.person,
        skills = base.skills,
        qualifications = base.qualifications,
        workHistory = base.workHistory,
        reviews = base.reviews,
        taskMetrics = PersonProjectTaskMetrics(
          participatedProjectsCount = participatedProjects.size,
          assignedTasksCount = personTasks.size,
          completedTasksCount = completedCount,
          overdueTasksCount = overdueCount,
          actualMinutesLogged = totalActualMinutes,
          participatedProjectNames = participatedProjects.map { it.name },
          recentTasks = personTasks.take(10).map { it.toDomain() },
        ),
        assignedAssets = proj.assets,
        attachedFiles = proj.files,
      )
    }
  }

  // --- People CRUD & Sub-entities ---

  suspend fun savePerson(companyId: String, input: SavePersonInput): AppResult<PersonItem> =
    withContext(dispatchers.io) {
      try {
        val cleanName = input.fullName.trim()
        val cleanCode = input.internalCode.trim()
        if (cleanName.isBlank()) return@withContext AppResult.Error("نام و نام خانوادگی الزامی است")
        if (cleanCode.isBlank()) return@withContext AppResult.Error("شناسه داخلی پرسنل الزامی است")
        if (input.endDateIso != null && input.endDateIso < input.hireDateIso) {
          return@withContext AppResult.Error("تاریخ پایان همکاری نمی‌تواند پیش از تاریخ شروع باشد")
        }

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        if (input.directManagerPersonId == targetId) {
          return@withContext AppResult.Error("شخص نمی‌تواند مدیر مستقیم خودش باشد")
        }
        if (db.personDao().countByCode(cleanCode, targetId) > 0) {
          return@withContext AppResult.Error("شناسه داخلی «$cleanCode» تکراری است")
        }

        val dept = input.departmentId?.let { db.departmentDao().getById(it) }
        val manager = input.directManagerPersonId?.let { db.personDao().getById(it) }
        val managerLabel = manager?.fullName ?: input.directManagerLabel.trim()
        val now = System.currentTimeMillis()
        val todayIso = LocalDate.now().toString()

        val saved = db.withTransaction {
          val existing = if (input.id != null) db.personDao().getById(input.id) else null
          val entity = PersonEntity(
            id = targetId,
            internalCode = cleanCode,
            fullName = cleanName,
            jobTitle = input.jobTitle.trim(),
            departmentId = dept?.id,
            departmentLabel = dept?.name.orEmpty(),
            phone = input.phone.trim(),
            email = input.email.trim(),
            address = input.address.trim(),
            hireDateIso = input.hireDateIso,
            endDateIso = input.endDateIso,
            collaborationStatus = input.collaborationStatus.name,
            specialtiesText = input.specialtiesText.trim(),
            jobDescription = input.jobDescription.trim(),
            directManagerPersonId = manager?.id,
            directManagerLabel = managerLabel,
            photoRelativePath = existing?.photoRelativePath,
            notes = input.notes.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
          )
          if (existing == null) {
            db.personDao().insert(entity)
            db.workHistoryDao().insert(
              WorkHistoryEntity(
                id = UuidGenerator.newId(),
                personId = targetId,
                eventType = WorkHistoryEventType.JOINED.name,
                title = if (entity.jobTitle.isNotBlank()) "شروع همکاری در سمت ${entity.jobTitle}" else "شروع همکاری در شرکت",
                roleOrDepartment = listOf(entity.jobTitle, entity.departmentLabel).filter { it.isNotBlank() }.joinToString(" • "),
                eventDateIso = entity.hireDateIso,
                details = "ثبت اولیه پرونده پرسنلی با شناسه $cleanCode",
                createdAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "PERSON",
                entityId = targetId,
                action = "CREATE",
                summary = "ثبت پرونده شخص «$cleanName»",
                occurredAtMs = now,
              ),
            )
          } else {
            db.personDao().update(entity)
            if (existing.jobTitle != entity.jobTitle || existing.departmentId != entity.departmentId) {
              db.workHistoryDao().insert(
                WorkHistoryEntity(
                  id = UuidGenerator.newId(),
                  personId = targetId,
                  eventType = WorkHistoryEventType.ROLE_CHANGE.name,
                  title = "تغییر سمت / واحد سازمانی",
                  roleOrDepartment = listOf(entity.jobTitle, entity.departmentLabel).filter { it.isNotBlank() }.joinToString(" • "),
                  eventDateIso = todayIso,
                  details = "سمت قبلی: ${existing.jobTitle.ifBlank { "نامشخص" }} ← جدید: ${entity.jobTitle.ifBlank { "نامشخص" }}",
                  createdAt = now,
                ),
              )
            }
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "PERSON",
                entityId = targetId,
                action = "UPDATE",
                summary = "به‌روزرسانی پرونده «$cleanName»",
                occurredAtMs = now,
              ),
            )
          }
          entity.toDomain()
        }
        AppResult.Success(saved)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره اطلاعات شخص", e)
      }
    }

  suspend fun deletePerson(companyId: String, personId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.personDao().softDelete(personId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "PERSON",
              entityId = personId,
              action = "DELETE",
              summary = "حذف منطقی پرونده شخص",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف پرونده شخص", e)
      }
    }

  suspend fun importPersonPhoto(companyId: String, personId: String, sourceUri: Uri): AppResult<StoredFileMetadata> =
    withContext(dispatchers.io) {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val imported = storageManager.importFromContentUri(
        storageDirName = ctx.storageDirName,
        folder = CompanyStorageFolder.FILES,
        sourceUri = sourceUri,
        ownerEntityType = EntityOwnerType.PERSON,
        ownerEntityId = personId,
        category = "تصویر پرسنلی",
      )
      if (imported is AppResult.Success) {
        val meta = imported.data
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.attachmentDao().insert(meta.toAttachmentEntity())
          db.personDao().updatePhotoPath(personId, meta.relativePath, now)
        }
      }
      imported
    }

  suspend fun importPersonAttachment(companyId: String, personId: String, sourceUri: Uri, category: String = "پرونده پرسنلی"): AppResult<StoredFileMetadata> =
    withContext(dispatchers.io) {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val imported = storageManager.importFromContentUri(
        storageDirName = ctx.storageDirName,
        folder = CompanyStorageFolder.FILES,
        sourceUri = sourceUri,
        ownerEntityType = EntityOwnerType.PERSON,
        ownerEntityId = personId,
        category = category,
      )
      if (imported is AppResult.Success) {
        db.attachmentDao().insert(imported.data.toAttachmentEntity())
      }
      imported
    }

  suspend fun addSkillToPerson(
    companyId: String,
    personId: String,
    skillName: String,
    category: String = "تخصصی",
    proficiencyLevel: Int = 3,
    yearsExperience: Int = 0,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val cleanSkill = skillName.trim()
      if (cleanSkill.isBlank()) return@withContext AppResult.Error("نام مهارت الزامی است")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      val clampedLevel = proficiencyLevel.coerceIn(1, 5)
      val safeYears = yearsExperience.coerceAtLeast(0)

      db.withTransaction {
        val existingSkill = db.skillDao().findByName(cleanSkill)
        val skillId = existingSkill?.id ?: UuidGenerator.newId().also { newId ->
          db.skillDao().insert(
            SkillEntity(
              id = newId,
              name = cleanSkill,
              category = category.trim().ifBlank { "تخصصی" },
              createdAt = now,
            ),
          )
        }
        val existingLink = db.personSkillDao().findByPersonAndSkill(personId, skillId)
        db.personSkillDao().upsert(
          PersonSkillEntity(
            id = existingLink?.id ?: UuidGenerator.newId(),
            personId = personId,
            skillId = skillId,
            proficiencyLevel = clampedLevel,
            yearsExperience = safeYears,
            createdAt = existingLink?.createdAt ?: now,
          ),
        )
        if (existingLink == null) {
          db.workHistoryDao().insert(
            WorkHistoryEntity(
              id = UuidGenerator.newId(),
              personId = personId,
              eventType = WorkHistoryEventType.SKILL_GAINED.name,
              title = "ثبت مهارت «$cleanSkill»",
              roleOrDepartment = category.trim(),
              eventDateIso = LocalDate.now().toString(),
              details = "سطح تسلط $clampedLevel از ۵",
              createdAt = now,
            ),
          )
        }
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ثبت مهارت", e)
    }
  }

  suspend fun removePersonSkill(companyId: String, personSkillId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.personSkillDao().deleteById(personSkillId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف مهارت", e)
      }
    }

  suspend fun saveQualification(companyId: String, input: SaveQualificationInput): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان مدرک یا گواهینامه الزامی است")
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.qualificationDao().insert(
          QualificationEntity(
            id = input.id ?: UuidGenerator.newId(),
            personId = input.personId,
            title = cleanTitle,
            issuer = input.issuer.trim(),
            obtainedDateIso = input.obtainedDateIso,
            expiryDateIso = input.expiryDateIso?.takeIf { it.isNotBlank() },
            certificateCode = input.certificateCode.trim(),
            notes = input.notes.trim(),
            createdAt = System.currentTimeMillis(),
          ),
        )
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره مدرک", e)
      }
    }

  suspend fun deleteQualification(companyId: String, qualificationId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.qualificationDao().deleteById(qualificationId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف مدرک", e)
      }
    }

  suspend fun saveWorkHistoryEntry(companyId: String, input: SaveWorkHistoryInput): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان سابقه کاری الزامی است")
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val project = input.relatedProjectId?.let { db.projectDao().getById(it) }
        db.workHistoryDao().insert(
          WorkHistoryEntity(
            id = input.id ?: UuidGenerator.newId(),
            personId = input.personId,
            eventType = input.eventType.name,
            title = cleanTitle,
            roleOrDepartment = input.roleOrDepartment.trim(),
            relatedProjectId = project?.id,
            relatedProjectLabel = project?.name.orEmpty(),
            eventDateIso = input.eventDateIso,
            endDateIso = input.endDateIso?.takeIf { it.isNotBlank() },
            details = input.details.trim(),
            createdAt = System.currentTimeMillis(),
          ),
        )
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ثبت سابقه کاری", e)
      }
    }

  suspend fun deleteWorkHistoryEntry(companyId: String, entryId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.workHistoryDao().deleteById(entryId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف سابقه کاری", e)
      }
    }

  suspend fun savePerformanceReview(companyId: String, input: SavePerformanceReviewInput): AppResult<PerformanceReviewItem> =
    withContext(dispatchers.io) {
      try {
        val cleanPeriod = input.periodLabel.trim()
        if (cleanPeriod.isBlank()) return@withContext AppResult.Error("عنوان دوره ارزیابی الزامی است")
        if (input.criteriaScores.isEmpty()) return@withContext AppResult.Error("حداقل یک معیار ارزیابی وارد کنید")

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val person = db.personDao().getById(input.personId)
          ?: return@withContext AppResult.Error("شخص مورد نظر یافت نشد")

        val sanitizedCriteria = input.criteriaScores.map {
          it.copy(
            criterionName = it.criterionName.trim(),
            score = it.score.coerceIn(0.0, 100.0),
            weight = it.weight.coerceAtLeast(0.1),
          )
        }
        val totalWeight = sanitizedCriteria.sumOf { it.weight }.coerceAtLeast(1.0)
        val overallPercent = ((sanitizedCriteria.sumOf { it.score * it.weight } / totalWeight) * 100.0)
          .roundToInt() / 100.0

        // Compute real task completion snapshot for this person
        val allTasks = db.taskDao().getAllActive()
        val assignees = db.taskAssigneeDao().getAll()
        val normalizedName = person.fullName.trim()
        val involvedIds = assignees
          .filter { it.personId == person.id || it.assigneeLabel.trim() == normalizedName }
          .map { it.taskId }
          .toSet()
        val personTasks = allTasks.filter {
          it.id in involvedIds ||
            it.accountablePersonId == person.id ||
            it.accountableLabel.trim() == normalizedName
        }
        val completedTasks = personTasks.filter { it.statusId == TaskStatusCode.COMPLETED.code }
        val onTimeTasks = completedTasks.count { t ->
          val actualEnd = t.actualEndDateIso
          actualEnd == null || actualEnd <= t.dueDateIso
        }

        val now = System.currentTimeMillis()
        val entity = PerformanceReviewEntity(
          id = input.id ?: UuidGenerator.newId(),
          personId = input.personId,
          periodLabel = cleanPeriod,
          reviewDateIso = input.reviewDateIso,
          reviewerLabel = input.reviewerLabel.trim(),
          criteriaScoresJson = encodeCriteriaScores(sanitizedCriteria),
          overallScorePercent = overallPercent,
          strengths = input.strengths.trim(),
          improvements = input.improvements.trim(),
          summaryNotes = input.summaryNotes.trim(),
          taskCompletedSnapshot = completedTasks.size,
          taskOnTimeSnapshot = onTimeTasks,
          createdAt = now,
        )
        db.withTransaction {
          db.performanceReviewDao().insert(entity)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "PERFORMANCE_REVIEW",
              entityId = entity.id,
              action = "CREATE",
              summary = "ثبت ارزیابی عملکرد «${person.fullName}» ($cleanPeriod)",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(entity.toDomain())
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ثبت ارزیابی عملکرد", e)
      }
    }

  suspend fun deletePerformanceReview(companyId: String, reviewId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.performanceReviewDao().deleteById(reviewId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف ارزیابی", e)
      }
    }

  // --- Assets / Equipment Observations ---

  fun observeAssetCategories(companyId: String): Flow<List<AssetCategoryItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.assetCategoryDao().observeAll().map { list -> list.map { it.toDomain() } }
  }

  fun observeAssets(companyId: String): Flow<List<AssetItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.assetDao().observeAll().map { list -> list.map { it.toDomain() } }
  }

  fun observeAssetDetail(companyId: String, assetId: String): Flow<AssetDetailBundle?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.assetDao().observeById(assetId),
      db.assetAssignmentDao().observeByAsset(assetId),
      db.assetMaintenanceDao().observeByAsset(assetId),
      db.assetHistoryDao().observeByAsset(assetId),
      db.attachmentDao().observeForOwner(EntityOwnerType.ASSET.name, assetId),
    ) { values ->
      val asset = values[0] as AssetEntity? ?: return@combine null
      @Suppress("UNCHECKED_CAST")
      val assignments = (values[1] as List<AssetAssignmentEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val maintenance = (values[2] as List<AssetMaintenanceEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val history = (values[3] as List<AssetHistoryEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val files = (values[4] as List<AttachmentEntity>).map { it.toStoredFileDomain() }

      AssetDetailBundle(
        asset = asset.toDomain(),
        assignments = assignments,
        maintenanceRecords = maintenance,
        historyEntries = history,
        technicalFiles = files,
      )
    }
  }

  // --- Assets / Equipment CRUD, Assignment & Maintenance ---

  suspend fun saveAssetCategory(companyId: String, name: String, description: String = ""): AppResult<AssetCategoryItem> =
    withContext(dispatchers.io) {
      try {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return@withContext AppResult.Error("نام دسته‌بندی الزامی است")
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val existing = db.assetCategoryDao().findByName(cleanName)
        if (existing != null) return@withContext AppResult.Success(existing.toDomain())

        val entity = AssetCategoryEntity(
          id = UuidGenerator.newId(),
          name = cleanName,
          description = description.trim(),
          createdAt = System.currentTimeMillis(),
        )
        db.assetCategoryDao().insert(entity)
        AppResult.Success(entity.toDomain())
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ثبت دسته‌بندی تجهیز", e)
      }
    }

  suspend fun saveAsset(companyId: String, input: SaveAssetInput): AppResult<AssetItem> =
    withContext(dispatchers.io) {
      try {
        val cleanName = input.name.trim()
        val cleanCode = input.assetCode.trim()
        if (cleanName.isBlank()) return@withContext AppResult.Error("نام تجهیز الزامی است")
        if (cleanCode.isBlank()) return@withContext AppResult.Error("شناسه دارایی الزامی است")

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        if (db.assetDao().countByCode(cleanCode, targetId) > 0) {
          return@withContext AppResult.Error("شناسه دارایی «$cleanCode» تکراری است")
        }

        val now = System.currentTimeMillis()
        val todayIso = LocalDate.now().toString()
        val custodian = input.custodianPersonId?.let { db.personDao().getById(it) }
        val custodianLabel = custodian?.fullName ?: input.custodianLabel.trim()

        val saved = db.withTransaction {
          val existing = if (input.id != null) db.assetDao().getById(input.id) else null

          // Auto-create or resolve category if categoryLabel provided
          var resolvedCatId = input.categoryId
          var resolvedCatLabel = input.categoryLabel.trim()
          if (resolvedCatId != null) {
            val cat = db.assetCategoryDao().getById(resolvedCatId)
            if (cat != null) resolvedCatLabel = cat.name else resolvedCatId = null
          } else if (resolvedCatLabel.isNotBlank()) {
            val existingCat = db.assetCategoryDao().findByName(resolvedCatLabel)
            if (existingCat != null) {
              resolvedCatId = existingCat.id
              resolvedCatLabel = existingCat.name
            } else {
              val newCat = AssetCategoryEntity(
                id = UuidGenerator.newId(),
                name = resolvedCatLabel,
                createdAt = now,
              )
              db.assetCategoryDao().insert(newCat)
              resolvedCatId = newCat.id
            }
          }

          val computedNextService = input.nextServiceDateIso?.takeIf { it.isNotBlank() }
            ?: if (!input.lastServiceDateIso.isNullOrBlank() && (input.serviceIntervalDays ?: 0) > 0) {
              runCatching {
                LocalDate.parse(input.lastServiceDateIso).plusDays((input.serviceIntervalDays ?: 0).toLong()).toString()
              }.getOrNull()
            } else {
              null
            }

          val entity = AssetEntity(
            id = targetId,
            assetCode = cleanCode,
            name = cleanName,
            serialNumber = input.serialNumber.trim(),
            categoryId = resolvedCatId,
            categoryLabel = resolvedCatLabel,
            brand = input.brand.trim(),
            model = input.model.trim(),
            technicalSpecs = input.technicalSpecs.trim(),
            purchaseOrDeliveryDateIso = input.purchaseOrDeliveryDateIso,
            location = input.location.trim(),
            custodianPersonId = custodian?.id,
            custodianLabel = custodianLabel,
            status = input.status.name,
            assignedProjectId = existing?.assignedProjectId,
            assignedProjectLabel = existing?.assignedProjectLabel.orEmpty(),
            assignedTaskId = existing?.assignedTaskId,
            assignedTaskLabel = existing?.assignedTaskLabel.orEmpty(),
            photoRelativePath = existing?.photoRelativePath,
            warrantyInfo = input.warrantyInfo.trim(),
            warrantyExpiryIso = input.warrantyExpiryIso?.takeIf { it.isNotBlank() },
            lastServiceDateIso = input.lastServiceDateIso?.takeIf { it.isNotBlank() },
            nextServiceDateIso = computedNextService,
            serviceIntervalDays = input.serviceIntervalDays?.takeIf { it > 0 },
            notes = input.notes.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
          )
          if (existing == null) {
            db.assetDao().insert(entity)
            db.assetHistoryDao().insert(
              AssetHistoryEntity(
                id = UuidGenerator.newId(),
                assetId = targetId,
                eventTitle = "ثبت اولیه تجهیز",
                eventDateIso = todayIso,
                details = "شناسه دارایی $cleanCode • وضعیت: ${input.status.persianLabel}",
                createdAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "ASSET",
                entityId = targetId,
                action = "CREATE",
                summary = "ثبت تجهیز «$cleanName» ($cleanCode)",
                occurredAtMs = now,
              ),
            )
          } else {
            db.assetDao().update(entity)
            if (existing.status != entity.status) {
              db.assetHistoryDao().insert(
                AssetHistoryEntity(
                  id = UuidGenerator.newId(),
                  assetId = targetId,
                  eventTitle = "تغییر وضعیت تجهیز به ${input.status.persianLabel}",
                  eventDateIso = todayIso,
                  details = "محل استقرار: ${entity.location.ifBlank { "نامشخص" }}",
                  createdAt = now,
                ),
              )
            }
          }
          entity.toDomain()
        }
        AppResult.Success(saved)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره اطلاعات تجهیز", e)
      }
    }

  suspend fun deleteAsset(companyId: String, assetId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.assetDao().softDelete(assetId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "ASSET",
              entityId = assetId,
              action = "DELETE",
              summary = "حذف منطقی تجهیز",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف تجهیز", e)
      }
    }

  suspend fun assignAsset(companyId: String, input: AssignAssetInput): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        if (input.projectId == null && input.taskId == null && input.personId == null && input.personLabel.isBlank()) {
          return@withContext AppResult.Error("حداقل پروژه، وظیفه یا شخص تحویل‌گیرنده را مشخص کنید")
        }
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          val asset = db.assetDao().getById(input.assetId)
            ?: throw IllegalStateException("تجهیز یافت نشد")
          if (asset.status == AssetStatus.SCRAPPED.name) {
            throw IllegalStateException("تجهیز اسقاط‌شده قابل تخصیص نیست")
          }

          val task = input.taskId?.let { db.taskDao().getById(it) }
          val resolvedProjectId = input.projectId ?: task?.projectId
          val project = resolvedProjectId?.let { db.projectDao().getById(it) }
          val person = input.personId?.let { db.personDao().getById(it) }
          val personLabel = person?.fullName ?: input.personLabel.trim()

          // Close any open prior assignment automatically
          val activeAssign = db.assetAssignmentDao().getActiveAssignment(asset.id)
          if (activeAssign != null) {
            db.assetAssignmentDao().update(activeAssign.copy(returnedDateIso = input.assignedDateIso))
          }

          db.assetAssignmentDao().insert(
            AssetAssignmentEntity(
              id = UuidGenerator.newId(),
              assetId = asset.id,
              projectId = project?.id,
              projectLabel = project?.name.orEmpty(),
              taskId = task?.id,
              taskLabel = task?.title.orEmpty(),
              personId = person?.id,
              personLabel = personLabel,
              assignedDateIso = input.assignedDateIso,
              returnedDateIso = null,
              conditionNotes = input.conditionNotes.trim(),
              createdAt = now,
            ),
          )

          db.assetDao().update(
            asset.copy(
              assignedProjectId = project?.id,
              assignedProjectLabel = project?.name.orEmpty(),
              assignedTaskId = task?.id,
              assignedTaskLabel = task?.title.orEmpty(),
              custodianPersonId = person?.id ?: asset.custodianPersonId,
              custodianLabel = personLabel.ifBlank { asset.custodianLabel },
              status = AssetStatus.IN_USE.name,
              updatedAt = now,
            ),
          )

          val targetSummary = listOfNotNull(
            project?.name?.let { "پروژه $it" },
            task?.title?.let { "وظیفه $it" },
            personLabel.takeIf { it.isNotBlank() }?.let { "تحویل به $it" },
          ).joinToString(" • ")

          db.assetHistoryDao().insert(
            AssetHistoryEntity(
              id = UuidGenerator.newId(),
              assetId = asset.id,
              eventTitle = "تحویل و تخصیص تجهیز",
              eventDateIso = input.assignedDateIso,
              details = targetSummary,
              createdAt = now,
            ),
          )
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "ASSET",
              entityId = asset.id,
              action = "ASSIGN",
              summary = "تخصیص تجهیز «${asset.name}»: $targetSummary",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در تخصیص تجهیز", e)
      }
    }

  suspend fun returnAsset(
    companyId: String,
    assetId: String,
    returnedDateIso: String = LocalDate.now().toString(),
    notes: String = "",
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.withTransaction {
        val asset = db.assetDao().getById(assetId)
          ?: throw IllegalStateException("تجهیز یافت نشد")
        val activeAssign = db.assetAssignmentDao().getActiveAssignment(assetId)
        if (activeAssign != null) {
          val updatedNote = listOf(activeAssign.conditionNotes, notes.trim())
            .filter { it.isNotBlank() }
            .joinToString(" | ")
          db.assetAssignmentDao().update(
            activeAssign.copy(
              returnedDateIso = returnedDateIso,
              conditionNotes = updatedNote,
            ),
          )
        }
        db.assetDao().update(
          asset.copy(
            assignedProjectId = null,
            assignedProjectLabel = "",
            assignedTaskId = null,
            assignedTaskLabel = "",
            status = if (asset.status == AssetStatus.UNDER_MAINTENANCE.name) {
              AssetStatus.UNDER_MAINTENANCE.name
            } else {
              AssetStatus.READY.name
            },
            updatedAt = now,
          ),
        )
        db.assetHistoryDao().insert(
          AssetHistoryEntity(
            id = UuidGenerator.newId(),
            assetId = assetId,
            eventTitle = "بازگشت تجهیز به انبار / آماده استفاده",
            eventDateIso = returnedDateIso,
            details = notes.trim(),
            createdAt = now,
          ),
        )
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ثبت بازگشت تجهیز", e)
    }
  }

  suspend fun saveMaintenanceRecord(companyId: String, input: SaveMaintenanceInput): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val cleanDesc = input.issueDescription.trim()
        if (cleanDesc.isBlank()) return@withContext AppResult.Error("شرح خرابی یا سرویس الزامی است")
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()

        db.withTransaction {
          val asset = db.assetDao().getById(input.assetId)
            ?: throw IllegalStateException("تجهیز یافت نشد")
          val handler = input.handlerPersonId?.let { db.personDao().getById(it) }
          val handlerLabel = handler?.fullName ?: input.handlerLabel.trim()
          val existing = input.id?.let { db.assetMaintenanceDao().getById(it) }

          val computedNextService = input.nextScheduledServiceIso?.takeIf { it.isNotBlank() }
            ?: if (input.maintenanceStatus == MaintenanceStatus.COMPLETED && (asset.serviceIntervalDays ?: 0) > 0) {
              val baseDate = input.repairEndDateIso?.takeIf { it.isNotBlank() } ?: input.reportedDateIso
              runCatching {
                LocalDate.parse(baseDate).plusDays((asset.serviceIntervalDays ?: 0).toLong()).toString()
              }.getOrNull()
            } else {
              asset.nextServiceDateIso
            }

          val entity = AssetMaintenanceEntity(
            id = existing?.id ?: UuidGenerator.newId(),
            assetId = asset.id,
            recordType = input.recordType.name,
            maintenanceStatus = input.maintenanceStatus.name,
            issueDescription = cleanDesc,
            reportedDateIso = input.reportedDateIso,
            handlerPersonId = handler?.id,
            handlerLabel = handlerLabel,
            actionsTaken = input.actionsTaken.trim(),
            replacedParts = input.replacedParts.trim(),
            repairStartDateIso = input.repairStartDateIso?.takeIf { it.isNotBlank() },
            repairEndDateIso = input.repairEndDateIso?.takeIf { it.isNotBlank() },
            nonFinancialCostNote = input.nonFinancialCostNote.trim(),
            nextScheduledServiceIso = computedNextService,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
          )
          if (existing == null) db.assetMaintenanceDao().insert(entity) else db.assetMaintenanceDao().update(entity)

          val updatedAssetStatus = when (input.maintenanceStatus) {
            MaintenanceStatus.OPEN, MaintenanceStatus.IN_PROGRESS -> {
              if (input.recordType == MaintenanceRecordType.BREAKDOWN) AssetStatus.UNDER_MAINTENANCE.name else asset.status
            }
            MaintenanceStatus.COMPLETED -> {
              if (asset.assignedProjectId != null || asset.assignedTaskId != null) {
                AssetStatus.IN_USE.name
              } else {
                AssetStatus.READY.name
              }
            }
          }
          val updatedLastService = if (input.maintenanceStatus == MaintenanceStatus.COMPLETED) {
            input.repairEndDateIso?.takeIf { it.isNotBlank() } ?: input.reportedDateIso
          } else {
            asset.lastServiceDateIso
          }

          db.assetDao().update(
            asset.copy(
              status = updatedAssetStatus,
              lastServiceDateIso = updatedLastService,
              nextServiceDateIso = computedNextService,
              updatedAt = now,
            ),
          )
          db.assetHistoryDao().insert(
            AssetHistoryEntity(
              id = UuidGenerator.newId(),
              assetId = asset.id,
              eventTitle = "${input.recordType.persianLabel} (${input.maintenanceStatus.persianLabel})",
              eventDateIso = input.reportedDateIso,
              details = cleanDesc,
              createdAt = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ثبت سابقه تعمیر/سرویس", e)
      }
    }

  suspend fun importAssetPhoto(companyId: String, assetId: String, sourceUri: Uri): AppResult<StoredFileMetadata> =
    withContext(dispatchers.io) {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val imported = storageManager.importFromContentUri(
        storageDirName = ctx.storageDirName,
        folder = CompanyStorageFolder.FILES,
        sourceUri = sourceUri,
        ownerEntityType = EntityOwnerType.ASSET,
        ownerEntityId = assetId,
        category = "تصویر تجهیز",
      )
      if (imported is AppResult.Success) {
        val meta = imported.data
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.attachmentDao().insert(meta.toAttachmentEntity())
          db.assetDao().updatePhotoPath(assetId, meta.relativePath, now)
        }
      }
      imported
    }

  suspend fun importAssetTechnicalFile(companyId: String, assetId: String, sourceUri: Uri, category: String = "فایل فنی تجهیز"): AppResult<StoredFileMetadata> =
    withContext(dispatchers.io) {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val imported = storageManager.importFromContentUri(
        storageDirName = ctx.storageDirName,
        folder = CompanyStorageFolder.FILES,
        sourceUri = sourceUri,
        ownerEntityType = EntityOwnerType.ASSET,
        ownerEntityId = assetId,
        category = category,
      )
      if (imported is AppResult.Success) {
        db.attachmentDao().insert(imported.data.toAttachmentEntity())
      }
      imported
    }

  private fun StoredFileMetadata.toAttachmentEntity(): AttachmentEntity = AttachmentEntity(
    id = id,
    ownerEntityType = ownerEntityType.name,
    ownerEntityId = ownerEntityId,
    originalName = originalName,
    storedName = storedName,
    relativePath = relativePath,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    sha256Hash = sha256Hash,
    versionNumber = versionNumber,
    category = category,
    createdAt = createdAtMs,
    updatedAt = updatedAtMs,
  )

  private data class PersonBaseParts(
    val person: PersonItem,
    val skills: List<com.example.core.model.PersonSkillItem>,
    val qualifications: List<com.example.core.model.QualificationItem>,
    val workHistory: List<com.example.core.model.WorkHistoryEntry>,
    val reviews: List<PerformanceReviewItem>,
  )

  private data class ProjectAndAssetParts(
    val projects: List<com.example.core.database.company.ProjectEntity>,
    val members: List<com.example.core.database.company.ProjectMemberEntity>,
    val tasks: List<com.example.core.database.company.TaskEntity>,
    val assignees: List<com.example.core.database.company.TaskAssigneeEntity>,
    val assets: List<AssetItem>,
    val files: List<StoredFileMetadata>,
  )
}
