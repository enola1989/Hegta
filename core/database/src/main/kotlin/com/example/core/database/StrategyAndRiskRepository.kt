package com.example.core.database

import androidx.room.withTransaction
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.common.UuidGenerator
import com.example.core.database.company.ActivityLogEntity
import com.example.core.database.company.CompanyDatabase
import com.example.core.database.company.CorrectiveActionEntity
import com.example.core.database.company.IssueEntity
import com.example.core.database.company.KpiEntity
import com.example.core.database.company.KpiRecordEntity
import com.example.core.database.company.ObjectiveEntity
import com.example.core.database.company.RiskEntity
import com.example.core.database.company.TaskAssigneeEntity
import com.example.core.database.company.TaskEntity
import com.example.core.model.CorrectiveActionItem
import com.example.core.model.CorrectiveActionStatus
import com.example.core.model.IssueItem
import com.example.core.model.IssueSeverity
import com.example.core.model.IssueStatus
import com.example.core.model.KpiDirection
import com.example.core.model.MeasurementPeriod
import com.example.core.model.ObjectiveDetailBundle
import com.example.core.model.ObjectiveItem
import com.example.core.model.ObjectiveScope
import com.example.core.model.ObjectiveStatus
import com.example.core.model.ProjectPriority
import com.example.core.model.RiskItem
import com.example.core.model.RiskLevel
import com.example.core.model.RiskStatus
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskStatusCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class SaveObjectiveInput(
  val id: String? = null,
  val scope: ObjectiveScope = ObjectiveScope.COMPANY,
  val projectId: String? = null,
  val title: String,
  val description: String = "",
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
  val startDateIso: String,
  val dueDateIso: String,
  val priority: ProjectPriority = ProjectPriority.MEDIUM,
  val status: ObjectiveStatus = ObjectiveStatus.ACTIVE,
)

data class SaveKpiInput(
  val id: String? = null,
  val objectiveId: String,
  val name: String,
  val definition: String = "",
  val unit: String = "%",
  val targetValue: Double,
  val currentValue: Double = 0.0,
  val direction: KpiDirection = KpiDirection.HIGHER_BETTER,
  val measurementPeriod: MeasurementPeriod = MeasurementPeriod.MONTHLY,
  val calculationMethod: String = "",
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
)

data class SaveKpiRecordInput(
  val kpiId: String,
  val recordedDateIso: String,
  val periodLabel: String = "",
  val actualValue: Double,
  val note: String = "",
)

data class SaveRiskInput(
  val id: String? = null,
  val projectId: String? = null,
  val title: String,
  val description: String = "",
  val probabilityScore: Int = 3,
  val impactScore: Int = 3,
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
  val mitigationPlan: String = "",
  val responsePlan: String = "",
  val status: RiskStatus = RiskStatus.IDENTIFIED,
  val identifiedDateIso: String,
  val reviewDateIso: String? = null,
)

data class SaveIssueInput(
  val id: String? = null,
  val projectId: String? = null,
  val title: String,
  val description: String = "",
  val reportedDateIso: String,
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
  val severity: IssueSeverity = IssueSeverity.MEDIUM,
  val dueDateIso: String? = null,
  val status: IssueStatus = IssueStatus.OPEN,
)

data class SaveCorrectiveActionInput(
  val id: String? = null,
  val issueId: String? = null,
  val riskId: String? = null,
  val title: String,
  val description: String = "",
  val responsiblePersonId: String? = null,
  val responsibleLabel: String = "",
  val dueDateIso: String? = null,
  val completedDateIso: String? = null,
  val status: CorrectiveActionStatus = CorrectiveActionStatus.OPEN,
)

class StrategyAndRiskRepository(
  private val sessionManager: CompanySessionManager,
  private val dispatchers: DispatcherProvider,
) {

  // region Objectives & KPIs

  fun observeObjectives(companyId: String): Flow<List<ObjectiveItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.objectiveDao().observeAll(),
      db.kpiDao().observeAll(),
      db.projectDao().observeAll(),
    ) { objectives, kpis, projects ->
      val projectMap = projects.associate { it.id to it.name }
      val kpiCounts = kpis.groupingBy { it.objectiveId }.eachCount()
      objectives.map { obj ->
        obj.toDomain(
          resolvedProjectName = obj.projectId?.let { projectMap[it] },
          kpiCount = kpiCounts[obj.id] ?: 0,
        )
      }
    }
  }

  fun observeObjectiveDetail(companyId: String, objectiveId: String): Flow<ObjectiveDetailBundle?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.objectiveDao().observeById(objectiveId),
      db.kpiDao().observeByObjective(objectiveId),
      db.kpiRecordDao().observeAll(),
      db.projectDao().observeAll(),
    ) { objEntity, kpis, allRecords, projects ->
      if (objEntity == null) return@combine null
      val projectMap = projects.associate { it.id to it.name }
      val kpiIds = kpis.map { it.id }.toSet()
      val recordsByKpi = allRecords
        .filter { it.kpiId in kpiIds }
        .groupBy { it.kpiId }
        .mapValues { (_, list) -> list.sortedBy { it.recordedDateIso }.map { it.toDomain() } }

      ObjectiveDetailBundle(
        objective = objEntity.toDomain(
          resolvedProjectName = objEntity.projectId?.let { projectMap[it] },
          kpiCount = kpis.size,
        ),
        kpis = kpis.map { it.toDomain() },
        recordsByKpiId = recordsByKpi,
      )
    }
  }

  suspend fun saveObjective(companyId: String, input: SaveObjectiveInput): AppResult<String> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان هدف الزامی است")
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        val targetId = input.id ?: UuidGenerator.newId()
        val resolvedProjectName = input.projectId?.let { db.projectDao().getById(it)?.name }.orEmpty()
        val resolvedOwner = input.ownerPersonId?.let { db.personDao().getById(it)?.fullName }
          ?: input.ownerLabel.trim()
        val startIso = input.startDateIso.ifBlank { LocalDate.now().toString() }
        val dueIso = input.dueDateIso.ifBlank { LocalDate.now().plusMonths(3).toString() }

        db.withTransaction {
          if (input.id == null) {
            db.objectiveDao().insert(
              ObjectiveEntity(
                id = targetId,
                scope = input.scope.name,
                projectId = if (input.scope == ObjectiveScope.PROJECT) input.projectId else null,
                projectLabel = if (input.scope == ObjectiveScope.PROJECT) resolvedProjectName else "",
                title = cleanTitle,
                description = input.description.trim(),
                ownerPersonId = input.ownerPersonId,
                ownerLabel = resolvedOwner,
                startDateIso = startIso,
                dueDateIso = dueIso,
                priority = input.priority.name,
                status = input.status.name,
                progressPercent = 0.0,
                createdAt = now,
                updatedAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "OBJECTIVE",
                entityId = targetId,
                action = "CREATE",
                summary = "ایجاد هدف سازمانی «$cleanTitle»",
                occurredAtMs = now,
              ),
            )
          } else {
            val existing = db.objectiveDao().getById(input.id)
              ?: throw IllegalStateException("هدف یافت نشد")
            db.objectiveDao().update(
              existing.copy(
                scope = input.scope.name,
                projectId = if (input.scope == ObjectiveScope.PROJECT) input.projectId else null,
                projectLabel = if (input.scope == ObjectiveScope.PROJECT) resolvedProjectName else "",
                title = cleanTitle,
                description = input.description.trim(),
                ownerPersonId = input.ownerPersonId,
                ownerLabel = resolvedOwner,
                startDateIso = startIso,
                dueDateIso = dueIso,
                priority = input.priority.name,
                status = input.status.name,
                updatedAt = now,
              ),
            )
          }
        }
        AppResult.Success(targetId)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره هدف", e)
      }
    }

  suspend fun deleteObjective(companyId: String, objectiveId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.objectiveDao().softDelete(objectiveId, System.currentTimeMillis())
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف هدف", e)
      }
    }

  suspend fun saveKpi(companyId: String, input: SaveKpiInput): AppResult<String> =
    withContext(dispatchers.io) {
      try {
        val cleanName = input.name.trim()
        if (cleanName.isBlank()) return@withContext AppResult.Error("نام شاخص کلیدی (KPI) الزامی است")
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        val targetId = input.id ?: UuidGenerator.newId()
        val resolvedOwner = input.ownerPersonId?.let { db.personDao().getById(it)?.fullName }
          ?: input.ownerLabel.trim()
        val attainment = computeKpiAttainmentPercent(input.direction, input.targetValue, input.currentValue)

        db.withTransaction {
          if (input.id == null) {
            db.kpiDao().insert(
              KpiEntity(
                id = targetId,
                objectiveId = input.objectiveId,
                name = cleanName,
                definition = input.definition.trim(),
                unit = input.unit.ifBlank { "%" },
                targetValue = input.targetValue,
                currentValue = input.currentValue,
                attainmentPercent = attainment,
                direction = input.direction.name,
                measurementPeriod = input.measurementPeriod.name,
                calculationMethod = input.calculationMethod.trim(),
                ownerPersonId = input.ownerPersonId,
                ownerLabel = resolvedOwner,
                createdAt = now,
                updatedAt = now,
              ),
            )
          } else {
            val existing = db.kpiDao().getById(input.id)
              ?: throw IllegalStateException("شاخص یافت نشد")
            db.kpiDao().update(
              existing.copy(
                name = cleanName,
                definition = input.definition.trim(),
                unit = input.unit.ifBlank { "%" },
                targetValue = input.targetValue,
                currentValue = input.currentValue,
                attainmentPercent = attainment,
                direction = input.direction.name,
                measurementPeriod = input.measurementPeriod.name,
                calculationMethod = input.calculationMethod.trim(),
                ownerPersonId = input.ownerPersonId,
                ownerLabel = resolvedOwner,
                updatedAt = now,
              ),
            )
          }
          recalculateObjectiveProgressLocked(db, input.objectiveId, now)
        }
        AppResult.Success(targetId)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره شاخص کلیدی", e)
      }
    }

  suspend fun deleteKpi(companyId: String, kpiId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          val kpi = db.kpiDao().getById(kpiId)
          db.kpiDao().softDelete(kpiId, now)
          if (kpi != null) {
            recalculateObjectiveProgressLocked(db, kpi.objectiveId, now)
          }
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف شاخص", e)
      }
    }

  suspend fun addKpiRecord(companyId: String, input: SaveKpiRecordInput): AppResult<String> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        val recordId = UuidGenerator.newId()
        val dateIso = input.recordedDateIso.ifBlank { LocalDate.now().toString() }

        db.withTransaction {
          val kpi = db.kpiDao().getById(input.kpiId)
            ?: throw IllegalStateException("شاخص مرتبط یافت نشد")
          db.kpiRecordDao().insert(
            KpiRecordEntity(
              id = recordId,
              kpiId = input.kpiId,
              recordedDateIso = dateIso,
              periodLabel = input.periodLabel.ifBlank { dateIso },
              actualValue = input.actualValue,
              note = input.note.trim(),
              createdAt = now,
            ),
          )
          val records = db.kpiRecordDao().getByKpi(input.kpiId)
          val latestValue = records.maxWithOrNull(
            compareBy<KpiRecordEntity> { it.recordedDateIso }.thenBy { it.createdAt },
          )?.actualValue ?: input.actualValue

          val direction = runCatching { KpiDirection.valueOf(kpi.direction) }
            .getOrDefault(KpiDirection.HIGHER_BETTER)
          val attainment = computeKpiAttainmentPercent(direction, kpi.targetValue, latestValue)

          db.kpiDao().update(
            kpi.copy(
              currentValue = latestValue,
              attainmentPercent = attainment,
              updatedAt = now,
            ),
          )
          recalculateObjectiveProgressLocked(db, kpi.objectiveId, now)

          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "KPI_RECORD",
              entityId = recordId,
              action = "RECORD",
              summary = "ثبت مقدار جدید (${input.actualValue} ${kpi.unit}) برای شاخص «${kpi.name}»",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(recordId)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ثبت مقدار شاخص", e)
      }
    }

  suspend fun deleteKpiRecord(companyId: String, recordId: String, kpiId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.kpiRecordDao().deleteById(recordId)
          val kpi = db.kpiDao().getById(kpiId) ?: return@withTransaction
          val records = db.kpiRecordDao().getByKpi(kpiId)
          val latestValue = records.maxWithOrNull(
            compareBy<KpiRecordEntity> { it.recordedDateIso }.thenBy { it.createdAt },
          )?.actualValue ?: 0.0
          val direction = runCatching { KpiDirection.valueOf(kpi.direction) }
            .getOrDefault(KpiDirection.HIGHER_BETTER)
          val attainment = computeKpiAttainmentPercent(direction, kpi.targetValue, latestValue)
          db.kpiDao().update(
            kpi.copy(
              currentValue = latestValue,
              attainmentPercent = attainment,
              updatedAt = now,
            ),
          )
          recalculateObjectiveProgressLocked(db, kpi.objectiveId, now)
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف رکورد شاخص", e)
      }
    }

  private suspend fun recalculateObjectiveProgressLocked(
    db: CompanyDatabase,
    objectiveId: String,
    now: Long,
  ) {
    val objective = db.objectiveDao().getById(objectiveId) ?: return
    val kpis = db.kpiDao().getByObjective(objectiveId)
    val avgProgress = if (kpis.isEmpty()) 0.0 else kpis.map { it.attainmentPercent }.average()
    db.objectiveDao().update(
      objective.copy(
        progressPercent = avgProgress.coerceIn(0.0, 100.0),
        updatedAt = now,
      ),
    )
  }

  // endregion

  // region Risks, Issues & Corrective Actions

  fun observeRisks(companyId: String): Flow<List<RiskItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.riskDao().observeAll(),
      db.projectDao().observeAll(),
      db.taskDao().observeAll(),
    ) { risks, projects, tasks ->
      val projectMap = projects.associate { it.id to it.name }
      val taskMap = tasks.associateBy { it.id }
      risks.map { r ->
        val task = r.convertedTaskId?.let { taskMap[it] }
        r.toDomain(
          resolvedProjectName = r.projectId?.let { projectMap[it] },
          convertedTaskCode = task?.taskCode,
          convertedTaskTitle = task?.title,
        )
      }
    }
  }

  suspend fun saveRisk(companyId: String, input: SaveRiskInput): AppResult<String> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان ریسک الزامی است")
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        val targetId = input.id ?: UuidGenerator.newId()
        val p = input.probabilityScore.coerceIn(1, 5)
        val i = input.impactScore.coerceIn(1, 5)
        val level = computeRiskLevel(p, i)
        val resolvedProjectName = input.projectId?.let { db.projectDao().getById(it)?.name }.orEmpty()
        val resolvedOwner = input.ownerPersonId?.let { db.personDao().getById(it)?.fullName }
          ?: input.ownerLabel.trim()
        val identifiedIso = input.identifiedDateIso.ifBlank { LocalDate.now().toString() }

        db.withTransaction {
          if (input.id == null) {
            db.riskDao().insert(
              RiskEntity(
                id = targetId,
                projectId = input.projectId,
                projectLabel = resolvedProjectName,
                title = cleanTitle,
                description = input.description.trim(),
                probabilityScore = p,
                impactScore = i,
                riskLevel = level.name,
                ownerPersonId = input.ownerPersonId,
                ownerLabel = resolvedOwner,
                mitigationPlan = input.mitigationPlan.trim(),
                responsePlan = input.responsePlan.trim(),
                status = input.status.name,
                identifiedDateIso = identifiedIso,
                reviewDateIso = input.reviewDateIso?.takeIf { it.isNotBlank() },
                createdAt = now,
                updatedAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "RISK",
                entityId = targetId,
                action = "CREATE",
                summary = "ثبت ریسک «$cleanTitle» (${level.persianLabel})",
                occurredAtMs = now,
              ),
            )
          } else {
            val existing = db.riskDao().getById(input.id)
              ?: throw IllegalStateException("ریسک یافت نشد")
            db.riskDao().update(
              existing.copy(
                projectId = input.projectId,
                projectLabel = resolvedProjectName,
                title = cleanTitle,
                description = input.description.trim(),
                probabilityScore = p,
                impactScore = i,
                riskLevel = level.name,
                ownerPersonId = input.ownerPersonId,
                ownerLabel = resolvedOwner,
                mitigationPlan = input.mitigationPlan.trim(),
                responsePlan = input.responsePlan.trim(),
                status = input.status.name,
                identifiedDateIso = identifiedIso,
                reviewDateIso = input.reviewDateIso?.takeIf { it.isNotBlank() },
                updatedAt = now,
              ),
            )
          }
        }
        AppResult.Success(targetId)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره ریسک", e)
      }
    }

  suspend fun deleteRisk(companyId: String, riskId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.riskDao().softDelete(riskId, System.currentTimeMillis())
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف ریسک", e)
      }
    }

  fun observeIssues(companyId: String): Flow<List<IssueItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.issueDao().observeAll(),
      db.projectDao().observeAll(),
      db.taskDao().observeAll(),
    ) { issues, projects, tasks ->
      val projectMap = projects.associate { it.id to it.name }
      val taskMap = tasks.associateBy { it.id }
      issues.map { issue ->
        val task = issue.convertedTaskId?.let { taskMap[it] }
        issue.toDomain(
          resolvedProjectName = issue.projectId?.let { projectMap[it] },
          convertedTaskCode = task?.taskCode,
          convertedTaskTitle = task?.title,
        )
      }
    }
  }

  suspend fun saveIssue(companyId: String, input: SaveIssueInput): AppResult<String> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان مشکل الزامی است")
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        val targetId = input.id ?: UuidGenerator.newId()
        val resolvedProjectName = input.projectId?.let { db.projectDao().getById(it)?.name }.orEmpty()
        val resolvedOwner = input.ownerPersonId?.let { db.personDao().getById(it)?.fullName }
          ?: input.ownerLabel.trim()
        val reportedIso = input.reportedDateIso.ifBlank { LocalDate.now().toString() }

        db.withTransaction {
          if (input.id == null) {
            db.issueDao().insert(
              IssueEntity(
                id = targetId,
                projectId = input.projectId,
                projectLabel = resolvedProjectName,
                title = cleanTitle,
                description = input.description.trim(),
                reportedDateIso = reportedIso,
                ownerPersonId = input.ownerPersonId,
                ownerLabel = resolvedOwner,
                severity = input.severity.name,
                dueDateIso = input.dueDateIso?.takeIf { it.isNotBlank() },
                status = input.status.name,
                createdAt = now,
                updatedAt = now,
              ),
            )
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "ISSUE",
                entityId = targetId,
                action = "CREATE",
                summary = "ثبت مشکل «$cleanTitle»",
                occurredAtMs = now,
              ),
            )
          } else {
            val existing = db.issueDao().getById(input.id)
              ?: throw IllegalStateException("مشکل یافت نشد")
            db.issueDao().update(
              existing.copy(
                projectId = input.projectId,
                projectLabel = resolvedProjectName,
                title = cleanTitle,
                description = input.description.trim(),
                reportedDateIso = reportedIso,
                ownerPersonId = input.ownerPersonId,
                ownerLabel = resolvedOwner,
                severity = input.severity.name,
                dueDateIso = input.dueDateIso?.takeIf { it.isNotBlank() },
                status = input.status.name,
                updatedAt = now,
              ),
            )
          }
        }
        AppResult.Success(targetId)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره مشکل", e)
      }
    }

  suspend fun deleteIssue(companyId: String, issueId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.issueDao().softDelete(issueId, System.currentTimeMillis())
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف مشکل", e)
      }
    }

  fun observeAllCorrectiveActions(companyId: String): Flow<List<CorrectiveActionItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.correctiveActionDao().observeAll().map { list ->
      list.map { it.toDomain() }
    }
  }

  suspend fun saveCorrectiveAction(
    companyId: String,
    input: SaveCorrectiveActionInput,
  ): AppResult<String> = withContext(dispatchers.io) {
    try {
      val cleanTitle = input.title.trim()
      if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان اقدام اصلاحی الزامی است")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      val targetId = input.id ?: UuidGenerator.newId()
      val resolvedResponsible = input.responsiblePersonId?.let { db.personDao().getById(it)?.fullName }
        ?: input.responsibleLabel.trim()

      db.withTransaction {
        if (input.id == null) {
          db.correctiveActionDao().insert(
            CorrectiveActionEntity(
              id = targetId,
              issueId = input.issueId,
              riskId = input.riskId,
              title = cleanTitle,
              description = input.description.trim(),
              responsiblePersonId = input.responsiblePersonId,
              responsibleLabel = resolvedResponsible,
              dueDateIso = input.dueDateIso?.takeIf { it.isNotBlank() },
              completedDateIso = if (input.status == CorrectiveActionStatus.DONE) {
                input.completedDateIso?.ifBlank { LocalDate.now().toString() } ?: LocalDate.now().toString()
              } else {
                input.completedDateIso
              },
              status = input.status.name,
              createdAt = now,
              updatedAt = now,
            ),
          )
        } else {
          val existing = db.correctiveActionDao().getById(input.id)
            ?: throw IllegalStateException("اقدام اصلاحی یافت نشد")
          db.correctiveActionDao().update(
            existing.copy(
              title = cleanTitle,
              description = input.description.trim(),
              responsiblePersonId = input.responsiblePersonId,
              responsibleLabel = resolvedResponsible,
              dueDateIso = input.dueDateIso?.takeIf { it.isNotBlank() },
              completedDateIso = if (input.status == CorrectiveActionStatus.DONE && existing.completedDateIso.isNullOrBlank()) {
                LocalDate.now().toString()
              } else {
                input.completedDateIso
              },
              status = input.status.name,
              updatedAt = now,
            ),
          )
        }
      }
      AppResult.Success(targetId)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ذخیره اقدام اصلاحی", e)
    }
  }

  suspend fun deleteCorrectiveAction(companyId: String, actionId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.correctiveActionDao().deleteById(actionId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف اقدام اصلاحی", e)
      }
    }

  /**
   * Atomically converts a Risk mitigation action into a Project Task and links [RiskEntity.convertedTaskId].
   */
  suspend fun convertRiskToTask(
    companyId: String,
    riskId: String,
    overrideProjectId: String? = null,
    overrideDueDateIso: String? = null,
  ): AppResult<String> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val risk = db.riskDao().getById(riskId)
        ?: return@withContext AppResult.Error("ریسک یافت نشد")
      if (risk.convertedTaskId != null) {
        val existingTask = db.taskDao().getById(risk.convertedTaskId)
        if (existingTask != null) {
          return@withContext AppResult.Error("این ریسک قبلاً به وظیفه (${existingTask.taskCode}) تبدیل شده است")
        }
      }
      val targetProjectId = overrideProjectId ?: risk.projectId
        ?: return@withContext AppResult.Error("برای تبدیل به وظیفه، ابتدا پروژه مرتبط را انتخاب کنید")
      val project = db.projectDao().getById(targetProjectId)
        ?: return@withContext AppResult.Error("پروژه انتخاب‌شده یافت نشد")

      val now = System.currentTimeMillis()
      val taskId = UuidGenerator.newId()
      val startIso = risk.identifiedDateIso.ifBlank { LocalDate.now().toString() }
      val dueIso = overrideDueDateIso?.takeIf { it.isNotBlank() }
        ?: risk.reviewDateIso?.takeIf { it.isNotBlank() }
        ?: LocalDate.now().plusDays(7).toString()
      val safeStart = if (startIso <= dueIso) startIso else dueIso
      val priority = when (computeRiskLevel(risk.probabilityScore, risk.impactScore)) {
        RiskLevel.CRITICAL -> ProjectPriority.CRITICAL
        RiskLevel.HIGH -> ProjectPriority.HIGH
        RiskLevel.MEDIUM -> ProjectPriority.MEDIUM
        RiskLevel.LOW -> ProjectPriority.LOW
      }

      db.withTransaction<Unit> {
        val existingCount = db.taskDao().getByProject(targetProjectId).size
        var suffix = existingCount + 1
        var candidateCode = "RSK-$suffix"
        while (db.taskDao().countByCode(candidateCode, "") > 0) {
          suffix += 1
          candidateCode = "RSK-$suffix"
        }

        db.taskDao().insert(
          TaskEntity(
            id = taskId,
            taskCode = candidateCode,
            projectId = project.id,
            title = "کنترل ریسک: ${risk.title}",
            description = buildString {
              if (risk.description.isNotBlank()) appendLine(risk.description)
              if (risk.mitigationPlan.isNotBlank()) appendLine("برنامه پیشگیری: ${risk.mitigationPlan}")
              if (risk.responsePlan.isNotBlank()) append("برنامه واکنش: ${risk.responsePlan}")
            }.trim(),
            accountablePersonId = risk.ownerPersonId,
            accountableLabel = risk.ownerLabel,
            startDateIso = safeStart,
            dueDateIso = dueIso,
            priority = priority.name,
            statusId = TaskStatusCode.NEW.code,
            progressPercent = 0.0,
            weight = 1.0,
            estimatedMinutes = 90,
            actualMinutes = 0,
            expectedOutput = risk.mitigationPlan.ifBlank { risk.title },
            createdAt = now,
            updatedAt = now,
          ),
        )

        if (risk.ownerLabel.isNotBlank()) {
          val personKey = risk.ownerPersonId ?: "person:${risk.ownerLabel.trim().lowercase()}"
          db.taskAssigneeDao().upsert(
            TaskAssigneeEntity(
              id = UuidGenerator.newId(),
              taskId = taskId,
              personId = personKey,
              assigneeLabel = risk.ownerLabel,
              roleType = TaskAssigneeRole.EXECUTOR.name,
              createdAt = now,
            ),
          )
        }

        db.riskDao().update(
          risk.copy(
            projectId = project.id,
            projectLabel = project.name,
            convertedTaskId = taskId,
            status = RiskStatus.MONITORING.name,
            updatedAt = now,
          ),
        )

        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = "RISK",
            entityId = riskId,
            action = "CONVERT_TO_TASK",
            summary = "تبدیل ریسک «${risk.title}» به وظیفه پروژه «${project.name}» ($candidateCode)",
            occurredAtMs = now,
          ),
        )

        recalculateCompanyProjectHierarchy(db, project.id, now)
      }
      AppResult.Success(taskId)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در تبدیل ریسک به وظیفه", e)
    }
  }

  /**
   * Atomically converts an Issue into a Project Task and links [IssueEntity.convertedTaskId].
   */
  suspend fun convertIssueToTask(
    companyId: String,
    issueId: String,
    overrideProjectId: String? = null,
    overrideDueDateIso: String? = null,
  ): AppResult<String> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val issue = db.issueDao().getById(issueId)
        ?: return@withContext AppResult.Error("مشکل یافت نشد")
      if (issue.convertedTaskId != null) {
        val existingTask = db.taskDao().getById(issue.convertedTaskId)
        if (existingTask != null) {
          return@withContext AppResult.Error("این مشکل قبلاً به وظیفه (${existingTask.taskCode}) تبدیل شده است")
        }
      }
      val targetProjectId = overrideProjectId ?: issue.projectId
        ?: return@withContext AppResult.Error("برای تبدیل به وظیفه، ابتدا پروژه مرتبط را انتخاب کنید")
      val project = db.projectDao().getById(targetProjectId)
        ?: return@withContext AppResult.Error("پروژه انتخاب‌شده یافت نشد")

      val now = System.currentTimeMillis()
      val taskId = UuidGenerator.newId()
      val startIso = issue.reportedDateIso.ifBlank { LocalDate.now().toString() }
      val dueIso = overrideDueDateIso?.takeIf { it.isNotBlank() }
        ?: issue.dueDateIso?.takeIf { it.isNotBlank() }
        ?: LocalDate.now().plusDays(5).toString()
      val safeStart = if (startIso <= dueIso) startIso else dueIso
      val severity = runCatching { IssueSeverity.valueOf(issue.severity) }.getOrDefault(IssueSeverity.MEDIUM)
      val priority = when (severity) {
        IssueSeverity.BLOCKER -> ProjectPriority.CRITICAL
        IssueSeverity.HIGH -> ProjectPriority.HIGH
        IssueSeverity.MEDIUM -> ProjectPriority.MEDIUM
        IssueSeverity.LOW -> ProjectPriority.LOW
      }

      db.withTransaction<Unit> {
        val existingCount = db.taskDao().getByProject(targetProjectId).size
        var suffix = existingCount + 1
        var candidateCode = "ISS-$suffix"
        while (db.taskDao().countByCode(candidateCode, "") > 0) {
          suffix += 1
          candidateCode = "ISS-$suffix"
        }

        db.taskDao().insert(
          TaskEntity(
            id = taskId,
            taskCode = candidateCode,
            projectId = project.id,
            title = "رفع مشکل: ${issue.title}",
            description = issue.description,
            accountablePersonId = issue.ownerPersonId,
            accountableLabel = issue.ownerLabel,
            startDateIso = safeStart,
            dueDateIso = dueIso,
            priority = priority.name,
            statusId = TaskStatusCode.NEW.code,
            progressPercent = 0.0,
            weight = 1.0,
            estimatedMinutes = 90,
            actualMinutes = 0,
            expectedOutput = "رفع کامل مشکل «${issue.title}»",
            createdAt = now,
            updatedAt = now,
          ),
        )

        if (issue.ownerLabel.isNotBlank()) {
          val personKey = issue.ownerPersonId ?: "person:${issue.ownerLabel.trim().lowercase()}"
          db.taskAssigneeDao().upsert(
            TaskAssigneeEntity(
              id = UuidGenerator.newId(),
              taskId = taskId,
              personId = personKey,
              assigneeLabel = issue.ownerLabel,
              roleType = TaskAssigneeRole.EXECUTOR.name,
              createdAt = now,
            ),
          )
        }

        db.issueDao().update(
          issue.copy(
            projectId = project.id,
            projectLabel = project.name,
            convertedTaskId = taskId,
            status = IssueStatus.IN_PROGRESS.name,
            updatedAt = now,
          ),
        )

        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = "ISSUE",
            entityId = issueId,
            action = "CONVERT_TO_TASK",
            summary = "تبدیل مشکل «${issue.title}» به وظیفه پروژه «${project.name}» ($candidateCode)",
            occurredAtMs = now,
          ),
        )

        recalculateCompanyProjectHierarchy(db, project.id, now)
      }
      AppResult.Success(taskId)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در تبدیل مشکل به وظیفه", e)
    }
  }

  // endregion
}
