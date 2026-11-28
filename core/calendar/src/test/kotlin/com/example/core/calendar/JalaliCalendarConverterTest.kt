package com.example.core.calendar

import com.example.core.model.CalendarSystemType
import com.example.core.model.NumeralMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JalaliCalendarConverterTest {

  @Test
  fun `leap years in Iranian calendar match astronomical cycle`() {
    assertTrue(JalaliCalendarConverter.isJalaliLeapYear(1399))
    assertFalse(JalaliCalendarConverter.isJalaliLeapYear(1400))
    assertFalse(JalaliCalendarConverter.isJalaliLeapYear(1401))
    assertFalse(JalaliCalendarConverter.isJalaliLeapYear(1402))
    assertTrue(JalaliCalendarConverter.isJalaliLeapYear(1403))
    assertFalse(JalaliCalendarConverter.isJalaliLeapYear(1404))
    assertTrue(JalaliCalendarConverter.isJalaliLeapYear(1408))
  }

  @Test
  fun `boundary dates Nowruz and Esfand 30 convert accurately`() {
    // 1403 was a leap year -> 1403/12/30 = 2025-03-20, 1404/01/01 = 2025-03-21
    assertEquals("2025-03-20", JalaliCalendarConverter.jalaliToIso(1403, 12, 30))
    assertEquals("2025-03-21", JalaliCalendarConverter.jalaliToIso(1404, 1, 1))
    // 1402 was non-leap -> 1402/12/29 = 2024-03-19, 1403/01/01 = 2024-03-20
    assertEquals("2024-03-19", JalaliCalendarConverter.jalaliToIso(1402, 12, 29))
    assertEquals("2024-03-20", JalaliCalendarConverter.jalaliToIso(1403, 1, 1))
  }

  @Test
  fun `round trip conversion over 2000 consecutive days has zero drift`() {
    var date = LocalDate.of(2020, 1, 1)
    repeat(2500) {
      val iso = date.toString()
      val jalali = JalaliCalendarConverter.isoToJalali(iso)
      val backToIso = JalaliCalendarConverter.jalaliToIso(jalali.year, jalali.month, jalali.day)
      assertEquals("Mismatch at $iso -> $jalali", iso, backToIso)
      date = date.plusDays(1)
    }
  }

  @Test
  fun `formatIsoDate renders Persian and Latin digits properly`() {
    val formattedFa = JalaliCalendarConverter.formatIsoDate(
      isoDate = "2025-03-21",
      system = CalendarSystemType.JALALI,
      numeralMode = NumeralMode.PERSIAN,
    )
    assertEquals("۱ فروردین ۱۴۰۴", formattedFa)

    val formattedEn = JalaliCalendarConverter.formatIsoDate(
      isoDate = "2025-03-21",
      system = CalendarSystemType.JALALI,
      numeralMode = NumeralMode.LATIN,
    )
    assertEquals("1 فروردین 1404", formattedEn)
  }
}
