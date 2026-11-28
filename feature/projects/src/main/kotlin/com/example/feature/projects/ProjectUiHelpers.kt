package com.example.feature.projects

import androidx.compose.ui.graphics.Color
import com.example.core.designsystem.RayaColors
import com.example.core.model.ProjectPriority
import com.example.core.model.ProjectStatus
import com.example.core.model.TaskStatusCode
import kotlin.math.roundToInt

fun projectStatusColors(status: ProjectStatus): Pair<Color, Color> = when (status) {
  ProjectStatus.PLANNING -> RayaColors.StatusInfo.copy(alpha = 0.14f) to RayaColors.StatusInfo
  ProjectStatus.ACTIVE -> RayaColors.StatusSuccess.copy(alpha = 0.14f) to RayaColors.StatusSuccess
  ProjectStatus.ON_HOLD -> RayaColors.StatusWarning.copy(alpha = 0.16f) to RayaColors.StatusWarning
  ProjectStatus.COMPLETED -> Color(0xFF0F766E).copy(alpha = 0.14f) to Color(0xFF0F766E)
  ProjectStatus.CANCELLED -> RayaColors.StatusNeutral.copy(alpha = 0.16f) to RayaColors.StatusNeutral
}

fun taskStatusColors(statusCode: String): Pair<Color, Color> = when (TaskStatusCode.fromCode(statusCode)) {
  TaskStatusCode.NEW -> RayaColors.StatusNeutral.copy(alpha = 0.14f) to RayaColors.StatusNeutral
  TaskStatusCode.READY -> Color(0xFF0369A1).copy(alpha = 0.14f) to Color(0xFF0369A1)
  TaskStatusCode.IN_PROGRESS -> RayaColors.StatusInfo.copy(alpha = 0.15f) to RayaColors.StatusInfo
  TaskStatusCode.PAUSED -> RayaColors.StatusWarning.copy(alpha = 0.16f) to RayaColors.StatusWarning
  TaskStatusCode.PENDING_APPROVAL -> Color(0xFFB45309).copy(alpha = 0.16f) to Color(0xFFB45309)
  TaskStatusCode.COMPLETED -> RayaColors.StatusSuccess.copy(alpha = 0.16f) to RayaColors.StatusSuccess
  TaskStatusCode.CANCELLED -> RayaColors.StatusDanger.copy(alpha = 0.12f) to RayaColors.StatusDanger
}

fun priorityColors(priority: ProjectPriority): Pair<Color, Color> = when (priority) {
  ProjectPriority.LOW -> RayaColors.StatusNeutral.copy(alpha = 0.14f) to RayaColors.StatusNeutral
  ProjectPriority.MEDIUM -> RayaColors.StatusInfo.copy(alpha = 0.14f) to RayaColors.StatusInfo
  ProjectPriority.HIGH -> RayaColors.StatusWarning.copy(alpha = 0.16f) to RayaColors.StatusWarning
  ProjectPriority.CRITICAL -> RayaColors.StatusDanger.copy(alpha = 0.15f) to RayaColors.StatusDanger
}

fun formatPercent(value: Double): String {
  val rounded = (value.coerceIn(0.0, 100.0) * 10).roundToInt() / 10.0
  return if (rounded % 1.0 == 0.0) "${rounded.toInt()}%" else "$rounded%"
}

fun formatDurationMinutes(minutes: Int): String {
  if (minutes <= 0) return "۰ دقیقه"
  val h = minutes / 60
  val m = minutes % 60
  return when {
    h > 0 && m > 0 -> "$h ساعت و $m دقیقه"
    h > 0 -> "$h ساعت"
    else -> "$m دقیقه"
  }
}
