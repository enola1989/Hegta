package com.example.core.database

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
import com.example.core.model.AssetAssignmentItem
import com.example.core.model.AssetCategoryItem
import com.example.core.model.AssetHistoryEntry
import com.example.core.model.AssetItem
import com.example.core.model.AssetMaintenanceItem
import com.example.core.model.AssetStatus
import com.example.core.model.CollaborationStatus
import com.example.core.model.EntityOwnerType
import com.example.core.model.MaintenanceRecordType
import com.example.core.model.MaintenanceStatus
import com.example.core.model.PerformanceCriterionScore
import com.example.core.model.PerformanceReviewItem
import com.example.core.model.PersonItem
import com.example.core.model.PersonSkillItem
import com.example.core.model.QualificationItem
import com.example.core.model.SkillItem
import com.example.core.model.StoredFileMetadata
import com.example.core.model.WorkHistoryEntry
import com.example.core.model.WorkHistoryEventType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal val criteriaJson = Json { ignoreUnknownKeys = true }

internal fun PersonEntity.toDomain(): PersonItem = PersonItem(
  id = id,
  internalCode = internalCode,
  fullName = fullName,
  jobTitle = jobTitle,
  departmentId = departmentId,
  departmentName = departmentLabel,
  phone = phone,
  email = email,
  address = address,
  hireDateIso = hireDateIso,
  endDateIso = endDateIso,
  collaborationStatus = runCatching { CollaborationStatus.valueOf(collaborationStatus) }
    .getOrDefault(CollaborationStatus.ACTIVE),
  specialtiesText = specialtiesText,
  jobDescription = jobDescription,
  directManagerPersonId = directManagerPersonId,
  directManagerLabel = directManagerLabel,
  photoRelativePath = photoRelativePath,
  notes = notes,
  createdAtMs = createdAt,
  updatedAtMs = updatedAt,
)

internal fun SkillEntity.toDomain(): SkillItem = SkillItem(
  id = id,
  name = name,
  category = category,
)

internal fun PersonSkillEntity.toDomain(skill: SkillEntity?): PersonSkillItem = PersonSkillItem(
  id = id,
  personId = personId,
  skillId = skillId,
  skillName = skill?.name ?: "مهارت",
  skillCategory = skill?.category ?: "تخصصی",
  proficiencyLevel = proficiencyLevel,
  yearsExperience = yearsExperience,
)

internal fun QualificationEntity.toDomain(): QualificationItem = QualificationItem(
  id = id,
  personId = personId,
  title = title,
  issuer = issuer,
  obtainedDateIso = obtainedDateIso,
  expiryDateIso = expiryDateIso,
  certificateCode = certificateCode,
  notes = notes,
)

internal fun WorkHistoryEntity.toDomain(): WorkHistoryEntry = WorkHistoryEntry(
  id = id,
  personId = personId,
  eventType = runCatching { WorkHistoryEventType.valueOf(eventType) }
    .getOrDefault(WorkHistoryEventType.OTHER),
  title = title,
  roleOrDepartment = roleOrDepartment,
  relatedProjectId = relatedProjectId,
  relatedProjectName = relatedProjectLabel,
  eventDateIso = eventDateIso,
  endDateIso = endDateIso,
  details = details,
)

internal fun PerformanceReviewEntity.toDomain(): PerformanceReviewItem {
  val parsedScores = runCatching {
    criteriaJson.decodeFromString<List<PerformanceCriterionScore>>(criteriaScoresJson)
  }.getOrDefault(emptyList())
  return PerformanceReviewItem(
    id = id,
    personId = personId,
    periodLabel = periodLabel,
    reviewDateIso = reviewDateIso,
    reviewerLabel = reviewerLabel,
    criteriaScores = parsedScores,
    overallScorePercent = overallScorePercent,
    strengths = strengths,
    improvements = improvements,
    summaryNotes = summaryNotes,
    taskCompletedSnapshotCount = taskCompletedSnapshot,
    taskOnTimeSnapshotCount = taskOnTimeSnapshot,
  )
}

internal fun encodeCriteriaScores(scores: List<PerformanceCriterionScore>): String =
  criteriaJson.encodeToString(scores)

internal fun AssetCategoryEntity.toDomain(): AssetCategoryItem = AssetCategoryItem(
  id = id,
  name = name,
  description = description,
)

internal fun AssetEntity.toDomain(): AssetItem = AssetItem(
  id = id,
  assetCode = assetCode,
  name = name,
  serialNumber = serialNumber,
  categoryId = categoryId,
  categoryName = categoryLabel,
  brand = brand,
  model = model,
  technicalSpecs = technicalSpecs,
  purchaseOrDeliveryDateIso = purchaseOrDeliveryDateIso,
  location = location,
  custodianPersonId = custodianPersonId,
  custodianLabel = custodianLabel,
  status = runCatching { AssetStatus.valueOf(status) }.getOrDefault(AssetStatus.READY),
  assignedProjectId = assignedProjectId,
  assignedProjectName = assignedProjectLabel,
  assignedTaskId = assignedTaskId,
  assignedTaskTitle = assignedTaskLabel,
  photoRelativePath = photoRelativePath,
  warrantyInfo = warrantyInfo,
  warrantyExpiryIso = warrantyExpiryIso,
  lastServiceDateIso = lastServiceDateIso,
  nextServiceDateIso = nextServiceDateIso,
  serviceIntervalDays = serviceIntervalDays,
  notes = notes,
  createdAtMs = createdAt,
  updatedAtMs = updatedAt,
)

internal fun AssetAssignmentEntity.toDomain(): AssetAssignmentItem = AssetAssignmentItem(
  id = id,
  assetId = assetId,
  projectId = projectId,
  projectName = projectLabel,
  taskId = taskId,
  taskTitle = taskLabel,
  personId = personId,
  personLabel = personLabel,
  assignedDateIso = assignedDateIso,
  returnedDateIso = returnedDateIso,
  conditionNotes = conditionNotes,
)

internal fun AssetMaintenanceEntity.toDomain(): AssetMaintenanceItem = AssetMaintenanceItem(
  id = id,
  assetId = assetId,
  recordType = runCatching { MaintenanceRecordType.valueOf(recordType) }
    .getOrDefault(MaintenanceRecordType.BREAKDOWN),
  maintenanceStatus = runCatching { MaintenanceStatus.valueOf(maintenanceStatus) }
    .getOrDefault(MaintenanceStatus.OPEN),
  issueDescription = issueDescription,
  reportedDateIso = reportedDateIso,
  handlerPersonId = handlerPersonId,
  handlerLabel = handlerLabel,
  actionsTaken = actionsTaken,
  replacedParts = replacedParts,
  repairStartDateIso = repairStartDateIso,
  repairEndDateIso = repairEndDateIso,
  nonFinancialCostNote = nonFinancialCostNote,
  nextScheduledServiceIso = nextScheduledServiceIso,
)

internal fun AssetHistoryEntity.toDomain(): AssetHistoryEntry = AssetHistoryEntry(
  id = id,
  assetId = assetId,
  eventTitle = eventTitle,
  eventDateIso = eventDateIso,
  details = details,
)

internal fun AttachmentEntity.toStoredFileDomain(): StoredFileMetadata = StoredFileMetadata(
  id = id,
  ownerEntityType = runCatching { EntityOwnerType.valueOf(ownerEntityType) }
    .getOrDefault(EntityOwnerType.DOCUMENT),
  ownerEntityId = ownerEntityId,
  originalName = originalName,
  storedName = storedName,
  relativePath = relativePath,
  mimeType = mimeType,
  sizeBytes = sizeBytes,
  sha256Hash = sha256Hash,
  versionNumber = versionNumber,
  category = category,
  createdAtMs = createdAt,
  updatedAtMs = updatedAt,
)
