package com.example.core.database.company

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "people",
  foreignKeys = [
    ForeignKey(
      entity = DepartmentEntity::class,
      parentColumns = ["id"],
      childColumns = ["department_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["direct_manager_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["internal_code"], unique = true),
    Index(value = ["department_id"]),
    Index(value = ["direct_manager_person_id"]),
    Index(value = ["collaboration_status", "deleted_at"]),
    Index(value = ["full_name"]),
  ],
)
data class PersonEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "internal_code") val internalCode: String,
  @ColumnInfo(name = "full_name") val fullName: String,
  @ColumnInfo(name = "job_title") val jobTitle: String = "",
  @ColumnInfo(name = "department_id") val departmentId: String? = null,
  @ColumnInfo(name = "department_label") val departmentLabel: String = "",
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  @ColumnInfo(name = "hire_date_iso") val hireDateIso: String,
  @ColumnInfo(name = "end_date_iso") val endDateIso: String? = null,
  @ColumnInfo(name = "collaboration_status") val collaborationStatus: String = "ACTIVE",
  @ColumnInfo(name = "specialties_text") val specialtiesText: String = "",
  @ColumnInfo(name = "job_description") val jobDescription: String = "",
  @ColumnInfo(name = "direct_manager_person_id") val directManagerPersonId: String? = null,
  @ColumnInfo(name = "direct_manager_label") val directManagerLabel: String = "",
  @ColumnInfo(name = "photo_relative_path") val photoRelativePath: String? = null,
  val notes: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "skills",
  indices = [
    Index(value = ["name"], unique = true),
  ],
)
data class SkillEntity(
  @PrimaryKey val id: String,
  val name: String,
  val category: String = "تخصصی",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "person_skills",
  foreignKeys = [
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["person_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = SkillEntity::class,
      parentColumns = ["id"],
      childColumns = ["skill_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["person_id", "skill_id"], unique = true),
    Index(value = ["skill_id"]),
  ],
)
data class PersonSkillEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "person_id") val personId: String,
  @ColumnInfo(name = "skill_id") val skillId: String,
  @ColumnInfo(name = "proficiency_level") val proficiencyLevel: Int = 3,
  @ColumnInfo(name = "years_experience") val yearsExperience: Int = 0,
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "qualifications",
  foreignKeys = [
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["person_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["person_id", "obtained_date_iso"]),
  ],
)
data class QualificationEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "person_id") val personId: String,
  val title: String,
  val issuer: String = "",
  @ColumnInfo(name = "obtained_date_iso") val obtainedDateIso: String = "",
  @ColumnInfo(name = "expiry_date_iso") val expiryDateIso: String? = null,
  @ColumnInfo(name = "certificate_code") val certificateCode: String = "",
  val notes: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "work_history",
  foreignKeys = [
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["person_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["related_project_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["person_id", "event_date_iso"]),
    Index(value = ["related_project_id"]),
  ],
)
data class WorkHistoryEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "person_id") val personId: String,
  @ColumnInfo(name = "event_type") val eventType: String = "OTHER",
  val title: String,
  @ColumnInfo(name = "role_or_department") val roleOrDepartment: String = "",
  @ColumnInfo(name = "related_project_id") val relatedProjectId: String? = null,
  @ColumnInfo(name = "related_project_label") val relatedProjectLabel: String = "",
  @ColumnInfo(name = "event_date_iso") val eventDateIso: String,
  @ColumnInfo(name = "end_date_iso") val endDateIso: String? = null,
  val details: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "performance_reviews",
  foreignKeys = [
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["person_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["person_id", "review_date_iso"]),
  ],
)
data class PerformanceReviewEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "person_id") val personId: String,
  @ColumnInfo(name = "period_label") val periodLabel: String,
  @ColumnInfo(name = "review_date_iso") val reviewDateIso: String,
  @ColumnInfo(name = "reviewer_label") val reviewerLabel: String = "",
  @ColumnInfo(name = "criteria_scores_json") val criteriaScoresJson: String = "[]",
  @ColumnInfo(name = "overall_score_percent") val overallScorePercent: Double = 0.0,
  val strengths: String = "",
  val improvements: String = "",
  @ColumnInfo(name = "summary_notes") val summaryNotes: String = "",
  @ColumnInfo(name = "task_completed_snapshot") val taskCompletedSnapshot: Int = 0,
  @ColumnInfo(name = "task_ontime_snapshot") val taskOnTimeSnapshot: Int = 0,
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "asset_categories",
  indices = [
    Index(value = ["name"], unique = true),
  ],
)
data class AssetCategoryEntity(
  @PrimaryKey val id: String,
  val name: String,
  val description: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "assets",
  foreignKeys = [
    ForeignKey(
      entity = AssetCategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["category_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["custodian_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["assigned_project_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["assigned_task_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["asset_code"], unique = true),
    Index(value = ["category_id"]),
    Index(value = ["custodian_person_id"]),
    Index(value = ["assigned_project_id"]),
    Index(value = ["assigned_task_id"]),
    Index(value = ["status", "deleted_at"]),
    Index(value = ["next_service_date_iso"]),
  ],
)
data class AssetEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "asset_code") val assetCode: String,
  val name: String,
  @ColumnInfo(name = "serial_number") val serialNumber: String = "",
  @ColumnInfo(name = "category_id") val categoryId: String? = null,
  @ColumnInfo(name = "category_label") val categoryLabel: String = "",
  val brand: String = "",
  val model: String = "",
  @ColumnInfo(name = "technical_specs") val technicalSpecs: String = "",
  @ColumnInfo(name = "purchase_or_delivery_date_iso") val purchaseOrDeliveryDateIso: String = "",
  val location: String = "",
  @ColumnInfo(name = "custodian_person_id") val custodianPersonId: String? = null,
  @ColumnInfo(name = "custodian_label") val custodianLabel: String = "",
  val status: String = "READY",
  @ColumnInfo(name = "assigned_project_id") val assignedProjectId: String? = null,
  @ColumnInfo(name = "assigned_project_label") val assignedProjectLabel: String = "",
  @ColumnInfo(name = "assigned_task_id") val assignedTaskId: String? = null,
  @ColumnInfo(name = "assigned_task_label") val assignedTaskLabel: String = "",
  @ColumnInfo(name = "photo_relative_path") val photoRelativePath: String? = null,
  @ColumnInfo(name = "warranty_info") val warrantyInfo: String = "",
  @ColumnInfo(name = "warranty_expiry_iso") val warrantyExpiryIso: String? = null,
  @ColumnInfo(name = "last_service_date_iso") val lastServiceDateIso: String? = null,
  @ColumnInfo(name = "next_service_date_iso") val nextServiceDateIso: String? = null,
  @ColumnInfo(name = "service_interval_days") val serviceIntervalDays: Int? = null,
  val notes: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "asset_assignments",
  foreignKeys = [
    ForeignKey(
      entity = AssetEntity::class,
      parentColumns = ["id"],
      childColumns = ["asset_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["project_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["task_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["asset_id", "assigned_date_iso"]),
    Index(value = ["project_id"]),
    Index(value = ["task_id"]),
    Index(value = ["person_id"]),
  ],
)
data class AssetAssignmentEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "asset_id") val assetId: String,
  @ColumnInfo(name = "project_id") val projectId: String? = null,
  @ColumnInfo(name = "project_label") val projectLabel: String = "",
  @ColumnInfo(name = "task_id") val taskId: String? = null,
  @ColumnInfo(name = "task_label") val taskLabel: String = "",
  @ColumnInfo(name = "person_id") val personId: String? = null,
  @ColumnInfo(name = "person_label") val personLabel: String = "",
  @ColumnInfo(name = "assigned_date_iso") val assignedDateIso: String,
  @ColumnInfo(name = "returned_date_iso") val returnedDateIso: String? = null,
  @ColumnInfo(name = "condition_notes") val conditionNotes: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "asset_maintenance",
  foreignKeys = [
    ForeignKey(
      entity = AssetEntity::class,
      parentColumns = ["id"],
      childColumns = ["asset_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["handler_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["asset_id", "reported_date_iso"]),
    Index(value = ["handler_person_id"]),
  ],
)
data class AssetMaintenanceEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "asset_id") val assetId: String,
  @ColumnInfo(name = "record_type") val recordType: String = "BREAKDOWN",
  @ColumnInfo(name = "maintenance_status") val maintenanceStatus: String = "OPEN",
  @ColumnInfo(name = "issue_description") val issueDescription: String,
  @ColumnInfo(name = "reported_date_iso") val reportedDateIso: String,
  @ColumnInfo(name = "handler_person_id") val handlerPersonId: String? = null,
  @ColumnInfo(name = "handler_label") val handlerLabel: String = "",
  @ColumnInfo(name = "actions_taken") val actionsTaken: String = "",
  @ColumnInfo(name = "replaced_parts") val replacedParts: String = "",
  @ColumnInfo(name = "repair_start_date_iso") val repairStartDateIso: String? = null,
  @ColumnInfo(name = "repair_end_date_iso") val repairEndDateIso: String? = null,
  @ColumnInfo(name = "non_financial_cost_note") val nonFinancialCostNote: String = "",
  @ColumnInfo(name = "next_scheduled_service_iso") val nextScheduledServiceIso: String? = null,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "asset_history",
  foreignKeys = [
    ForeignKey(
      entity = AssetEntity::class,
      parentColumns = ["id"],
      childColumns = ["asset_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["asset_id", "created_at"]),
  ],
)
data class AssetHistoryEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "asset_id") val assetId: String,
  @ColumnInfo(name = "event_title") val eventTitle: String,
  @ColumnInfo(name = "event_date_iso") val eventDateIso: String,
  val details: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)
