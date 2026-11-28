package com.example.core.model

data class JalaliDate(
  val year: Int,
  val month: Int,
  val day: Int,
) {
  init {
    require(month in 1..12) { "Invalid Jalali month: $month" }
    require(day in 1..31) { "Invalid Jalali day: $day" }
  }
}

data class GregorianDate(
  val year: Int,
  val month: Int,
  val day: Int,
) {
  init {
    require(month in 1..12) { "Invalid Gregorian month: $month" }
    require(day in 1..31) { "Invalid Gregorian day: $day" }
  }
}

enum class HolidayType {
  OFFICIAL,
  COMPANY,
  PROJECT,
}

data class CompanyCalendar(
  val id: String,
  val name: String,
  val scope: String,
  val calendarSystem: CalendarSystemType,
  val timezoneId: String = "Asia/Tehran",
  val isDefault: Boolean = true,
)

data class HolidayItem(
  val id: String,
  val calendarId: String,
  val holidayDateIso: String,
  val title: String,
  val holidayType: HolidayType,
  val isRecurringYearly: Boolean = false,
)

data class WorkScheduleDay(
  val id: String,
  val calendarId: String,
  val dayOfWeek: Int, // 1 = Saturday .. 7 = Friday (or ISO 1..7)
  val isWorkingDay: Boolean,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val breakMinutes: Int,
)

data class ActivityLogEntry(
  val id: String,
  val entityType: String,
  val entityId: String,
  val action: String,
  val summary: String,
  val occurredAtMs: Long,
)
