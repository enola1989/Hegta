package com.example.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppResult
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.SavePhaseInput
import com.example.core.database.SaveProjectInput
import com.example.core.database.SaveSubtaskInput
import com.example.core.database.SaveTaskInput
import com.example.core.database.SaveWorkPackageInput
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanyCalendar
import com.example.core.model.CompanyContext
import com.example.core.model.CompanySessionState
import com.example.core.model.HolidayItem
import com.example.core.model.PersonWorkloadSummary
import com.example.core.model.ProjectDetailBundle
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectPriority
import com.example.core.model.ProjectStatus
import com.example.core.model.TaskAssigneeRole
import com.example.core.model.TaskDependencyType
import com.example.core.model.TaskDetailBundle
import com.example.core.model.TaskItem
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

enum class ProjectViewMode(val title: String) {
  OVERVIEW("نمای کلی پروژه"),
  LIST("فهرست وظایف"),
  KANBAN("تابلو کانبان"),
  GANTT("نمودار گانت"),
  TIMELINE("خط زمانی"),
  CALENDAR("تقویم پروژه"),
  WORKLOAD("بار کاری"),
}

data class ProjectsPortfolioState(
  val context: CompanyContext,
  val calendarSystem: CalendarSystemType,
  val projects: List<ProjectItem>,
  val allTasks: List<TaskItem>,
  val knownPeople: List<String>,
  val workload: List<PersonWorkloadSummary>,
  val defaultCalendarId: String?,
  val holidays: List<HolidayItem>,
  val workSchedules: List<WorkScheduleDay>,
  val projectMembersByProjectId: Map<String, List<ProjectMemberItem>> = emptyMap(),
)

class ProjectsViewModel(
  private val sessionManager: CompanySessionManager,
  private val workspaceRepository: CompanyWorkspaceRepository,
  private val projectRepository: ProjectRepository,
) : ViewModel() {

  private val _selectedProjectId = MutableStateFlow<String?>(null)
  val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

  private val _selectedTaskId = MutableStateFlow<String?>(null)
  val selectedTaskId: StateFlow<String?> = _selectedTaskId.asStateFlow()

  private val _selectedViewMode = MutableStateFlow(ProjectViewMode.OVERVIEW)
  val selectedViewMode: StateFlow<ProjectViewMode> = _selectedViewMode.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _statusFilter = MutableStateFlow<ProjectStatus?>(null)
  val statusFilter: StateFlow<ProjectStatus?> = _statusFilter.asStateFlow()

  private val _taskPriorityFilter = MutableStateFlow<ProjectPriority?>(null)
  val taskPriorityFilter: StateFlow<ProjectPriority?> = _taskPriorityFilter.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private var lastCompanyId: String? = null

  @OptIn(ExperimentalCoroutinesApi::class)
  val portfolioState: StateFlow<ProjectsPortfolioState?> = sessionManager.sessionState
    .flatMapLatest { session ->
      if (session !is CompanySessionState.Active) {
        lastCompanyId = null
        _selectedProjectId.value = null
        _selectedTaskId.value = null
        flowOf(null)
      } else {
        val companyId = session.context.companyId
        if (lastCompanyId != companyId) {
          lastCompanyId = companyId
          _selectedProjectId.value = null
          _selectedTaskId.value = null
          _selectedViewMode.value = ProjectViewMode.OVERVIEW
        }

        val calFlow = workspaceRepository.observeDefaultCalendar(companyId)
          .flatMapLatest { cal ->
            if (cal == null) {
              flowOf(Triple<CompanyCalendar?, List<HolidayItem>, List<WorkScheduleDay>>(null, emptyList(), emptyList()))
            } else {
              combine(
                workspaceRepository.observeHolidays(companyId, cal.id),
                workspaceRepository.observeWorkSchedules(companyId, cal.id),
              ) { holidays, schedules ->
                Triple(cal, holidays, schedules)
              }
            }
          }

        val projectsAndMembersFlow = combine(
          projectRepository.observeProjects(companyId),
          projectRepository.observeAllProjectMembersByProject(companyId),
        ) { projects, membersMap -> projects to membersMap }

        combine(
          projectsAndMembersFlow,
          projectRepository.observeAllTasks(companyId),
          projectRepository.observeKnownPeopleNames(companyId),
          projectRepository.observeCompanyWorkload(companyId),
          calFlow,
        ) { (projects, membersMap), tasks, people, workload, calTriple ->
          ProjectsPortfolioState(
            context = session.context,
            calendarSystem = calTriple.first?.calendarSystem ?: session.context.defaultCalendar,
            projects = projects,
            allTasks = tasks,
            knownPeople = people,
            workload = workload,
            defaultCalendarId = calTriple.first?.id,
            holidays = calTriple.second,
            workSchedules = calTriple.third,
            projectMembersByProjectId = membersMap,
          ) as ProjectsPortfolioState?
        }.catch { emit(null) }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedProjectDetail: StateFlow<ProjectDetailBundle?> = combine(
    sessionManager.sessionState,
    _selectedProjectId,
  ) { session, projectId ->
    if (session is CompanySessionState.Active && projectId != null) {
      session.context.companyId to projectId
    } else {
      null
    }
  }.flatMapLatest { pair ->
    if (pair == null) {
      flowOf(null)
    } else {
      projectRepository.observeProjectDetail(pair.first, pair.second)
        .catch { emit(null) }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedTaskDetail: StateFlow<TaskDetailBundle?> = combine(
    sessionManager.sessionState,
    _selectedTaskId,
  ) { session, taskId ->
    if (session is CompanySessionState.Active && taskId != null) {
      session.context.companyId to taskId
    } else {
      null
    }
  }.flatMapLatest { pair ->
    if (pair == null) {
      flowOf(null)
    } else {
      projectRepository.observeTaskDetail(pair.first, pair.second)
        .catch { emit(null) }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun openProject(projectId: String) {
    _selectedProjectId.value = projectId
    _selectedTaskId.value = null
    _selectedViewMode.value = ProjectViewMode.OVERVIEW
  }

  fun closeProject() {
    _selectedTaskId.value = null
    _selectedProjectId.value = null
  }

  fun selectTask(taskId: String?) {
    _selectedTaskId.value = taskId
  }

  fun selectViewMode(mode: ProjectViewMode) {
    _selectedViewMode.value = mode
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setStatusFilter(status: ProjectStatus?) {
    _statusFilter.value = status
  }

  fun setTaskPriorityFilter(priority: ProjectPriority?) {
    _taskPriorityFilter.value = priority
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun saveProject(companyId: String, input: SaveProjectInput, onSuccess: (ProjectItem) -> Unit = {}) {
    viewModelScope.launch {
      when (val res = projectRepository.saveProject(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = if (input.id == null) "پروژه «${res.data.name}» ایجاد شد" else "پروژه به‌روزرسانی شد"
          onSuccess(res.data)
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteProject(companyId: String, projectId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.deleteProject(companyId, projectId)) {
        is AppResult.Success -> {
          if (_selectedProjectId.value == projectId) closeProject()
          _feedbackMessage.value = "پروژه حذف شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun addProjectMember(
    companyId: String,
    projectId: String,
    name: String,
    role: String,
    allocation: Int,
  ) {
    viewModelScope.launch {
      when (val res = projectRepository.addProjectMember(companyId, projectId, name, role, allocation)) {
        is AppResult.Success -> _feedbackMessage.value = "عضو پروژه و نقش او ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun updateProjectMember(
    companyId: String,
    memberId: String,
    role: String,
    allocation: Int,
  ) {
    viewModelScope.launch {
      when (val res = projectRepository.updateProjectMember(companyId, memberId, role, allocation)) {
        is AppResult.Success -> _feedbackMessage.value = "نقش و درصد تخصیص عضو به‌روزرسانی شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveProjectRole(companyId: String, projectId: String, title: String) {
    viewModelScope.launch {
      when (val res = projectRepository.saveProjectRole(companyId, projectId, title)) {
        is AppResult.Success -> _feedbackMessage.value = "نقش «${res.data.title}» برای پروژه ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteProjectRole(companyId: String, roleId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.deleteProjectRole(companyId, roleId)) {
        is AppResult.Success -> _feedbackMessage.value = "نقش از فهرست نقش‌های پروژه حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun removeProjectMember(companyId: String, memberId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.removeProjectMember(companyId, memberId)) {
        is AppResult.Success -> _feedbackMessage.value = "عضو از پروژه حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun savePhase(companyId: String, input: SavePhaseInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = projectRepository.savePhase(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "فاز «${res.data.title}» ذخیره شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deletePhase(companyId: String, projectId: String, phaseId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.deletePhase(companyId, projectId, phaseId)) {
        is AppResult.Success -> _feedbackMessage.value = "فاز حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveWorkPackage(companyId: String, input: SaveWorkPackageInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = projectRepository.saveWorkPackage(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "بسته کاری ذخیره شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteWorkPackage(companyId: String, projectId: String, wpId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.deleteWorkPackage(companyId, projectId, wpId)) {
        is AppResult.Success -> _feedbackMessage.value = "بسته کاری حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveTask(companyId: String, input: SaveTaskInput, onSuccess: (TaskItem) -> Unit = {}) {
    viewModelScope.launch {
      when (val res = projectRepository.saveTask(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "وظیفه «${res.data.title}» ذخیره شد"
          onSuccess(res.data)
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun updateTaskStatus(companyId: String, taskId: String, statusCode: String) {
    viewModelScope.launch {
      when (val res = projectRepository.updateTaskStatus(companyId, taskId, statusCode)) {
        is AppResult.Success -> _feedbackMessage.value = "وضعیت وظیفه تغییر یافت"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun updateTaskDetailsAndApproval(
    companyId: String,
    taskId: String,
    blockers: String,
    expectedOutput: String,
    deliveredOutput: String,
    isApproved: Boolean,
    manualProgress: Double? = null,
  ) {
    viewModelScope.launch {
      when (
        val res = projectRepository.updateTaskDetailsAndApproval(
          companyId = companyId,
          taskId = taskId,
          blockersText = blockers,
          expectedOutput = expectedOutput,
          deliveredOutput = deliveredOutput,
          isApproved = isApproved,
          manualProgressPercent = manualProgress,
        )
      ) {
        is AppResult.Success -> _feedbackMessage.value = "اطلاعات تحویل و تأیید وظیفه ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun addTaskAssignee(
    companyId: String,
    taskId: String,
    name: String,
    role: TaskAssigneeRole,
    projectRoleTitle: String = "",
  ) {
    viewModelScope.launch {
      when (val res = projectRepository.addTaskAssignee(companyId, taskId, name, role, projectRoleTitle)) {
        is AppResult.Success -> _feedbackMessage.value = "مجری/همکار به وظیفه اضافه شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun removeTaskAssignee(companyId: String, assigneeId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.removeTaskAssignee(companyId, assigneeId)) {
        is AppResult.Success -> _feedbackMessage.value = "مجری حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteTask(companyId: String, projectId: String, taskId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.deleteTask(companyId, projectId, taskId)) {
        is AppResult.Success -> {
          if (_selectedTaskId.value == taskId) _selectedTaskId.value = null
          _feedbackMessage.value = "وظیفه حذف شد"
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun saveSubtask(companyId: String, input: SaveSubtaskInput, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = projectRepository.saveSubtask(companyId, input)) {
        is AppResult.Success -> {
          _feedbackMessage.value = "زیر‌وظیفه ذخیره شد"
          onSuccess()
        }
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun toggleSubtask(companyId: String, subtaskId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.toggleSubtaskCompleted(companyId, subtaskId)) {
        is AppResult.Success -> Unit
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteSubtask(companyId: String, subtaskId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.deleteSubtask(companyId, subtaskId)) {
        is AppResult.Success -> _feedbackMessage.value = "زیر‌وظیفه حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun addDependency(
    companyId: String,
    predecessorId: String,
    successorId: String,
    type: TaskDependencyType,
    lagDays: Int,
  ) {
    viewModelScope.launch {
      when (val res = projectRepository.addTaskDependency(companyId, predecessorId, successorId, type, lagDays)) {
        is AppResult.Success -> _feedbackMessage.value = "وابستگی بین وظایف ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun removeDependency(companyId: String, dependencyId: String) {
    viewModelScope.launch {
      when (val res = projectRepository.deleteTaskDependency(companyId, dependencyId)) {
        is AppResult.Success -> _feedbackMessage.value = "وابستگی حذف شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun addChecklist(companyId: String, taskId: String, title: String, weight: Double = 1.0) {
    viewModelScope.launch {
      when (val res = projectRepository.addChecklistItem(companyId, taskId, title, weight)) {
        is AppResult.Success -> Unit
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun toggleChecklist(companyId: String, taskId: String, itemId: String, checked: Boolean) {
    viewModelScope.launch {
      projectRepository.toggleChecklistItem(companyId, taskId, itemId, checked)
    }
  }

  fun deleteChecklist(companyId: String, taskId: String, itemId: String) {
    viewModelScope.launch {
      projectRepository.deleteChecklistItem(companyId, taskId, itemId)
    }
  }

  fun addTimeEntry(
    companyId: String,
    taskId: String,
    workerLabel: String,
    workDateIso: String,
    minutes: Int,
    note: String,
  ) {
    viewModelScope.launch {
      when (val res = projectRepository.addTimeEntry(companyId, taskId, workerLabel, workDateIso, minutes, note)) {
        is AppResult.Success -> _feedbackMessage.value = "زمان کارکرد ثبت شد"
        is AppResult.Error -> _feedbackMessage.value = res.message
      }
    }
  }

  fun deleteTimeEntry(companyId: String, taskId: String, entryId: String) {
    viewModelScope.launch {
      projectRepository.deleteTimeEntry(companyId, taskId, entryId)
    }
  }

  class Factory(
    private val sessionManager: CompanySessionManager,
    private val workspaceRepository: CompanyWorkspaceRepository,
    private val projectRepository: ProjectRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ProjectsViewModel(sessionManager, workspaceRepository, projectRepository) as T
    }
  }
}
