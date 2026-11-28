package com.example.core.common

import com.example.core.model.PhaseItem
import com.example.core.model.ProgressCalculationMode
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectStatus
import com.example.core.model.SubtaskItem
import com.example.core.model.TaskChecklistItem
import com.example.core.model.TaskItem
import com.example.core.model.TaskStatusCode
import com.example.core.model.WorkPackageItem
import kotlin.math.roundToInt

/**
 * Deterministic hierarchical weighted progress calculation engine:
 * Subtask tree -> Task (or Checklist) -> WorkPackage -> Phase -> Project.
 * Supports WEIGHTED_AUTO, EFFORT_BASED, and MANUAL modes.
 */
object WeightedProgressCalculator {

  data class RecalculationResult(
    val updatedSubtasks: Map<String, Double>,
    val updatedTasks: Map<String, Double>,
    val updatedWorkPackages: Map<String, Double>,
    val updatedPhases: Map<String, Double>,
    val projectProgressPercent: Double,
  )

  fun calculateProjectHierarchy(
    project: ProjectItem,
    phases: List<PhaseItem>,
    workPackages: List<WorkPackageItem>,
    tasks: List<TaskItem>,
    subtasksByTaskId: Map<String, List<SubtaskItem>>,
    checklistsByTaskId: Map<String, List<TaskChecklistItem>>,
  ): RecalculationResult {
    val updatedSubtasks = HashMap<String, Double>()
    val updatedTasks = HashMap<String, Double>()
    val updatedWorkPackages = HashMap<String, Double>()
    val updatedPhases = HashMap<String, Double>()

    // 1. Subtasks (bottom-up recursive) -> Tasks
    for (task in tasks) {
      val taskSubtasks = subtasksByTaskId[task.id].orEmpty()
      val subtaskMap = computeSubtaskTreeProgress(taskSubtasks)
      updatedSubtasks.putAll(subtaskMap)

      val taskChecklists = checklistsByTaskId[task.id].orEmpty()
      val taskProgress = computeTaskProgress(
        task = task,
        subtasks = taskSubtasks,
        computedSubtaskProgress = subtaskMap,
        checklists = taskChecklists,
      )
      updatedTasks[task.id] = taskProgress
    }

    // 2. WorkPackages -> weighted rollup of their tasks
    val tasksByWp = tasks.groupBy { it.workPackageId }
    for (wp in workPackages) {
      val wpTasks = tasksByWp[wp.id].orEmpty()
      val wpProgress = if (project.progressMode == ProgressCalculationMode.MANUAL) {
        roundOneDecimal(wp.progressPercent.coerceIn(0.0, 100.0))
      } else {
        computeWorkPackageProgress(
          wp = wp,
          tasks = wpTasks,
          taskProgressMap = updatedTasks,
          mode = project.progressMode,
        )
      }
      updatedWorkPackages[wp.id] = wpProgress
    }

    // 3. Phases -> weighted rollup of their WorkPackages + direct tasks without WP
    val wpsByPhase = workPackages.groupBy { it.phaseId }
    val directTasksByPhase = tasks.filter { it.workPackageId == null }.groupBy { it.phaseId }
    for (phase in phases) {
      val phaseProgress = if (project.progressMode == ProgressCalculationMode.MANUAL) {
        roundOneDecimal(phase.progressPercent.coerceIn(0.0, 100.0))
      } else {
        computePhaseProgress(
          phase = phase,
          workPackages = wpsByPhase[phase.id].orEmpty(),
          directTasks = directTasksByPhase[phase.id].orEmpty(),
          wpProgressMap = updatedWorkPackages,
          taskProgressMap = updatedTasks,
          mode = project.progressMode,
        )
      }
      updatedPhases[phase.id] = phaseProgress
    }

    // 4. Project -> weighted rollup of Phases + any orphan WorkPackages/Tasks without Phase
    val projectProgress = when (project.progressMode) {
      ProgressCalculationMode.MANUAL -> roundOneDecimal(project.progressPercent.coerceIn(0.0, 100.0))
      ProgressCalculationMode.EFFORT_BASED -> {
        val activeTasks = tasks.filter { it.statusId != TaskStatusCode.CANCELLED.code }
        val totalEstimated = activeTasks.sumOf { it.estimatedMinutes.coerceAtLeast(0) }
        if (totalEstimated > 0) {
          val weighted = activeTasks.sumOf { t ->
            t.estimatedMinutes.coerceAtLeast(0) * (updatedTasks[t.id] ?: t.progressPercent)
          } / totalEstimated.toDouble()
          roundOneDecimal(weighted.coerceIn(0.0, 100.0))
        } else {
          computeWeightedAutoProjectProgress(
            project = project,
            phases = phases,
            orphanTasks = tasks.filter { it.phaseId == null },
            phaseProgressMap = updatedPhases,
            taskProgressMap = updatedTasks,
          )
        }
      }
      ProgressCalculationMode.WEIGHTED_AUTO -> {
        computeWeightedAutoProjectProgress(
          project = project,
          phases = phases,
          orphanTasks = tasks.filter { it.phaseId == null },
          phaseProgressMap = updatedPhases,
          taskProgressMap = updatedTasks,
        )
      }
    }

    return RecalculationResult(
      updatedSubtasks = updatedSubtasks,
      updatedTasks = updatedTasks,
      updatedWorkPackages = updatedWorkPackages,
      updatedPhases = updatedPhases,
      projectProgressPercent = projectProgress,
    )
  }

  fun computeSubtaskTreeProgress(subtasks: List<SubtaskItem>): Map<String, Double> {
    if (subtasks.isEmpty()) return emptyMap()
    val childrenByParent = subtasks.groupBy { it.parentSubtaskId }
    val result = HashMap<String, Double>()
    val visiting = HashSet<String>()

    fun resolve(node: SubtaskItem): Double {
      result[node.id]?.let { return it }
      if (!visiting.add(node.id)) {
        return node.progressPercent.coerceIn(0.0, 100.0)
      }
      val children = childrenByParent[node.id].orEmpty()
      val value = when {
        node.statusCode == TaskStatusCode.COMPLETED.code -> 100.0
        node.statusCode == TaskStatusCode.CANCELLED.code -> 0.0
        children.isNotEmpty() -> {
          val activeChildren = children.filter { it.statusCode != TaskStatusCode.CANCELLED.code }
          if (activeChildren.isEmpty()) {
            0.0
          } else {
            weightedAverage(
              activeChildren.map { child ->
                safeWeight(child.weight) to resolve(child)
              },
            )
          }
        }
        else -> node.progressPercent.coerceIn(0.0, 100.0)
      }
      visiting.remove(node.id)
      val rounded = roundOneDecimal(value)
      result[node.id] = rounded
      return rounded
    }

    subtasks.forEach { resolve(it) }
    return result
  }

  fun computeTaskProgress(
    task: TaskItem,
    subtasks: List<SubtaskItem>,
    computedSubtaskProgress: Map<String, Double>,
    checklists: List<TaskChecklistItem>,
  ): Double {
    if (task.statusId == TaskStatusCode.COMPLETED.code) return 100.0
    if (task.statusId == TaskStatusCode.CANCELLED.code) return 0.0

    val rootSubtasks = subtasks.filter {
      it.parentSubtaskId == null && it.statusCode != TaskStatusCode.CANCELLED.code
    }
    if (rootSubtasks.isNotEmpty()) {
      return roundOneDecimal(
        weightedAverage(
          rootSubtasks.map { sub ->
            safeWeight(sub.weight) to (computedSubtaskProgress[sub.id] ?: sub.progressPercent)
          },
        ),
      )
    }

    if (checklists.isNotEmpty()) {
      return roundOneDecimal(
        weightedAverage(
          checklists.map { item ->
            safeWeight(item.weight) to if (item.isChecked) 100.0 else 0.0
          },
        ),
      )
    }

    return roundOneDecimal(task.progressPercent.coerceIn(0.0, 100.0))
  }

  private fun computeWorkPackageProgress(
    wp: WorkPackageItem,
    tasks: List<TaskItem>,
    taskProgressMap: Map<String, Double>,
    mode: ProgressCalculationMode,
  ): Double {
    if (wp.status == ProjectStatus.COMPLETED) return 100.0
    if (wp.status == ProjectStatus.CANCELLED) return 0.0
    val active = tasks.filter { it.statusId != TaskStatusCode.CANCELLED.code }
    if (active.isEmpty()) return roundOneDecimal(wp.progressPercent.coerceIn(0.0, 100.0))

    val pairs = if (mode == ProgressCalculationMode.EFFORT_BASED && active.any { it.estimatedMinutes > 0 }) {
      active.map { t ->
        t.estimatedMinutes.coerceAtLeast(1).toDouble() to (taskProgressMap[t.id] ?: t.progressPercent)
      }
    } else {
      active.map { t ->
        safeWeight(t.weight) to (taskProgressMap[t.id] ?: t.progressPercent)
      }
    }
    return roundOneDecimal(weightedAverage(pairs))
  }

  private fun computePhaseProgress(
    phase: PhaseItem,
    workPackages: List<WorkPackageItem>,
    directTasks: List<TaskItem>,
    wpProgressMap: Map<String, Double>,
    taskProgressMap: Map<String, Double>,
    mode: ProgressCalculationMode,
  ): Double {
    if (phase.status == ProjectStatus.COMPLETED) return 100.0
    if (phase.status == ProjectStatus.CANCELLED) return 0.0

    val activeWps = workPackages.filter { it.status != ProjectStatus.CANCELLED }
    val activeDirectTasks = directTasks.filter { it.statusId != TaskStatusCode.CANCELLED.code }
    if (activeWps.isEmpty() && activeDirectTasks.isEmpty()) {
      return roundOneDecimal(phase.progressPercent.coerceIn(0.0, 100.0))
    }

    val items = buildList {
      activeWps.forEach { wp ->
        add(safeWeight(wp.weight) to (wpProgressMap[wp.id] ?: wp.progressPercent))
      }
      activeDirectTasks.forEach { task ->
        val w = if (mode == ProgressCalculationMode.EFFORT_BASED && task.estimatedMinutes > 0) {
          task.estimatedMinutes.toDouble()
        } else {
          safeWeight(task.weight)
        }
        add(w to (taskProgressMap[task.id] ?: task.progressPercent))
      }
    }
    return roundOneDecimal(weightedAverage(items))
  }

  private fun computeWeightedAutoProjectProgress(
    project: ProjectItem,
    phases: List<PhaseItem>,
    orphanTasks: List<TaskItem>,
    phaseProgressMap: Map<String, Double>,
    taskProgressMap: Map<String, Double>,
  ): Double {
    if (project.status == ProjectStatus.COMPLETED) return 100.0
    if (project.status == ProjectStatus.CANCELLED) return 0.0

    val activePhases = phases.filter { it.status != ProjectStatus.CANCELLED }
    val activeOrphans = orphanTasks.filter { it.statusId != TaskStatusCode.CANCELLED.code }
    if (activePhases.isEmpty() && activeOrphans.isEmpty()) {
      return roundOneDecimal(project.progressPercent.coerceIn(0.0, 100.0))
    }

    val weightedItems = buildList {
      activePhases.forEach { phase ->
        add(safeWeight(phase.weight) to (phaseProgressMap[phase.id] ?: phase.progressPercent))
      }
      activeOrphans.forEach { task ->
        add(safeWeight(task.weight) to (taskProgressMap[task.id] ?: task.progressPercent))
      }
    }
    return roundOneDecimal(weightedAverage(weightedItems))
  }

  private fun weightedAverage(items: List<Pair<Double, Double>>): Double {
    if (items.isEmpty()) return 0.0
    var sumWeights = 0.0
    var sumWeightedValues = 0.0
    for ((weight, progress) in items) {
      val w = weight.coerceAtLeast(0.0)
      val p = progress.coerceIn(0.0, 100.0)
      sumWeights += w
      sumWeightedValues += w * p
    }
    if (sumWeights <= 0.0) return 0.0
    return (sumWeightedValues / sumWeights).coerceIn(0.0, 100.0)
  }

  private fun safeWeight(raw: Double): Double = if (raw <= 0.0 || raw.isNaN()) 1.0 else raw

  private fun roundOneDecimal(value: Double): Double =
    (value.coerceIn(0.0, 100.0) * 10.0).roundToInt() / 10.0
}
