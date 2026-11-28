package com.example.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.common.PersianFormatters
import com.example.core.model.CalendarSystemType
import java.time.LocalDate

@Composable
fun RayaDateField(
  label: String,
  isoDate: String,
  calendarSystem: CalendarSystemType,
  onDateChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "date_field",
) {
  val numeralMode = LocalNumeralMode.current
  var showPicker by rememberSaveable { mutableStateOf(false) }

  val displayValue = remember(isoDate, calendarSystem, numeralMode) {
    if (isoDate.isBlank()) {
      "تعیین نشده"
    } else {
      runCatching {
        JalaliCalendarConverter.formatIsoDate(isoDate, calendarSystem, numeralMode)
      }.getOrDefault(isoDate)
    }
  }

  OutlinedButton(
    onClick = { showPicker = true },
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .testTag(testTag),
  ) {
    Icon(Icons.Outlined.CalendarToday, contentDescription = null)
    Spacer(Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = formatAppDigits(displayValue),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
      )
    }
  }

  if (showPicker) {
    DualCalendarDatePickerDialog(
      title = label,
      initialIsoDate = isoDate.ifBlank { LocalDate.now().toString() },
      calendarSystem = calendarSystem,
      onDismiss = { showPicker = false },
      onConfirm = { newIso ->
        onDateChange(newIso)
        showPicker = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DualCalendarDatePickerDialog(
  title: String,
  initialIsoDate: String,
  calendarSystem: CalendarSystemType,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  val initialLocal = remember(initialIsoDate) {
    runCatching { LocalDate.parse(initialIsoDate) }.getOrDefault(LocalDate.now())
  }
  val initialJalali = remember(initialLocal) {
    JalaliCalendarConverter.gregorianToJalali(initialLocal.year, initialLocal.monthValue, initialLocal.dayOfMonth)
  }

  var jYear by remember(initialJalali) { mutableIntStateOf(initialJalali.year) }
  var jMonth by remember(initialJalali) { mutableIntStateOf(initialJalali.month) }
  var jDay by remember(initialJalali) { mutableIntStateOf(initialJalali.day) }
  var isoText by remember(initialIsoDate) { mutableStateOf(initialLocal.toString()) }

  fun syncFromJalali() {
    val clampedDay = jDay.coerceIn(1, JalaliCalendarConverter.jalaliMonthLength(jYear, jMonth))
    jDay = clampedDay
    isoText = JalaliCalendarConverter.jalaliToIso(jYear, jMonth, clampedDay)
  }

  fun applyIso(newIso: String) {
    isoText = newIso
    runCatching { LocalDate.parse(newIso) }.getOrNull()?.let { d ->
      val j = JalaliCalendarConverter.gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
      jYear = j.year
      jMonth = j.month
      jDay = j.day
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm)) {
        Text("انتخاب سریع:", style = MaterialTheme.typography.labelMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          listOf(0L to "امروز", 7L to "+۷ روز", 14L to "+۱۴ روز", 30L to "+۳۰ روز", 90L to "+۹۰ روز")
            .forEach { (offset, label) ->
              FilterChip(
                selected = false,
                onClick = { applyIso(LocalDate.now().plusDays(offset).toString()) },
                label = { Text(label) },
              )
            }
        }

        if (calendarSystem == CalendarSystemType.JALALI) {
          Text("تنظیم تاریخ شمسی:", style = MaterialTheme.typography.labelMedium)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DateStepperBox(
              label = "سال",
              value = jYear.toString(),
              onDecrement = { jYear = (jYear - 1).coerceAtLeast(1350); syncFromJalali() },
              onIncrement = { jYear = (jYear + 1).coerceAtMost(1450); syncFromJalali() },
              modifier = Modifier.weight(1f),
            )
            DateStepperBox(
              label = "ماه",
              value = JalaliCalendarConverter.monthName(jMonth, CalendarSystemType.JALALI),
              onDecrement = { jMonth = if (jMonth <= 1) 12 else jMonth - 1; syncFromJalali() },
              onIncrement = { jMonth = if (jMonth >= 12) 1 else jMonth + 1; syncFromJalali() },
              modifier = Modifier.weight(1f),
            )
            DateStepperBox(
              label = "روز",
              value = jDay.toString(),
              onDecrement = {
                val max = JalaliCalendarConverter.jalaliMonthLength(jYear, jMonth)
                jDay = if (jDay <= 1) max else jDay - 1
                syncFromJalali()
              },
              onIncrement = {
                val max = JalaliCalendarConverter.jalaliMonthLength(jYear, jMonth)
                jDay = if (jDay >= max) 1 else jDay + 1
                syncFromJalali()
              },
              modifier = Modifier.weight(1f),
            )
          }
        }

        OutlinedTextField(
          value = isoText,
          onValueChange = { applyIso(it) },
          label = { Text("تاریخ ایزو (YYYY-MM-DD)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("date_picker_iso_input"),
        )

        val valid = runCatching { LocalDate.parse(isoText) }.isSuccess
        if (valid) {
          val jalaliFormatted = JalaliCalendarConverter.formatIsoDate(isoText, CalendarSystemType.JALALI, numeralMode)
          val gregFormatted = JalaliCalendarConverter.formatIsoDate(isoText, CalendarSystemType.GREGORIAN, numeralMode)
          Text(
            text = "شمسی: $jalaliFormatted\nمیلادی: ${PersianFormatters.isolateLtr(gregFormatted)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(isoText) },
        enabled = runCatching { LocalDate.parse(isoText) }.isSuccess,
        modifier = Modifier.testTag("date_picker_confirm_button"),
      ) {
        Text("تأیید")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}

@Composable
private fun DateStepperBox(
  label: String,
  value: String,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.padding(2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(verticalAlignment = Alignment.CenterVertically) {
      TextButton(onClick = onDecrement) { Text("-") }
      Text(formatAppDigits(value), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
      TextButton(onClick = onIncrement) { Text("+") }
    }
  }
}
