package com.example.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CalendarSystemType {
  JALALI,
  GREGORIAN,
}

@Serializable
enum class NumeralMode {
  PERSIAN,
  LATIN,
}

@Serializable
enum class ThemePreference {
  SYSTEM,
  LIGHT,
  DARK,
}

@Serializable
enum class AppLanguage(
  val code: String,
  val nativeName: String,
  val englishName: String,
  val isRtl: Boolean,
  val defaultNumeralMode: NumeralMode,
  val defaultCalendar: CalendarSystemType,
) {
  FA("fa", "فارسی", "Persian", true, NumeralMode.PERSIAN, CalendarSystemType.JALALI),
  EN("en", "English", "English", false, NumeralMode.LATIN, CalendarSystemType.GREGORIAN),
  AR("ar", "العربية", "Arabic", true, NumeralMode.PERSIAN, CalendarSystemType.GREGORIAN),
  ZH("zh", "中文 (简体)", "Chinese", false, NumeralMode.LATIN, CalendarSystemType.GREGORIAN),
  ES("es", "Español", "Spanish", false, NumeralMode.LATIN, CalendarSystemType.GREGORIAN),
  FR("fr", "Français", "French", false, NumeralMode.LATIN, CalendarSystemType.GREGORIAN),
  DE("de", "Deutsch", "German", false, NumeralMode.LATIN, CalendarSystemType.GREGORIAN),
  TR("tr", "Türkçe", "Turkish", false, NumeralMode.LATIN, CalendarSystemType.GREGORIAN),
  RU("ru", "Русский", "Russian", false, NumeralMode.LATIN, CalendarSystemType.GREGORIAN),
  JA("ja", "日本語", "Japanese", false, NumeralMode.LATIN, CalendarSystemType.GREGORIAN),
  ;

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true) }
        ?: FA
  }
}

@Serializable
data class CompanySummary(
  val id: String,
  val name: String,
  val internalCode: String,
  val industry: String,
  val description: String = "",
  val managerName: String = "",
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val foundedDateIso: String? = null,
  val logoRelativePath: String? = null,
  val badgeRelativePath: String? = null,
  val brandColorHex: String = "#134E4A",
  val isActive: Boolean = true,
  val defaultCalendar: CalendarSystemType = CalendarSystemType.JALALI,
  val storageDirName: String,
  val dbFileName: String = "company.db",
  val createdAtMs: Long,
  val updatedAtMs: Long,
)

@Serializable
data class CompanyProfileDetail(
  val id: String,
  val companyUuid: String,
  val name: String,
  val internalCode: String,
  val industry: String,
  val description: String,
  val managerName: String,
  val phone: String,
  val email: String,
  val address: String,
  val foundedDateIso: String?,
  val logoRelativePath: String?,
  val badgeRelativePath: String?,
  val brandColorHex: String,
  val defaultCalendar: CalendarSystemType,
  val customSettingsJson: String = "{}",
  val createdAtMs: Long,
  val updatedAtMs: Long,
)

@Serializable
data class Department(
  val id: String,
  val parentDepartmentId: String? = null,
  val name: String,
  val code: String,
  val managerName: String = "",
  val description: String = "",
  val createdAtMs: Long,
  val updatedAtMs: Long,
)
