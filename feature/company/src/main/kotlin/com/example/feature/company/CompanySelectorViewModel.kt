package com.example.feature.company

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppResult
import com.example.core.common.UiState
import com.example.core.database.CompanySessionManager
import com.example.core.database.CreateOrUpdateCompanyInput
import com.example.core.database.MasterRepository
import com.example.core.model.AppLanguage
import com.example.core.model.CompanySummary
import com.example.core.model.NumeralMode
import com.example.core.model.ThemePreference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CompanyFilter {
  ALL,
  ACTIVE_ONLY,
  INACTIVE_ONLY,
}

data class CompanySelectorUiData(
  val companies: List<CompanySummary>,
  val totalCount: Int,
  val activeCount: Int,
)

class CompanySelectorViewModel(
  private val masterRepository: MasterRepository,
  private val sessionManager: CompanySessionManager,
) : ViewModel() {

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _filter = MutableStateFlow(CompanyFilter.ALL)
  val filter: StateFlow<CompanyFilter> = _filter.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  val themePreference: StateFlow<ThemePreference> = masterRepository.observeThemePreference()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemePreference.SYSTEM)

  val numeralMode: StateFlow<NumeralMode> = masterRepository.observeNumeralMode()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NumeralMode.PERSIAN)

  val appLanguage: StateFlow<AppLanguage> = masterRepository.observeAppLanguage()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.FA)

  @OptIn(ExperimentalCoroutinesApi::class)
  val companiesState: StateFlow<UiState<CompanySelectorUiData>> =
    combine(_searchQuery, _filter) { q, f -> q to f }
      .flatMapLatest { (query, activeFilter) ->
        masterRepository.observeCompanies(query).combine(masterRepository.observeCompanies("")) { filtered, all ->
          val resultList = when (activeFilter) {
            CompanyFilter.ALL -> filtered
            CompanyFilter.ACTIVE_ONLY -> filtered.filter { it.isActive }
            CompanyFilter.INACTIVE_ONLY -> filtered.filter { !it.isActive }
          }
          UiState.Success(
            CompanySelectorUiData(
              companies = resultList,
              totalCount = all.size,
              activeCount = all.count { it.isActive },
            ),
          ) as UiState<CompanySelectorUiData>
        }
      }
      .catch { emit(UiState.Error("خطا در بارگذاری فهرست شرکت‌ها")) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

  fun onSearchQueryChange(query: String) {
    _searchQuery.value = query
  }

  fun onFilterChange(filter: CompanyFilter) {
    _filter.value = filter
  }

  fun clearMessage() {
    _actionMessage.value = null
  }

  fun saveCompany(
    input: CreateOrUpdateCompanyInput,
    onSaved: (CompanySummary) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      when (val res = masterRepository.createOrUpdateCompany(input)) {
        is AppResult.Success -> {
          _actionMessage.value = if (input.id == null) {
            "شرکت جدید با پایگاه داده مستقل ایجاد شد"
          } else {
            "اطلاعات شرکت به‌روزرسانی شد"
          }
          onSaved(res.data)
        }
        is AppResult.Error -> {
          _actionMessage.value = res.message
        }
      }
      _isSaving.value = false
    }
  }

  fun toggleCompanyActive(company: CompanySummary) {
    viewModelScope.launch {
      when (val res = masterRepository.toggleCompanyActive(company.id, !company.isActive)) {
        is AppResult.Success -> {
          _actionMessage.value = if (!company.isActive) {
            "شرکت «${company.name}» فعال شد"
          } else {
            "شرکت «${company.name}» غیرفعال شد"
          }
        }
        is AppResult.Error -> _actionMessage.value = res.message
      }
    }
  }

  fun enterCompany(companyId: String, onEntered: () -> Unit) {
    viewModelScope.launch {
      when (val res = sessionManager.openCompany(companyId)) {
        is AppResult.Success -> onEntered()
        is AppResult.Error -> _actionMessage.value = res.message
      }
    }
  }

  fun setThemePreference(preference: ThemePreference) {
    viewModelScope.launch { masterRepository.setThemePreference(preference) }
  }

  fun setNumeralMode(mode: NumeralMode) {
    viewModelScope.launch { masterRepository.setNumeralMode(mode) }
  }

  fun setAppLanguage(language: AppLanguage) {
    viewModelScope.launch { masterRepository.setAppLanguage(language) }
  }

  class Factory(
    private val masterRepository: MasterRepository,
    private val sessionManager: CompanySessionManager,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return CompanySelectorViewModel(masterRepository, sessionManager) as T
    }
  }
}
