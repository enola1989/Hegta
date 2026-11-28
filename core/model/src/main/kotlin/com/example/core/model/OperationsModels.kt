package com.example.core.model

import kotlinx.serialization.Serializable

enum class ObjectiveScope(val persianLabel: String) {
  COMPANY("سطح شرکت"),
  PROJECT("سطح پروژه"),
}

enum class ObjectiveStatus(val persianLabel: String) {
  ACTIVE("فعال"),
  AT_RISK("در معرض ریسک"),
  ACHIEVED("محقق‌شده"),
  CANCELLED("لغوشده"),
}

enum class KpiDirection(val persianLabel: String) {
  HIGHER_BETTER("بیشتر بهتر"),
  LOWER_BETTER("کمتر بهتر"),
  TARGET_EXACT("نزدیک به هدف"),
}

enum class MeasurementPeriod(val persianLabel: String) {
  WEEKLY("هفتگی"),
  MONTHLY("ماهانه"),
  QUARTERLY("فصلی"),
  YEARLY("سالانه"),
}

enum class RiskLevel(val persianLabel: String) {
  LOW("کم"),
  MEDIUM("متوسط"),
  HIGH("بالا"),
  CRITICAL("بحرانی"),
}

enum class RiskStatus(val persianLabel: String) {
  IDENTIFIED("شناسایی‌شده"),
  MONITORING("تحت پایش"),
  MITIGATED("کاهش‌یافته"),
  OCCURRED("رخ‌داده"),
  CLOSED("بسته‌شده"),
}

enum class IssueSeverity(val persianLabel: String) {
  LOW("کم"),
  MEDIUM("متوسط"),
  HIGH("بالا"),
  BLOCKER("مسدودکننده"),
}

enum class IssueStatus(val persianLabel: String) {
  OPEN("باز"),
  IN_PROGRESS("در حال پیگیری"),
  RESOLVED("رفع‌شده"),
  CLOSED("بسته‌شده"),
}

enum class CorrectiveActionStatus(val persianLabel: String) {
  OPEN("باز"),
  IN_PROGRESS("در حال اجرا"),
  DONE("تکمیل‌شده"),
}

data class ObjectiveItem(
  val id: String,
  val scope: ObjectiveScope = ObjectiveScope.COMPANY,
  val projectId: String? = null,
  val projectName: String = "",
  val title: String,
  val description: String = "",
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
  val startDateIso: String,
  val dueDateIso: String,
  val priority: ProjectPriority = ProjectPriority.MEDIUM,
  val status: ObjectiveStatus = ObjectiveStatus.ACTIVE,
  val progressPercent: Double = 0.0,
  val kpiCount: Int = 0,
)

data class KpiItem(
  val id: String,
  val objectiveId: String,
  val name: String,
  val definition: String = "",
  val unit: String = "%",
  val targetValue: Double,
  val currentValue: Double = 0.0,
  val attainmentPercent: Double = 0.0,
  val direction: KpiDirection = KpiDirection.HIGHER_BETTER,
  val measurementPeriod: MeasurementPeriod = MeasurementPeriod.MONTHLY,
  val calculationMethod: String = "",
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
)

data class KpiRecordItem(
  val id: String,
  val kpiId: String,
  val recordedDateIso: String,
  val periodLabel: String,
  val actualValue: Double,
  val note: String = "",
  val createdAtMs: Long = 0L,
)

data class ObjectiveDetailBundle(
  val objective: ObjectiveItem,
  val kpis: List<KpiItem>,
  val recordsByKpiId: Map<String, List<KpiRecordItem>>,
)

data class RiskItem(
  val id: String,
  val projectId: String? = null,
  val projectName: String = "",
  val title: String,
  val description: String = "",
  val probabilityScore: Int = 3,
  val impactScore: Int = 3,
  val riskLevel: RiskLevel = RiskLevel.MEDIUM,
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
  val mitigationPlan: String = "",
  val responsePlan: String = "",
  val status: RiskStatus = RiskStatus.IDENTIFIED,
  val identifiedDateIso: String,
  val reviewDateIso: String? = null,
  val convertedTaskId: String? = null,
  val convertedTaskCode: String? = null,
  val convertedTaskTitle: String? = null,
)

data class IssueItem(
  val id: String,
  val projectId: String? = null,
  val projectName: String = "",
  val title: String,
  val description: String = "",
  val reportedDateIso: String,
  val ownerPersonId: String? = null,
  val ownerLabel: String = "",
  val severity: IssueSeverity = IssueSeverity.MEDIUM,
  val dueDateIso: String? = null,
  val status: IssueStatus = IssueStatus.OPEN,
  val convertedTaskId: String? = null,
  val convertedTaskCode: String? = null,
  val convertedTaskTitle: String? = null,
)

data class CorrectiveActionItem(
  val id: String,
  val issueId: String? = null,
  val riskId: String? = null,
  val title: String,
  val description: String = "",
  val responsiblePersonId: String? = null,
  val responsibleLabel: String = "",
  val dueDateIso: String? = null,
  val completedDateIso: String? = null,
  val status: CorrectiveActionStatus = CorrectiveActionStatus.OPEN,
)

@Serializable
enum class DashboardWidgetType(val persianLabel: String) {
  PROJECTS_ACTIVE("پروژه‌های کل و فعال"),
  PROJECTS_COMPLETED("پروژه‌های تکمیل‌شده"),
  TASKS_OVERDUE("وظایف عقب‌افتاده"),
  TASKS_UPCOMING("وظایف نزدیک موعد"),
  MEETINGS_UPCOMING("جلسات پیش‌رو"),
  ASSETS_SUMMARY("وضعیت تجهیزات"),
  ASSETS_SERVICE_DUE("سرویس‌های نزدیک تجهیزات"),
  OBJECTIVES_KPI("خلاصه اهداف و شاخص‌ها"),
  RISKS_ISSUES_ALERT("ریسک‌ها و مشکلات مهم"),
  PEOPLE_DEPARTMENTS("افراد و واحدها"),
  RECENT_ACTIVITY("فعالیت‌های اخیر"),
}

@Serializable
data class DashboardWidgetConfig(
  val type: DashboardWidgetType,
  val visible: Boolean = true,
  val orderIndex: Int = type.ordinal,
)

enum class ReportType(val persianLabel: String) {
  COMPANY_SUMMARY("خلاصه کل شرکت"),
  PROJECTS_STATUS("وضعیت پروژه‌ها"),
  DELAYED_TASKS("وظایف عقب‌افتاده"),
  PERSONNEL_PERFORMANCE("عملکرد پرسنل"),
  MEETINGS_DECISIONS("جلسات و مصوبات"),
  ASSETS_STATUS("وضعیت تجهیزات"),
  ASSETS_MAINTENANCE("خرابی‌ها و سرویس تجهیزات"),
  DOCUMENTS_ARCHIVE("اسناد و مدارک"),
  GOALS_KPIS("اهداف و شاخص‌های کلیدی"),
  RISKS_ISSUES("ریسک‌ها و مشکلات"),
  PERIODIC_OPERATION("گزارش دوره‌ای عملکرد"),
}

data class GeneratedReportData(
  val type: ReportType,
  val title: String,
  val subtitle: String,
  val summaryMetrics: List<Pair<String, String>>,
  val headers: List<String>,
  val rows: List<List<String>>,
)

data class CompanyDashboardSnapshot(
  val totalProjects: Int,
  val activeProjects: Int,
  val completedProjects: Int,
  val overdueTasks: Int,
  val upcomingTasks7Days: Int,
  val upcomingMeetings: Int,
  val totalAssets: Int,
  val readyAssets: Int,
  val inUseAssets: Int,
  val maintenanceAssets: Int,
  val upcomingServiceAssets: Int,
  val totalObjectives: Int,
  val achievedObjectives: Int,
  val avgObjectiveProgressPercent: Double,
  val highCriticalRisks: Int,
  val openIssues: Int,
  val activePeople: Int,
  val totalDepartments: Int,
)
