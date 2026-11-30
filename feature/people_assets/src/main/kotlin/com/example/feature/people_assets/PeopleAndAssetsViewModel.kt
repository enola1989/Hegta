package com.example.feature.people_assets

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppResult
import com.example.core.database.AssignAssetInput
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.PeopleAndAssetsRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.SaveAssetInput
import com.example.core.database.SaveMaintenanceInput
import com.example.core.database.SavePerformanceReviewInput
import com.example.core.database.SavePersonInput
import com.example.core.database.SaveQualificationInput
import com.example.core.database.SaveWorkHistoryInput
import com.example.core.model.AssetCategoryItem
import com.example.core.model.AssetDetailBundle
import com.example.core.model.AssetItem
import com.example.core.model.AssetStatus
import com.example.core.model.CalendarSystemType
import com.example.core.model.CollaborationStatus
import com.example.core.model.CompanyContext
import com.example.core.model.CompanySessionState
import com.example.core.model.Department
import com.example.core.model.PersonDetailBundle
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.SkillItem
import com.example.core.model.StoredFileMetadata
import com.example.core.model.TaskItem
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

enum class ResourcesTabMode(val title: String) {
  PEOPLE("افراد و منابع انسانی"),
  ASSETS("تجهیزات و دارایی‌ها"),
}

data class ResourcesWorkspaceState(
  val context: CompanyContext,
  val calendarSystem: CalendarSystemType,
  val departments: List<Department>,
  val projects: List<ProjectItem>,
  val allTasks: List<TaskItem>,
  val people: List<PersonItem>,
  val skills: List<SkillItem>,
  val assets: List<AssetItem>,
  val assetCategories: List<AssetCategoryItem>,
  val projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
)

private data class CompanyContextSubState(
  val calendarSystem: CalendarSystemType,
  val departments: List<Department>,
  val projects: List<ProjectItem>,
  val tasks: List<TaskItem>,
  val projectMembersByProjectId: Map<String, List<ProjectMemberItem>>,
)

private data class PeopleAndAssetSubState(
  val people: List<PersonItem>,
  val skills: List<SkillItem>,
  val assets: List<AssetItem>,
  val categories: List<AssetCategoryItem>,
)

class PeopleAndAssetsViewModel(
  private val sessionManager: CompanySessionManager,
  private val workspaceRepository: CompanyWorkspaceRepository,
  private val projectRepository: ProjectRepository,
  private val repository: PeopleAndAssetsRepository,
) : ViewModel() {

  private val _activeTab = MutableStateFlow(ResourcesTabMode.PEOPLE)
  val activeTab: StateFlow<ResourcesTabMode> = _activeTab.asStateFlow()

  private val _selectedPersonId = MutableStateFlow<String?>(null)
  val selectedPersonId: StateFlow<String?> = _selectedPersonId.asStateFlow()

  private val _selectedAssetId = MutableStateFlow<String?>(null)
  val selectedAssetId: StateFlow<String?> = _selectedAssetId.asStateFlow()

  private val _personSearch = MutableStateFlow("")
  val personSearch: StateFlow<String> = _personSearch.asStateFlow()

  private val _personStatusFilter = MutableStateFlow<CollaborationStatus?>(null)
  val personStatusFilter: StateFlow<CollaborationStatus?> = _personStatusFilter.asStateFlow()

  private val _assetSearch = MutableStateFlow("")
  val assetSearch: StateFlow<String> = _assetSearch.asStateFlow()

  private val _assetStatusFilter = MutableStateFlow<AssetStatus?>(null)
  val assetStatusFilter: StateFlow<AssetStatus?> = _assetStatusFilter.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private var lastCompanyId: String? = null

  @OptIn(ExperimentalCoroutinesApi::class)
  val workspaceState: StateFlow<ResourcesWorkspaceState?> = sessionManager.sessionState
    .flatMapLatest { session ->
      if (session !is CompanySessionState.Active) {
        lastCompanyId = null
        _selectedPersonId.value = null
        _selectedAssetId.value = null
        flowOf(null)
      } else {
        val companyId = session.context.companyId
        if (lastCompanyId != companyId) {
          lastCompanyId = companyId
          _selectedPersonId.value = null
          _selectedAssetId.value = null
        }

        val companyPartFlow = combine(
          workspaceRepository.observeDefaultCalendar(companyId),
          workspaceRepository.observeDepartments(companyId),
          projectRepository.observeProjects(companyId),
          projectRepository.observeAllTasks(companyId),
          projectRepository.observeAllProjectMembersByProject(companyId),
        ) { cal, depts, projects, tasks, projectMembersByProjectId ->
          CompanyContextSubState(
            calendarSystem = cal?.calendarSystem ?: session.context.defaultCalendar,
            departments = depts,
            projects = projects,
            tasks = tasks,
            projectMembersByProjectId = projectMembersByProjectId,
          )
        }

        val resourcesPartFlow = combine(
          repository.observePeople(companyId),
          repository.observeSkills(companyId),
          repository.observeAssets(companyId),
          repository.observeAssetCategories(companyId),
        ) { people, skills, assets, categories ->
          PeopleAndAssetSubState(
            people = people,
            skills = skills,
            assets = assets,
            categories = categories,
          )
        }

        combine(companyPartFlow, resourcesPartFlow) { compPart, resPart ->
          ResourcesWorkspaceState(
            context = session.context,
            calendarSystem = compPart.calendarSystem,
            departments = compPart.departments,
            projects = compPart.projects,
            allTasks = compPart.tasks,
            people = resPart.people,
            skills = resPart.skills,
            assets = resPart.assets,
            assetCategories = resPart.categories,
            projectMembersByProjectId = compPart.projectMembersByProjectId,
          ) as ResourcesWorkspaceState?
        }.catch { emit(null) }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedPersonDetail: StateFlow<PersonDetailBundle?> = combine(
    sessionManager.sessionState,
    _selectedPersonId,
  ) { session, personId ->
    if (session is CompanySessionState.Active && personId != null) {
      session.context.companyId to personId
    } else {
      null
    }
  }.flatMapLatest { pair ->
    if (pair == null) {
      flowOf(null)
    } else {
      repository.observePersonDetail(pair.first, pair.second)
        .catch { emit(null) }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedAssetDetail: StateFlow<AssetDetailBundle?> = combine(
    sessionManager.sessionState,
    _selectedAssetId,
  ) { session, assetId ->
    if (session is CompanySessionState.Active && assetId != null) {
      session.context.companyId to assetId
    } else {
      null
    }
  }.flatMapLatest { pair ->
    if (pair == null) {
      flowOf(null)
    } else {
      repository.observeAssetDetail(pair.first, pair.second)
        .catch { emit(null) }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun selectTab(mode: ResourcesTabMode) {
    _activeTab.value = mode
  }

  fun selectPerson(personId: String?) {
    _selectedPersonId.value = personId
  }

  fun selectAsset(assetId: String?) {
    _selectedAssetId.value = assetId
  }

  fun updatePersonSearch(q: String) {
    _personSearch.value = q
  }

  fun setPersonStatusFilter(status: CollaborationStatus?) {
    _personStatusFilter.value = status
  }

  fun updateAssetSearch(q: String) {
    _assetSearch.value = q
  }

  fun setAssetStatusFilter(status: AssetStatus?) {
    _assetStatusFilter.value = status
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  // --- People Actions ---

  fun savePerson(companyId: String, input: SavePersonInput) {
    viewModelScope.launch {
      when (val res = repository.savePerson(companyId, input)) {
        is AppResult.Success -> {
          _selectedPersonId.value = res.data.id
          _feedbackMessage.value = if (input.id == null) "پرونده «${res.data.fullName}» ثبت شد" else "پرونده شخص به‌روزرسانی شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deletePerson(companyId: String, personId: String) {
    viewModelScope.launch {
      when (val res = repository.deletePerson(companyId, personId)) {
        is AppResult.Success -> {
          if (_selectedPersonId.value == personId) _selectedPersonId.value = null
          _feedbackMessage.value = "پرونده شخص حذف شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importPersonPhoto(companyId: String, personId: String, uri: Uri) {
    viewModelScope.launch {
      when (val res = repository.importPersonPhoto(companyId, personId, uri)) {
        is AppResult.Success -> _feedbackMessage.value = "تصویر پرسنلی ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importPersonFile(companyId: String, personId: String, uri: Uri) {
    viewModelScope.launch {
      when (val res = repository.importPersonAttachment(companyId, personId, uri)) {
        is AppResult.Success -> _feedbackMessage.value = "فایل «${res.data.originalName}» به پرونده پیوست شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun addSkillToPerson(
    companyId: String,
    personId: String,
    skillName: String,
    category: String,
    level: Int,
    years: Int,
  ) {
    viewModelScope.launch {
      when (val res = repository.addSkillToPerson(companyId, personId, skillName, category, level, years)) {
        is AppResult.Success -> _feedbackMessage.value = "مهارت «$skillName» ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun removePersonSkill(companyId: String, linkId: String) {
    viewModelScope.launch {
      when (val res = repository.removePersonSkill(companyId, linkId)) {
        is AppResult.Success -> _feedbackMessage.value = "مهارت حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveQualification(companyId: String, input: SaveQualificationInput) {
    viewModelScope.launch {
      when (val res = repository.saveQualification(companyId, input)) {
        is AppResult.Success -> _feedbackMessage.value = "مدرک/گواهینامه ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteQualification(companyId: String, id: String) {
    viewModelScope.launch {
      repository.deleteQualification(companyId, id)
      _feedbackMessage.value = "مدرک حذف شد"
    }
  }

  fun saveWorkHistory(companyId: String, input: SaveWorkHistoryInput) {
    viewModelScope.launch {
      when (val res = repository.saveWorkHistoryEntry(companyId, input)) {
        is AppResult.Success -> _feedbackMessage.value = "سابقه کاری ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteWorkHistory(companyId: String, id: String) {
    viewModelScope.launch {
      repository.deleteWorkHistoryEntry(companyId, id)
      _feedbackMessage.value = "سابقه کاری حذف شد"
    }
  }

  fun savePerformanceReview(companyId: String, input: SavePerformanceReviewInput) {
    viewModelScope.launch {
      when (val res = repository.savePerformanceReview(companyId, input)) {
        is AppResult.Success -> _feedbackMessage.value = "ارزیابی عملکرد ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deletePerformanceReview(companyId: String, id: String) {
    viewModelScope.launch {
      repository.deletePerformanceReview(companyId, id)
      _feedbackMessage.value = "ارزیابی عملکرد حذف شد"
    }
  }

  // --- Asset Actions ---

  fun saveAsset(companyId: String, input: SaveAssetInput) {
    viewModelScope.launch {
      when (val res = repository.saveAsset(companyId, input)) {
        is AppResult.Success -> {
          _selectedAssetId.value = res.data.id
          _feedbackMessage.value = if (input.id == null) "تجهیز «${res.data.name}» ثبت شد" else "اطلاعات تجهیز به‌روزرسانی شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteAsset(companyId: String, assetId: String) {
    viewModelScope.launch {
      when (val res = repository.deleteAsset(companyId, assetId)) {
        is AppResult.Success -> {
          if (_selectedAssetId.value == assetId) _selectedAssetId.value = null
          _feedbackMessage.value = "تجهیز حذف شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun assignAsset(companyId: String, input: AssignAssetInput) {
    viewModelScope.launch {
      when (val res = repository.assignAsset(companyId, input)) {
        is AppResult.Success -> _feedbackMessage.value = "تجهیز با موفقیت تخصیص و تحویل داده شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun returnAsset(companyId: String, assetId: String, returnedDateIso: String, notes: String) {
    viewModelScope.launch {
      when (val res = repository.returnAsset(companyId, assetId, returnedDateIso, notes)) {
        is AppResult.Success -> _feedbackMessage.value = "بازگشت تجهیز ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveMaintenanceRecord(companyId: String, input: SaveMaintenanceInput) {
    viewModelScope.launch {
      when (val res = repository.saveMaintenanceRecord(companyId, input)) {
        is AppResult.Success -> _feedbackMessage.value = "گزارش تعمیر/سرویس ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importAssetPhoto(companyId: String, assetId: String, uri: Uri) {
    viewModelScope.launch {
      when (val res = repository.importAssetPhoto(companyId, assetId, uri)) {
        is AppResult.Success -> _feedbackMessage.value = "تصویر تجهیز ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importAssetTechnicalFile(companyId: String, assetId: String, uri: Uri) {
    viewModelScope.launch {
      when (val res = repository.importAssetTechnicalFile(companyId, assetId, uri)) {
        is AppResult.Success -> _feedbackMessage.value = "فایل فنی «${res.data.originalName}» ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun exportAttachedFile(companyId: String, file: StoredFileMetadata, targetUri: Uri) {
    viewModelScope.launch {
      when (val res = workspaceRepository.exportCompanyFile(companyId, file.relativePath, targetUri)) {
        is AppResult.Success -> _feedbackMessage.value = "فایل با موفقیت ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteAttachedFile(companyId: String, file: StoredFileMetadata) {
    viewModelScope.launch {
      when (val res = workspaceRepository.deleteAttachment(companyId, file.id, file.relativePath)) {
        is AppResult.Success -> _feedbackMessage.value = "فایل حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  class Factory(
    private val sessionManager: CompanySessionManager,
    private val workspaceRepository: CompanyWorkspaceRepository,
    private val projectRepository: ProjectRepository,
    private val repository: PeopleAndAssetsRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return PeopleAndAssetsViewModel(sessionManager, workspaceRepository, projectRepository, repository) as T
    }
  }
}
