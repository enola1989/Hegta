package com.example.core.common

import com.example.core.model.NumeralMode
import org.junit.Assert.assertEquals
import org.junit.Test

class PersianFormattersTest {
  @Test
  fun `digit conversion switches cleanly between Persian and Latin`() {
    assertEquals("کد ۱۲۳-۴۵", PersianFormatters.formatDigits("کد 123-45", NumeralMode.PERSIAN))
    assertEquals("کد 123-45", PersianFormatters.formatDigits("کد ۱۲۳-۴۵", NumeralMode.LATIN))
  }
}
