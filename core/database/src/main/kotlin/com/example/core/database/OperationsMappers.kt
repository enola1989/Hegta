package com.example.core.database

import com.example.core.common.WeightedProgressCalculator
import com.example.core.database.company.CompanyDatabase
import com.example.core.database.company.CorrectiveActionEntity
import com.example.core.database.company.IssueEntity
import com.example.core.database.company.KpiEntity
import com.example.core.database.company.KpiRecordEntity
import com.example.core.database.company.ObjectiveEntity
import com.example.core.database.company.RiskEntity
import com.example.core.model.CorrectiveActionItem
import com.example.core.model.CorrectiveActionStatus
import com.example.core.model.IssueItem
import com.example.core.model.IssueSeverity
import com.example.core.model.IssueStatus
import com.example.core.model.KpiDirection
import com.example.core.model.KpiItem
import com.example.core.model.KpiRecordItem
import com.example.core.model.MeasurementPeriod
import com.example.core.model.ObjectiveItem
import com.example.core.model.ObjectiveScope
import com.example.core.model.ObjectiveStatus
import com.example.core.model.ProjectPriority
import com.example.core.model.RiskItem
import com.example.core.model.RiskLevel
import com.example.core.model.RiskStatus
import kotlin.math.abs

fun computeRiskLevel(probabilityScore: Int, impactScore: Int): RiskLevel {
  val score = probabilityScore.coerceIn(1, 5) * impactScore.coerceIn(1, 5)
  return when {
    score >= 16 -> RiskLevel.CRITICAL
    score >= 10 -> RiskLevel.HIGH
    score >= 5 -> RiskLevel.MEDIUM
    else -> RiskLevel.LOW
  }
}

fun computeKpiAttainmentPercent(
  direction: KpiDirection,
  targetValue: Double,
  currentValue: Double,
): Double {
  return when (direction) {
    KpiDirection.HIGHER_BETTER -> {
      if (targetValue <= 0.0) {
        if (currentValue > 0.0) 100.0 else 0.0
      } else {
        ((currentValue / targetValue) * 100.0).coerceIn(0.0, 100.0)
      }
    }
    KpiDirection.LOWER_BETTER -> {
      if (targetValue <= 0.0) {
        if (currentValue <= 0.0) 100.0 else 0.0
      } else if (currentValue <= targetValue) {
        100.0
      } else {
        val ratio = (targetValue / currentValue).coerceIn(0.0, 1.0)
        (ratio * 100.0).coerceIn(0.0, 100.0)
      }
    }
    KpiDirection.TARGET_EXACT -> {
      if (targetValue == 0.0) {
        if (currentValue == 0.0) 100.0 else 0.0
      } else {
        val diffRatio = abs(currentValue - targetValue) / abs(targetValue)
        ((1.0 - diffRatio) * 100.0).coerceIn(0.0, 100.0)
      }
    }
  }
}

fun ObjectiveEntity.toDomain(
  resolvedProjectName: String? = null,
  kpiCount: Int = 0,
): ObjectiveItem = ObjectiveItem(
  id = id,
  scope = runCatching { ObjectiveScope.valueOf(scope) }.getOrDefault(ObjectiveScope.COMPANY),
  projectId = projectId,
  projectName = resolvedProjectName ?: projectLabel,
  title = title,
  description = description,
  ownerPersonId = ownerPersonId,
  ownerLabel = ownerLabel,
  startDateIso = startDateIso,
  dueDateIso = dueDateIso,
  priority = runCatching { ProjectPriority.valueOf(priority) }.getOrDefault(ProjectPriority.MEDIUM),
  status = runCatching { ObjectiveStatus.valueOf(status) }.getOrDefault(ObjectiveStatus.ACTIVE),
  progressPercent = progressPercent,
  kpiCount = kpiCount,
)

fun KpiEntity.toDomain(): KpiItem = KpiItem(
  id = id,
  objectiveId = objectiveId,
  name = name,
  definition = definition,
  unit = unit,
  targetValue = targetValue,
  currentValue = currentValue,
  attainmentPercent = attainmentPercent,
  direction = runCatching { KpiDirection.valueOf(direction) }.getOrDefault(KpiDirection.HIGHER_BETTER),
  measurementPeriod = runCatching { MeasurementPeriod.valueOf(measurementPeriod) }
    .getOrDefault(MeasurementPeriod.MONTHLY),
  calculationMethod = calculationMethod,
  ownerPersonId = ownerPersonId,
  ownerLabel = ownerLabel,
)

fun KpiRecordEntity.toDomain(): KpiRecordItem = KpiRecordItem(
  id = id,
  kpiId = kpiId,
  recordedDateIso = recordedDateIso,
  periodLabel = periodLabel,
  actualValue = actualValue,
  note = note,
  createdAtMs = createdAt,
)

fun RiskEntity.toDomain(
  resolvedProjectName: String? = null,
  convertedTaskCode: String? = null,
  convertedTaskTitle: String? = null,
): RiskItem = RiskItem(
  id = id,
  projectId = projectId,
  projectName = resolvedProjectName ?: projectLabel,
  title = title,
  description = description,
  probabilityScore = probabilityScore,
  impactScore = impactScore,
  riskLevel = runCatching { RiskLevel.valueOf(riskLevel) }
    .getOrDefault(computeRiskLevel(probabilityScore, impactScore)),
  ownerPersonId = ownerPersonId,
  ownerLabel = ownerLabel,
  mitigationPlan = mitigationPlan,
  responsePlan = responsePlan,
  status = runCatching { RiskStatus.valueOf(status) }.getOrDefault(RiskStatus.IDENTIFIED),
  identifiedDateIso = identifiedDateIso,
  reviewDateIso = reviewDateIso,
  convertedTaskId = convertedTaskId,
  convertedTaskCode = convertedTaskCode,
  convertedTaskTitle = convertedTaskTitle,
)

fun IssueEntity.toDomain(
  resolvedProjectName: String? = null,
  convertedTaskCode: String? = null,
  convertedTaskTitle: String? = null,
): IssueItem = IssueItem(
  id = id,
  projectId = projectId,
  projectName = resolvedProjectName ?: projectLabel,
  title = title,
  description = description,
  reportedDateIso = reportedDateIso,
  ownerPersonId = ownerPersonId,
  ownerLabel = ownerLabel,
  severity = runCatching { IssueSeverity.valueOf(severity) }.getOrDefault(IssueSeverity.MEDIUM),
  dueDateIso = dueDateIso,
  status = runCatching { IssueStatus.valueOf(status) }.getOrDefault(IssueStatus.OPEN),
  convertedTaskId = convertedTaskId,
  convertedTaskCode = convertedTaskCode,
  convertedTaskTitle = convertedTaskTitle,
)

fun CorrectiveActionEntity.toDomain(): CorrectiveActionItem = CorrectiveActionItem(
  id = id,
  issueId = issueId,
  riskId = riskId,
  title = title,
  description = description,
  responsiblePersonId = responsiblePersonId,
  responsibleLabel = responsibleLabel,
  dueDateIso = dueDateIso,
  completedDateIso = completedDateIso,
  status = runCatching { CorrectiveActionStatus.valueOf(status) }
    .getOrDefault(CorrectiveActionStatus.OPEN),
)

internal suspend fun recalculateCompanyProjectHierarchy(
  db: CompanyDatabase,
  projectId: String,
  now: Long,
) {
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
