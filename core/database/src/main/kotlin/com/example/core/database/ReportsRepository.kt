package com.example.core.database

import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.database.company.AssetEntity
import com.example.core.database.company.DepartmentEntity
import com.example.core.database.company.IssueEntity
import com.example.core.database.company.MeetingEntity
import com.example.core.database.company.ObjectiveEntity
import com.example.core.database.company.PersonEntity
import com.example.core.database.company.ProjectEntity
import com.example.core.database.company.RiskEntity
import com.example.core.database.company.TaskEntity
import com.example.core.model.AssetStatus
import com.example.core.model.CollaborationStatus
import com.example.core.model.CompanyDashboardSnapshot
import com.example.core.model.GeneratedReportData
import com.example.core.model.IssueStatus
import com.example.core.model.MeetingStatus
import com.example.core.model.ObjectiveStatus
import com.example.core.model.ProjectStatus
import com.example.core.model.ReportType
import com.example.core.model.RiskLevel
import com.example.core.model.RiskStatus
import com.example.core.model.TaskStatusCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

class ReportsRepository(
  private val sessionManager: CompanySessionManager,
  private val dispatchers: DispatcherProvider,
) {

  fun observeDashboardSnapshot(companyId: String): Flow<CompanyDashboardSnapshot> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return combine(
      db.projectDao().observeAll(),
      db.taskDao().observeAll(),
      db.meetingDao().observeAll(),
      db.assetDao().observeAll(),
      db.objectiveDao().observeAll(),
      db.riskDao().observeAll(),
      db.issueDao().observeAll(),
      db.personDao().observeAll(),
      db.departmentDao().observeAll(),
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val projects = values[0] as List<ProjectEntity>
      @Suppress("UNCHECKED_CAST")
      val tasks = values[1] as List<TaskEntity>
      @Suppress("UNCHECKED_CAST")
      val meetings = values[2] as List<MeetingEntity>
      @Suppress("UNCHECKED_CAST")
      val assets = values[3] as List<AssetEntity>
      @Suppress("UNCHECKED_CAST")
      val objectives = values[4] as List<ObjectiveEntity>
      @Suppress("UNCHECKED_CAST")
      val risks = values[5] as List<RiskEntity>
      @Suppress("UNCHECKED_CAST")
      val issues = values[6] as List<IssueEntity>
      @Suppress("UNCHECKED_CAST")
      val people = values[7] as List<PersonEntity>
      @Suppress("UNCHECKED_CAST")
      val departments = values[8] as List<DepartmentEntity>

      val todayIso = LocalDate.now().toString()
      val plus7Iso = LocalDate.now().plusDays(7).toString()
      val plus14Iso = LocalDate.now().plusDays(14).toString()

      val nonTemplates = projects.filter { !it.isTemplate }
      val activeTasks = tasks.filter { !it.isTemplate }
      val closedStatuses = setOf(TaskStatusCode.COMPLETED.code, TaskStatusCode.CANCELLED.code)

      val overdueTasks = activeTasks.count {
        it.statusId !in closedStatuses && it.dueDateIso.isNotBlank() && it.dueDateIso < todayIso
      }
      val upcomingTasks = activeTasks.count {
        it.statusId !in closedStatuses && it.dueDateIso >= todayIso && it.dueDateIso <= plus7Iso
      }
      val upcomingMeetings = meetings.count {
        it.status == MeetingStatus.SCHEDULED.name && it.meetingDateIso >= todayIso
      }
      val upcomingServiceAssets = assets.count {
        !it.nextServiceDateIso.isNullOrBlank() && it.nextServiceDateIso <= plus14Iso
      }

      CompanyDashboardSnapshot(
        totalProjects = nonTemplates.size,
        activeProjects = nonTemplates.count { it.status == ProjectStatus.ACTIVE.name },
        completedProjects = nonTemplates.count { it.status == ProjectStatus.COMPLETED.name },
        overdueTasks = overdueTasks,
        upcomingTasks7Days = upcomingTasks,
        upcomingMeetings = upcomingMeetings,
        totalAssets = assets.size,
        readyAssets = assets.count { it.status == AssetStatus.READY.name },
        inUseAssets = assets.count { it.status == AssetStatus.IN_USE.name },
        maintenanceAssets = assets.count { it.status == AssetStatus.UNDER_MAINTENANCE.name || it.status == AssetStatus.OUT_OF_SERVICE.name },
        upcomingServiceAssets = upcomingServiceAssets,
        totalObjectives = objectives.size,
        achievedObjectives = objectives.count { it.status == ObjectiveStatus.ACHIEVED.name },
        avgObjectiveProgressPercent = if (objectives.isEmpty()) 0.0 else objectives.map { it.progressPercent }.average(),
        highCriticalRisks = risks.count {
          it.status != RiskStatus.CLOSED.name &&
            (it.riskLevel == RiskLevel.HIGH.name || it.riskLevel == RiskLevel.CRITICAL.name)
        },
        openIssues = issues.count {
          it.status == IssueStatus.OPEN.name || it.status == IssueStatus.IN_PROGRESS.name
        },
        activePeople = people.count { it.collaborationStatus == CollaborationStatus.ACTIVE.name },
        totalDepartments = departments.size,
      )
    }
  }

  suspend fun generateReport(
    companyId: String,
    type: ReportType,
    projectId: String? = null,
    fromDateIso: String? = null,
    toDateIso: String? = null,
  ): AppResult<GeneratedReportData> = withContext(dispatchers.io) {
    try {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val todayIso = LocalDate.now().toString()
      val from = fromDateIso?.takeIf { it.isNotBlank() }
      val to = toDateIso?.takeIf { it.isNotBlank() }

      fun inDateRange(dateIso: String?): Boolean {
        if (dateIso.isNullOrBlank()) return from == null && to == null
        if (from != null && dateIso < from) return false
        if (to != null && dateIso > to) return false
        return true
      }

      val projects = db.projectDao().getAllActive().filter { !it.isTemplate }
        .let { list -> if (projectId != null) list.filter { it.id == projectId } else list }
      val projectMap = db.projectDao().getAllActive().associateBy { it.id }
      val allTasks = db.taskDao().getAllActive().filter { !it.isTemplate }
        .let { list -> if (projectId != null) list.filter { it.projectId == projectId } else list }
      val people = db.personDao().getAllActive()
      val assets = db.assetDao().getAllActive()
        .let { list -> if (projectId != null) list.filter { it.assignedProjectId == projectId } else list }
      val documents = db.documentDao().getAllActive()
        .let { list -> if (projectId != null) list.filter { it.projectId == projectId } else list }
      val meetings = db.meetingDao().getAllActive()
        .let { list -> if (projectId != null) list.filter { it.projectId == projectId } else list }
      val objectives = db.objectiveDao().getAllActive()
        .let { list -> if (projectId != null) list.filter { it.projectId == projectId } else list }
      val risks = db.riskDao().getAllActive()
        .let { list -> if (projectId != null) list.filter { it.projectId == projectId } else list }
      val issues = db.issueDao().getAllActive()
        .let { list -> if (projectId != null) list.filter { it.projectId == projectId } else list }

      val subtitle = buildString {
        append(ctx.companyName)
        if (projectId != null) {
          projectMap[projectId]?.let { append(" • ${it.name}") }
        }
        if (from != null || to != null) {
          append(" • ${from ?: "..."} .. ${to ?: "..."}")
        }
      }

      val data = when (type) {
        ReportType.COMPANY_SUMMARY -> {
          val depts = db.departmentDao().getAllActive()
          val closed = setOf(TaskStatusCode.COMPLETED.code, TaskStatusCode.CANCELLED.code)
          val overdue = allTasks.count { it.statusId !in closed && it.dueDateIso < todayIso }
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "پروژه‌ها" to projects.size.toString(),
              "وظایف" to allTasks.size.toString(),
              "پرسنل" to people.size.toString(),
              "تجهیزات" to assets.size.toString(),
            ),
            headers = listOf("حوزه", "تعداد کل", "شاخص فعال / وضعیت", "ملاحظات"),
            rows = listOf(
              listOf("واحدهای سازمانی", depts.size.toString(), depts.size.toString(), "ساختار مستقل شرکت"),
              listOf("پروژه‌ها", projects.size.toString(), "${projects.count { it.status == ProjectStatus.ACTIVE.name }} فعال", "${projects.count { it.status == ProjectStatus.COMPLETED.name }} تکمیل‌شده"),
              listOf("وظایف اجرایی", allTasks.size.toString(), "${allTasks.count { it.statusId == TaskStatusCode.COMPLETED.code }} انجام‌شده", "$overdue عقب‌افتاده"),
              listOf("پرسنل", people.size.toString(), "${people.count { it.collaborationStatus == CollaborationStatus.ACTIVE.name }} همکار فعال", "-"),
              listOf("تجهیزات", assets.size.toString(), "${assets.count { it.status == AssetStatus.IN_USE.name }} در حال استفاده", "${assets.count { it.status == AssetStatus.UNDER_MAINTENANCE.name || it.status == AssetStatus.OUT_OF_SERVICE.name }} نیازمند تعمیر"),
              listOf("اسناد و جلسات", "${documents.size} / ${meetings.size}", "${meetings.count { it.status == MeetingStatus.SCHEDULED.name }} جلسه پیش‌رو", "مستندات و مصوبات"),
              listOf("اهداف و شاخص‌ها", objectives.size.toString(), "${if (objectives.isEmpty()) 0 else objectives.map { it.progressPercent }.average().roundToInt()}%", "میانگین تحقق"),
              listOf("ریسک و مشکلات", "${risks.size} / ${issues.size}", "${risks.count { it.riskLevel == RiskLevel.CRITICAL.name || it.riskLevel == RiskLevel.HIGH.name }} ریسک بالا", "${issues.count { it.status == IssueStatus.OPEN.name }} مشکل باز"),
            ),
          )
        }

        ReportType.PROJECTS_STATUS -> {
          val filtered = projects.filter { inDateRange(it.startDateIso) || inDateRange(it.plannedEndDateIso) }
          val avgProg = if (filtered.isEmpty()) 0 else filtered.map { it.progressPercent }.average().roundToInt()
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "تعداد پروژه" to filtered.size.toString(),
              "میانگین پیشرفت" to "$avgProg%",
              "تکمیل‌شده" to filtered.count { it.status == ProjectStatus.COMPLETED.name }.toString(),
            ),
            headers = listOf("کد", "نام پروژه", "مدیر", "وضعیت", "پیشرفت", "پایان برنامه‌ریزی"),
            rows = filtered.map { p ->
              listOf(p.code, p.name, p.managerLabel.ifBlank { "-" }, p.status, "${p.progressPercent.roundToInt()}%", p.plannedEndDateIso)
            },
          )
        }

        ReportType.DELAYED_TASKS -> {
          val closed = setOf(TaskStatusCode.COMPLETED.code, TaskStatusCode.CANCELLED.code)
          val delayed = allTasks.filter {
            it.statusId !in closed && it.dueDateIso.isNotBlank() && it.dueDateIso < todayIso && inDateRange(it.dueDateIso)
          }
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "وظایف عقب‌افتاده" to delayed.size.toString(),
              "کل وظایف بررسی‌شده" to allTasks.size.toString(),
            ),
            headers = listOf("کد وظیفه", "عنوان", "پروژه", "مسئول", "سررسید", "پیشرفت"),
            rows = delayed.map { t ->
              listOf(
                t.taskCode,
                t.title,
                projectMap[t.projectId]?.name ?: "-",
                t.accountableLabel.ifBlank { "-" },
                t.dueDateIso,
                "${t.progressPercent.roundToInt()}%",
              )
            },
          )
        }

        ReportType.PERSONNEL_PERFORMANCE -> {
          val reviews = db.performanceReviewDao().getAll().filter { inDateRange(it.reviewDateIso) }
          val reviewsByPerson = reviews.groupBy { it.personId }
          val avgScore = if (reviews.isEmpty()) 0 else reviews.map { it.overallScorePercent }.average().roundToInt()
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "تعداد پرسنل" to people.size.toString(),
              "ارزیابی‌های ثبت‌شده" to reviews.size.toString(),
              "میانگین امتیاز" to "$avgScore%",
            ),
            headers = listOf("کد پرسنلی", "نام کامل", "سمت", "وظایف محوله", "وظایف تکمیلی", "میانگین ارزیابی"),
            rows = people.map { person ->
              val personTasks = allTasks.filter { it.accountablePersonId == person.id || it.accountableLabel == person.fullName }
              val completed = personTasks.count { it.statusId == TaskStatusCode.COMPLETED.code }
              val personReviews = reviewsByPerson[person.id].orEmpty()
              val scoreLabel = if (personReviews.isEmpty()) "-" else "${personReviews.map { it.overallScorePercent }.average().roundToInt()}%"
              listOf(
                person.internalCode,
                person.fullName,
                person.jobTitle,
                personTasks.size.toString(),
                completed.toString(),
                scoreLabel,
              )
            },
          )
        }

        ReportType.MEETINGS_DECISIONS -> {
          val filteredMeetings = meetings.filter { inDateRange(it.meetingDateIso) }
          val meetingIds = filteredMeetings.map { it.id }.toSet()
          val decisions = db.meetingDecisionDao().getAll().filter { it.meetingId in meetingIds }
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "تعداد جلسات" to filteredMeetings.size.toString(),
              "تعداد مصوبات" to decisions.size.toString(),
              "مصوبات تبدیل‌شده به وظیفه" to decisions.count { !it.convertedTaskId.isNullOrBlank() }.toString(),
            ),
            headers = listOf("تاریخ", "عنوان جلسه", "پروژه", "وضعیت جلسه", "مصوبات", "تبدیل به وظیفه"),
            rows = filteredMeetings.map { m ->
              val mDecisions = decisions.filter { it.meetingId == m.id }
              listOf(
                m.meetingDateIso,
                m.title,
                m.projectLabel.ifBlank { "-" },
                m.status,
                mDecisions.size.toString(),
                mDecisions.count { !it.convertedTaskId.isNullOrBlank() }.toString(),
              )
            },
          )
        }

        ReportType.ASSETS_STATUS -> {
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "کل تجهیزات" to assets.size.toString(),
              "آماده" to assets.count { it.status == AssetStatus.READY.name }.toString(),
              "در حال استفاده" to assets.count { it.status == AssetStatus.IN_USE.name }.toString(),
            ),
            headers = listOf("کد تجهیز", "نام تجهیز", "دسته", "وضعیت", "تحویل‌گیرنده", "سرویس بعدی"),
            rows = assets.map { a ->
              listOf(
                a.assetCode,
                a.name,
                a.categoryLabel.ifBlank { "-" },
                a.status,
                a.custodianLabel.ifBlank { "-" },
                a.nextServiceDateIso ?: "-",
              )
            },
          )
        }

        ReportType.ASSETS_MAINTENANCE -> {
          val assetIds = assets.map { it.id }.toSet()
          val assetMap = assets.associateBy { it.id }
          val maintenances = db.assetMaintenanceDao().getAll()
            .filter { it.assetId in assetIds && inDateRange(it.reportedDateIso) }
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "کل سوابق سرویس/خرابی" to maintenances.size.toString(),
              "تجهیزات مرتبط" to maintenances.map { it.assetId }.distinct().size.toString(),
            ),
            headers = listOf("تاریخ گزارش", "تجهیز", "نوع رکورد", "وضعیت", "توضیح", "سرویس آتی"),
            rows = maintenances.map { m ->
              listOf(
                m.reportedDateIso,
                assetMap[m.assetId]?.name ?: "-",
                m.recordType,
                m.maintenanceStatus,
                m.issueDescription,
                m.nextScheduledServiceIso ?: "-",
              )
            },
          )
        }

        ReportType.DOCUMENTS_ARCHIVE -> {
          val filteredDocs = documents.filter { inDateRange(it.docDateIso) }
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "تعداد کل اسناد" to filteredDocs.size.toString(),
              "نوع‌های متمایز" to filteredDocs.map { it.documentType }.distinct().size.toString(),
            ),
            headers = listOf("شماره سند", "عنوان", "نوع", "تاریخ", "پروژه", "نسخه"),
            rows = filteredDocs.map { d ->
              listOf(
                d.documentNumber,
                d.title,
                d.documentType,
                d.docDateIso,
                d.projectLabel.ifBlank { "-" },
                "v${d.currentVersionNumber}",
              )
            },
          )
        }

        ReportType.GOALS_KPIS -> {
          val filteredObj = objectives.filter { inDateRange(it.startDateIso) || inDateRange(it.dueDateIso) }
          val allKpis = db.kpiDao().getAllActive()
          val kpisByObj = allKpis.groupBy { it.objectiveId }
          val avgProgress = if (filteredObj.isEmpty()) 0 else filteredObj.map { it.progressPercent }.average().roundToInt()
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "تعداد اهداف" to filteredObj.size.toString(),
              "تعداد شاخص (KPI)" to filteredObj.sumOf { kpisByObj[it.id]?.size ?: 0 }.toString(),
              "میانگین تحقق" to "$avgProgress%",
            ),
            headers = listOf("هدف", "سطح", "مسئول", "وضعیت", "تعداد KPI", "پیشرفت"),
            rows = filteredObj.map { o ->
              listOf(
                o.title,
                o.scope,
                o.ownerLabel.ifBlank { "-" },
                o.status,
                (kpisByObj[o.id]?.size ?: 0).toString(),
                "${o.progressPercent.roundToInt()}%",
              )
            },
          )
        }

        ReportType.RISKS_ISSUES -> {
          val filteredRisks = risks.filter { inDateRange(it.identifiedDateIso) }
          val filteredIssues = issues.filter { inDateRange(it.reportedDateIso) }
          val rows = mutableListOf<List<String>>()
          filteredRisks.forEach { r ->
            rows += listOf(
              "ریسک",
              r.title,
              "${r.riskLevel} (P${r.probabilityScore}×I${r.impactScore})",
              r.status,
              r.ownerLabel.ifBlank { "-" },
              r.projectLabel.ifBlank { "-" },
            )
          }
          filteredIssues.forEach { issue ->
            rows += listOf(
              "مشکل",
              issue.title,
              issue.severity,
              issue.status,
              issue.ownerLabel.ifBlank { "-" },
              issue.projectLabel.ifBlank { "-" },
            )
          }
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "تعداد ریسک‌ها" to filteredRisks.size.toString(),
              "تعداد مشکلات" to filteredIssues.size.toString(),
              "تبدیل‌شده به وظیفه" to (filteredRisks.count { !it.convertedTaskId.isNullOrBlank() } + filteredIssues.count { !it.convertedTaskId.isNullOrBlank() }).toString(),
            ),
            headers = listOf("نوع", "عنوان", "سطح/شدت", "وضعیت", "مسئول", "پروژه"),
            rows = rows,
          )
        }

        ReportType.PERIODIC_OPERATION -> {
          val closed = setOf(TaskStatusCode.COMPLETED.code, TaskStatusCode.CANCELLED.code)
          val doneTasks = allTasks.count { it.statusId == TaskStatusCode.COMPLETED.code && inDateRange(it.actualEndDateIso ?: it.dueDateIso) }
          val heldMeetings = meetings.count { inDateRange(it.meetingDateIso) }
          val newDocs = documents.count { inDateRange(it.docDateIso) }
          val kpis = db.kpiDao().getAllActive()
          val achievedObj = objectives.count { it.status == ObjectiveStatus.ACHIEVED.name }
          val resolvedIssues = issues.count { it.status == IssueStatus.RESOLVED.name || it.status == IssueStatus.CLOSED.name }
          val openTasks = allTasks.count { it.statusId !in closed }
          GeneratedReportData(
            type = type,
            title = type.persianLabel,
            subtitle = subtitle,
            summaryMetrics = listOf(
              "وظایف تکمیل‌شده" to doneTasks.toString(),
              "جلسات دوره" to heldMeetings.toString(),
              "اسناد ثبت‌شده" to newDocs.toString(),
              "مشکلات حل‌شده" to resolvedIssues.toString(),
            ),
            headers = listOf("شاخص عملیاتی", "مقدار دوره", "شرح"),
            rows = listOf(
              listOf("پروژه‌های فعال", projects.count { it.status == ProjectStatus.ACTIVE.name }.toString(), "از مجموع ${projects.size} پروژه"),
              listOf("وظایف تکمیل‌شده", doneTasks.toString(), "$openTasks وظیفه باز در جریان"),
              listOf("جلسات برگزار/ثبت‌شده", heldMeetings.toString(), "مرتبط با دوره انتخابی"),
              listOf("اسناد آرشیوشده", newDocs.toString(), "با نسخه‌بندی رسمی آفلاین"),
              listOf("اهداف محقق‌شده", achievedObj.toString(), "${kpis.size} شاخص کلیدی فعال"),
              listOf("ریسک‌های تحت کنترل", risks.count { it.status == RiskStatus.MITIGATED.name || it.status == RiskStatus.CLOSED.name }.toString(), "از ${risks.size} ریسک"),
              listOf("مشکلات رفع‌شده", resolvedIssues.toString(), "از ${issues.size} مشکل"),
            ),
          )
        }
      }

      AppResult.Success(data)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در تولید گزارش", e)
    }
  }
}
