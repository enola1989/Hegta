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
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightedProgressCalculatorTest {

  @Test
  fun `weighted auto rolls up multi-level subtasks through task, work package, phase, and project`() {
    val project = ProjectItem(
      id = "P1",
      code = "PRJ-1",
      name = "پروژه نمونه",
      startDateIso = "2026-01-01",
      plannedEndDateIso = "2026-03-01",
      progressMode = ProgressCalculationMode.WEIGHTED_AUTO,
    )
    val phase1 = PhaseItem(
      id = "PH1",
      projectId = "P1",
      title = "فاز طراحی",
      startDateIso = "2026-01-01",
      endDateIso = "2026-02-01",
      weight = 3.0,
    )
    val phase2 = PhaseItem(
      id = "PH2",
      projectId = "P1",
      title = "فاز اجرا",
      startDateIso = "2026-02-01",
      endDateIso = "2026-03-01",
      weight = 1.0,
    )
    val wp1 = WorkPackageItem(
      id = "WP1",
      projectId = "P1",
      phaseId = "PH1",
      title = "معماری",
      startDateIso = "2026-01-01",
      dueDateIso = "2026-01-20",
      weight = 1.0,
    )
    val task1 = TaskItem(
      id = "T1",
      taskCode = "T-1",
      projectId = "P1",
      phaseId = "PH1",
      workPackageId = "WP1",
      title = "طراحی دیتابیس",
      startDateIso = "2026-01-01",
      dueDateIso = "2026-01-10",
      weight = 1.0,
      statusId = TaskStatusCode.IN_PROGRESS.code,
    )
    val task2 = TaskItem(
      id = "T2",
      taskCode = "T-2",
      projectId = "P1",
      phaseId = "PH2",
      title = "پیاده‌سازی",
      startDateIso = "2026-02-01",
      dueDateIso = "2026-02-20",
      weight = 1.0,
      statusId = TaskStatusCode.COMPLETED.code, // 100%
    )

    // Subtasks of T1: root S1 (weight 3) has children S1_A (100%) and S1_B (0%) with equal weights -> S1 = 50%
    // root S2 (weight 1) is completed (100%)
    // T1 progress = (3*50 + 1*100) / 4 = 62.5%
    val subtasks = listOf(
      SubtaskItem(id = "S1", taskId = "T1", parentSubtaskId = null, title = "مدل‌ها", weight = 3.0, depthLevel = 1),
      SubtaskItem(
        id = "S1_A",
        taskId = "T1",
        parentSubtaskId = "S1",
        title = "موجودیت",
        weight = 1.0,
        statusCode = TaskStatusCode.COMPLETED.code,
        depthLevel = 2,
      ),
      SubtaskItem(
        id = "S1_B",
        taskId = "T1",
        parentSubtaskId = "S1",
        title = "روابط",
        weight = 1.0,
        statusCode = TaskStatusCode.NEW.code,
        depthLevel = 2,
      ),
      SubtaskItem(
        id = "S2",
        taskId = "T1",
        parentSubtaskId = null,
        title = "بررسی",
        weight = 1.0,
        statusCode = TaskStatusCode.COMPLETED.code,
        depthLevel = 1,
      ),
    )

    val result = WeightedProgressCalculator.calculateProjectHierarchy(
      project = project,
      phases = listOf(phase1, phase2),
      workPackages = listOf(wp1),
      tasks = listOf(task1, task2),
      subtasksByTaskId = mapOf("T1" to subtasks),
      checklistsByTaskId = emptyMap(),
    )

    assertEquals(50.0, result.updatedSubtasks["S1"]!!, 0.01)
    assertEquals(62.5, result.updatedTasks["T1"]!!, 0.01)
    assertEquals(100.0, result.updatedTasks["T2"]!!, 0.01)
    assertEquals(62.5, result.updatedWorkPackages["WP1"]!!, 0.01)
    assertEquals(62.5, result.updatedPhases["PH1"]!!, 0.01)
    assertEquals(100.0, result.updatedPhases["PH2"]!!, 0.01)
    // Project = (3 * 62.5 + 1 * 100) / 4 = 287.5 / 4 = 71.875 -> rounded to 71.9
    assertEquals(71.9, result.projectProgressPercent, 0.01)
  }

  @Test
  fun `cancelled subtasks are excluded and checklists feed tasks without subtasks`() {
    val project = ProjectItem(
      id = "P1",
      code = "PRJ-2",
      name = "پروژه چک‌لیست",
      startDateIso = "2026-01-01",
      plannedEndDateIso = "2026-02-01",
      progressMode = ProgressCalculationMode.WEIGHTED_AUTO,
    )
    val t1 = TaskItem(
      id = "T1",
      taskCode = "T-1",
      projectId = "P1",
      title = "چک‌لیست‌محور",
      startDateIso = "2026-01-01",
      dueDateIso = "2026-01-05",
      statusId = TaskStatusCode.IN_PROGRESS.code,
    )
    val t2 = TaskItem(
      id = "T2",
      taskCode = "T-2",
      projectId = "P1",
      title = "لغو زیرمجموعه",
      startDateIso = "2026-01-01",
      dueDateIso = "2026-01-05",
      statusId = TaskStatusCode.IN_PROGRESS.code,
    )
    val checklists = listOf(
      TaskChecklistItem(id = "C1", taskId = "T1", title = "مهم", isChecked = true, weight = 3.0),
      TaskChecklistItem(id = "C2", taskId = "T1", title = "عادی", isChecked = false, weight = 1.0),
    )
    val subtasksT2 = listOf(
      SubtaskItem(id = "S1", taskId = "T2", title = "انجام‌شده", statusCode = TaskStatusCode.COMPLETED.code, weight = 1.0),
      SubtaskItem(id = "S2", taskId = "T2", title = "لغوشده", statusCode = TaskStatusCode.CANCELLED.code, weight = 5.0),
    )

    val result = WeightedProgressCalculator.calculateProjectHierarchy(
      project = project,
      phases = emptyList(),
      workPackages = emptyList(),
      tasks = listOf(t1, t2),
      subtasksByTaskId = mapOf("T2" to subtasksT2),
      checklistsByTaskId = mapOf("T1" to checklists),
    )

    assertEquals(75.0, result.updatedTasks["T1"]!!, 0.01)
    assertEquals(100.0, result.updatedTasks["T2"]!!, 0.01)
    assertEquals(87.5, result.projectProgressPercent, 0.01)
  }

  @Test
  fun `effort based and manual modes compute expected progress`() {
    val effortProject = ProjectItem(
      id = "P1",
      code = "PRJ-E",
      name = "تلاش‌محور",
      startDateIso = "2026-01-01",
      plannedEndDateIso = "2026-02-01",
      progressMode = ProgressCalculationMode.EFFORT_BASED,
    )
    val t1 = TaskItem(
      id = "T1",
      taskCode = "T-1",
      projectId = "P1",
      title = "بزرگ",
      startDateIso = "2026-01-01",
      dueDateIso = "2026-01-10",
      estimatedMinutes = 300,
      statusId = TaskStatusCode.COMPLETED.code,
    )
    val t2 = TaskItem(
      id = "T2",
      taskCode = "T-2",
      projectId = "P1",
      title = "کوچک",
      startDateIso = "2026-01-01",
      dueDateIso = "2026-01-10",
      estimatedMinutes = 100,
      statusId = TaskStatusCode.NEW.code,
      progressPercent = 0.0,
    )

    val effortRes = WeightedProgressCalculator.calculateProjectHierarchy(
      project = effortProject,
      phases = emptyList(),
      workPackages = emptyList(),
      tasks = listOf(t1, t2),
      subtasksByTaskId = emptyMap(),
      checklistsByTaskId = emptyMap(),
    )
    assertEquals(75.0, effortRes.projectProgressPercent, 0.01)

    val manualProject = effortProject.copy(
      progressMode = ProgressCalculationMode.MANUAL,
      progressPercent = 42.0,
      status = ProjectStatus.ACTIVE,
    )
    val manualRes = WeightedProgressCalculator.calculateProjectHierarchy(
      project = manualProject,
      phases = emptyList(),
      workPackages = emptyList(),
      tasks = listOf(t1, t2),
      subtasksByTaskId = emptyMap(),
      checklistsByTaskId = emptyMap(),
    )
    assertEquals(42.0, manualRes.projectProgressPercent, 0.01)
  }
}
