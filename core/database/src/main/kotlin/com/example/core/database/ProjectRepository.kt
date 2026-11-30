package com.example.core.database

import androidx.room.withTransaction
import com.example.core.common.AppResult
import com.example.core.common.CycleGuard
import com.example.core.common.CyclicDependencyException
import com.example.core.common.DispatcherProvider
import com.example.core.common.UuidGenerator
import com.example.core.common.WeightedProgressCalculator
import com.example.core.database.company.ActivityLogEntity
import com.example.core.database.company.CompanyDatabase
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
import com.example.core.model.PersonWorkloadSummary
import com.example.core.model.PhaseItem
import com.example.core.model.ProgressCalculationMode
import com.example.core.model.ProjectDetailBundle
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectPriority
import com.example.core.model.ProjectRoleItem
import com.example.core.model.ProjectStatus
import com.example.core.model.SubtaskItem
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskDetailBundle
import com.example.core.model.TaskItem
import com.example.core.model.TaskStatusCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class SaveProjectInput(
  val id: String? = null,
  val code: String,
  val name: String,
  val description: String = "",
  val managerLabel: String = "",
  val calendarId: String? = null,
  val startDateIso: String,
  val plannedEndDateIso: String,
  val priority: ProjectPriority = ProjectPriority.MEDIUM,
  val status: ProjectStatus = ProjectStatus.ACTIVE,
  val progressPercent: Double = 0.0,
  val progressMode: ProgressCalculationMode = ProgressCalculationMode.WEIGHTED_AUTO,
  val isTemplate: Boolean = false,
)

data class SavePhaseInput(
  val id: String? = null,
  val projectId: String,
  val title: String,
  val description: String = "",
  val ownerLabel: String = "",
  val startDateIso: String,
  val endDateIso: String,
  val status: ProjectStatus = ProjectStatus.ACTIVE,
  val weight: Double = 1.0,
  val progressPercent: Double = 0.0,
  val sortOrder: Int = 0,
  val predecessorPhaseId: String? = null,
)

data class SaveWorkPackageInput(
  val id: String? = null,
  val projectId: String,
  val phaseId: String,
  val title: String,
  val description: String = "",
  val ownerLabel: String = "",
  val startDateIso: String,
  val dueDateIso: String,
  val priority: ProjectPriority = ProjectPriority.MEDIUM,
  val status: ProjectStatus = ProjectStatus.ACTIVE,
  val weight: Double = 1.0,
  val progressPercent: Double = 0.0,
)

data class SaveTaskInput(
  val id: String? = null,
  val taskCode: String,
  val projectId: String,
  val phaseId: String? = null,
  val workPackageId: String? = null,
  val title: String,
  val description: String = "",
  val accountableLabel: String = "",
  val reviewerLabel: String = "",
  val executorNames: List<String> = emptyList(),
  val startDateIso: String,
  val dueDateIso: String,
  val priority: ProjectPriority = ProjectPriority.MEDIUM,
  val statusId: String = TaskStatusCode.NEW.code,
  val progressPercent: Double = 0.0,
  val weight: Double = 1.0,
  val estimatedMinutes: Int = 0,
  val blockersText: String = "",
  val expectedOutput: String = "",
  val deliveredOutput: String = "",
  val isTemplate: Boolean = false,
)

data class SaveSubtaskInput(
  val id: String? = null,
  val taskId: String,
  val parentSubtaskId: String? = null,
  val title: String,
  val description: String = "",
  val assigneeLabel: String = "",
  val statusCode: String = TaskStatusCode.NEW.code,
  val weight: Double = 1.0,
  val progressPercent: Double = 0.0,
  val dueDateIso: String? = null,
  val sortOrder: Int = 0,
)

class ProjectRepository(
  private val sessionManager: CompanySessionManager,
  private val dispatchers: DispatcherProvider,
) {

  fun observeProjects(companyId: String): Flow<List<ProjectItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.projectDao().observeAll().map { list -> list.map { it.toDomain() } }
  }

  fun observeAllTasks(companyId: String): Flow<List<TaskItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.taskDao().observeAll().map { list -> list.map { it.toDomain() } }
  }

  fun observeProjectDetail(companyId: String, projectId: String): Flow<ProjectDetailBundle?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    val baseFlow = combine(
      db.projectDao().observeById(projectId),
      db.projectMemberDao().observeByProject(projectId),
      db.phaseDao().observeByProject(projectId),
      db.workPackageDao().observeByProject(projectId),
      db.taskDao().observeByProject(projectId),
      db.taskDependencyDao().observeByProject(projectId),
      db.taskAssigneeDao().observeByProject(projectId),
      db.subtaskDao().observeByProject(projectId),
    ) { values ->
      val projectEntity = values[0] as ProjectEntity? ?: return@combine null
      @Suppress("UNCHECKED_CAST")
      val members = (values[1] as List<ProjectMemberEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val phases = (values[2] as List<PhaseEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val wps = (values[3] as List<WorkPackageEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val tasks = (values[4] as List<TaskEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val deps = (values[5] as List<TaskDependencyEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val assignees = (values[6] as List<TaskAssigneeEntity>).map { it.toDomain() }.groupBy { it.taskId }
      @Suppress("UNCHECKED_CAST")
      val subtasks = (values[7] as List<SubtaskEntity>).map { it.toDomain() }.groupBy { it.taskId }

      ProjectDetailBundle(
        project = projectEntity.toDomain(),
        members = members,
        phases = phases,
        workPackages = wps,
        tasks = tasks,
        dependencies = deps,
        assigneesByTaskId = assignees,
        subtasksByTaskId = subtasks,
      )
    }
    return combine(
      baseFlow,
      db.projectRoleDao().observeByProject(projectId),
      db.assetDao().observeByProject(projectId),
      db.documentDao().observeByProject(projectId),
      db.meetingDao().observeByProject(projectId),
    ) { bundle, roles, assets, docs, meetings ->
      bundle?.copy(
        roles = roles.map { it.toDomain() },
        assignedAssets = assets.map { it.toDomain() },
        relatedDocuments = docs.map { it.toDomain(bundle.project.name) },
        relatedMeetings = meetings.map { it.toDomain(bundle.project.name) },
      )
    }
  }

  fun observeAllProjectMembersByProject(companyId: String): Flow<Map<String, List<ProjectMemberItem>>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.projectMemberDao().observeAll().map { list ->
      list.map { it.toDomain() }
        .sortedBy { it.memberLabel }
        .groupBy { it.projectId }
    }
  }

  fun observeAllProjectRolesByProject(companyId: String): Flow<Map<String, List<ProjectRoleItem>>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.projectRoleDao().observeAll().map { list ->
      list.map { it.toDomain() }
        .groupBy { it.projectId }
    }
  }

  fun observeTaskDetail(companyId: String, taskId: String): Flow<TaskDetailBundle?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    val baseFlow = combine(
      db.taskDao().observeById(taskId),
      db.subtaskDao().observeByTask(taskId),
      db.taskDependencyDao().observePredecessorsOf(taskId),
      db.taskDependencyDao().observeSuccessorsOf(taskId),
      db.taskAssigneeDao().observeByTask(taskId),
      db.taskChecklistDao().observeByTask(taskId),
      db.taskTimeEntryDao().observeByTask(taskId),
    ) { values ->
      val taskEntity = values[0] as TaskEntity? ?: return@combine null
      @Suppress("UNCHECKED_CAST")
      val subtasks = (values[1] as List<SubtaskEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val asSucc = (values[2] as List<TaskDependencyEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val asPred = (values[3] as List<TaskDependencyEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val assignees = (values[4] as List<TaskAssigneeEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val checklists = (values[5] as List<TaskChecklistEntity>).map { it.toDomain() }
      @Suppress("UNCHECKED_CAST")
      val timeEntries = (values[6] as List<TaskTimeEntryEntity>).map { it.toDomain() }

      TaskDetailBundle(
        task = taskEntity.toDomain(),
        subtasks = subtasks,
        dependenciesAsSuccessor = asSucc,
        dependenciesAsPredecessor = asPred,
        assignees = assignees,
        checklists = checklists,
        timeEntries = timeEntries,
      )
    }
    return combine(baseFlow, db.assetDao().observeByTask(taskId)) { bundle, assets ->
      bundle?.copy(relatedAssets = assets.map { it.toDomain() })
    }
  }

  fun observeKnownPeopleNames(companyId: String): Flow<List<String>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.companyProfileDao().observeProfile(),
      db.departmentDao().observeAll(),
      db.personDao().observeAll(),
      db.projectMemberDao().observeAll(),
      db.taskAssigneeDao().observeAll(),
      db.taskDao().observeAll(),
    ) { values ->
      val profile = values[0] as com.example.core.database.company.CompanyProfileEntity?
      @Suppress("UNCHECKED_CAST")
      val departments = values[1] as List<com.example.core.database.company.DepartmentEntity>
      @Suppress("UNCHECKED_CAST")
      val people = values[2] as List<com.example.core.database.company.PersonEntity>
      @Suppress("UNCHECKED_CAST")
      val members = values[3] as List<ProjectMemberEntity>
      @Suppress("UNCHECKED_CAST")
      val assignees = values[4] as List<TaskAssigneeEntity>
      @Suppress("UNCHECKED_CAST")
      val tasks = values[5] as List<TaskEntity>
      buildSet {
        people.mapNotNull { it.fullName.trim().takeIf(String::isNotEmpty) }.forEach(::add)
        profile?.managerName?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
        departments.mapNotNull { it.managerName.trim().takeIf(String::isNotEmpty) }.forEach(::add)
        members.mapNotNull { it.memberLabel.trim().takeIf(String::isNotEmpty) }.forEach(::add)
        assignees.mapNotNull { it.assigneeLabel.trim().takeIf(String::isNotEmpty) }.forEach(::add)
        tasks.forEach { t ->
          t.accountableLabel.trim().takeIf { it.isNotEmpty() }?.let(::add)
          t.reviewerLabel.trim().takeIf { it.isNotEmpty() }?.let(::add)
        }
      }.sorted()
    }
  }

  fun observeCompanyWorkload(companyId: String, todayIso: String = LocalDate.now().toString()): Flow<List<PersonWorkloadSummary>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.taskDao().observeAll(),
      db.taskAssigneeDao().observeAll(),
      db.projectMemberDao().observeAll(),
    ) { tasks, assignees, members ->
      val assigneesByTask = assignees.groupBy { it.taskId }
      val allocationByName = members.groupBy { it.memberLabel.trim() }
        .mapValues { (_, list) -> list.maxOfOrNull { it.allocationPercent } ?: 100 }

      val personNames = buildSet {
        tasks.forEach { t ->
          t.accountableLabel.trim().takeIf { it.isNotEmpty() }?.let(::add)
        }
        assignees.forEach { a ->
          a.assigneeLabel.trim().takeIf { it.isNotEmpty() }?.let(::add)
        }
        members.forEach { m ->
          m.memberLabel.trim().takeIf { it.isNotEmpty() }?.let(::add)
        }
      }

      personNames.map { name ->
        val accountableTasks = tasks.filter { it.accountableLabel.trim() == name }
        val executedTaskIds = assignees.filter { it.assigneeLabel.trim() == name }.map { it.taskId }.toSet()
        val executedTasks = tasks.filter { it.id in executedTaskIds }
        val involvedTasks = (accountableTasks + executedTasks).distinctBy { it.id }

        val completed = involvedTasks.count { it.statusId == TaskStatusCode.COMPLETED.code }
        val overdue = involvedTasks.count {
          it.statusId != TaskStatusCode.COMPLETED.code &&
            it.statusId != TaskStatusCode.CANCELLED.code &&
            it.dueDateIso < todayIso
        }

        PersonWorkloadSummary(
          personName = name,
          accountableCount = accountableTasks.size,
          executorCount = executedTasks.size,
          completedCount = completed,
          overdueCount = overdue,
          totalEstimatedMinutes = involvedTasks.sumOf { it.estimatedMinutes },
          totalActualMinutes = involvedTasks.sumOf { it.actualMinutes },
          allocationPercent = allocationByName[name] ?: 100,
        )
      }.sortedByDescending { it.accountableCount + it.executorCount }
    }
  }

  suspend fun saveProject(companyId: String, input: SaveProjectInput): AppResult<ProjectItem> =
    withContext(dispatchers.io) {
      try {
        val cleanName = input.name.trim()
        val cleanCode = input.code.trim()
        if (cleanName.isBlank()) return@withContext AppResult.Error("نام پروژه الزامی است")
        if (cleanCode.isBlank()) return@withContext AppResult.Error("کد پروژه الزامی است")
        if (input.plannedEndDateIso < input.startDateIso) {
          return@withContext AppResult.Error("تاریخ پایان نمی‌تواند پیش از تاریخ شروع باشد")
        }

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        if (db.projectDao().countByCode(cleanCode, targetId) > 0) {
          return@withContext AppResult.Error("کد پروژه تکراری است")
        }

        val now = System.currentTimeMillis()
        val cleanManager = input.managerLabel.trim()
        val managerId = cleanManager.takeIf { it.isNotEmpty() }?.let { personKeyForLabel(it) }

        val savedEntity = db.withTransaction {
          if (input.id == null) {
            val entity = ProjectEntity(
              id = targetId,
              code = cleanCode,
              name = cleanName,
              description = input.description.trim(),
              managerPersonId = managerId,
              managerLabel = cleanManager,
              calendarId = input.calendarId,
              startDateIso = input.startDateIso,
              plannedEndDateIso = input.plannedEndDateIso,
              priority = input.priority.name,
              status = input.status.name,
              progressPercent = input.progressPercent.coerceIn(0.0, 100.0),
              progressMode = input.progressMode.name,
              isTemplate = input.isTemplate,
              createdAt = now,
              updatedAt = now,
            )
            db.projectDao().insert(entity)
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "PROJECT",
                entityId = targetId,
                action = "CREATE",
                summary = "ایجاد پروژه «$cleanName»",
                occurredAtMs = now,
              ),
            )
            entity
          } else {
            val existing = db.projectDao().getById(input.id)
              ?: throw IllegalStateException("پروژه یافت نشد")
            val entity = existing.copy(
              code = cleanCode,
              name = cleanName,
              description = input.description.trim(),
              managerPersonId = managerId,
              managerLabel = cleanManager,
              calendarId = input.calendarId,
              startDateIso = input.startDateIso,
              plannedEndDateIso = input.plannedEndDateIso,
              actualEndDateIso = if (input.status == ProjectStatus.COMPLETED && existing.actualEndDateIso == null) {
                LocalDate.now().toString()
              } else {
                existing.actualEndDateIso
              },
              priority = input.priority.name,
              status = input.status.name,
              progressPercent = input.progressPercent.coerceIn(0.0, 100.0),
              progressMode = input.progressMode.name,
              isTemplate = input.isTemplate,
              updatedAt = now,
            )
            db.projectDao().update(entity)
            recalculateHierarchyLocked(db, targetId, now)
            db.activityLogDao().insert(
              ActivityLogEntity(
                id = UuidGenerator.newId(),
                entityType = "PROJECT",
                entityId = targetId,
                action = "UPDATE",
                summary = "ویرایش پروژه «$cleanName»",
                occurredAtMs = now,
              ),
            )
            db.projectDao().getById(targetId) ?: entity
          }
        }
        AppResult.Success(savedEntity.toDomain())
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره پروژه", e)
      }
    }

  suspend fun deleteProject(companyId: String, projectId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.projectDao().softDelete(projectId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "PROJECT",
              entityId = projectId,
              action = "DELETE",
              summary = "حذف منطقی پروژه",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف پروژه", e)
      }
    }

  suspend fun addProjectMember(
    companyId: String,
    projectId: String,
    memberLabel: String,
    roleTitle: String,
    allocationPercent: Int = 100,
    personId: String? = null,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val cleanName = memberLabel.trim()
      if (cleanName.isBlank()) return@withContext AppResult.Error("نام عضو پروژه الزامی است")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      val cleanRole = roleTitle.trim().ifBlank { "عضو پروژه" }
      db.withTransaction {
        val resolvedPersonId = personId?.takeIf { it.isNotBlank() }
          ?: db.personDao().getAllActive()
            .firstOrNull { it.fullName.trim().equals(cleanName, ignoreCase = true) }
            ?.id
          ?: personKeyForLabel(cleanName)
        val existingMember = db.projectMemberDao().getByProject(projectId).firstOrNull {
          it.personId == resolvedPersonId || it.memberLabel.trim().equals(cleanName, ignoreCase = true)
        }
        db.projectMemberDao().upsert(
          ProjectMemberEntity(
            id = existingMember?.id ?: UuidGenerator.newId(),
            projectId = projectId,
            personId = resolvedPersonId,
            memberLabel = cleanName,
            roleTitle = cleanRole,
            allocationPercent = allocationPercent.coerceIn(5, 100),
            joinedDateIso = existingMember?.joinedDateIso ?: LocalDate.now().toString(),
            createdAt = existingMember?.createdAt ?: now,
            updatedAt = now,
          ),
        )
        ensureProjectRoleLocked(db, projectId, cleanRole, now)
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در ثبت عضو پروژه", e)
    }
  }

  suspend fun updateProjectMember(
    companyId: String,
    memberId: String,
    roleTitle: String,
    allocationPercent: Int,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      val cleanRole = roleTitle.trim().ifBlank { "عضو پروژه" }
      db.withTransaction {
        val existing = db.projectMemberDao().getById(memberId)
          ?: throw IllegalStateException("عضو پروژه یافت نشد")
        db.projectMemberDao().upsert(
          existing.copy(
            roleTitle = cleanRole,
            allocationPercent = allocationPercent.coerceIn(5, 100),
            updatedAt = now,
          ),
        )
        ensureProjectRoleLocked(db, existing.projectId, cleanRole, now)
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ویرایش نقش عضو پروژه", e)
    }
  }

  suspend fun saveProjectRole(
    companyId: String,
    projectId: String,
    title: String,
  ): AppResult<ProjectRoleItem> = withContext(dispatchers.io) {
    try {
      val clean = title.trim()
      if (clean.isBlank()) return@withContext AppResult.Error("عنوان نقش الزامی است")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      val saved = db.withTransaction {
        ensureProjectRoleLocked(db, projectId, clean, now)
      } ?: throw IllegalStateException("خطا در ثبت نقش پروژه")
      AppResult.Success(saved.toDomain())
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ثبت نقش پروژه", e)
    }
  }

  suspend fun deleteProjectRole(companyId: String, roleId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.projectRoleDao().deleteById(roleId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف نقش پروژه", e)
      }
    }

  suspend fun removeProjectMember(companyId: String, memberId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.projectMemberDao().deleteById(memberId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف عضو پروژه", e)
      }
    }

  suspend fun savePhase(companyId: String, input: SavePhaseInput): AppResult<PhaseItem> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان فاز الزامی است")
        if (input.endDateIso < input.startDateIso) {
          return@withContext AppResult.Error("تاریخ پایان فاز نمی‌تواند قبل از شروع باشد")
        }
        if (input.weight <= 0.0) return@withContext AppResult.Error("وزن فاز باید بیشتر از صفر باشد")

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        val now = System.currentTimeMillis()
        val cleanOwner = input.ownerLabel.trim()

        val saved = db.withTransaction {
          // Cycle detection across phase dependencies
          val existingPhases = db.phaseDao().getByProject(input.projectId)
          val edges = existingPhases
            .filter { it.id != targetId && it.predecessorPhaseId != null }
            .map { it.predecessorPhaseId!! to it.id }
          if (input.predecessorPhaseId != null &&
            CycleGuard.wouldCreateCycle(edges, input.predecessorPhaseId, targetId)
          ) {
            throw CyclicDependencyException("وابستگی چرخه‌ای بین فازهای پروژه مجاز نیست")
          }

          val entity = if (input.id == null) {
            val nextOrder = (existingPhases.maxOfOrNull { it.sortOrder } ?: 0) + 1
            PhaseEntity(
              id = targetId,
              projectId = input.projectId,
              title = cleanTitle,
              description = input.description.trim(),
              ownerPersonId = cleanOwner.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
              ownerLabel = cleanOwner,
              startDateIso = input.startDateIso,
              endDateIso = input.endDateIso,
              status = input.status.name,
              progressPercent = input.progressPercent.coerceIn(0.0, 100.0),
              weight = input.weight,
              sortOrder = if (input.sortOrder > 0) input.sortOrder else nextOrder,
              predecessorPhaseId = input.predecessorPhaseId,
              createdAt = now,
              updatedAt = now,
            ).also { db.phaseDao().insert(it) }
          } else {
            val existing = db.phaseDao().getById(input.id) ?: throw IllegalStateException("فاز یافت نشد")
            existing.copy(
              title = cleanTitle,
              description = input.description.trim(),
              ownerPersonId = cleanOwner.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
              ownerLabel = cleanOwner,
              startDateIso = input.startDateIso,
              endDateIso = input.endDateIso,
              status = input.status.name,
              progressPercent = input.progressPercent.coerceIn(0.0, 100.0),
              weight = input.weight,
              sortOrder = if (input.sortOrder > 0) input.sortOrder else existing.sortOrder,
              predecessorPhaseId = input.predecessorPhaseId,
              updatedAt = now,
            ).also { db.phaseDao().update(it) }
          }

          recalculateHierarchyLocked(db, input.projectId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "PHASE",
              entityId = targetId,
              action = if (input.id == null) "CREATE" else "UPDATE",
              summary = "ذخیره فاز «$cleanTitle»",
              occurredAtMs = now,
            ),
          )
          db.phaseDao().getById(targetId) ?: entity
        }
        AppResult.Success(saved.toDomain())
      } catch (e: CyclicDependencyException) {
        AppResult.Error(e.message ?: "وابستگی چرخه‌ای مجاز نیست", e)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره فاز", e)
      }
    }

  suspend fun deletePhase(companyId: String, projectId: String, phaseId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.phaseDao().softDelete(phaseId, now)
          recalculateHierarchyLocked(db, projectId, now)
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف فاز", e)
      }
    }

  suspend fun saveWorkPackage(companyId: String, input: SaveWorkPackageInput): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان بسته کاری الزامی است")
        if (input.dueDateIso < input.startDateIso) {
          return@withContext AppResult.Error("مهلت بسته کاری نمی‌تواند قبل از شروع باشد")
        }
        if (input.weight <= 0.0) return@withContext AppResult.Error("وزن بسته کاری باید مثبت باشد")

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        val now = System.currentTimeMillis()
        val cleanOwner = input.ownerLabel.trim()

        db.withTransaction {
          if (input.id == null) {
            db.workPackageDao().insert(
              WorkPackageEntity(
                id = targetId,
                projectId = input.projectId,
                phaseId = input.phaseId,
                title = cleanTitle,
                description = input.description.trim(),
                ownerPersonId = cleanOwner.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
                ownerLabel = cleanOwner,
                startDateIso = input.startDateIso,
                dueDateIso = input.dueDateIso,
                priority = input.priority.name,
                status = input.status.name,
                weight = input.weight,
                progressPercent = input.progressPercent.coerceIn(0.0, 100.0),
                createdAt = now,
                updatedAt = now,
              ),
            )
          } else {
            val existing = db.workPackageDao().getById(input.id)
              ?: throw IllegalStateException("بسته کاری یافت نشد")
            db.workPackageDao().update(
              existing.copy(
                phaseId = input.phaseId,
                title = cleanTitle,
                description = input.description.trim(),
                ownerPersonId = cleanOwner.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
                ownerLabel = cleanOwner,
                startDateIso = input.startDateIso,
                dueDateIso = input.dueDateIso,
                priority = input.priority.name,
                status = input.status.name,
                weight = input.weight,
                progressPercent = input.progressPercent.coerceIn(0.0, 100.0),
                updatedAt = now,
              ),
            )
          }
          recalculateHierarchyLocked(db, input.projectId, now)
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره بسته کاری", e)
      }
    }

  suspend fun deleteWorkPackage(companyId: String, projectId: String, workPackageId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.workPackageDao().softDelete(workPackageId, now)
          recalculateHierarchyLocked(db, projectId, now)
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف بسته کاری", e)
      }
    }

  suspend fun saveTask(companyId: String, input: SaveTaskInput): AppResult<TaskItem> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        val cleanCode = input.taskCode.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان وظیفه الزامی است")
        if (cleanCode.isBlank()) return@withContext AppResult.Error("کد یکتای وظیفه الزامی است")
        if (input.dueDateIso < input.startDateIso) {
          return@withContext AppResult.Error("مهلت انجام نمی‌تواند قبل از تاریخ شروع باشد")
        }
        if (input.weight <= 0.0) return@withContext AppResult.Error("وزن وظیفه باید مثبت باشد")

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        if (db.taskDao().countByCode(cleanCode, targetId) > 0) {
          return@withContext AppResult.Error("کد وظیفه تکراری است")
        }

        val now = System.currentTimeMillis()
        val cleanAccountable = input.accountableLabel.trim()
        val cleanReviewer = input.reviewerLabel.trim()

        val saved = db.withTransaction {
          val resolvedProgress = when (input.statusId) {
            TaskStatusCode.COMPLETED.code -> 100.0
            TaskStatusCode.CANCELLED.code -> 0.0
            else -> input.progressPercent.coerceIn(0.0, 100.0)
          }

          if (input.id == null) {
            db.taskDao().insert(
              TaskEntity(
                id = targetId,
                taskCode = cleanCode,
                projectId = input.projectId,
                phaseId = input.phaseId,
                workPackageId = input.workPackageId,
                title = cleanTitle,
                description = input.description.trim(),
                accountablePersonId = cleanAccountable.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
                accountableLabel = cleanAccountable,
                reviewerPersonId = cleanReviewer.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
                reviewerLabel = cleanReviewer,
                startDateIso = input.startDateIso,
                dueDateIso = input.dueDateIso,
                actualEndDateIso = if (input.statusId == TaskStatusCode.COMPLETED.code) LocalDate.now().toString() else null,
                priority = input.priority.name,
                statusId = input.statusId,
                progressPercent = resolvedProgress,
                weight = input.weight,
                estimatedMinutes = input.estimatedMinutes.coerceAtLeast(0),
                blockersText = input.blockersText.trim(),
                expectedOutput = input.expectedOutput.trim(),
                deliveredOutput = input.deliveredOutput.trim(),
                isTemplate = input.isTemplate,
                createdAt = now,
                updatedAt = now,
              ),
            )
          } else {
            val existing = db.taskDao().getById(input.id) ?: throw IllegalStateException("وظیفه یافت نشد")
            db.taskDao().update(
              existing.copy(
                taskCode = cleanCode,
                phaseId = input.phaseId,
                workPackageId = input.workPackageId,
                title = cleanTitle,
                description = input.description.trim(),
                accountablePersonId = cleanAccountable.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
                accountableLabel = cleanAccountable,
                reviewerPersonId = cleanReviewer.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
                reviewerLabel = cleanReviewer,
                startDateIso = input.startDateIso,
                dueDateIso = input.dueDateIso,
                actualEndDateIso = if (input.statusId == TaskStatusCode.COMPLETED.code) {
                  existing.actualEndDateIso ?: LocalDate.now().toString()
                } else {
                  null
                },
                priority = input.priority.name,
                statusId = input.statusId,
                progressPercent = resolvedProgress,
                weight = input.weight,
                estimatedMinutes = input.estimatedMinutes.coerceAtLeast(0),
                blockersText = input.blockersText.trim(),
                expectedOutput = input.expectedOutput.trim(),
                deliveredOutput = input.deliveredOutput.trim(),
                isTemplate = input.isTemplate,
                updatedAt = now,
              ),
            )
          }

          // Replace executor list atomically while preserving assigned project roles when available
          val existingAssigneesByLabel = db.taskAssigneeDao().getByTask(targetId)
            .associateBy { it.assigneeLabel.trim().lowercase() }
          val projectMembersByLabel = db.projectMemberDao().getByProject(input.projectId)
            .associateBy { it.memberLabel.trim().lowercase() }
          db.taskAssigneeDao().deleteAllForTask(targetId)
          val distinctExecutors = input.executorNames
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
          if (distinctExecutors.isNotEmpty()) {
            db.taskAssigneeDao().insertAll(
              distinctExecutors.map { label ->
                val lower = label.lowercase()
                val member = projectMembersByLabel[lower]
                val existingRole = existingAssigneesByLabel[lower]?.projectRoleTitle.orEmpty()
                val resolvedProjectRole = existingRole.ifBlank { member?.roleTitle.orEmpty() }
                TaskAssigneeEntity(
                  id = UuidGenerator.newId(),
                  taskId = targetId,
                  personId = member?.personId ?: personKeyForLabel(label),
                  assigneeLabel = label,
                  roleType = existingAssigneesByLabel[lower]?.roleType ?: TaskAssigneeRole.EXECUTOR.name,
                  projectRoleTitle = resolvedProjectRole,
                  createdAt = now,
                )
              },
            )
          }

          recalculateHierarchyLocked(db, input.projectId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "TASK",
              entityId = targetId,
              action = if (input.id == null) "CREATE" else "UPDATE",
              summary = "ذخیره وظیفه «$cleanTitle»",
              occurredAtMs = now,
            ),
          )
          db.taskDao().getById(targetId)!!
        }
        AppResult.Success(saved.toDomain())
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره وظیفه", e)
      }
    }

  suspend fun updateTaskStatus(
    companyId: String,
    taskId: String,
    newStatusId: String,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.withTransaction {
        val task = db.taskDao().getById(taskId) ?: throw IllegalStateException("وظیفه یافت نشد")
        val updatedProgress = when (newStatusId) {
          TaskStatusCode.COMPLETED.code -> 100.0
          TaskStatusCode.CANCELLED.code -> 0.0
          else -> if (task.statusId == TaskStatusCode.COMPLETED.code) 50.0 else task.progressPercent
        }
        db.taskDao().update(
          task.copy(
            statusId = newStatusId,
            progressPercent = updatedProgress,
            actualEndDateIso = if (newStatusId == TaskStatusCode.COMPLETED.code) LocalDate.now().toString() else null,
            updatedAt = now,
          ),
        )
        recalculateHierarchyLocked(db, task.projectId, now)
        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = "TASK",
            entityId = taskId,
            action = "STATUS_CHANGE",
            summary = "تغییر وضعیت وظیفه «${task.title}»",
            occurredAtMs = now,
          ),
        )
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در تغییر وضعیت وظیفه", e)
    }
  }

  suspend fun updateTaskDetailsAndApproval(
    companyId: String,
    taskId: String,
    blockersText: String,
    expectedOutput: String,
    deliveredOutput: String,
    isApproved: Boolean,
    manualProgressPercent: Double? = null,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.withTransaction {
        val task = db.taskDao().getById(taskId) ?: throw IllegalStateException("وظیفه یافت نشد")
        db.taskDao().update(
          task.copy(
            blockersText = blockersText.trim(),
            expectedOutput = expectedOutput.trim(),
            deliveredOutput = deliveredOutput.trim(),
            isApproved = isApproved,
            approvedAt = if (isApproved) (task.approvedAt ?: now) else null,
            progressPercent = manualProgressPercent?.coerceIn(0.0, 100.0) ?: task.progressPercent,
            updatedAt = now,
          ),
        )
        recalculateHierarchyLocked(db, task.projectId, now)
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در ثبت جزئیات تحویل و تأیید وظیفه", e)
    }
  }

  suspend fun addTaskAssignee(
    companyId: String,
    taskId: String,
    personLabel: String,
    role: TaskAssigneeRole,
    projectRoleTitle: String = "",
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val clean = personLabel.trim()
      if (clean.isBlank()) return@withContext AppResult.Error("نام مجری/همکار الزامی است")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      val cleanProjectRole = projectRoleTitle.trim()
      db.withTransaction {
        val task = db.taskDao().getById(taskId)
        val matchingMember = task?.let { t ->
          db.projectMemberDao().getByProject(t.projectId)
            .firstOrNull { it.memberLabel.trim().equals(clean, ignoreCase = true) }
        }
        val finalProjectRole = cleanProjectRole.ifBlank { matchingMember?.roleTitle.orEmpty() }
        if (task != null && finalProjectRole.isNotBlank()) {
          ensureProjectRoleLocked(db, task.projectId, finalProjectRole, now)
        }
        db.taskAssigneeDao().upsert(
          TaskAssigneeEntity(
            id = UuidGenerator.newId(),
            taskId = taskId,
            personId = matchingMember?.personId ?: personKeyForLabel(clean),
            assigneeLabel = clean,
            roleType = role.name,
            projectRoleTitle = finalProjectRole,
            createdAt = now,
          ),
        )
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در افزودن مجری وظیفه", e)
    }
  }

  suspend fun removeTaskAssignee(companyId: String, assigneeId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.taskAssigneeDao().deleteById(assigneeId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف مجری", e)
      }
    }

  suspend fun deleteTask(companyId: String, projectId: String, taskId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.taskDao().softDelete(taskId, now)
          recalculateHierarchyLocked(db, projectId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "TASK",
              entityId = taskId,
              action = "DELETE",
              summary = "حذف منطقی وظیفه",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف وظیفه", e)
      }
    }

  suspend fun saveSubtask(companyId: String, input: SaveSubtaskInput): AppResult<SubtaskItem> =
    withContext(dispatchers.io) {
      try {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isBlank()) return@withContext AppResult.Error("عنوان زیر‌وظیفه الزامی است")
        if (input.weight <= 0.0) return@withContext AppResult.Error("وزن زیر‌وظیفه باید مثبت باشد")

        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val targetId = input.id ?: UuidGenerator.newId()
        val now = System.currentTimeMillis()
        val cleanAssignee = input.assigneeLabel.trim()

        val saved = db.withTransaction {
          val task = db.taskDao().getById(input.taskId)
            ?: throw IllegalStateException("وظیفه اصلی یافت نشد")
          val existingSubtasks = db.subtaskDao().getByTask(input.taskId)
          val parentMap = existingSubtasks.associate { it.id to it.parentSubtaskId }

          val computedDepth = CycleGuard.validateTreeParentAndComputeDepth(
            parentById = parentMap,
            nodeId = targetId,
            candidateParentId = input.parentSubtaskId,
          )

          val resolvedProgress = when (input.statusCode) {
            TaskStatusCode.COMPLETED.code -> 100.0
            TaskStatusCode.CANCELLED.code -> 0.0
            else -> input.progressPercent.coerceIn(0.0, 100.0)
          }

          if (input.id == null) {
            val nextOrder = (existingSubtasks.maxOfOrNull { it.sortOrder } ?: 0) + 1
            db.subtaskDao().insert(
              SubtaskEntity(
                id = targetId,
                taskId = input.taskId,
                parentSubtaskId = input.parentSubtaskId,
                title = cleanTitle,
                description = input.description.trim(),
                assigneePersonId = cleanAssignee.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
                assigneeLabel = cleanAssignee,
                statusCode = input.statusCode,
                weight = input.weight,
                progressPercent = resolvedProgress,
                dueDateIso = input.dueDateIso,
                depthLevel = computedDepth,
                sortOrder = if (input.sortOrder > 0) input.sortOrder else nextOrder,
                createdAt = now,
                updatedAt = now,
              ),
            )
          } else {
            val existing = db.subtaskDao().getById(input.id)
              ?: throw IllegalStateException("زیر‌وظیفه یافت نشد")
            db.subtaskDao().update(
              existing.copy(
                parentSubtaskId = input.parentSubtaskId,
                title = cleanTitle,
                description = input.description.trim(),
                assigneePersonId = cleanAssignee.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
                assigneeLabel = cleanAssignee,
                statusCode = input.statusCode,
                weight = input.weight,
                progressPercent = resolvedProgress,
                dueDateIso = input.dueDateIso,
                depthLevel = computedDepth,
                updatedAt = now,
              ),
            )
          }

          recalculateHierarchyLocked(db, task.projectId, now)
          db.subtaskDao().getById(targetId)!!
        }
        AppResult.Success(saved.toDomain())
      } catch (e: CyclicDependencyException) {
        AppResult.Error(e.message ?: "ایجاد چرخه در زیر‌وظایف مجاز نیست", e)
      } catch (e: Exception) {
        AppResult.Error(e.message ?: "خطا در ذخیره زیر‌وظیفه", e)
      }
    }

  suspend fun toggleSubtaskCompleted(companyId: String, subtaskId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          val sub = db.subtaskDao().getById(subtaskId) ?: throw IllegalStateException("زیر‌وظیفه یافت نشد")
          val task = db.taskDao().getById(sub.taskId) ?: throw IllegalStateException("وظیفه یافت نشد")
          val isNowDone = sub.statusCode != TaskStatusCode.COMPLETED.code
          db.subtaskDao().update(
            sub.copy(
              statusCode = if (isNowDone) TaskStatusCode.COMPLETED.code else TaskStatusCode.IN_PROGRESS.code,
              progressPercent = if (isNowDone) 100.0 else 0.0,
              updatedAt = now,
            ),
          )
          recalculateHierarchyLocked(db, task.projectId, now)
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در تغییر وضعیت زیر‌وظیفه", e)
      }
    }

  suspend fun deleteSubtask(companyId: String, subtaskId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          val sub = db.subtaskDao().getById(subtaskId) ?: return@withTransaction
          val task = db.taskDao().getById(sub.taskId)
          db.subtaskDao().softDeleteSubtreeRoot(subtaskId, now)
          if (task != null) {
            recalculateHierarchyLocked(db, task.projectId, now)
          }
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف زیر‌وظیفه", e)
      }
    }

  suspend fun addTaskDependency(
    companyId: String,
    predecessorTaskId: String,
    successorTaskId: String,
    type: TaskDependencyType,
    lagDays: Int = 0,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      if (predecessorTaskId == successorTaskId) {
        return@withContext AppResult.Error("یک وظیفه نمی‌تواند به خودش وابسته باشد")
      }
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.withTransaction {
        val allEdges = db.taskDependencyDao().getAllActive()
        if (allEdges.any { it.predecessorTaskId == predecessorTaskId && it.successorTaskId == successorTaskId }) {
          throw IllegalStateException("این وابستگی قبلاً ثبت شده است")
        }
        val edgePairs = allEdges.map { it.predecessorTaskId to it.successorTaskId }
        if (CycleGuard.wouldCreateCycle(edgePairs, predecessorTaskId, successorTaskId)) {
          throw CyclicDependencyException("این وابستگی باعث ایجاد چرخه (Cycle) می‌شود و مجاز نیست")
        }
        db.taskDependencyDao().insert(
          TaskDependencyEntity(
            id = UuidGenerator.newId(),
            predecessorTaskId = predecessorTaskId,
            successorTaskId = successorTaskId,
            dependencyType = type.name,
            lagDays = lagDays,
            createdAt = now,
          ),
        )
      }
      AppResult.Success(Unit)
    } catch (e: CyclicDependencyException) {
      AppResult.Error(e.message ?: "وابستگی چرخه‌ای مجاز نیست", e)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ثبت وابستگی", e)
    }
  }

  suspend fun deleteTaskDependency(companyId: String, dependencyId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        db.taskDependencyDao().deleteById(dependencyId)
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف وابستگی", e)
      }
    }

  suspend fun addChecklistItem(
    companyId: String,
    taskId: String,
    title: String,
    weight: Double = 1.0,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val clean = title.trim()
      if (clean.isBlank()) return@withContext AppResult.Error("عنوان آیتم چک‌لیست الزامی است")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.withTransaction {
        val task = db.taskDao().getById(taskId) ?: throw IllegalStateException("وظیفه یافت نشد")
        val count = db.taskChecklistDao().getByTask(taskId).size
        db.taskChecklistDao().insert(
          TaskChecklistEntity(
            id = UuidGenerator.newId(),
            taskId = taskId,
            title = clean,
            isChecked = false,
            weight = weight.coerceAtLeast(0.1),
            sortOrder = count + 1,
            createdAt = now,
            updatedAt = now,
          ),
        )
        recalculateHierarchyLocked(db, task.projectId, now)
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در افزودن آیتم چک‌لیست", e)
    }
  }

  suspend fun toggleChecklistItem(
    companyId: String,
    taskId: String,
    itemId: String,
    checked: Boolean,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.withTransaction {
        val task = db.taskDao().getById(taskId) ?: return@withTransaction
        db.taskChecklistDao().setChecked(itemId, checked, now)
        recalculateHierarchyLocked(db, task.projectId, now)
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در به‌روزرسانی چک‌لیست", e)
    }
  }

  suspend fun deleteChecklistItem(companyId: String, taskId: String, itemId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          val task = db.taskDao().getById(taskId) ?: return@withTransaction
          db.taskChecklistDao().deleteById(itemId)
          recalculateHierarchyLocked(db, task.projectId, now)
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف آیتم چک‌لیست", e)
      }
    }

  suspend fun addTimeEntry(
    companyId: String,
    taskId: String,
    workerLabel: String,
    workDateIso: String,
    durationMinutes: Int,
    note: String = "",
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      if (durationMinutes <= 0) return@withContext AppResult.Error("مدت زمان باید بیشتر از صفر باشد")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      val cleanWorker = workerLabel.trim()
      db.withTransaction {
        val task = db.taskDao().getById(taskId) ?: throw IllegalStateException("وظیفه یافت نشد")
        db.taskTimeEntryDao().insert(
          TaskTimeEntryEntity(
            id = UuidGenerator.newId(),
            taskId = taskId,
            personId = cleanWorker.takeIf { it.isNotEmpty() }?.let(::personKeyForLabel),
            workerLabel = cleanWorker,
            workDateIso = workDateIso,
            durationMinutes = durationMinutes,
            note = note.trim(),
            createdAt = now,
          ),
        )
        val sum = db.taskTimeEntryDao().sumMinutesForTask(taskId)
        db.taskDao().updateActualMinutes(taskId, sum, now)
        recalculateHierarchyLocked(db, task.projectId, now)
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در ثبت زمان کارکرد", e)
    }
  }

  suspend fun deleteTimeEntry(companyId: String, taskId: String, entryId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.taskTimeEntryDao().deleteById(entryId)
          val sum = db.taskTimeEntryDao().sumMinutesForTask(taskId)
          db.taskDao().updateActualMinutes(taskId, sum, now)
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف ثبت زمان", e)
      }
    }

  private suspend fun recalculateHierarchyLocked(db: CompanyDatabase, projectId: String, now: Long) {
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

    result.updatedSubtasks.forEach { (subId, p) ->
      db.subtaskDao().updateProgress(subId, p, now)
    }
    result.updatedTasks.forEach { (taskId, p) ->
      db.taskDao().updateProgress(taskId, p, now)
    }
    result.updatedWorkPackages.forEach { (wpId, p) ->
      db.workPackageDao().updateProgress(wpId, p, now)
    }
    result.updatedPhases.forEach { (phaseId, p) ->
      db.phaseDao().updateProgress(phaseId, p, now)
    }
    db.projectDao().updateProgress(projectId, result.projectProgressPercent, now)
  }

  private suspend fun ensureProjectRoleLocked(
    db: CompanyDatabase,
    projectId: String,
    rawTitle: String,
    now: Long,
  ): ProjectRoleEntity? {
    val clean = rawTitle.trim()
    if (clean.isBlank()) return null
    val existing = db.projectRoleDao().getByProject(projectId)
      .firstOrNull { it.title.trim().equals(clean, ignoreCase = true) }
    if (existing != null) return existing
    val entity = ProjectRoleEntity(
      id = UuidGenerator.newId(),
      projectId = projectId,
      title = clean,
      createdAt = now,
    )
    db.projectRoleDao().insertIgnore(entity)
    return db.projectRoleDao().getByProject(projectId)
      .firstOrNull { it.title.trim().equals(clean, ignoreCase = true) }
      ?: entity
  }

  private fun personKeyForLabel(label: String): String =
    "person:${label.trim().lowercase()}"
}
