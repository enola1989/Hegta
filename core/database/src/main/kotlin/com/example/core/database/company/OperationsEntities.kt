package com.example.core.database.company

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "objectives",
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
      childColumns = ["owner_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["project_id"]),
    Index(value = ["owner_person_id"]),
    Index(value = ["scope", "status", "deleted_at"]),
  ],
)
data class ObjectiveEntity(
  @PrimaryKey val id: String,
  val scope: String = "COMPANY",
  @ColumnInfo(name = "project_id") val projectId: String? = null,
  @ColumnInfo(name = "project_label") val projectLabel: String = "",
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "owner_person_id") val ownerPersonId: String? = null,
  @ColumnInfo(name = "owner_label") val ownerLabel: String = "",
  @ColumnInfo(name = "start_date_iso") val startDateIso: String,
  @ColumnInfo(name = "due_date_iso") val dueDateIso: String,
  val priority: String = "MEDIUM",
  val status: String = "ACTIVE",
  @ColumnInfo(name = "progress_percent") val progressPercent: Double = 0.0,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "kpis",
  foreignKeys = [
    ForeignKey(
      entity = ObjectiveEntity::class,
      parentColumns = ["id"],
      childColumns = ["objective_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["owner_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["objective_id"]),
    Index(value = ["owner_person_id"]),
    Index(value = ["deleted_at"]),
  ],
)
data class KpiEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "objective_id") val objectiveId: String,
  val name: String,
  val definition: String = "",
  val unit: String = "%",
  @ColumnInfo(name = "target_value") val targetValue: Double,
  @ColumnInfo(name = "current_value") val currentValue: Double = 0.0,
  @ColumnInfo(name = "attainment_percent") val attainmentPercent: Double = 0.0,
  val direction: String = "HIGHER_BETTER",
  @ColumnInfo(name = "measurement_period") val measurementPeriod: String = "MONTHLY",
  @ColumnInfo(name = "calculation_method") val calculationMethod: String = "",
  @ColumnInfo(name = "owner_person_id") val ownerPersonId: String? = null,
  @ColumnInfo(name = "owner_label") val ownerLabel: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "kpi_records",
  foreignKeys = [
    ForeignKey(
      entity = KpiEntity::class,
      parentColumns = ["id"],
      childColumns = ["kpi_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["kpi_id", "recorded_date_iso"]),
  ],
)
data class KpiRecordEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "kpi_id") val kpiId: String,
  @ColumnInfo(name = "recorded_date_iso") val recordedDateIso: String,
  @ColumnInfo(name = "period_label") val periodLabel: String = "",
  @ColumnInfo(name = "actual_value") val actualValue: Double,
  val note: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "risks",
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
      childColumns = ["owner_person_id"],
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
    Index(value = ["project_id"]),
    Index(value = ["owner_person_id"]),
    Index(value = ["converted_task_id"]),
    Index(value = ["risk_level", "status", "deleted_at"]),
  ],
)
data class RiskEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "project_id") val projectId: String? = null,
  @ColumnInfo(name = "project_label") val projectLabel: String = "",
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "probability_score") val probabilityScore: Int = 3,
  @ColumnInfo(name = "impact_score") val impactScore: Int = 3,
  @ColumnInfo(name = "risk_level") val riskLevel: String = "MEDIUM",
  @ColumnInfo(name = "owner_person_id") val ownerPersonId: String? = null,
  @ColumnInfo(name = "owner_label") val ownerLabel: String = "",
  @ColumnInfo(name = "mitigation_plan") val mitigationPlan: String = "",
  @ColumnInfo(name = "response_plan") val responsePlan: String = "",
  val status: String = "IDENTIFIED",
  @ColumnInfo(name = "identified_date_iso") val identifiedDateIso: String,
  @ColumnInfo(name = "review_date_iso") val reviewDateIso: String? = null,
  @ColumnInfo(name = "converted_task_id") val convertedTaskId: String? = null,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "issues",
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
      childColumns = ["owner_person_id"],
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
    Index(value = ["project_id"]),
    Index(value = ["owner_person_id"]),
    Index(value = ["converted_task_id"]),
    Index(value = ["severity", "status", "deleted_at"]),
  ],
)
data class IssueEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "project_id") val projectId: String? = null,
  @ColumnInfo(name = "project_label") val projectLabel: String = "",
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "reported_date_iso") val reportedDateIso: String,
  @ColumnInfo(name = "owner_person_id") val ownerPersonId: String? = null,
  @ColumnInfo(name = "owner_label") val ownerLabel: String = "",
  val severity: String = "MEDIUM",
  @ColumnInfo(name = "due_date_iso") val dueDateIso: String? = null,
  val status: String = "OPEN",
  @ColumnInfo(name = "converted_task_id") val convertedTaskId: String? = null,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "corrective_actions",
  foreignKeys = [
    ForeignKey(
      entity = IssueEntity::class,
      parentColumns = ["id"],
      childColumns = ["issue_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = RiskEntity::class,
      parentColumns = ["id"],
      childColumns = ["risk_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PersonEntity::class,
      parentColumns = ["id"],
      childColumns = ["responsible_person_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["issue_id"]),
    Index(value = ["risk_id"]),
    Index(value = ["responsible_person_id"]),
  ],
)
data class CorrectiveActionEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "issue_id") val issueId: String? = null,
  @ColumnInfo(name = "risk_id") val riskId: String? = null,
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "responsible_person_id") val responsiblePersonId: String? = null,
  @ColumnInfo(name = "responsible_label") val responsibleLabel: String = "",
  @ColumnInfo(name = "due_date_iso") val dueDateIso: String? = null,
  @ColumnInfo(name = "completed_date_iso") val completedDateIso: String? = null,
  val status: String = "OPEN",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
