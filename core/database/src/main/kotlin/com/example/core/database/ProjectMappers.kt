package com.example.core.database

import com.example.core.database.company.PhaseEntity
import com.example.core.database.company.ProjectEntity
import com.example.core.database.company.ProjectMemberEntity
import com.example.core.database.company.ProjectRoleEntity
import com.example.core.database.company.SubtaskEntity
import com.example.core.database.company.TaskAssigneeEntity
import com.example.core.database.company.TaskChecklistEntity
import com.example.core.database.company.TaskDependencyEntity
import com.example.core.database.company.TaskEntity
import com.example.core.database.company.TaskTimeEntryEntity
import com.example.core.database.company.WorkPackageEntity
import com.example.core.model.PhaseItem
import com.example.core.model.ProgressCalculationMode
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectPriority
import com.example.core.model.ProjectRoleItem
import com.example.core.model.ProjectStatus
import com.example.core.model.SubtaskItem
import com.example.core.model.TaskAssigneeItem
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskChecklistItem
import com.example.core.model.TaskDependencyItem
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskItem
import com.example.core.model.TaskTimeEntryItem
import com.example.core.model.WorkPackageItem

internal fun ProjectEntity.toDomain(): ProjectItem = ProjectItem(
  id = id,
  code = code,
  name = name,
  description = description,
  managerPersonId = managerPersonId,
  managerLabel = managerLabel,
  calendarId = calendarId,
  startDateIso = startDateIso,
  plannedEndDateIso = plannedEndDateIso,
  actualEndDateIso = actualEndDateIso,
  priority = runCatching { ProjectPriority.valueOf(priority) }.getOrDefault(ProjectPriority.MEDIUM),
  status = runCatching { ProjectStatus.valueOf(status) }.getOrDefault(ProjectStatus.ACTIVE),
  progressPercent = progressPercent,
  progressMode = runCatching { ProgressCalculationMode.valueOf(progressMode) }
    .getOrDefault(ProgressCalculationMode.WEIGHTED_AUTO),
  isTemplate = isTemplate,
  createdAtMs = createdAt,
  updatedAtMs = updatedAt,
)

internal fun ProjectMemberEntity.toDomain(): ProjectMemberItem = ProjectMemberItem(
  id = id,
  projectId = projectId,
  personId = personId,
  memberLabel = memberLabel,
  roleTitle = roleTitle,
  allocationPercent = allocationPercent,
  joinedDateIso = joinedDateIso,
)

internal fun ProjectRoleEntity.toDomain(): ProjectRoleItem = ProjectRoleItem(
  id = id,
  projectId = projectId,
  title = title,
  createdAtMs = createdAt,
)

internal fun PhaseEntity.toDomain(): PhaseItem = PhaseItem(
  id = id,
  projectId = projectId,
  title = title,
  description = description,
  ownerPersonId = ownerPersonId,
  ownerLabel = ownerLabel,
  startDateIso = startDateIso,
  endDateIso = endDateIso,
  status = runCatching { ProjectStatus.valueOf(status) }.getOrDefault(ProjectStatus.ACTIVE),
  progressPercent = progressPercent,
  weight = weight,
  sortOrder = sortOrder,
  predecessorPhaseId = predecessorPhaseId,
)

internal fun WorkPackageEntity.toDomain(): WorkPackageItem = WorkPackageItem(
  id = id,
  projectId = projectId,
  phaseId = phaseId,
  title = title,
  description = description,
  ownerPersonId = ownerPersonId,
  ownerLabel = ownerLabel,
  startDateIso = startDateIso,
  dueDateIso = dueDateIso,
  priority = runCatching { ProjectPriority.valueOf(priority) }.getOrDefault(ProjectPriority.MEDIUM),
  status = runCatching { ProjectStatus.valueOf(status) }.getOrDefault(ProjectStatus.ACTIVE),
  weight = weight,
  progressPercent = progressPercent,
)

internal fun TaskEntity.toDomain(): TaskItem = TaskItem(
  id = id,
  taskCode = taskCode,
  projectId = projectId,
  phaseId = phaseId,
  workPackageId = workPackageId,
  title = title,
  description = description,
  accountablePersonId = accountablePersonId,
  accountableLabel = accountableLabel,
  reviewerPersonId = reviewerPersonId,
  reviewerLabel = reviewerLabel,
  startDateIso = startDateIso,
  dueDateIso = dueDateIso,
  actualEndDateIso = actualEndDateIso,
  priority = runCatching { ProjectPriority.valueOf(priority) }.getOrDefault(ProjectPriority.MEDIUM),
  statusId = statusId,
  progressPercent = progressPercent,
  weight = weight,
  estimatedMinutes = estimatedMinutes,
  actualMinutes = actualMinutes,
  blockersText = blockersText,
  expectedOutput = expectedOutput,
  deliveredOutput = deliveredOutput,
  isApproved = isApproved,
  approvedAtMs = approvedAt,
  isTemplate = isTemplate,
  createdAtMs = createdAt,
  updatedAtMs = updatedAt,
)

internal fun SubtaskEntity.toDomain(): SubtaskItem = SubtaskItem(
  id = id,
  taskId = taskId,
  parentSubtaskId = parentSubtaskId,
  title = title,
  description = description,
  assigneePersonId = assigneePersonId,
  assigneeLabel = assigneeLabel,
  statusCode = statusCode,
  weight = weight,
  progressPercent = progressPercent,
  dueDateIso = dueDateIso,
  depthLevel = depthLevel,
  sortOrder = sortOrder,
)

internal fun TaskDependencyEntity.toDomain(): TaskDependencyItem = TaskDependencyItem(
  id = id,
  predecessorTaskId = predecessorTaskId,
  successorTaskId = successorTaskId,
  dependencyType = runCatching { TaskDependencyType.valueOf(dependencyType) }
    .getOrDefault(TaskDependencyType.FS),
  lagDays = lagDays,
)

internal fun TaskAssigneeEntity.toDomain(): TaskAssigneeItem = TaskAssigneeItem(
  id = id,
  taskId = taskId,
  personId = personId,
  assigneeLabel = assigneeLabel,
  roleType = runCatching { TaskAssigneeRole.valueOf(roleType) }
    .getOrDefault(TaskAssigneeRole.EXECUTOR),
  projectRoleTitle = projectRoleTitle,
)

internal fun TaskChecklistEntity.toDomain(): TaskChecklistItem = TaskChecklistItem(
  id = id,
  taskId = taskId,
  title = title,
  isChecked = isChecked,
  weight = weight,
  sortOrder = sortOrder,
)

internal fun TaskTimeEntryEntity.toDomain(): TaskTimeEntryItem = TaskTimeEntryItem(
  id = id,
  taskId = taskId,
  personId = personId,
  workerLabel = workerLabel,
  workDateIso = workDateIso,
  durationMinutes = durationMinutes,
  note = note,
  createdAtMs = createdAt,
)
