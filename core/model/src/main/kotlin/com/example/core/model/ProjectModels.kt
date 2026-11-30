package com.example.core.model

enum class ProjectPriority(val persianLabel: String, val rank: Int) {
  LOW("کم", 1),
  MEDIUM("متوسط", 2),
  HIGH("بالا", 3),
  CRITICAL("بحرانی", 4),
}

enum class ProjectStatus(val persianLabel: String) {
  PLANNING("در حال برنامه‌ریزی"),
  ACTIVE("فعال"),
  ON_HOLD("متوقف"),
  COMPLETED("تکمیل‌شده"),
  CANCELLED("لغوشده"),
}

enum class ProgressCalculationMode(val persianLabel: String) {
  WEIGHTED_AUTO("خودکار وزنی"),
  EFFORT_BASED("بر اساس زمان تخمینی"),
  MANUAL("دستی"),
}

enum class TaskStatusCode(val code: String, val persianLabel: String) {
  NEW("NEW", "جدید"),
  READY("READY", "آماده اجرا"),
  IN_PROGRESS("IN_PROGRESS", "در حال انجام"),
  PAUSED("PAUSED", "متوقف"),
  PENDING_APPROVAL("PENDING_APPROVAL", "در انتظار تأیید"),
  COMPLETED("COMPLETED", "تکمیل‌شده"),
  CANCELLED("CANCELLED", "لغوشده");

  companion object {
    fun fromCode(code: String): TaskStatusCode {
      return entries.firstOrNull { it.code == code } ?: NEW
    }
  }
}

enum class TaskDependencyType(val persianLabel: String, val shortCode: String) {
  FS("پایان به شروع (FS)", "FS"),
  SS("شروع به شروع (SS)", "SS"),
  FF("پایان به پایان (FF)", "FF"),
  SF("شروع به پایان (SF)", "SF"),
}

enum class TaskAssigneeRole(val persianLabel: String) {
  EXECUTOR("مجری"),
  COLLABORATOR("همکار"),
}

data class ProjectItem(
  val id: String,
  val code: String,
  val name: String,
  val description: String = "",
  val managerPersonId: String? = null,
  val managerLabel: String = "",
  val calendarId: String? = null,
  val startDateIso: String,
  val plannedEndDateIso: String,
  val actualEndDateIso: String? = null,
  val priority: ProjectPriority = ProjectPriority.MEDIUM,
  val status: ProjectStatus = ProjectStatus.ACTIVE,
  val progressPercent: Double = 0.0,
  val progressMode: ProgressCalculationMode = ProgressCalculationMode.WEIGHTED_AUTO,
  val isTemplate: Boolean = false,
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
)

data class ProjectMemberItem(
  val id: String,
  val projectId: String,
  val personId: String,
  val memberLabel: String,
  val roleTitle: String = "",
  val allocationPercent: Int = 100,
  val joinedDateIso: String,
)

data class ProjectRoleItem(
  val id: String,
  val projectId: String,
  val title: String,
  val createdAtMs: Long = 0L,
)

data class PhaseItem(
  val id: String,
  val projectId: String,
  val title: String,
  val description: String = "",
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
  val startDateIso: String,
  val endDateIso: String,
  val status: ProjectStatus = ProjectStatus.ACTIVE,
  val progressPercent: Double = 0.0,
  val weight: Double = 1.0,
  val sortOrder: Int = 0,
  val predecessorPhaseId: String? = null,
)

data class WorkPackageItem(
  val id: String,
  val projectId: String,
  val phaseId: String,
  val title: String,
  val description: String = "",
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
  val startDateIso: String,
  val dueDateIso: String,
  val priority: ProjectPriority = ProjectPriority.MEDIUM,
  val status: ProjectStatus = ProjectStatus.ACTIVE,
  val weight: Double = 1.0,
  val progressPercent: Double = 0.0,
)

data class TaskItem(
  val id: String,
  val taskCode: String,
  val projectId: String,
  val phaseId: String? = null,
  val workPackageId: String? = null,
  val title: String,
  val description: String = "",
  val accountablePersonId: String? = null,
  val accountableLabel: String = "",
  val reviewerPersonId: String? = null,
  val reviewerLabel: String = "",
  val startDateIso: String,
  val dueDateIso: String,
  val actualEndDateIso: String? = null,
  val priority: ProjectPriority = ProjectPriority.MEDIUM,
  val statusId: String = TaskStatusCode.NEW.code,
  val progressPercent: Double = 0.0,
  val weight: Double = 1.0,
  val estimatedMinutes: Int = 0,
  val actualMinutes: Int = 0,
  val blockersText: String = "",
  val expectedOutput: String = "",
  val deliveredOutput: String = "",
  val isApproved: Boolean = false,
  val approvedAtMs: Long? = null,
  val isTemplate: Boolean = false,
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
)

data class SubtaskItem(
  val id: String,
  val taskId: String,
  val parentSubtaskId: String? = null,
  val title: String,
  val description: String = "",
  val assigneePersonId: String? = null,
  val assigneeLabel: String = "",
  val statusCode: String = TaskStatusCode.NEW.code,
  val weight: Double = 1.0,
  val progressPercent: Double = 0.0,
  val dueDateIso: String? = null,
  val depthLevel: Int = 1,
  val sortOrder: Int = 0,
)

data class TaskDependencyItem(
  val id: String,
  val predecessorTaskId: String,
  val successorTaskId: String,
  val dependencyType: TaskDependencyType = TaskDependencyType.FS,
  val lagDays: Int = 0,
)

data class TaskAssigneeItem(
  val id: String,
  val taskId: String,
  val personId: String,
  val assigneeLabel: String,
  val roleType: TaskAssigneeRole = TaskAssigneeRole.EXECUTOR,
  val projectRoleTitle: String = "",
)

data class TaskChecklistItem(
  val id: String,
  val taskId: String,
  val title: String,
  val isChecked: Boolean = false,
  val weight: Double = 1.0,
  val sortOrder: Int = 0,
)

data class TaskTimeEntryItem(
  val id: String,
  val taskId: String,
  val personId: String? = null,
  val workerLabel: String = "",
  val workDateIso: String,
  val durationMinutes: Int,
  val note: String = "",
  val createdAtMs: Long = 0L,
)

data class ProjectDetailBundle(
  val project: ProjectItem,
  val members: List<ProjectMemberItem>,
  val roles: List<ProjectRoleItem> = emptyList(),
  val phases: List<PhaseItem>,
  val workPackages: List<WorkPackageItem>,
  val tasks: List<TaskItem>,
  val dependencies: List<TaskDependencyItem>,
  val assigneesByTaskId: Map<String, List<TaskAssigneeItem>>,
  val subtasksByTaskId: Map<String, List<SubtaskItem>>,
  val assignedAssets: List<AssetItem> = emptyList(),
  val relatedDocuments: List<DocumentItem> = emptyList(),
  val relatedMeetings: List<MeetingItem> = emptyList(),
)

data class TaskDetailBundle(
  val task: TaskItem,
  val subtasks: List<SubtaskItem>,
  val dependenciesAsSuccessor: List<TaskDependencyItem>,
  val dependenciesAsPredecessor: List<TaskDependencyItem>,
  val assignees: List<TaskAssigneeItem>,
  val checklists: List<TaskChecklistItem>,
  val timeEntries: List<TaskTimeEntryItem>,
  val relatedAssets: List<AssetItem> = emptyList(),
)

data class PersonWorkloadSummary(
  val personName: String,
  val accountableCount: Int,
  val executorCount: Int,
  val completedCount: Int,
  val overdueCount: Int,
  val totalEstimatedMinutes: Int,
  val totalActualMinutes: Int,
  val allocationPercent: Int,
)
