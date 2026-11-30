package com.example.feature.operations

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppResult
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.PeopleAndAssetsRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.ReportExportHelper
import com.example.core.database.ReportsRepository
import com.example.core.database.SaveCorrectiveActionInput
import com.example.core.database.SaveIssueInput
import com.example.core.database.SaveKpiInput
import com.example.core.database.SaveKpiRecordInput
import com.example.core.database.SaveObjectiveInput
import com.example.core.database.SaveRiskInput
import com.example.core.database.StrategyAndRiskRepository
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanySessionState
import com.example.core.model.CorrectiveActionItem
import com.example.core.model.GeneratedReportData
import com.example.core.model.IssueItem
import com.example.core.model.ObjectiveDetailBundle
import com.example.core.model.ObjectiveItem
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ReportType
import com.example.core.model.RiskItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class OperationsTabMode {
  OBJECTIVES_KPIS,
  RISKS_ISSUES,
  REPORTS,
}

enum class RiskIssueSubMode {
  RISKS,
  ISSUES,
}

data class OperationsWorkspaceState(
  val companyId: String,
  val companyName: String,
  val calendarSystem: CalendarSystemType,
  val objectives: List<ObjectiveItem>,
  val risks: List<RiskItem>,
  val issues: List<IssueItem>,
  val correctiveActions: List<CorrectiveActionItem>,
  val projects: List<ProjectItem>,
  val people: List<PersonItem>,
  val projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class OperationsViewModel(
  private val sessionManager: CompanySessionManager,
  private val workspaceRepository: CompanyWorkspaceRepository,
  private val projectRepository: ProjectRepository,
  private val peopleAndAssetsRepository: PeopleAndAssetsRepository,
  private val strategyAndRiskRepository: StrategyAndRiskRepository,
  private val reportsRepository: ReportsRepository,
  private val reportExportHelper: ReportExportHelper,
) : ViewModel() {

  private val _activeTab = MutableStateFlow(OperationsTabMode.OBJECTIVES_KPIS)
  val activeTab: StateFlow<OperationsTabMode> = _activeTab.asStateFlow()

  private val _riskIssueSubMode = MutableStateFlow(RiskIssueSubMode.RISKS)
  val riskIssueSubMode: StateFlow<RiskIssueSubMode> = _riskIssueSubMode.asStateFlow()

  private val _selectedObjectiveId = MutableStateFlow<String?>(null)
  val selectedObjectiveId: StateFlow<String?> = _selectedObjectiveId.asStateFlow()

  private val _selectedReportType = MutableStateFlow(ReportType.COMPANY_SUMMARY)
  val selectedReportType: StateFlow<ReportType> = _selectedReportType.asStateFlow()

  private val _reportProjectFilterId = MutableStateFlow<String?>(null)
  val reportProjectFilterId: StateFlow<String?> = _reportProjectFilterId.asStateFlow()

  private val _reportFromDate = MutableStateFlow("")
  val reportFromDate: StateFlow<String> = _reportFromDate.asStateFlow()

  private val _reportToDate = MutableStateFlow("")
  val reportToDate: StateFlow<String> = _reportToDate.asStateFlow()

  private val _generatedReport = MutableStateFlow<GeneratedReportData?>(null)
  val generatedReport: StateFlow<GeneratedReportData?> = _generatedReport.asStateFlow()

  private val _isGeneratingReport = MutableStateFlow(false)
  val isGeneratingReport: StateFlow<Boolean> = _isGeneratingReport.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  val workspaceState: StateFlow<OperationsWorkspaceState?> = sessionManager.sessionState
    .flatMapLatest { state ->
      when (state) {
        is CompanySessionState.Active -> {
          val cid = state.context.companyId
          combine(
            workspaceRepository.observeDefaultCalendar(cid),
            strategyAndRiskRepository.observeObjectives(cid),
            strategyAndRiskRepository.observeRisks(cid),
            strategyAndRiskRepository.observeIssues(cid),
            strategyAndRiskRepository.observeAllCorrectiveActions(cid),
            projectRepository.observeProjects(cid),
            peopleAndAssetsRepository.observePeople(cid),
            projectRepository.observeAllProjectMembersByProject(cid),
          ) { values ->
            @Suppress("UNCHECKED_CAST")
            val cal = values[0] as com.example.core.model.CompanyCalendar?
            @Suppress("UNCHECKED_CAST")
            val objectives = values[1] as List<ObjectiveItem>
            @Suppress("UNCHECKED_CAST")
            val risks = values[2] as List<RiskItem>
            @Suppress("UNCHECKED_CAST")
            val issues = values[3] as List<IssueItem>
            @Suppress("UNCHECKED_CAST")
            val actions = values[4] as List<CorrectiveActionItem>
            @Suppress("UNCHECKED_CAST")
            val projects = (values[5] as List<ProjectItem>).filter { !it.isTemplate }
            @Suppress("UNCHECKED_CAST")
            val people = values[6] as List<PersonItem>
            @Suppress("UNCHECKED_CAST")
            val projectMembersByProjectId = values[7] as Map<String, List<ProjectMemberItem>>

            OperationsWorkspaceState(
              companyId = cid,
              companyName = state.context.companyName,
              calendarSystem = cal?.calendarSystem ?: state.context.defaultCalendar,
              objectives = objectives,
              risks = risks,
              issues = issues,
              correctiveActions = actions,
              projects = projects,
              people = people,
              projectMembersByProjectId = projectMembersByProjectId,
            ) as OperationsWorkspaceState?
          }.catch { emit(null) }
        }
        else -> flowOf(null)
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val selectedObjectiveDetail: StateFlow<ObjectiveDetailBundle?> =
    combine(sessionManager.sessionState, _selectedObjectiveId) { session, objectiveId ->
      if (session is CompanySessionState.Active && objectiveId != null) {
        session.context.companyId to objectiveId
      } else null
    }.flatMapLatest { pair ->
      if (pair == null) flowOf(null)
      else strategyAndRiskRepository.observeObjectiveDetail(pair.first, pair.second)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun selectTab(tab: OperationsTabMode) {
    _activeTab.value = tab
    if (tab == OperationsTabMode.REPORTS && _generatedReport.value == null) {
      refreshReport()
    }
  }

  fun selectRiskIssueSubMode(mode: RiskIssueSubMode) {
    _riskIssueSubMode.value = mode
  }

  fun selectObjective(objectiveId: String?) {
    _selectedObjectiveId.value = objectiveId
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  // region Objectives & KPIs

  fun saveObjective(companyId: String, input: SaveObjectiveInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.saveObjective(companyId, input)) {
        is AppResult.Success -> {
          _selectedObjectiveId.value = res.data
          _feedbackMessage.value = if (input.id == null) "هدف جدید ثبت شد" else "هدف ویرایش شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteObjective(companyId: String, objectiveId: String) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.deleteObjective(companyId, objectiveId)) {
        is AppResult.Success -> {
          if (_selectedObjectiveId.value == objectiveId) _selectedObjectiveId.value = null
          _feedbackMessage.value = "هدف حذف شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveKpi(companyId: String, input: SaveKpiInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.saveKpi(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = if (input.id == null) "شاخص کلیدی (KPI) اضافه شد" else "شاخص ویرایش شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteKpi(companyId: String, kpiId: String) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.deleteKpi(companyId, kpiId)) {
        is AppResult.Success -> _feedbackMessage.value = "شاخص حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun addKpiRecord(companyId: String, input: SaveKpiRecordInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.addKpiRecord(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "مقدار جدید شاخص ثبت و درصد تحقق به‌روزرسانی شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteKpiRecord(companyId: String, recordId: String, kpiId: String) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.deleteKpiRecord(companyId, recordId, kpiId)) {
        is AppResult.Success -> _feedbackMessage.value = "رکورد شاخص حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  // endregion

  // region Risks, Issues & Corrective Actions

  fun saveRisk(companyId: String, input: SaveRiskInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.saveRisk(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = if (input.id == null) "ریسک جدید ثبت شد" else "ریسک به‌روزرسانی شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteRisk(companyId: String, riskId: String) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.deleteRisk(companyId, riskId)) {
        is AppResult.Success -> _feedbackMessage.value = "ریسک حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveIssue(companyId: String, input: SaveIssueInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.saveIssue(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = if (input.id == null) "مشکل جدید ثبت شد" else "مشکل به‌روزرسانی شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteIssue(companyId: String, issueId: String) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.deleteIssue(companyId, issueId)) {
        is AppResult.Success -> _feedbackMessage.value = "مشکل حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveCorrectiveAction(
    companyId: String,
    input: SaveCorrectiveActionInput,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.saveCorrectiveAction(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "اقدام اصلاحی ذخیره شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteCorrectiveAction(companyId: String, actionId: String) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.deleteCorrectiveAction(companyId, actionId)) {
        is AppResult.Success -> _feedbackMessage.value = "اقدام اصلاحی حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun convertRiskToTask(companyId: String, riskId: String, projectId: String? = null) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.convertRiskToTask(companyId, riskId, overrideProjectId = projectId)) {
        is AppResult.Success -> _feedbackMessage.value = "ریسک با موفقیت به وظیفه پروژه تبدیل شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun convertIssueToTask(companyId: String, issueId: String, projectId: String? = null) {
    viewModelScope.launch {
      when (val res = strategyAndRiskRepository.convertIssueToTask(companyId, issueId, overrideProjectId = projectId)) {
        is AppResult.Success -> _feedbackMessage.value = "مشکل با موفقیت به وظیفه پروژه تبدیل شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  // endregion

  // region Reports & Export

  fun selectReportType(type: ReportType) {
    _selectedReportType.value = type
    refreshReport()
  }

  fun setReportFilters(projectId: String?, fromIso: String, toIso: String) {
    _reportProjectFilterId.value = projectId
    _reportFromDate.value = fromIso
    _reportToDate.value = toIso
    refreshReport()
  }

  fun refreshReport() {
    val active = sessionManager.sessionState.value as? CompanySessionState.Active ?: return
    viewModelScope.launch {
      _isGeneratingReport.value = true
      when (
        val res = reportsRepository.generateReport(
          companyId = active.context.companyId,
          type = _selectedReportType.value,
          projectId = _reportProjectFilterId.value,
          fromDateIso = _reportFromDate.value,
          toDateIso = _reportToDate.value,
        )
      ) {
        is AppResult.Success -> _generatedReport.value = res.data
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
      _isGeneratingReport.value = false
    }
  }

  fun exportCurrentReportToCsv(uri: Uri) {
    val report = _generatedReport.value ?: return
    viewModelScope.launch {
      when (val res = reportExportHelper.exportReportToCsvUri(report, uri)) {
        is AppResult.Success -> _feedbackMessage.value = "فایل CSV گزارش با موفقیت ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun exportCurrentReportToPdf(uri: Uri) {
    val report = _generatedReport.value ?: return
    viewModelScope.launch {
      when (val res = reportExportHelper.exportReportToPdfUri(report, uri)) {
        is AppResult.Success -> _feedbackMessage.value = "فایل PDF گزارش با موفقیت ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  // endregion

  class Factory(
    private val sessionManager: CompanySessionManager,
    private val workspaceRepository: CompanyWorkspaceRepository,
    private val projectRepository: ProjectRepository,
    private val peopleAndAssetsRepository: PeopleAndAssetsRepository,
    private val strategyAndRiskRepository: StrategyAndRiskRepository,
    private val reportsRepository: ReportsRepository,
    private val reportExportHelper: ReportExportHelper,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return OperationsViewModel(
        sessionManager = sessionManager,
        workspaceRepository = workspaceRepository,
        projectRepository = projectRepository,
        peopleAndAssetsRepository = peopleAndAssetsRepository,
        strategyAndRiskRepository = strategyAndRiskRepository,
        reportsRepository = reportsRepository,
        reportExportHelper = reportExportHelper,
      ) as T
    }
  }
}
