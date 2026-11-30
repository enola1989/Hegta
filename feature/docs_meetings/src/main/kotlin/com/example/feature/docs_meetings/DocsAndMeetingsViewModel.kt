package com.example.feature.docs_meetings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppResult
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.DocsAndMeetingsRepository
import com.example.core.database.PeopleAndAssetsRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.SaveDocumentInput
import com.example.core.database.SaveMeetingDecisionInput
import com.example.core.database.SaveMeetingInput
import com.example.core.model.AttendanceStatus
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanyContext
import com.example.core.model.CompanySessionState
import com.example.core.model.DocumentDetailBundle
import com.example.core.model.DocumentItem
import com.example.core.model.DocumentType
import com.example.core.model.EntityOwnerType
import com.example.core.model.MeetingDetailBundle
import com.example.core.model.MeetingItem
import com.example.core.model.MeetingStatus
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectRoleItem
import com.example.core.model.StoredFileMetadata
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
import java.io.File

enum class DocsMeetingsTabMode(val title: String) {
  DOCUMENTS("اسناد و مکاتبات"),
  MEETINGS("جلسات و مصوبات"),
}

data class DocsMeetingsWorkspaceState(
  val context: CompanyContext,
  val calendarSystem: CalendarSystemType,
  val projects: List<ProjectItem>,
  val people: List<PersonItem>,
  val documents: List<DocumentItem>,
  val meetings: List<MeetingItem>,
  val projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
  val projectRolesByProjectId: Map<String, List<ProjectRoleItem>> = emptyMap(),
)

class DocsAndMeetingsViewModel(
  private val sessionManager: CompanySessionManager,
  private val workspaceRepository: CompanyWorkspaceRepository,
  private val projectRepository: ProjectRepository,
  private val peopleRepository: PeopleAndAssetsRepository,
  private val repository: DocsAndMeetingsRepository,
) : ViewModel() {

  private val _activeTab = MutableStateFlow(DocsMeetingsTabMode.DOCUMENTS)
  val activeTab: StateFlow<DocsMeetingsTabMode> = _activeTab.asStateFlow()

  private val _selectedDocumentId = MutableStateFlow<String?>(null)
  val selectedDocumentId: StateFlow<String?> = _selectedDocumentId.asStateFlow()

  private val _selectedMeetingId = MutableStateFlow<String?>(null)
  val selectedMeetingId: StateFlow<String?> = _selectedMeetingId.asStateFlow()

  private val _docSearch = MutableStateFlow("")
  val docSearch: StateFlow<String> = _docSearch.asStateFlow()

  private val _docTypeFilter = MutableStateFlow<DocumentType?>(null)
  val docTypeFilter: StateFlow<DocumentType?> = _docTypeFilter.asStateFlow()

  private val _docProjectFilterId = MutableStateFlow<String?>(null)
  val docProjectFilterId: StateFlow<String?> = _docProjectFilterId.asStateFlow()

  private val _meetingSearch = MutableStateFlow("")
  val meetingSearch: StateFlow<String> = _meetingSearch.asStateFlow()

  private val _meetingStatusFilter = MutableStateFlow<MeetingStatus?>(null)
  val meetingStatusFilter: StateFlow<MeetingStatus?> = _meetingStatusFilter.asStateFlow()

  private val _meetingProjectFilterId = MutableStateFlow<String?>(null)
  val meetingProjectFilterId: StateFlow<String?> = _meetingProjectFilterId.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private var lastCompanyId: String? = null

  @OptIn(ExperimentalCoroutinesApi::class)
  val workspaceState: StateFlow<DocsMeetingsWorkspaceState?> = sessionManager.sessionState
    .flatMapLatest { session ->
      if (session !is CompanySessionState.Active) {
        lastCompanyId = null
        _selectedDocumentId.value = null
        _selectedMeetingId.value = null
        flowOf(null)
      } else {
        val companyId = session.context.companyId
        if (lastCompanyId != companyId) {
          lastCompanyId = companyId
          _selectedDocumentId.value = null
          _selectedMeetingId.value = null
          _docProjectFilterId.value = null
          _meetingProjectFilterId.value = null
        }
        combine(
          workspaceRepository.observeDefaultCalendar(companyId),
          projectRepository.observeProjects(companyId),
          peopleRepository.observePeople(companyId),
          repository.observeDocuments(companyId),
          repository.observeMeetings(companyId),
          projectRepository.observeAllProjectMembersByProject(companyId),
          projectRepository.observeAllProjectRolesByProject(companyId),
        ) { values ->
          @Suppress("UNCHECKED_CAST")
          val cal = values[0] as com.example.core.model.CompanyCalendar?
          @Suppress("UNCHECKED_CAST")
          val projects = values[1] as List<ProjectItem>
          @Suppress("UNCHECKED_CAST")
          val people = values[2] as List<PersonItem>
          @Suppress("UNCHECKED_CAST")
          val docs = values[3] as List<DocumentItem>
          @Suppress("UNCHECKED_CAST")
          val meetings = values[4] as List<MeetingItem>
          @Suppress("UNCHECKED_CAST")
          val membersByProject = values[5] as Map<String, List<ProjectMemberItem>>
          @Suppress("UNCHECKED_CAST")
          val rolesByProject = values[6] as Map<String, List<ProjectRoleItem>>

          DocsMeetingsWorkspaceState(
            context = session.context,
            calendarSystem = cal?.calendarSystem ?: session.context.defaultCalendar,
            projects = projects,
            people = people,
            documents = docs,
            meetings = meetings,
            projectMembersByProjectId = membersByProject,
            projectRolesByProjectId = rolesByProject,
          ) as DocsMeetingsWorkspaceState?
        }.catch { emit(null) }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedDocumentDetail: StateFlow<DocumentDetailBundle?> = combine(
    sessionManager.sessionState,
    _selectedDocumentId,
  ) { session, docId -> session to docId }
    .flatMapLatest { (session, docId) ->
      if (session is CompanySessionState.Active && !docId.isNullOrBlank()) {
        repository.observeDocumentDetail(session.context.companyId, docId).catch { emit(null) }
      } else {
        flowOf(null)
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedMeetingDetail: StateFlow<MeetingDetailBundle?> = combine(
    sessionManager.sessionState,
    _selectedMeetingId,
  ) { session, meetingId -> session to meetingId }
    .flatMapLatest { (session, meetingId) ->
      if (session is CompanySessionState.Active && !meetingId.isNullOrBlank()) {
        repository.observeMeetingDetail(session.context.companyId, meetingId).catch { emit(null) }
      } else {
        flowOf(null)
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun selectTab(tab: DocsMeetingsTabMode) {
    _activeTab.value = tab
  }

  fun selectDocument(documentId: String?) {
    _selectedDocumentId.value = documentId
  }

  fun selectMeeting(meetingId: String?) {
    _selectedMeetingId.value = meetingId
  }

  fun setDocSearch(query: String) {
    _docSearch.value = query
  }

  fun setDocTypeFilter(type: DocumentType?) {
    _docTypeFilter.value = type
  }

  fun setDocProjectFilter(projectId: String?) {
    _docProjectFilterId.value = projectId
  }

  fun setMeetingSearch(query: String) {
    _meetingSearch.value = query
  }

  fun setMeetingStatusFilter(status: MeetingStatus?) {
    _meetingStatusFilter.value = status
  }

  fun setMeetingProjectFilter(projectId: String?) {
    _meetingProjectFilterId.value = projectId
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun resolveStoredFile(companyId: String, relativePath: String): File? =
    repository.resolveStoredFile(companyId, relativePath)

  // region Document Actions

  fun saveDocument(companyId: String, input: SaveDocumentInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = repository.saveDocument(companyId, input)) {
        is AppResult.Success -> {
          _selectedDocumentId.value = res.data
          _feedbackMessage.value = if (input.id == null) "سند جدید ثبت شد" else "اطلاعات سند به‌روزرسانی شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteDocument(companyId: String, documentId: String) {
    viewModelScope.launch {
      when (val res = repository.deleteDocument(companyId, documentId)) {
        is AppResult.Success -> {
          if (_selectedDocumentId.value == documentId) _selectedDocumentId.value = null
          _feedbackMessage.value = "سند حذف شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importDocumentVersion(
    companyId: String,
    documentId: String,
    uri: Uri,
    changeNote: String,
    createdByLabel: String,
  ) {
    viewModelScope.launch {
      when (val res = repository.importDocumentVersion(companyId, documentId, uri, changeNote, createdByLabel)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "نسخه ${res.data.versionNumber} سند با موفقیت ذخیره شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importDocumentAttachment(companyId: String, documentId: String, uri: Uri) {
    viewModelScope.launch {
      when (val res = repository.importEntityAttachment(companyId, EntityOwnerType.DOCUMENT, documentId, uri, "پیوست سند")) {
        is AppResult.Success -> _feedbackMessage.value = "پیوست «${res.data.originalName}» به سند اضافه شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun exportFile(companyId: String, file: StoredFileMetadata, targetUri: Uri) {
    viewModelScope.launch {
      when (val res = repository.exportStoredFile(companyId, file.relativePath, targetUri)) {
        is AppResult.Success -> _feedbackMessage.value = "فایل با موفقیت ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteAttachment(companyId: String, file: StoredFileMetadata) {
    viewModelScope.launch {
      when (val res = repository.deleteAttachment(companyId, file.id, file.relativePath)) {
        is AppResult.Success -> _feedbackMessage.value = "پیوست حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  // endregion

  // region Meeting Actions

  fun saveMeeting(companyId: String, input: SaveMeetingInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = repository.saveMeeting(companyId, input)) {
        is AppResult.Success -> {
          _selectedMeetingId.value = res.data
          _feedbackMessage.value = if (input.id == null) "جلسه جدید ثبت شد" else "مشخصات جلسه به‌روزرسانی شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun updateMeetingStatus(companyId: String, meetingId: String, status: MeetingStatus) {
    viewModelScope.launch {
      when (val res = repository.updateMeetingStatus(companyId, meetingId, status)) {
        is AppResult.Success -> _feedbackMessage.value = "وضعیت جلسه به «${status.persianLabel}» تغییر یافت"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteMeeting(companyId: String, meetingId: String) {
    viewModelScope.launch {
      when (val res = repository.deleteMeeting(companyId, meetingId)) {
        is AppResult.Success -> {
          if (_selectedMeetingId.value == meetingId) _selectedMeetingId.value = null
          _feedbackMessage.value = "جلسه حذف شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun addMeetingAttendee(
    companyId: String,
    meetingId: String,
    personId: String?,
    attendeeLabel: String,
    roleTitle: String,
    status: AttendanceStatus,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (val res = repository.addMeetingAttendee(companyId, meetingId, personId, attendeeLabel, roleTitle, status)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "شرکت‌کننده به جلسه اضافه شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun updateAttendeeStatus(companyId: String, attendeeId: String, status: AttendanceStatus) {
    viewModelScope.launch {
      when (val res = repository.updateAttendeeStatus(companyId, attendeeId, status)) {
        is AppResult.Success -> Unit
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun removeMeetingAttendee(companyId: String, attendeeId: String) {
    viewModelScope.launch {
      when (val res = repository.removeMeetingAttendee(companyId, attendeeId)) {
        is AppResult.Success -> _feedbackMessage.value = "شرکت‌کننده حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveMeetingMinutes(
    companyId: String,
    meetingId: String,
    summaryText: String,
    isConfirmed: Boolean,
    confirmedByLabel: String,
    approvalNote: String,
  ) {
    viewModelScope.launch {
      when (
        val res = repository.saveMeetingMinutes(
          companyId = companyId,
          meetingId = meetingId,
          summaryText = summaryText,
          isConfirmed = isConfirmed,
          confirmedByLabel = confirmedByLabel,
          approvalNote = approvalNote,
        )
      ) {
        is AppResult.Success -> _feedbackMessage.value = "صورت‌جلسه با موفقیت ذخیره شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveMeetingDecision(
    companyId: String,
    input: SaveMeetingDecisionInput,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (val res = repository.saveMeetingDecision(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "مصوبه ثبت شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteMeetingDecision(companyId: String, decisionId: String) {
    viewModelScope.launch {
      when (val res = repository.deleteMeetingDecision(companyId, decisionId)) {
        is AppResult.Success -> _feedbackMessage.value = "مصوبه حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun convertDecisionToTask(
    companyId: String,
    decisionId: String,
    overrideProjectId: String? = null,
    overrideDueDateIso: String? = null,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (val res = repository.convertDecisionToTask(companyId, decisionId, overrideProjectId, overrideDueDateIso)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "مصوبه با موفقیت به وظیفه پروژه تبدیل شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun importMeetingAttachment(companyId: String, meetingId: String, uri: Uri) {
    viewModelScope.launch {
      when (val res = repository.importEntityAttachment(companyId, EntityOwnerType.MEETING, meetingId, uri, "پیوست جلسه")) {
        is AppResult.Success -> _feedbackMessage.value = "پیوست «${res.data.originalName}» به جلسه اضافه شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  // endregion

  class Factory(
    private val sessionManager: CompanySessionManager,
    private val workspaceRepository: CompanyWorkspaceRepository,
    private val projectRepository: ProjectRepository,
    private val peopleRepository: PeopleAndAssetsRepository,
    private val repository: DocsAndMeetingsRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return DocsAndMeetingsViewModel(
        sessionManager = sessionManager,
        workspaceRepository = workspaceRepository,
        projectRepository = projectRepository,
        peopleRepository = peopleRepository,
        repository = repository,
      ) as T
    }
  }
}
