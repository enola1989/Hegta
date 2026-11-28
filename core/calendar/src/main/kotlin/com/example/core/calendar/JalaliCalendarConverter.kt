package com.example.core.calendar

import com.example.core.common.PersianFormatters
import com.example.core.model.CalendarSystemType
import com.example.core.model.GregorianDate
import com.example.core.model.JalaliDate
import com.example.core.model.NumeralMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Pure, DST-safe Jalali <-> Gregorian calendar engine.
 * Date-only values are always represented as ISO-8601 Gregorian strings ("YYYY-MM-DD")
 * completely decoupled from epoch milliseconds to prevent timezone/DST day-shift bugs.
 */
object JalaliCalendarConverter {

  private val persianMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
  )

  private val gregorianMonthsFa = listOf(
    "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
    "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
  )

  private val persianWeekDays = listOf(
    "شنبه", "یک‌شنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
  )

  // Breaks in Iranian solar calendar 33-year / Borkowski cycle for accurate leap years (years 1178..1600+ SH)
  private val jalaliBreaks = intArrayOf(
    -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
  )

  fun isJalaliLeapYear(jy: Int): Boolean {
    return jalaliCal(jy).leap == 0
  }

  fun jalaliMonthLength(jy: Int, jm: Int): Int {
    return when {
      jm <= 6 -> 31
      jm <= 11 -> 30
      isJalaliLeapYear(jy) -> 30
      else -> 29
    }
  }

  fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
    val jdn = gregorianToJdn(gy, gm, gd)
    return jdnToJalali(jdn)
  }

  fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): GregorianDate {
    val maxDay = jalaliMonthLength(jy, jm)
    require(jd in 1..maxDay) { "Invalid day $jd for Jalali $jy/$jm (max $maxDay)" }
    val jdn = jalaliToJdn(jy, jm, jd)
    return jdnToGregorian(jdn)
  }

  fun isoToJalali(isoDate: String): JalaliDate {
    val localDate = LocalDate.parse(isoDate, DateTimeFormatter.ISO_LOCAL_DATE)
    return gregorianToJalali(localDate.year, localDate.monthValue, localDate.dayOfMonth)
  }

  fun jalaliToIso(jy: Int, jm: Int, jd: Int): String {
    val g = jalaliToGregorian(jy, jm, jd)
    return LocalDate.of(g.year, g.month, g.day).format(DateTimeFormatter.ISO_LOCAL_DATE)
  }

  fun epochMsToIsoDate(epochMs: Long, timezoneId: String = "Asia/Tehran"): String {
    val zone = ZoneId.of(timezoneId)
    return Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()
      .format(DateTimeFormatter.ISO_LOCAL_DATE)
  }

  fun formatIsoDate(
    isoDate: String,
    system: CalendarSystemType,
    numeralMode: NumeralMode = NumeralMode.PERSIAN,
    includeMonthName: Boolean = true,
  ): String {
    val localDate = LocalDate.parse(isoDate, DateTimeFormatter.ISO_LOCAL_DATE)
    val raw = when (system) {
      CalendarSystemType.JALALI -> {
        val j = gregorianToJalali(localDate.year, localDate.monthValue, localDate.dayOfMonth)
        if (includeMonthName) {
          "${j.day} ${persianMonths[j.month - 1]} ${j.year}"
        } else {
          String.format("%04d/%02d/%02d", j.year, j.month, j.day)
        }
      }
      CalendarSystemType.GREGORIAN -> {
        if (includeMonthName) {
          "${localDate.dayOfMonth} ${gregorianMonthsFa[localDate.monthValue - 1]} ${localDate.year}"
        } else {
          String.format("%04d-%02d-%02d", localDate.year, localDate.monthValue, localDate.dayOfMonth)
        }
      }
    }
    return PersianFormatters.formatDigits(raw, numeralMode)
  }

  fun formatEpochDateTime(
    epochMs: Long,
    system: CalendarSystemType,
    timezoneId: String = "Asia/Tehran",
    numeralMode: NumeralMode = NumeralMode.PERSIAN,
  ): String {
    val zone = ZoneId.of(timezoneId)
    val zdt = Instant.ofEpochMilli(epochMs).atZone(zone)
    val dateIso = zdt.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
    val dateStr = formatIsoDate(dateIso, system, numeralMode, includeMonthName = true)
    val timeStr = PersianFormatters.formatDigits(
      String.format("%02d:%02d", zdt.hour, zdt.minute),
      numeralMode,
    )
    return "$dateStr - $timeStr"
  }

  fun monthName(month: Int, system: CalendarSystemType): String {
    return when (system) {
      CalendarSystemType.JALALI -> persianMonths[(month - 1).coerceIn(0, 11)]
      CalendarSystemType.GREGORIAN -> gregorianMonthsFa[(month - 1).coerceIn(0, 11)]
    }
  }

  fun persianWeekDayName(dayOfWeek1To7SatFirst: Int): String {
    return persianWeekDays[(dayOfWeek1To7SatFirst - 1).coerceIn(0, 6)]
  }

  private data class JalaliCalResult(val leap: Int, val gy: Int, val march: Int)

  private fun jalaliCal(jy: Int): JalaliCalResult {
    val bl = jalaliBreaks.size
    val gy = jy + 621
    var leapJ = -14
    var jp = jalaliBreaks[0]
    var jump = 0
    for (i in 1 until bl) {
      val jm = jalaliBreaks[i]
      jump = jm - jp
      if (jy < jm) break
      leapJ += (jump / 33) * 8 + ((jump % 33) / 4)
      jp = jm
    }
    var n = jy - jp
    leapJ += (n / 33) * 8 + ((n % 33 + 3) / 4)
    if (jump % 33 == 4 && jump - n == 4) {
      leapJ += 1
    }
    val leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150
    val march = 20 + leapJ - leapG
    if (jump - n < 6) {
      n = n - jump + ((jump + 4) / 33) * 33
    }
    var leap = (((n + 1) % 33) - 1) % 4
    if (leap == -1) leap = 4
    return JalaliCalResult(leap = leap, gy = gy, march = march)
  }

  private fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Int {
    val r = jalaliCal(jy)
    return gregorianToJdn(r.gy, 3, r.march) + (jm - 1) * 31 - (jm / 7) * (jm - 7) + jd - 1
  }

  private fun jdnToJalali(jdn: Int): JalaliDate {
    val gy = jdnToGregorian(jdn).year
    var jy = gy - 621
    val r = jalaliCal(jy)
    val jdn1f = gregorianToJdn(gy, 3, r.march)
    var k = jdn - jdn1f
    if (k >= 0) {
      if (k <= 185) {
        val jm = 1 + k / 31
        val jd = (k % 31) + 1
        return JalaliDate(jy, jm, jd)
      } else {
        k -= 186
      }
    } else {
      jy -= 1
      k += 179
      if (r.leap == 1) k += 1
    }
    val jm = 7 + k / 30
    val jd = (k % 30) + 1
    return JalaliDate(jy, jm, jd)
  }

  private fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Int {
    var d = ((gy + ((gm - 8) / 6) + 100100) * 1461) / 4 +
      (153 * ((gm + 9) % 12) + 2) / 5 +
      gd - 34840408
    d = d - (((gy + 100100 + ((gm - 8) / 6)) / 100) * 3) / 4 + 752
    return d
  }

  private fun jdnToGregorian(jdn: Int): GregorianDate {
    var j = 4 * jdn + 139361631
    j += (((4 * jdn + 183187720) / 146097) * 3) / 4 * 4 - 3908
    val i = ((j % 1461) / 4) * 5 + 308
    val gd = (i % 153) / 5 + 1
    val gm = ((i / 153) % 12) + 1
    val gy = j / 1461 - 100100 + (8 - gm) / 6
    return GregorianDate(gy, gm, gd)
  }
}
