package com.example.feature.projects

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.CalendarSystemType
import com.example.core.model.HolidayItem
import com.example.core.model.PersonWorkloadSummary
import com.example.core.model.ProjectDetailBundle
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskItem
import com.example.core.model.TaskStatusCode
import com.example.core.model.WorkScheduleDay
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private enum class GanttRowKind { PHASE, WORK_PACKAGE, TASK }

private data class GanttRowModel(
  val id: String,
  val kind: GanttRowKind,
  val title: String,
  val startIso: String,
  val endIso: String,
  val progressPercent: Double,
  val barColor: Color,
  val taskRef: TaskItem? = null,
)

@Composable
fun ProjectGanttTab(
  bundle: ProjectDetailBundle,
  calendarSystem: CalendarSystemType,
  onSelectTask: (String) -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  val rows = remember(bundle) {
    buildList {
      bundle.phases.forEach { ph ->
        add(
          GanttRowModel(
            id = "ph_${ph.id}",
            kind = GanttRowKind.PHASE,
            title = "فاز: ${ph.title}",
            startIso = ph.startDateIso,
            endIso = ph.endDateIso,
            progressPercent = ph.progressPercent,
            barColor = Color(0xFF0F766E),
          ),
        )
        bundle.workPackages.filter { it.phaseId == ph.id }.forEach { wp ->
          add(
            GanttRowModel(
              id = "wp_${wp.id}",
              kind = GanttRowKind.WORK_PACKAGE,
              title = "  بسته: ${wp.title}",
              startIso = wp.startDateIso,
              endIso = wp.dueDateIso,
              progressPercent = wp.progressPercent,
              barColor = Color(0xFF0284C7),
            ),
          )
          bundle.tasks.filter { it.workPackageId == wp.id }.forEach { task ->
            add(task.toGanttRow())
          }
        }
        bundle.tasks.filter { it.phaseId == ph.id && it.workPackageId == null }.forEach { task ->
          add(task.toGanttRow())
        }
      }
      bundle.tasks.filter { it.phaseId == null }.forEach { task ->
        add(task.toGanttRow())
      }
    }
  }

  if (rows.isEmpty()) {
    RayaEmptyState(
      title = "نمودار گانت خالی است",
      description = "با افزودن فاز، بسته کاری یا وظایف زمان‌بندی‌شده، نمودار گانت و وابستگی‌ها به‌صورت خودکار ترسیم می‌شوند.",
      icon = Icons.Outlined.Timeline,
    )
    return
  }

  val parsedDates = rows.flatMap { r ->
    listOfNotNull(
      runCatching { LocalDate.parse(r.startIso) }.getOrNull(),
      runCatching { LocalDate.parse(r.endIso) }.getOrNull(),
    )
  }
  val minDate = (parsedDates.minOrNull() ?: LocalDate.now()).minusDays(2)
  val maxDate = (parsedDates.maxOrNull() ?: LocalDate.now().plusDays(14)).plusDays(3)
  val totalDays = ChronoUnit.DAYS.between(minDate, maxDate).toInt().coerceAtLeast(14)

  val dayWidthDp = 34.dp
  val rowHeightDp = 46.dp
  val density = LocalDensity.current
  val dayWidthPx = with(density) { dayWidthDp.toPx() }
  val rowHeightPx = with(density) { rowHeightDp.toPx() }
  val hScrollState = rememberScrollState()
  val vScrollState = rememberScrollState()

  val taskRowIndexById = remember(rows) {
    rows.mapIndexedNotNull { index, row ->
      row.taskRef?.id?.let { it to index }
    }.toMap()
  }

  val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
  val depArrowColor = RayaColors.StatusWarning
  val todayDate = remember { LocalDate.now() }

  RayaCard(modifier = Modifier.fillMaxSize().testTag("gantt_chart_card")) {
    Column(modifier = Modifier.fillMaxSize().padding(RayaSpacing.sm)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("نمودار گانت تعاملی و وابستگی‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text = formatAppDigits("${rows.size} ردیف • ${bundle.dependencies.size} وابستگی"),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(Modifier.height(RayaSpacing.xs))
      HorizontalDivider()

      Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
        // Labels column
        Column(
          modifier = Modifier
            .width(190.dp)
            .verticalScroll(vScrollState),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(40.dp)
              .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            Text("عنوان ساختار / وظیفه", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
          HorizontalDivider()
          rows.forEach { row ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(rowHeightDp)
                .clickable(enabled = row.taskRef != null) {
                  row.taskRef?.let { onSelectTask(it.id) }
                }
                .padding(horizontal = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = row.title,
                style = when (row.kind) {
                  GanttRowKind.PHASE -> MaterialTheme.typography.labelLarge
                  GanttRowKind.WORK_PACKAGE -> MaterialTheme.typography.bodyMedium
                  GanttRowKind.TASK -> MaterialTheme.typography.bodySmall
                },
                fontWeight = if (row.kind == GanttRowKind.PHASE) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = formatAppDigits(formatPercent(row.progressPercent)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            HorizontalDivider(color = gridLineColor)
          }
        }

        Spacer(Modifier.width(1.dp).height(rowHeightDp * rows.size + 42.dp).background(gridLineColor))

        // Timeline Canvas (LTR left->right time axis)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Column(
            modifier = Modifier
              .weight(1f)
              .horizontalScroll(hScrollState)
              .verticalScroll(vScrollState),
          ) {
            val timelineWidthDp = dayWidthDp * totalDays
            // Header dates
            Row(
              modifier = Modifier
                .width(timelineWidthDp)
                .height(40.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              for (d in 0 until totalDays) {
                val date = minDate.plusDays(d.toLong())
                val formatted = JalaliCalendarConverter.formatIsoDate(
                  date.toString(),
                  calendarSystem,
                  numeralMode,
                  includeMonthName = false,
                )
                val shortLabel = formatted.takeLast(5)
                Box(
                  modifier = Modifier.width(dayWidthDp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = if (d % 2 == 0) shortLabel else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (date == todayDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (date == todayDate) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                  )
                }
              }
            }
            HorizontalDivider()

            Canvas(
              modifier = Modifier
                .width(timelineWidthDp)
                .height(rowHeightDp * rows.size)
                .testTag("gantt_canvas"),
            ) {
              // Vertical day grid
              for (d in 0..totalDays) {
                val x = d * dayWidthPx
                drawLine(
                  color = gridLineColor,
                  start = Offset(x, 0f),
                  end = Offset(x, size.height),
                  strokeWidth = 1f,
                )
              }

              // Today line
              val todayOffset = ChronoUnit.DAYS.between(minDate, todayDate).toInt()
              if (todayOffset in 0..totalDays) {
                val todayX = todayOffset * dayWidthPx + dayWidthPx / 2f
                drawLine(
                  color = Color(0xFFDC2626).copy(alpha = 0.7f),
                  start = Offset(todayX, 0f),
                  end = Offset(todayX, size.height),
                  strokeWidth = 3f,
                )
              }

              // Horizontal row separators & bars
              val barCoordinates = HashMap<String, Pair<Float, Float>>() // taskId -> (startX, endX)
              rows.forEachIndexed { idx, row ->
                val topY = idx * rowHeightPx
                drawLine(
                  color = gridLineColor,
                  start = Offset(0f, topY + rowHeightPx),
                  end = Offset(size.width, topY + rowHeightPx),
                  strokeWidth = 1f,
                )

                val sDate = runCatching { LocalDate.parse(row.startIso) }.getOrDefault(minDate)
                val eDate = runCatching { LocalDate.parse(row.endIso) }.getOrDefault(sDate).let {
                  if (it.isBefore(sDate)) sDate else it
                }
                val startDays = ChronoUnit.DAYS.between(minDate, sDate).toFloat().coerceAtLeast(0f)
                val spanDays = (ChronoUnit.DAYS.between(sDate, eDate).toFloat() + 1f).coerceAtLeast(1f)

                val barX = startDays * dayWidthPx + 4f
                val barW = (spanDays * dayWidthPx - 8f).coerceAtLeast(14f)
                val barH = when (row.kind) {
                  GanttRowKind.PHASE -> rowHeightPx * 0.44f
                  GanttRowKind.WORK_PACKAGE -> rowHeightPx * 0.50f
                  GanttRowKind.TASK -> rowHeightPx * 0.58f
                }
                val barY = topY + (rowHeightPx - barH) / 2f

                // Track background
                drawRoundRect(
                  color = row.barColor.copy(alpha = 0.28f),
                  topLeft = Offset(barX, barY),
                  size = Size(barW, barH),
                  cornerRadius = CornerRadius(10f, 10f),
                )
                // Progress fill
                val fillW = (barW * (row.progressPercent / 100.0).toFloat().coerceIn(0f, 1f))
                if (fillW > 2f) {
                  drawRoundRect(
                    color = row.barColor,
                    topLeft = Offset(barX, barY),
                    size = Size(fillW, barH),
                    cornerRadius = CornerRadius(10f, 10f),
                  )
                }

                row.taskRef?.let { task ->
                  barCoordinates[task.id] = barX to (barX + barW)
                }
              }

              // Dependency connectors (FS / SS / FF / SF)
              bundle.dependencies.forEach { dep ->
                val predRow = taskRowIndexById[dep.predecessorTaskId] ?: return@forEach
                val succRow = taskRowIndexById[dep.successorTaskId] ?: return@forEach
                val predBounds = barCoordinates[dep.predecessorTaskId] ?: return@forEach
                val succBounds = barCoordinates[dep.successorTaskId] ?: return@forEach

                val startX = when (dep.dependencyType) {
                  TaskDependencyType.FS, TaskDependencyType.FF -> predBounds.second
                  TaskDependencyType.SS, TaskDependencyType.SF -> predBounds.first
                }
                val endX = when (dep.dependencyType) {
                  TaskDependencyType.FS, TaskDependencyType.SS -> succBounds.first
                  TaskDependencyType.FF, TaskDependencyType.SF -> succBounds.second
                }
                val startY = predRow * rowHeightPx + rowHeightPx / 2f
                val endY = succRow * rowHeightPx + rowHeightPx / 2f
                val midX = if (endX >= startX) (startX + endX) / 2f else startX + 16f

                val path = Path().apply {
                  moveTo(startX, startY)
                  lineTo(midX, startY)
                  lineTo(midX, endY)
                  lineTo(endX, endY)
                }
                drawPath(path = path, color = depArrowColor, style = Stroke(width = 3f))
                drawCircle(color = depArrowColor, radius = 5f, center = Offset(endX, endY))
              }
            }
          }
        }
      }
    }
  }
}

private fun TaskItem.toGanttRow(): GanttRowModel {
  val (_, fg) = taskStatusColors(statusId)
  return GanttRowModel(
    id = "task_$id",
    kind = GanttRowKind.TASK,
    title = "    $title",
    startIso = startDateIso,
    endIso = dueDateIso,
    progressPercent = progressPercent,
    barColor = fg,
    taskRef = this,
  )
}

@Composable
fun ProjectTimelineTab(
  bundle: ProjectDetailBundle,
  calendarSystem: CalendarSystemType,
  onSelectTask: (String) -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  val todayIso = remember { LocalDate.now().toString() }
  val sortedTasks = remember(bundle.tasks) {
    bundle.tasks.sortedWith(compareBy({ it.startDateIso }, { it.dueDateIso }))
  }

  if (sortedTasks.isEmpty() && bundle.phases.isEmpty()) {
    RayaEmptyState(
      title = "خط زمانی خالی است",
      description = "فازها و وظایف پروژه به ترتیب تاریخ شروع و مهلت در این بخش نمایش داده می‌شوند.",
      icon = Icons.Outlined.Timeline,
    )
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("project_timeline_list"),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    contentPadding = PaddingValues(bottom = 84.dp),
  ) {
    items(sortedTasks, key = { it.id }) { task ->
      val (bg, fg) = taskStatusColors(task.statusId)
      val statusEnum = TaskStatusCode.fromCode(task.statusId)
      val isOverdue = task.statusId != TaskStatusCode.COMPLETED.code &&
        task.statusId != TaskStatusCode.CANCELLED.code &&
        task.dueDateIso < todayIso

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.width(36.dp).padding(top = 10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(14.dp)
              .clip(CircleShape)
              .background(if (isOverdue) RayaColors.StatusDanger else fg),
          )
          Box(
            modifier = Modifier
              .width(2.dp)
              .height(68.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          )
        }

        RayaCard(
          onClick = { onSelectTask(task.id) },
          accentColor = if (isOverdue) RayaColors.StatusDanger else null,
          modifier = Modifier.weight(1f),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              StatusBadge(statusEnum.persianLabel, bg, fg)
            }
            Text(
              text = formatAppDigits(
                "شروع: ${JalaliCalendarConverter.formatIsoDate(task.startDateIso, calendarSystem, numeralMode)}  ←  " +
                  "مهلت: ${JalaliCalendarConverter.formatIsoDate(task.dueDateIso, calendarSystem, numeralMode)}",
              ),
              style = MaterialTheme.typography.bodySmall,
              color = if (isOverdue) RayaColors.StatusDanger else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isOverdue) {
              Text("عقب‌افتاده از برنامه", style = MaterialTheme.typography.labelSmall, color = RayaColors.StatusDanger)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ProjectCalendarTab(
  bundle: ProjectDetailBundle,
  calendarSystem: CalendarSystemType,
  holidays: List<HolidayItem>,
  workSchedules: List<WorkScheduleDay>,
  onSelectTask: (String) -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  val today = remember { LocalDate.now() }
  val initialJalali = remember(today) {
    JalaliCalendarConverter.gregorianToJalali(today.year, today.monthValue, today.dayOfMonth)
  }

  var monthOffset by remember { mutableIntStateOf(0) }
  var selectedDateIso by remember { mutableStateOf(today.toString()) }

  data class CalendarCell(
    val dayNumber: Int,
    val isoDate: String,
    val dayOfWeekSatFirst: Int,
  )

  val (monthHeader, cells) = remember(calendarSystem, monthOffset, initialJalali, today) {
    if (calendarSystem == CalendarSystemType.JALALI) {
      val totalMonths = (initialJalali.year * 12 + (initialJalali.month - 1)) + monthOffset
      val jy = totalMonths.floorDiv(12)
      val jm = totalMonths.mod(12) + 1
      val daysInMonth = JalaliCalendarConverter.jalaliMonthLength(jy, jm)
      val header = "${JalaliCalendarConverter.monthName(jm, CalendarSystemType.JALALI)} ${jy}"
      val list = (1..daysInMonth).map { day ->
        val iso = JalaliCalendarConverter.jalaliToIso(jy, jm, day)
        val local = LocalDate.parse(iso)
        val satFirst = ((local.dayOfWeek.value + 1) % 7) + 1 // Mon=1..Sun=7 -> Sat=1..Fri=7
        CalendarCell(day, iso, satFirst)
      }
      header to list
    } else {
      val target = today.withDayOfMonth(1).plusMonths(monthOffset.toLong())
      val daysInMonth = target.lengthOfMonth()
      val header = "${JalaliCalendarConverter.monthName(target.monthValue, CalendarSystemType.GREGORIAN)} ${target.year}"
      val list = (1..daysInMonth).map { day ->
        val local = target.withDayOfMonth(day)
        val satFirst = ((local.dayOfWeek.value + 1) % 7) + 1
        CalendarCell(day, local.toString(), satFirst)
      }
      header to list
    }
  }

  val tasksByDate = remember(bundle.tasks) {
    bundle.tasks.groupBy { it.dueDateIso }
  }
  val holidaysByDate = remember(holidays) {
    holidays.groupBy { it.holidayDateIso }
  }
  val workingDayMap = remember(workSchedules) {
    workSchedules.associate { it.dayOfWeek to it.isWorkingDay }
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
  ) {
    RayaCard {
      Column(modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md), verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { monthOffset -= 1 }, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "ماه قبل")
          }
          Text(formatAppDigits(monthHeader), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { monthOffset = 0; selectedDateIso = today.toString() }) {
              Text("امروز")
            }
            IconButton(onClick = { monthOffset += 1 }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "ماه بعد")
            }
          }
        }

        // Weekday headers (Sat -> Fri)
        Row(modifier = Modifier.fillMaxWidth()) {
          (1..7).forEach { dow ->
            Text(
              text = JalaliCalendarConverter.persianWeekDayName(dow).take(2),
              style = MaterialTheme.typography.labelSmall,
              textAlign = TextAlign.Center,
              modifier = Modifier.weight(1f),
            )
          }
        }

        val leadingBlanks = (cells.firstOrNull()?.dayOfWeekSatFirst ?: 1) - 1
        val gridSlots = List(leadingBlanks) { null } + cells
        val rows = gridSlots.chunked(7)
        rows.forEach { week ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            for (slotIdx in 0 until 7) {
              val cell = week.getOrNull(slotIdx)
              if (cell == null) {
                Spacer(Modifier.weight(1f).height(52.dp))
              } else {
                val dayTasks = tasksByDate[cell.isoDate].orEmpty()
                val dayHolidays = holidaysByDate[cell.isoDate].orEmpty()
                val isSelected = cell.isoDate == selectedDateIso
                val isNonWorking = workingDayMap[cell.dayOfWeekSatFirst] == false || dayHolidays.isNotEmpty()

                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                      when {
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        isNonWorking -> RayaColors.StatusDanger.copy(alpha = 0.08f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                      },
                    )
                    .border(
                      width = if (cell.isoDate == today.toString()) 1.5.dp else 0.5.dp,
                      color = if (cell.isoDate == today.toString()) MaterialTheme.colorScheme.primary else Color.Transparent,
                      shape = MaterialTheme.shapes.small,
                    )
                    .clickable { selectedDateIso = cell.isoDate }
                    .padding(4.dp),
                ) {
                  Text(
                    text = formatAppDigits(cell.dayNumber.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (dayHolidays.isNotEmpty()) RayaColors.StatusDanger else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.TopStart),
                  )
                  Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    if (dayHolidays.isNotEmpty()) {
                      Box(Modifier.size(6.dp).clip(CircleShape).background(RayaColors.StatusDanger))
                    }
                    if (dayTasks.isNotEmpty()) {
                      Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Selected Day Agenda
    RayaCard {
      Column(
        modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Text(
          text = "برنامه روز: ${JalaliCalendarConverter.formatIsoDate(selectedDateIso, calendarSystem, numeralMode)}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        HorizontalDivider()
        val selHolidays = holidaysByDate[selectedDateIso].orEmpty()
        val selTasks = tasksByDate[selectedDateIso].orEmpty()
        selHolidays.forEach { hol ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.EventBusy, contentDescription = null, tint = RayaColors.StatusDanger, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("تعطیلی: ${hol.title}", color = RayaColors.StatusDanger, style = MaterialTheme.typography.bodyMedium)
          }
        }
        if (selTasks.isEmpty() && selHolidays.isEmpty()) {
          Text("رویداد یا مهلت وظیفه‌ای در این روز ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          selTasks.forEach { t ->
            Surface(
              onClick = { onSelectTask(t.id) },
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(RayaSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(t.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(formatAppDigits(formatPercent(t.progressPercent)), style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ProjectWorkloadTab(
  workload: List<PersonWorkloadSummary>,
) {
  if (workload.isEmpty()) {
    RayaEmptyState(
      title = "بار کاری افراد ثبت نشده است",
      description = "با تعیین مسئول اصلی و مجریان روی وظایف پروژه، خلاصه بار کاری و ساعات هر فرد به‌صورت واقعی محاسبه می‌شود.",
      icon = Icons.Outlined.Person,
    )
    return
  }

  val maxTasks = (workload.maxOfOrNull { it.accountableCount + it.executorCount } ?: 1).coerceAtLeast(1)

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("project_workload_list"),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    contentPadding = PaddingValues(bottom = 84.dp),
  ) {
    items(workload, key = { it.personName }) { item ->
      val totalInvolved = (item.accountableCount + item.executorCount).coerceAtLeast(1)
      val loadRatio = (totalInvolved.toFloat() / maxTasks.toFloat()).coerceIn(0f, 1f)

      RayaCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(6.dp))
              Text(item.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (item.overdueCount > 0) {
              StatusBadge(
                label = formatAppDigits("${item.overdueCount} عقب‌افتاده"),
                containerColor = RayaColors.StatusDanger.copy(alpha = 0.14f),
                contentColor = RayaColors.StatusDanger,
              )
            }
          }
          LinearProgressIndicator(
            progress = { loadRatio },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = if (item.overdueCount > 0) RayaColors.StatusWarning else MaterialTheme.colorScheme.primary,
          )
          Text(
            text = formatAppDigits(
              "مسئول پاسخگو: ${item.accountableCount} • مجری: ${item.executorCount} • تکمیل‌شده: ${item.completedCount}",
            ),
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            text = formatAppDigits(
              "تخمین کل: ${formatDurationMinutes(item.totalEstimatedMinutes)} • کارکرد واقعی: ${formatDurationMinutes(item.totalActualMinutes)} • تخصیص: ${item.allocationPercent}%",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
