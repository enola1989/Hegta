package com.example.core.model

data class CompanyContext(
  val companyId: String,
  val companyName: String,
  val storageDirName: String,
  val dbFileName: String,
  val brandColorHex: String,
  val defaultCalendar: CalendarSystemType,
  val sessionToken: String,
)

sealed interface CompanySessionState {
  data object None : CompanySessionState
  data class Switching(val targetCompanyId: String) : CompanySessionState
  data class Active(val context: CompanyContext) : CompanySessionState
  data class Error(val message: String) : CompanySessionState
}
