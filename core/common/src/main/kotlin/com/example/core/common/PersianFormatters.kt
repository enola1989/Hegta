package com.example.core.common

import com.example.core.model.NumeralMode
import java.util.UUID

object UuidGenerator {
  fun newId(): String = UUID.randomUUID().toString()
}

object PersianFormatters {
  private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
  private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

  fun formatDigits(input: String, mode: NumeralMode): String {
    return when (mode) {
      NumeralMode.PERSIAN -> toPersianDigits(input)
      NumeralMode.LATIN -> toLatinDigits(input)
    }
  }

  fun toPersianDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when {
        ch in '0'..'9' -> sb.append(persianDigits[ch - '0'])
        ch in '٠'..'٩' -> sb.append(persianDigits[ch - '٠'])
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun toLatinDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when {
        ch in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
        ch in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun isolateLtr(text: String): String = "\u2066$text\u2069"

  fun formatFileSize(bytes: Long, mode: NumeralMode = NumeralMode.PERSIAN): String {
    val raw = when {
      bytes < 1024 -> "$bytes بایت"
      bytes < 1024 * 1024 -> "${bytes / 1024} کیلوبایت"
      else -> String.format("%.1f مگابایت", bytes / (1024.0 * 1024.0))
    }
    return formatDigits(raw, mode)
  }
}
