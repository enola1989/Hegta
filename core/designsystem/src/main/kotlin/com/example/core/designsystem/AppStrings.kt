package com.example.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.core.model.AppLanguage
import com.example.core.model.DashboardWidgetType
import com.example.core.model.DocumentType
import com.example.core.model.IssueSeverity
import com.example.core.model.IssueStatus
import com.example.core.model.MeetingStatus
import com.example.core.model.ObjectiveScope
import com.example.core.model.ObjectiveStatus
import com.example.core.model.ReportType
import com.example.core.model.RiskLevel
import com.example.core.model.RiskStatus

@Immutable
data class AppStrings(
  val appName: String,
  val selectorSubtitle: String,
  val newCompany: String,
  val totalCompanies: String,
  val activeCompanies: String,
  val dataIsolation: String,
  val isolated: String,
  val isolatedDesc: String,
  val searchCompaniesPlaceholder: String,
  val filterAll: String,
  val filterActive: String,
  val filterInactive: String,
  val noCompaniesYet: String,
  val noCompaniesFilter: String,
  val createFirstCompany: String,
  val enterCompany: String,
  val edit: String,
  val save: String,
  val cancel: String,
  val close: String,
  val delete: String,
  val retry: String,
  val active: String,
  val inactive: String,
  val languageLabel: String,
  val selectLanguageTitle: String,
  val themeLabel: String,
  val themeSystem: String,
  val themeLight: String,
  val themeDark: String,
  val numeralsLabel: String,
  val numeralsPersian: String,
  val numeralsLatin: String,
  val settingsTitle: String,
  val securitySection: String,
  val enablePinLock: String,
  val lockActiveBadge: String,
  val biometricLogin: String,
  val changePin: String,
  val disableLock: String,
  val lockScreenTitle: String,
  val lockScreenSubtitle: String,
  val unlockAction: String,
  val recoveryCodeAction: String,
  val switchCompany: String,
  val viewAllCompanies: String,
  val lockAppAction: String,
  val customizeWidgets: String,
  val resetDefaults: String,
  val sectionOverview: String,
  val sectionProjects: String,
  val sectionResources: String,
  val sectionDocsMeetings: String,
  val sectionOperations: String,
  val sectionDepartments: String,
  val sectionFiles: String,
  val sectionCalendarSettings: String,
  val tabDocuments: String,
  val tabMeetings: String,
  val tabObjectivesKpis: String,
  val tabRisksIssues: String,
  val tabReports: String,
  val newObjective: String,
  val newKpi: String,
  val recordKpiValue: String,
  val newRisk: String,
  val newIssue: String,
  val convertToTask: String,
  val convertedToTaskPrefix: String,
  val exportPdf: String,
  val exportCsv: String,
  val generateReport: String,
  val reportFilters: String,
  val allProjects: String,
  val fromDate: String,
  val toDate: String,
  val riskMatrixTitle: String,
  val probabilityLabel: String,
  val impactLabel: String,
  val correctiveActionsTitle: String,
  val addCorrectiveAction: String,
  val dashboardWidgetsTitle: String,
  val widgetProjectsActive: String,
  val widgetProjectsCompleted: String,
  val widgetTasksOverdue: String,
  val widgetTasksUpcoming: String,
  val widgetMeetingsUpcoming: String,
  val widgetAssetsSummary: String,
  val widgetAssetsServiceDue: String,
  val widgetObjectivesKpi: String,
  val widgetRisksIssuesAlert: String,
  val widgetPeopleDepartments: String,
  val widgetRecentActivity: String,
  val reportCompanySummary: String,
  val reportProjectsStatus: String,
  val reportDelayedTasks: String,
  val reportPersonnelPerformance: String,
  val reportMeetingsDecisions: String,
  val reportAssetsStatus: String,
  val reportAssetsMaintenance: String,
  val reportDocumentsArchive: String,
  val reportGoalsKpis: String,
  val reportRisksIssues: String,
  val reportPeriodicOperation: String,
  val companyProfileTitle: String,
  val recentActivityTitle: String,
  val changeLogo: String,
) {
  fun widgetLabel(type: DashboardWidgetType): String = when (type) {
    DashboardWidgetType.PROJECTS_ACTIVE -> widgetProjectsActive
    DashboardWidgetType.PROJECTS_COMPLETED -> widgetProjectsCompleted
    DashboardWidgetType.TASKS_OVERDUE -> widgetTasksOverdue
    DashboardWidgetType.TASKS_UPCOMING -> widgetTasksUpcoming
    DashboardWidgetType.MEETINGS_UPCOMING -> widgetMeetingsUpcoming
    DashboardWidgetType.ASSETS_SUMMARY -> widgetAssetsSummary
    DashboardWidgetType.ASSETS_SERVICE_DUE -> widgetAssetsServiceDue
    DashboardWidgetType.OBJECTIVES_KPI -> widgetObjectivesKpi
    DashboardWidgetType.RISKS_ISSUES_ALERT -> widgetRisksIssuesAlert
    DashboardWidgetType.PEOPLE_DEPARTMENTS -> widgetPeopleDepartments
    DashboardWidgetType.RECENT_ACTIVITY -> widgetRecentActivity
  }

  fun reportLabel(type: ReportType): String = when (type) {
    ReportType.COMPANY_SUMMARY -> reportCompanySummary
    ReportType.PROJECTS_STATUS -> reportProjectsStatus
    ReportType.DELAYED_TASKS -> reportDelayedTasks
    ReportType.PERSONNEL_PERFORMANCE -> reportPersonnelPerformance
    ReportType.MEETINGS_DECISIONS -> reportMeetingsDecisions
    ReportType.ASSETS_STATUS -> reportAssetsStatus
    ReportType.ASSETS_MAINTENANCE -> reportAssetsMaintenance
    ReportType.DOCUMENTS_ARCHIVE -> reportDocumentsArchive
    ReportType.GOALS_KPIS -> reportGoalsKpis
    ReportType.RISKS_ISSUES -> reportRisksIssues
    ReportType.PERIODIC_OPERATION -> reportPeriodicOperation
  }

  fun objectiveScopeLabel(scope: ObjectiveScope): String = when (this) {
    PersianAppStrings -> scope.persianLabel
    else -> when (scope) {
      ObjectiveScope.COMPANY -> "Company"
      ObjectiveScope.PROJECT -> "Project"
    }
  }

  fun objectiveStatusLabel(status: ObjectiveStatus): String = when (this) {
    PersianAppStrings -> status.persianLabel
    else -> when (status) {
      ObjectiveStatus.ACTIVE -> "Active"
      ObjectiveStatus.AT_RISK -> "At Risk"
      ObjectiveStatus.ACHIEVED -> "Achieved"
      ObjectiveStatus.CANCELLED -> "Cancelled"
    }
  }

  fun riskLevelLabel(level: RiskLevel): String = when (this) {
    PersianAppStrings -> level.persianLabel
    else -> level.name.lowercase().replaceFirstChar { it.uppercase() }
  }

  fun riskStatusLabel(status: RiskStatus): String = when (this) {
    PersianAppStrings -> status.persianLabel
    else -> status.name.lowercase().replaceFirstChar { it.uppercase() }
  }

  fun issueSeverityLabel(severity: IssueSeverity): String = when (this) {
    PersianAppStrings -> severity.persianLabel
    else -> severity.name.lowercase().replaceFirstChar { it.uppercase() }
  }

  fun issueStatusLabel(status: IssueStatus): String = when (this) {
    PersianAppStrings -> status.persianLabel
    else -> status.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
  }

  fun docTypeLabel(type: DocumentType): String = when (this) {
    PersianAppStrings -> type.persianLabel
    else -> type.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
  }

  fun meetingStatusLabel(status: MeetingStatus): String = when (this) {
    PersianAppStrings -> status.persianLabel
    else -> status.name.lowercase().replaceFirstChar { it.uppercase() }
  }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.FA }
val LocalAppStrings = staticCompositionLocalOf { PersianAppStrings }

val PersianAppStrings = AppStrings(
  appName = "Hegta",
  selectorSubtitle = "انتخاب و مدیریت شرکت‌های مستقل",
  newCompany = "شرکت جدید",
  totalCompanies = "کل شرکت‌های ثبت‌شده",
  activeCompanies = "شرکت‌های فعال",
  dataIsolation = "ایزوله‌سازی داده",
  isolated = "مستقل",
  isolatedDesc = "دیتابیس و مخزن فایل مجزا",
  searchCompaniesPlaceholder = "جست‌وجوی نام شرکت، شناسه داخلی یا حوزه فعالیت...",
  filterAll = "همه",
  filterActive = "فعال",
  filterInactive = "غیرفعال",
  noCompaniesYet = "هنوز شرکتی ثبت نشده است",
  noCompaniesFilter = "شرکتی با این فیلتر یافت نشد",
  createFirstCompany = "ایجاد اولین شرکت",
  enterCompany = "ورود",
  edit = "ویرایش",
  save = "ذخیره",
  cancel = "انصراف",
  close = "بستن",
  delete = "حذف",
  retry = "تلاش مجدد",
  active = "فعال",
  inactive = "غیرفعال",
  languageLabel = "زبان برنامه",
  selectLanguageTitle = "انتخاب زبان نمایش",
  themeLabel = "ظاهر برنامه (تم)",
  themeSystem = "سیستم",
  themeLight = "روشن",
  themeDark = "تاریک",
  numeralsLabel = "نمایش اعداد",
  numeralsPersian = "فارسی (۱۲۳)",
  numeralsLatin = "لاتین (123)",
  settingsTitle = "تنظیمات عمومی، زبان و امنیت",
  securitySection = "امنیت و قفل برنامه",
  enablePinLock = "فعال‌سازی رمز ورود (PIN)",
  lockActiveBadge = "قفل رمز ورود فعال است",
  biometricLogin = "ورود با اثر انگشت / بیومتریک",
  changePin = "تغییر رمز",
  disableLock = "غیرفعال‌سازی",
  lockScreenTitle = "ورود به Hegta",
  lockScreenSubtitle = "برای دسترسی به اطلاعات شرکت‌ها رمز عبور خود را وارد کنید",
  unlockAction = "ورود",
  recoveryCodeAction = "کد بازیابی",
  switchCompany = "تغییر شرکت",
  viewAllCompanies = "مشاهده فهرست کامل شرکت‌ها",
  lockAppAction = "قفل کردن برنامه",
  customizeWidgets = "شخصی‌سازی ویجت‌ها",
  resetDefaults = "بازنشانی پیش‌فرض",
  sectionOverview = "نمای کلی",
  sectionProjects = "پروژه‌ها",
  sectionResources = "افراد و تجهیزات",
  sectionDocsMeetings = "اسناد و جلسات",
  sectionOperations = "اهداف، ریسک و گزارش",
  sectionDepartments = "واحدهای سازمانی",
  sectionFiles = "مخزن فایل‌ها",
  sectionCalendarSettings = "تقویم و تنظیمات",
  tabDocuments = "اسناد و مدارک",
  tabMeetings = "جلسات و مصوبات",
  tabObjectivesKpis = "اهداف و KPI",
  tabRisksIssues = "ریسک و مشکلات",
  tabReports = "گزارش‌ها و خروجی",
  newObjective = "هدف جدید",
  newKpi = "افزودن شاخص (KPI)",
  recordKpiValue = "ثبت مقدار جدید",
  newRisk = "ریسک جدید",
  newIssue = "مشکل جدید",
  convertToTask = "تبدیل به وظیفه پروژه",
  convertedToTaskPrefix = "تبدیل به وظیفه:",
  exportPdf = "خروجی PDF",
  exportCsv = "خروجی CSV",
  generateReport = "تولید گزارش",
  reportFilters = "فیلترهای گزارش",
  allProjects = "همه پروژه‌ها",
  fromDate = "از تاریخ (YYYY-MM-DD)",
  toDate = "تا تاریخ (YYYY-MM-DD)",
  riskMatrixTitle = "ماتریس احتمال × اثر (۵×۵)",
  probabilityLabel = "احتمال (۱ تا ۵)",
  impactLabel = "اثر (۱ تا ۵)",
  correctiveActionsTitle = "اقدامات اصلاحی و پیگیری",
  addCorrectiveAction = "افزودن اقدام اصلاحی",
  dashboardWidgetsTitle = "داشبورد اجرایی شرکت",
  widgetProjectsActive = "پروژه‌های کل و فعال",
  widgetProjectsCompleted = "پروژه‌های تکمیل‌شده",
  widgetTasksOverdue = "وظایف عقب‌افتاده",
  widgetTasksUpcoming = "وظایف نزدیک موعد",
  widgetMeetingsUpcoming = "جلسات پیش‌رو",
  widgetAssetsSummary = "وضعیت تجهیزات",
  widgetAssetsServiceDue = "سرویس‌های نزدیک تجهیزات",
  widgetObjectivesKpi = "خلاصه اهداف و شاخص‌ها",
  widgetRisksIssuesAlert = "ریسک‌ها و مشکلات مهم",
  widgetPeopleDepartments = "افراد و واحدها",
  widgetRecentActivity = "فعالیت‌های اخیر",
  reportCompanySummary = "خلاصه کل شرکت",
  reportProjectsStatus = "وضعیت پروژه‌ها",
  reportDelayedTasks = "وظایف عقب‌افتاده",
  reportPersonnelPerformance = "عملکرد پرسنل",
  reportMeetingsDecisions = "جلسات و مصوبات",
  reportAssetsStatus = "وضعیت تجهیزات",
  reportAssetsMaintenance = "خرابی‌ها و سرویس تجهیزات",
  reportDocumentsArchive = "اسناد و مدارک",
  reportGoalsKpis = "اهداف و شاخص‌های کلیدی",
  reportRisksIssues = "ریسک‌ها و مشکلات",
  reportPeriodicOperation = "گزارش دوره‌ای عملکرد",
  companyProfileTitle = "پروفایل و هویت شرکت",
  recentActivityTitle = "تاریخچه فعالیت‌های اخیر شرکت",
  changeLogo = "تغییر لوگو",
)

val EnglishAppStrings = AppStrings(
  appName = "Hegta",
  selectorSubtitle = "Independent Multi-Company Command Center",
  newCompany = "New Company",
  totalCompanies = "Registered Companies",
  activeCompanies = "Active Companies",
  dataIsolation = "Data Isolation",
  isolated = "Isolated",
  isolatedDesc = "Dedicated SQLite DB & Vault",
  searchCompaniesPlaceholder = "Search company name, internal code, or industry...",
  filterAll = "All",
  filterActive = "Active",
  filterInactive = "Inactive",
  noCompaniesYet = "No companies created yet",
  noCompaniesFilter = "No companies match this filter",
  createFirstCompany = "Create First Company",
  enterCompany = "Open",
  edit = "Edit",
  save = "Save",
  cancel = "Cancel",
  close = "Close",
  delete = "Delete",
  retry = "Retry",
  active = "Active",
  inactive = "Inactive",
  languageLabel = "App Language",
  selectLanguageTitle = "Select Language",
  themeLabel = "Appearance (Theme)",
  themeSystem = "System",
  themeLight = "Light",
  themeDark = "Dark",
  numeralsLabel = "Numeral Format",
  numeralsPersian = "Persian (۱۲۳)",
  numeralsLatin = "Latin (123)",
  settingsTitle = "General, Language & Security Settings",
  securitySection = "Security & App Lock",
  enablePinLock = "Enable Passcode (PIN)",
  lockActiveBadge = "PIN Lock Enabled",
  biometricLogin = "Biometric / Fingerprint Unlock",
  changePin = "Change PIN",
  disableLock = "Disable",
  lockScreenTitle = "Sign in to Hegta",
  lockScreenSubtitle = "Enter your passcode to access your isolated company vaults",
  unlockAction = "Unlock",
  recoveryCodeAction = "Recovery",
  switchCompany = "Switch",
  viewAllCompanies = "View All Companies",
  lockAppAction = "Lock App",
  customizeWidgets = "Customize Widgets",
  resetDefaults = "Reset Defaults",
  sectionOverview = "Overview",
  sectionProjects = "Projects",
  sectionResources = "People & Assets",
  sectionDocsMeetings = "Docs & Meetings",
  sectionOperations = "OKRs, Risk & Reports",
  sectionDepartments = "Departments",
  sectionFiles = "File Vault",
  sectionCalendarSettings = "Calendar & Settings",
  tabDocuments = "Documents",
  tabMeetings = "Meetings",
  tabObjectivesKpis = "Goals & KPIs",
  tabRisksIssues = "Risks & Issues",
  tabReports = "Reports & Export",
  newObjective = "New Objective",
  newKpi = "Add KPI",
  recordKpiValue = "Log KPI Value",
  newRisk = "New Risk",
  newIssue = "New Issue",
  convertToTask = "Convert to Project Task",
  convertedToTaskPrefix = "Task:",
  exportPdf = "Export PDF",
  exportCsv = "Export CSV",
  generateReport = "Generate Report",
  reportFilters = "Report Filters",
  allProjects = "All Projects",
  fromDate = "From Date (YYYY-MM-DD)",
  toDate = "To Date (YYYY-MM-DD)",
  riskMatrixTitle = "Probability × Impact Matrix (5×5)",
  probabilityLabel = "Probability (1–5)",
  impactLabel = "Impact (1–5)",
  correctiveActionsTitle = "Corrective Actions",
  addCorrectiveAction = "Add Corrective Action",
  dashboardWidgetsTitle = "Executive Dashboard",
  widgetProjectsActive = "Total & Active Projects",
  widgetProjectsCompleted = "Completed Projects",
  widgetTasksOverdue = "Overdue Tasks",
  widgetTasksUpcoming = "Upcoming Tasks (7d)",
  widgetMeetingsUpcoming = "Upcoming Meetings",
  widgetAssetsSummary = "Equipment Status",
  widgetAssetsServiceDue = "Services Due Soon",
  widgetObjectivesKpi = "Objectives & KPIs",
  widgetRisksIssuesAlert = "Critical Risks & Issues",
  widgetPeopleDepartments = "People & Departments",
  widgetRecentActivity = "Recent Activity",
  reportCompanySummary = "Company Executive Summary",
  reportProjectsStatus = "Projects Status",
  reportDelayedTasks = "Overdue Tasks",
  reportPersonnelPerformance = "Personnel Performance",
  reportMeetingsDecisions = "Meetings & Decisions",
  reportAssetsStatus = "Assets Status",
  reportAssetsMaintenance = "Maintenance & Failures",
  reportDocumentsArchive = "Documents Archive",
  reportGoalsKpis = "Objectives & KPIs",
  reportRisksIssues = "Risks & Issues",
  reportPeriodicOperation = "Periodic Operations Report",
  companyProfileTitle = "Company Profile & Identity",
  recentActivityTitle = "Recent Company Activity",
  changeLogo = "Change Logo",
)
