package com.example.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CollaborationStatus(val persianLabel: String) {
  ACTIVE("فعال"),
  ON_LEAVE("مرخصی / تعلیق موقت"),
  ENDED("پایان همکاری"),
}

@Serializable
enum class WorkHistoryEventType(val persianLabel: String) {
  JOINED("شروع همکاری"),
  ROLE_CHANGE("تغییر سمت / مسئولیت"),
  PROJECT_CONTRIBUTION("مشارکت در پروژه"),
  TRAINING("دوره آموزشی"),
  SKILL_GAINED("کسب مهارت جدید"),
  OTHER("سایر سوابق"),
}

@Serializable
enum class AssetStatus(val persianLabel: String) {
  ACTIVE("فعال"),
  IN_USE("در حال استفاده"),
  READY("آماده استفاده"),
  RESERVED("رزرو"),
  UNDER_MAINTENANCE("تعمیر"),
  OUT_OF_SERVICE("خارج از سرویس"),
  SCRAPPED("اسقاط‌شده"),
}

@Serializable
enum class MaintenanceRecordType(val persianLabel: String) {
  BREAKDOWN("گزارش خرابی و تعمیر"),
  PREVENTIVE("نگهداری پیشگیرانه / سرویس دوره‌ای"),
  INSPECTION("بازرسی فنی"),
}

@Serializable
enum class MaintenanceStatus(val persianLabel: String) {
  OPEN("ثبت‌شده / در انتظار"),
  IN_PROGRESS("در حال تعمیر"),
  COMPLETED("تکمیل‌شده"),
}

@Serializable
data class PerformanceCriterionScore(
  val criterionName: String,
  val score: Double, // 0.0 to 100.0
  val weight: Double = 1.0,
)

@Serializable
data class PersonItem(
  val id: String,
  val internalCode: String,
  val fullName: String,
  val jobTitle: String = "",
  val departmentId: String? = null,
  val departmentName: String = "",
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
  val photoRelativePath: String? = null,
  val notes: String = "",
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
)

@Serializable
data class SkillItem(
  val id: String,
  val name: String,
  val category: String = "تخصصی",
)

@Serializable
data class PersonSkillItem(
  val id: String,
  val personId: String,
  val skillId: String,
  val skillName: String,
  val skillCategory: String = "تخصصی",
  val proficiencyLevel: Int = 3, // 1..5
  val yearsExperience: Int = 0,
)

@Serializable
data class QualificationItem(
  val id: String,
  val personId: String,
  val title: String,
  val issuer: String = "",
  val obtainedDateIso: String = "",
  val expiryDateIso: String? = null,
  val certificateCode: String = "",
  val notes: String = "",
)

@Serializable
data class WorkHistoryEntry(
  val id: String,
  val personId: String,
  val eventType: WorkHistoryEventType = WorkHistoryEventType.OTHER,
  val title: String,
  val roleOrDepartment: String = "",
  val relatedProjectId: String? = null,
  val relatedProjectName: String = "",
  val eventDateIso: String,
  val endDateIso: String? = null,
  val details: String = "",
)

@Serializable
data class PerformanceReviewItem(
  val id: String,
  val personId: String,
  val periodLabel: String,
  val reviewDateIso: String,
  val reviewerLabel: String = "",
  val criteriaScores: List<PerformanceCriterionScore> = emptyList(),
  val overallScorePercent: Double = 0.0,
  val strengths: String = "",
  val improvements: String = "",
  val summaryNotes: String = "",
  val taskCompletedSnapshotCount: Int = 0,
  val taskOnTimeSnapshotCount: Int = 0,
)

data class PersonProjectTaskMetrics(
  val participatedProjectsCount: Int = 0,
  val assignedTasksCount: Int = 0,
  val completedTasksCount: Int = 0,
  val overdueTasksCount: Int = 0,
  val actualMinutesLogged: Int = 0,
  val participatedProjectNames: List<String> = emptyList(),
  val recentTasks: List<TaskItem> = emptyList(),
)

data class PersonDetailBundle(
  val person: PersonItem,
  val skills: List<PersonSkillItem>,
  val qualifications: List<QualificationItem>,
  val workHistory: List<WorkHistoryEntry>,
  val reviews: List<PerformanceReviewItem>,
  val taskMetrics: PersonProjectTaskMetrics,
  val assignedAssets: List<AssetItem>,
  val attachedFiles: List<StoredFileMetadata>,
)

@Serializable
data class AssetCategoryItem(
  val id: String,
  val name: String,
  val description: String = "",
)

@Serializable
data class AssetItem(
  val id: String,
  val assetCode: String,
  val name: String,
  val serialNumber: String = "",
  val categoryId: String? = null,
  val categoryName: String = "",
  val brand: String = "",
  val model: String = "",
  val technicalSpecs: String = "",
  val purchaseOrDeliveryDateIso: String = "",
  val location: String = "",
  val custodianPersonId: String? = null,
  val custodianLabel: String = "",
  val status: AssetStatus = AssetStatus.READY,
  val assignedProjectId: String? = null,
  val assignedProjectName: String = "",
  val assignedTaskId: String? = null,
  val assignedTaskTitle: String = "",
  val photoRelativePath: String? = null,
  val warrantyInfo: String = "",
  val warrantyExpiryIso: String? = null,
  val lastServiceDateIso: String? = null,
  val nextServiceDateIso: String? = null,
  val serviceIntervalDays: Int? = null,
  val notes: String = "",
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
)

@Serializable
data class AssetAssignmentItem(
  val id: String,
  val assetId: String,
  val projectId: String? = null,
  val projectName: String = "",
  val taskId: String? = null,
  val taskTitle: String = "",
  val personId: String? = null,
  val personLabel: String = "",
  val assignedDateIso: String,
  val returnedDateIso: String? = null,
  val conditionNotes: String = "",
)

@Serializable
data class AssetMaintenanceItem(
  val id: String,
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

@Serializable
data class AssetHistoryEntry(
  val id: String,
  val assetId: String,
  val eventTitle: String,
  val eventDateIso: String,
  val details: String = "",
)

data class AssetDetailBundle(
  val asset: AssetItem,
  val assignments: List<AssetAssignmentItem>,
  val maintenanceRecords: List<AssetMaintenanceItem>,
  val historyEntries: List<AssetHistoryEntry>,
  val technicalFiles: List<StoredFileMetadata>,
)
