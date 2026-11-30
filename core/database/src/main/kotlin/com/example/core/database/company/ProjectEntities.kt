package com.example.core.database.company

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "projects",
  foreignKeys = [
    ForeignKey(
      entity = CalendarEntity::class,
      parentColumns = ["id"],
      childColumns = ["calendar_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["code"], unique = true),
    Index(value = ["calendar_id"]),
    Index(value = ["status", "priority", "deleted_at"]),
    Index(value = ["is_template", "deleted_at"]),
  ],
)
data class ProjectEntity(
  @PrimaryKey val id: String,
  val code: String,
  val name: String,
  val description: String = "",
  @ColumnInfo(name = "manager_person_id") val managerPersonId: String? = null,
  @ColumnInfo(name = "manager_label") val managerLabel: String = "",
  @ColumnInfo(name = "calendar_id") val calendarId: String? = null,
  @ColumnInfo(name = "start_date_iso") val startDateIso: String,
  @ColumnInfo(name = "planned_end_date_iso") val plannedEndDateIso: String,
  @ColumnInfo(name = "actual_end_date_iso") val actualEndDateIso: String? = null,
  val priority: String = "MEDIUM",
  val status: String = "ACTIVE",
  @ColumnInfo(name = "progress_percent") val progressPercent: Double = 0.0,
  @ColumnInfo(name = "progress_mode") val progressMode: String = "WEIGHTED_AUTO",
  @ColumnInfo(name = "is_template") val isTemplate: Boolean = false,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "project_members",
  foreignKeys = [
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["project_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["project_id", "person_id"], unique = true),
    Index(value = ["person_id"]),
  ],
)
data class ProjectMemberEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "project_id") val projectId: String,
  @ColumnInfo(name = "person_id") val personId: String,
  @ColumnInfo(name = "member_label") val memberLabel: String,
  @ColumnInfo(name = "role_title") val roleTitle: String = "",
  @ColumnInfo(name = "allocation_percent") val allocationPercent: Int = 100,
  @ColumnInfo(name = "joined_date_iso") val joinedDateIso: String,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "project_roles",
  foreignKeys = [
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["project_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["project_id", "title"], unique = true),
  ],
)
data class ProjectRoleEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "project_id") val projectId: String,
  val title: String,
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "phases",
  foreignKeys = [
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["project_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PhaseEntity::class,
      parentColumns = ["id"],
      childColumns = ["predecessor_phase_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["project_id", "sort_order"]),
    Index(value = ["predecessor_phase_id"]),
    Index(value = ["deleted_at"]),
  ],
)
data class PhaseEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "project_id") val projectId: String,
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "owner_person_id") val ownerPersonId: String? = null,
  @ColumnInfo(name = "owner_label") val ownerLabel: String = "",
  @ColumnInfo(name = "start_date_iso") val startDateIso: String,
  @ColumnInfo(name = "end_date_iso") val endDateIso: String,
  val status: String = "ACTIVE",
  @ColumnInfo(name = "progress_percent") val progressPercent: Double = 0.0,
  val weight: Double = 1.0,
  @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
  @ColumnInfo(name = "predecessor_phase_id") val predecessorPhaseId: String? = null,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "work_packages",
  foreignKeys = [
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["project_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PhaseEntity::class,
      parentColumns = ["id"],
      childColumns = ["phase_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["project_id"]),
    Index(value = ["phase_id", "status"]),
    Index(value = ["deleted_at"]),
  ],
)
data class WorkPackageEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "project_id") val projectId: String,
  @ColumnInfo(name = "phase_id") val phaseId: String,
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "owner_person_id") val ownerPersonId: String? = null,
  @ColumnInfo(name = "owner_label") val ownerLabel: String = "",
  @ColumnInfo(name = "start_date_iso") val startDateIso: String,
  @ColumnInfo(name = "due_date_iso") val dueDateIso: String,
  val priority: String = "MEDIUM",
  val status: String = "ACTIVE",
  val weight: Double = 1.0,
  @ColumnInfo(name = "progress_percent") val progressPercent: Double = 0.0,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "tasks",
  foreignKeys = [
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["project_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PhaseEntity::class,
      parentColumns = ["id"],
      childColumns = ["phase_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = WorkPackageEntity::class,
      parentColumns = ["id"],
      childColumns = ["work_package_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["task_code"], unique = true),
    Index(value = ["project_id", "status_id", "due_date_iso"]),
    Index(value = ["phase_id"]),
    Index(value = ["work_package_id"]),
    Index(value = ["deleted_at"]),
  ],
)
data class TaskEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "task_code") val taskCode: String,
  @ColumnInfo(name = "project_id") val projectId: String,
  @ColumnInfo(name = "phase_id") val phaseId: String? = null,
  @ColumnInfo(name = "work_package_id") val workPackageId: String? = null,
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "accountable_person_id") val accountablePersonId: String? = null,
  @ColumnInfo(name = "accountable_label") val accountableLabel: String = "",
  @ColumnInfo(name = "reviewer_person_id") val reviewerPersonId: String? = null,
  @ColumnInfo(name = "reviewer_label") val reviewerLabel: String = "",
  @ColumnInfo(name = "start_date_iso") val startDateIso: String,
  @ColumnInfo(name = "due_date_iso") val dueDateIso: String,
  @ColumnInfo(name = "actual_end_date_iso") val actualEndDateIso: String? = null,
  val priority: String = "MEDIUM",
  @ColumnInfo(name = "status_id") val statusId: String = "NEW",
  @ColumnInfo(name = "progress_percent") val progressPercent: Double = 0.0,
  val weight: Double = 1.0,
  @ColumnInfo(name = "estimated_minutes") val estimatedMinutes: Int = 0,
  @ColumnInfo(name = "actual_minutes") val actualMinutes: Int = 0,
  @ColumnInfo(name = "blockers_text") val blockersText: String = "",
  @ColumnInfo(name = "expected_output") val expectedOutput: String = "",
  @ColumnInfo(name = "delivered_output") val deliveredOutput: String = "",
  @ColumnInfo(name = "is_approved") val isApproved: Boolean = false,
  @ColumnInfo(name = "approved_at") val approvedAt: Long? = null,
  @ColumnInfo(name = "is_template") val isTemplate: Boolean = false,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "subtasks",
  foreignKeys = [
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["task_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = SubtaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["parent_subtask_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["task_id", "parent_subtask_id"]),
    Index(value = ["parent_subtask_id"]),
    Index(value = ["deleted_at"]),
  ],
)
data class SubtaskEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "task_id") val taskId: String,
  @ColumnInfo(name = "parent_subtask_id") val parentSubtaskId: String? = null,
  val title: String,
  val description: String = "",
  @ColumnInfo(name = "assignee_person_id") val assigneePersonId: String? = null,
  @ColumnInfo(name = "assignee_label") val assigneeLabel: String = "",
  @ColumnInfo(name = "status_code") val statusCode: String = "NEW",
  val weight: Double = 1.0,
  @ColumnInfo(name = "progress_percent") val progressPercent: Double = 0.0,
  @ColumnInfo(name = "due_date_iso") val dueDateIso: String? = null,
  @ColumnInfo(name = "depth_level") val depthLevel: Int = 1,
  @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "task_dependencies",
  foreignKeys = [
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["predecessor_task_id"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["successor_task_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["predecessor_task_id", "successor_task_id"], unique = true),
    Index(value = ["successor_task_id"]),
  ],
)
data class TaskDependencyEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "predecessor_task_id") val predecessorTaskId: String,
  @ColumnInfo(name = "successor_task_id") val successorTaskId: String,
  @ColumnInfo(name = "dependency_type") val dependencyType: String = "FS",
  @ColumnInfo(name = "lag_days") val lagDays: Int = 0,
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "task_assignees",
  foreignKeys = [
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["task_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["task_id", "person_id"], unique = true),
    Index(value = ["person_id"]),
  ],
)
data class TaskAssigneeEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "task_id") val taskId: String,
  @ColumnInfo(name = "person_id") val personId: String,
  @ColumnInfo(name = "assignee_label") val assigneeLabel: String,
  @ColumnInfo(name = "role_type") val roleType: String = "EXECUTOR",
  @ColumnInfo(name = "project_role_title", defaultValue = "") val projectRoleTitle: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "task_checklists",
  foreignKeys = [
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["task_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["task_id", "sort_order"]),
  ],
)
data class TaskChecklistEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "task_id") val taskId: String,
  val title: String,
  @ColumnInfo(name = "is_checked") val isChecked: Boolean = false,
  val weight: Double = 1.0,
  @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "task_time_entries",
  foreignKeys = [
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["task_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["task_id", "work_date_iso"]),
  ],
)
data class TaskTimeEntryEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "task_id") val taskId: String,
  @ColumnInfo(name = "person_id") val personId: String? = null,
  @ColumnInfo(name = "worker_label") val workerLabel: String = "",
  @ColumnInfo(name = "work_date_iso") val workDateIso: String,
  @ColumnInfo(name = "duration_minutes") val durationMinutes: Int,
  val note: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
)
