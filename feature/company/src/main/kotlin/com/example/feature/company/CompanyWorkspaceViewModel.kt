package com.example.feature.company

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppResult
import com.example.core.common.PersianFormatters
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.CreateOrUpdateCompanyInput
import com.example.core.database.MasterRepository
import com.example.core.database.ReportsRepository
import com.example.core.model.ActivityLogEntry
import com.example.core.model.AppLanguage
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanyCalendar
import com.example.core.model.CompanyContext
import com.example.core.model.CompanyDashboardSnapshot
import com.example.core.model.CompanyProfileDetail
import com.example.core.model.CompanySessionState
import com.example.core.model.CompanyStorageFolder
import com.example.core.model.CompanySummary
import com.example.core.model.DashboardWidgetConfig
import com.example.core.model.DashboardWidgetType
import com.example.core.model.Department
import com.example.core.model.EntityOwnerType
import com.example.core.model.HolidayItem
import com.example.core.model.HolidayType
import com.example.core.model.StoredFileMetadata
import com.example.core.model.WorkScheduleDay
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

enum class WorkspaceSection(val title: String) {
  OVERVIEW("نمای کلی شرکت"),
  PROJECTS("پروژه‌ها"),
  RESOURCES("افراد و تجهیزات"),
  DOCS_MEETINGS("اسناد و جلسات"),
  OPERATIONS("اهداف، ریسک و گزارش"),
  DEPARTMENTS("واحدهای سازمانی"),
  FILES("مخزن فایل‌ها"),
  CALENDAR_SETTINGS("تقویم و تنظیمات"),
}

data class CompanyWorkspaceData(
  val context: CompanyContext,
  val profile: CompanyProfileDetail?,
  val departments: List<Department>,
  val files: List<StoredFileMetadata>,
  val calendar: CompanyCalendar?,
  val workSchedules: List<WorkScheduleDay>,
  val holidays: List<HolidayItem>,
  val activityLogs: List<ActivityLogEntry>,
  val storageUsedBytes: Long,
  val snapshot: CompanyDashboardSnapshot? = null,
)

class CompanyWorkspaceViewModel(
  private val sessionManager: CompanySessionManager,
  private val masterRepository: MasterRepository,
  private val workspaceRepository: CompanyWorkspaceRepository,
  private val reportsRepository: ReportsRepository? = null,
) : ViewModel() {

  private val _selectedSection = MutableStateFlow(WorkspaceSection.OVERVIEW)
  val selectedSection: StateFlow<WorkspaceSection> = _selectedSection.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _storageRefreshTrigger = MutableStateFlow(0)

  val appLanguage: StateFlow<AppLanguage> = masterRepository.observeAppLanguage()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.FA)

  val dashboardWidgets: StateFlow<List<DashboardWidgetConfig>> = masterRepository.observeDashboardWidgets()
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      DashboardWidgetType.entries.map { DashboardWidgetConfig(it, visible = true, orderIndex = it.ordinal) },
    )

  val activeCompanies: StateFlow<List<CompanySummary>> = masterRepository.observeCompanies("")
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val workspaceData: StateFlow<CompanyWorkspaceData?> = sessionManager.sessionState
    .flatMapLatest { state ->
      when (state) {
        is CompanySessionState.Active -> {
          val ctx = state.context
          val companyId = ctx.companyId
          val calendarAndSchedulesFlow = workspaceRepository.observeDefaultCalendar(companyId)
            .flatMapLatest { cal ->
              if (cal == null) {
                flowOf(Triple<CompanyCalendar?, List<WorkScheduleDay>, List<HolidayItem>>(null, emptyList(), emptyList()))
              } else {
                combine(
                  workspaceRepository.observeWorkSchedules(companyId, cal.id),
                  workspaceRepository.observeHolidays(companyId, cal.id),
                ) { schedules, holidays ->
                  Triple(cal, schedules, holidays)
                }
              }
            }

          val snapshotFlow = reportsRepository?.observeDashboardSnapshot(companyId)
            ?: flowOf<CompanyDashboardSnapshot?>(null)

          combine(
            workspaceRepository.observeProfile(companyId),
            workspaceRepository.observeDepartments(companyId),
            workspaceRepository.observeAttachments(companyId),
            calendarAndSchedulesFlow,
            workspaceRepository.observeRecentActivityLogs(companyId),
            snapshotFlow,
            _storageRefreshTrigger,
          ) { values ->
            @Suppress("UNCHECKED_CAST")
            val profile = values[0] as CompanyProfileDetail?
            @Suppress("UNCHECKED_CAST")
            val departments = values[1] as List<Department>
            @Suppress("UNCHECKED_CAST")
            val files = values[2] as List<StoredFileMetadata>
            @Suppress("UNCHECKED_CAST")
            val calTriple = values[3] as Triple<CompanyCalendar?, List<WorkScheduleDay>, List<HolidayItem>>
            @Suppress("UNCHECKED_CAST")
            val logs = values[4] as List<ActivityLogEntry>
            val snapshot = values[5] as CompanyDashboardSnapshot?
            val usageBytes = runCatching {
              workspaceRepository.getCompanyStorageBytes(companyId)
            }.getOrDefault(0L)

            CompanyWorkspaceData(
              context = ctx,
              profile = profile,
              departments = departments,
              files = files,
              calendar = calTriple.first,
              workSchedules = calTriple.second,
              holidays = calTriple.third,
              activityLogs = logs,
              storageUsedBytes = usageBytes,
              snapshot = snapshot,
            ) as CompanyWorkspaceData?
          }.catch { emit(null) }
        }
        else -> flowOf(null)
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun selectSection(section: WorkspaceSection) {
    _selectedSection.value = section
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun setAppLanguage(language: AppLanguage) {
    viewModelScope.launch { masterRepository.setAppLanguage(language) }
  }

  fun saveDashboardWidgets(configs: List<DashboardWidgetConfig>) {
    viewModelScope.launch { masterRepository.saveDashboardWidgets(configs) }
  }

  fun resetDashboardWidgets() {
    viewModelScope.launch { masterRepository.resetDashboardWidgets() }
  }

  fun switchCompany(targetCompanyId: String) {
    viewModelScope.launch {
      when (val res = sessionManager.openCompany(targetCompanyId)) {
        is AppResult.Success -> {
          _selectedSection.value = WorkspaceSection.OVERVIEW
          _feedbackMessage.value = "محیط مدیریت به «${res.data.companyName}» منتقل شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun exitToSelector() {
    viewModelScope.launch {
      sessionManager.closeCurrentCompany()
    }
  }

  fun updateCompanyProfile(input: CreateOrUpdateCompanyInput) {
    viewModelScope.launch {
      when (val res = masterRepository.createOrUpdateCompany(input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "مشخصات شرکت به‌روزرسانی شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importCompanyLogo(companyId: String, uri: Uri) {
    viewModelScope.launch {
      when (
        val res = workspaceRepository.importCompanyFile(
          companyId = companyId,
          sourceUri = uri,
          folder = CompanyStorageFolder.FILES,
          ownerEntityType = EntityOwnerType.COMPANY_LOGO,
          ownerEntityId = companyId,
          category = "لوگو",
        )
      ) {
        is AppResult.Success -> {
          _storageRefreshTrigger.value += 1
          _feedbackMessage.value = "لوگوی شرکت با موفقیت ذخیره شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveDepartment(
    companyId: String,
    id: String? = null,
    parentDepartmentId: String? = null,
    name: String,
    code: String,
    managerName: String,
    description: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (
        val res = workspaceRepository.saveDepartment(
          companyId = companyId,
          id = id,
          parentDepartmentId = parentDepartmentId,
          name = name,
          code = code,
          managerName = managerName,
          description = description,
        )
      ) {
        is AppResult.Success -> {
          _feedbackMessage.value = if (id == null) "واحد سازمانی ایجاد شد" else "واحد سازمانی ویرایش شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteDepartment(companyId: String, departmentId: String) {
    viewModelScope.launch {
      when (val res = workspaceRepository.deleteDepartment(companyId, departmentId)) {
        is AppResult.Success -> _feedbackMessage.value = "واحد سازمانی حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importFile(
    companyId: String,
    uri: Uri,
    folder: CompanyStorageFolder,
    category: String,
  ) {
    viewModelScope.launch {
      when (
        val res = workspaceRepository.importCompanyFile(
          companyId = companyId,
          sourceUri = uri,
          folder = folder,
          ownerEntityType = EntityOwnerType.DOCUMENT,
          ownerEntityId = companyId,
          category = category,
        )
      ) {
        is AppResult.Success -> {
          _storageRefreshTrigger.value += 1
          _feedbackMessage.value = "فایل «${res.data.originalName}» به مخزن امن شرکت اضافه شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun exportFile(companyId: String, file: StoredFileMetadata, targetUri: Uri) {
    viewModelScope.launch {
      when (val res = workspaceRepository.exportCompanyFile(companyId, file.relativePath, targetUri)) {
        is AppResult.Success -> _feedbackMessage.value = "فایل با موفقیت ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteFile(companyId: String, file: StoredFileMetadata) {
    viewModelScope.launch {
      when (val res = workspaceRepository.deleteAttachment(companyId, file.id, file.relativePath)) {
        is AppResult.Success -> {
          _storageRefreshTrigger.value += 1
          _feedbackMessage.value = "فایل از مخزن شرکت حذف شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun setCalendarSystem(companyId: String, system: CalendarSystemType) {
    viewModelScope.launch {
      workspaceRepository.updateCalendarSystem(companyId, system)
      _feedbackMessage.value = if (system == CalendarSystemType.JALALI) {
        "تقویم شرکت به شمسی تغییر یافت"
      } else {
        "تقویم شرکت به میلادی تغییر یافت"
      }
    }
  }

  fun toggleWorkingDay(companyId: String, day: WorkScheduleDay, isWorking: Boolean) {
    viewModelScope.launch {
      workspaceRepository.toggleWorkingDay(companyId, day, isWorking)
    }
  }

  fun addHoliday(companyId: String, calendarId: String, isoDate: String, title: String) {
    viewModelScope.launch {
      when (val res = workspaceRepository.addHoliday(companyId, calendarId, isoDate, title, HolidayType.COMPANY)) {
        is AppResult.Success -> _feedbackMessage.value = "تعطیلی ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteHoliday(companyId: String, holidayId: String) {
    viewModelScope.launch {
      workspaceRepository.deleteHoliday(companyId, holidayId)
      _feedbackMessage.value = "تعطیلی حذف شد"
    }
  }

  class Factory(
    private val sessionManager: CompanySessionManager,
    private val masterRepository: MasterRepository,
    private val workspaceRepository: CompanyWorkspaceRepository,
    private val reportsRepository: ReportsRepository? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return CompanyWorkspaceViewModel(
        sessionManager = sessionManager,
        masterRepository = masterRepository,
        workspaceRepository = workspaceRepository,
        reportsRepository = reportsRepository,
      ) as T
    }
  }
}
