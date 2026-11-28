package com.example.feature.company

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.AddBusiness
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.common.PersianFormatters
import com.example.core.common.UiState
import com.example.core.database.CreateOrUpdateCompanyInput
import com.example.core.designsystem.LocalAppStrings
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.MetricTile
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaErrorState
import com.example.core.designsystem.RayaLoadingState
import com.example.core.designsystem.RayaSearchField
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.designsystem.parseHexColorOrDefault
import com.example.core.model.AppLanguage
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanySummary
import com.example.core.model.LockSettingsSummary
import com.example.core.model.NumeralMode
import com.example.core.model.ThemePreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySelectorScreen(
  viewModel: CompanySelectorViewModel,
  lockViewModel: AppLockViewModel,
  canUseBiometric: Boolean,
  onEnterCompany: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val companiesState by viewModel.companiesState.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val filter by viewModel.filter.collectAsStateWithLifecycle()
  val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
  val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
  val numeralMode by viewModel.numeralMode.collectAsStateWithLifecycle()
  val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
  val lockSummary by lockViewModel.lockSummary.collectAsStateWithLifecycle()
  val recoveryCode by lockViewModel.generatedRecoveryCode.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  var editingCompany by remember { mutableStateOf<CompanySummary?>(null) }
  var showCreateDialog by rememberSaveable { mutableStateOf(false) }
  var showGlobalSettingsDialog by rememberSaveable { mutableStateOf(false) }
  var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(actionMessage) {
    actionMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearMessage()
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = strings.appName,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = strings.selectorSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        actions = {
          OutlinedButton(
            onClick = { showLanguageDialog = true },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("selector_language_button"),
          ) {
            Icon(Icons.Outlined.Language, contentDescription = strings.languageLabel, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(appLanguage.nativeName, maxLines = 1)
          }
          if (lockSummary.isLockEnabled) {
            IconButton(
              onClick = { lockViewModel.lockNow() },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("selector_lock_button"),
            ) {
              Icon(Icons.Outlined.Lock, contentDescription = strings.lockAppAction)
            }
          }
          IconButton(
            onClick = { showGlobalSettingsDialog = true },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("global_settings_button"),
          ) {
            Icon(Icons.Outlined.Settings, contentDescription = strings.settingsTitle)
          }
        },
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showCreateDialog = true },
        icon = { Icon(Icons.Outlined.AddBusiness, contentDescription = null) },
        text = { Text(strings.newCompany) },
        modifier = Modifier.testTag("add_company_fab"),
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = RayaSpacing.md),
      verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    ) {
      when (val state = companiesState) {
        UiState.Loading -> RayaLoadingState("در حال بارگذاری رجیستری شرکت‌ها...")
        is UiState.Error -> RayaErrorState(state.message)
        is UiState.Success -> {
          val data = state.data
          Spacer(Modifier.height(RayaSpacing.xxs))
          // Summary header row
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 600.dp
            if (isWide) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
              ) {
                MetricTile(
                  title = strings.totalCompanies,
                  value = data.totalCount.toString(),
                  icon = Icons.Outlined.Apartment,
                  modifier = Modifier.weight(1f),
                )
                MetricTile(
                  title = strings.activeCompanies,
                  value = data.activeCount.toString(),
                  icon = Icons.Outlined.Business,
                  accentColor = RayaColors.StatusSuccess,
                  modifier = Modifier.weight(1f),
                )
                MetricTile(
                  title = strings.dataIsolation,
                  value = strings.isolated,
                  subtitle = strings.isolatedDesc,
                  icon = Icons.Outlined.Lock,
                  accentColor = RayaColors.StatusInfo,
                  modifier = Modifier.weight(1f),
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
              ) {
                MetricTile(
                  title = strings.totalCompanies,
                  value = data.totalCount.toString(),
                  icon = Icons.Outlined.Apartment,
                  modifier = Modifier.weight(1f),
                )
                MetricTile(
                  title = strings.activeCompanies,
                  value = data.activeCount.toString(),
                  icon = Icons.Outlined.Business,
                  accentColor = RayaColors.StatusSuccess,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          // Search + Filters
          RayaSearchField(
            query = searchQuery,
            onQueryChange = viewModel::onSearchQueryChange,
            placeholder = strings.searchCompaniesPlaceholder,
            testTag = "company_search_field",
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            modifier = Modifier.fillMaxWidth(),
          ) {
            FilterChip(
              selected = filter == CompanyFilter.ALL,
              onClick = { viewModel.onFilterChange(CompanyFilter.ALL) },
              label = { Text(strings.filterAll) },
              modifier = Modifier.testTag("filter_all"),
            )
            FilterChip(
              selected = filter == CompanyFilter.ACTIVE_ONLY,
              onClick = { viewModel.onFilterChange(CompanyFilter.ACTIVE_ONLY) },
              label = { Text(strings.filterActive) },
              modifier = Modifier.testTag("filter_active"),
            )
            FilterChip(
              selected = filter == CompanyFilter.INACTIVE_ONLY,
              onClick = { viewModel.onFilterChange(CompanyFilter.INACTIVE_ONLY) },
              label = { Text(strings.filterInactive) },
              modifier = Modifier.testTag("filter_inactive"),
            )
          }

          if (data.companies.isEmpty()) {
            RayaEmptyState(
              title = if (data.totalCount == 0) strings.noCompaniesYet else strings.noCompaniesFilter,
              description = strings.isolatedDesc,
              icon = Icons.Outlined.AddBusiness,
              actionLabel = if (data.totalCount == 0) strings.createFirstCompany else null,
              onAction = if (data.totalCount == 0) {
                { showCreateDialog = true }
              } else null,
              actionTestTag = "empty_create_company_button",
            )
          } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
              val columns = when {
                maxWidth >= 1000.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
              }
              LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
                contentPadding = PaddingValues(bottom = 88.dp),
              ) {
                items(data.companies, key = { it.id }) { company ->
                  CompanyCard(
                    company = company,
                    onEnter = { viewModel.enterCompany(company.id, onEnterCompany) },
                    onEdit = { editingCompany = company },
                    onToggleActive = { viewModel.toggleCompanyActive(company) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog || editingCompany != null) {
    CompanyEditorDialog(
      initial = editingCompany,
      isSaving = isSaving,
      onDismiss = {
        showCreateDialog = false
        editingCompany = null
      },
      onSave = { input ->
        viewModel.saveCompany(input) {
          showCreateDialog = false
          editingCompany = null
        }
      },
    )
  }

  if (showLanguageDialog) {
    LanguageSelectorDialog(
      currentLanguage = appLanguage,
      onSelectLanguage = { lang ->
        viewModel.setAppLanguage(lang)
        showLanguageDialog = false
      },
      onDismiss = { showLanguageDialog = false },
    )
  }

  if (showGlobalSettingsDialog) {
    GlobalAppSettingsDialog(
      themePreference = themePreference,
      numeralMode = numeralMode,
      appLanguage = appLanguage,
      lockSummary = lockSummary,
      canUseBiometric = canUseBiometric,
      onThemeChange = viewModel::setThemePreference,
      onNumeralModeChange = viewModel::setNumeralMode,
      onLanguageChange = viewModel::setAppLanguage,
      onSetupPin = { pin, bio, autoLock -> lockViewModel.setupPin(pin, bio, autoLock) },
      onDisableLock = { lockViewModel.disablePinLock() },
      onUpdateSecurityPrefs = { bio, autoLock -> lockViewModel.updateSecurityPrefs(bio, autoLock) },
      onDismiss = { showGlobalSettingsDialog = false },
    )
  }

  recoveryCode?.let { code ->
    AlertDialog(
      onDismissRequest = { lockViewModel.dismissRecoveryCode() },
      title = { Text("کد بازیابی اضطراری را یادداشت کنید") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm)) {
          Text(
            "در صورت فراموشی رمز ورود، این کد تنها راه بازنشانی امن رمز در حالت کاملاً آفلاین است:",
            style = MaterialTheme.typography.bodyMedium,
          )
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = PersianFormatters.isolateLtr(code),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(RayaSpacing.md),
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { lockViewModel.dismissRecoveryCode() },
          modifier = Modifier.testTag("confirm_recovery_saved_button"),
        ) {
          Text("یادداشت کردم")
        }
      },
    )
  }
}

@Composable
private fun CompanyCard(
  company: CompanySummary,
  onEnter: () -> Unit,
  onEdit: () -> Unit,
  onToggleActive: () -> Unit,
) {
  val accent = parseHexColorOrDefault(company.brandColorHex)
  val currentNumeralMode = LocalNumeralMode.current

  RayaCard(
    onClick = { if (company.isActive) onEnter() else onEdit() },
    accentColor = accent,
    modifier = Modifier.testTag("company_card_${company.internalCode}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(RayaSpacing.md),
      verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(accent.copy(alpha = 0.14f))
            .border(1.5.dp, accent, MaterialTheme.shapes.small),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = company.name.take(2),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = company.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${company.industry} • کد ${formatAppDigits(PersianFormatters.isolateLtr(company.internalCode))}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusBadge(
          label = if (company.isActive) "فعال" else "غیرفعال",
          containerColor = if (company.isActive) RayaColors.StatusSuccessBg else RayaColors.StatusNeutralBg,
          contentColor = if (company.isActive) RayaColors.StatusSuccess else RayaColors.StatusNeutral,
        )
      }

      if (company.description.isNotBlank()) {
        Text(
          text = company.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.md),
      ) {
        if (company.managerName.isNotBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Outlined.Person,
              contentDescription = null,
              modifier = Modifier.size(15.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = company.managerName,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Outlined.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (company.defaultCalendar == CalendarSystemType.JALALI) "تقویم شمسی" else "تقویم میلادی",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val updatedLabel = JalaliCalendarConverter.formatEpochDateTime(
        epochMs = company.updatedAtMs,
        system = company.defaultCalendar,
        numeralMode = currentNumeralMode,
      )
      Text(
        text = "آخرین بروزرسانی: $updatedLabel",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onEnter,
          enabled = company.isActive,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("enter_company_${company.internalCode}"),
        ) {
          Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(LocalAppStrings.current.enterCompany)
        }
        IconButton(
          onClick = onEdit,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("edit_company_${company.internalCode}"),
        ) {
          Icon(Icons.Outlined.Edit, contentDescription = "ویرایش شرکت")
        }
        IconButton(
          onClick = onToggleActive,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("toggle_company_${company.internalCode}"),
        ) {
          Icon(
            Icons.Outlined.PowerSettingsNew,
            contentDescription = if (company.isActive) "غیرفعال کردن شرکت" else "فعال کردن شرکت",
            tint = if (company.isActive) RayaColors.StatusWarning else RayaColors.StatusSuccess,
          )
        }
      }
    }
  }
}

@Composable
fun CompanyEditorDialog(
  initial: CompanySummary?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (CreateOrUpdateCompanyInput) -> Unit,
) {
  var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
  var internalCode by rememberSaveable(initial?.id) { mutableStateOf(initial?.internalCode.orEmpty()) }
  var industry by rememberSaveable(initial?.id) { mutableStateOf(initial?.industry.orEmpty()) }
  var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
  var managerName by rememberSaveable(initial?.id) { mutableStateOf(initial?.managerName.orEmpty()) }
  var phone by rememberSaveable(initial?.id) { mutableStateOf(initial?.phone.orEmpty()) }
  var email by rememberSaveable(initial?.id) { mutableStateOf(initial?.email.orEmpty()) }
  var address by rememberSaveable(initial?.id) { mutableStateOf(initial?.address.orEmpty()) }
  var brandColorHex by rememberSaveable(initial?.id) { mutableStateOf(initial?.brandColorHex ?: "#134E4A") }
  var defaultCalendar by rememberSaveable(initial?.id) { mutableStateOf(initial?.defaultCalendar ?: CalendarSystemType.JALALI) }
  var isActive by rememberSaveable(initial?.id) { mutableStateOf(initial?.isActive ?: true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "ایجاد شرکت مستقل جدید" else "ویرایش اطلاعات شرکت") },
    text = {
      Column(
        modifier = Modifier
          .widthIn(max = 520.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("نام شرکت *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("company_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          OutlinedTextField(
            value = internalCode,
            onValueChange = { internalCode = it },
            label = { Text("شناسه داخلی *") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("company_code_input"),
          )
          OutlinedTextField(
            value = industry,
            onValueChange = { industry = it },
            label = { Text("حوزه فعالیت *") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("company_industry_input"),
          )
        }
        OutlinedTextField(
          value = managerName,
          onValueChange = { managerName = it },
          label = { Text("مدیر شرکت") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("company_manager_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("شماره تماس") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("ایمیل") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text("نشانی") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("شرح فعالیت") },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("تقویم پیش‌فرض شرکت", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          FilterChip(
            selected = defaultCalendar == CalendarSystemType.JALALI,
            onClick = { defaultCalendar = CalendarSystemType.JALALI },
            label = { Text("شمسی (Jalali)") },
          )
          FilterChip(
            selected = defaultCalendar == CalendarSystemType.GREGORIAN,
            onClick = { defaultCalendar = CalendarSystemType.GREGORIAN },
            label = { Text("میلادی (Gregorian)") },
          )
        }

        Text("رنگ سازمانی شرکت", style = MaterialTheme.typography.labelLarge)
        Row(
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          modifier = Modifier.fillMaxWidth(),
        ) {
          RayaColors.BrandColorSwatches.forEach { hex ->
            val swatch = parseHexColorOrDefault(hex)
            val selected = brandColorHex.equals(hex, ignoreCase = true)
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                  shape = CircleShape,
                )
                .clickable { brandColorHex = hex },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  Icons.Outlined.Check,
                  contentDescription = "انتخاب شده",
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("شرکت فعال باشد", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isActive, onCheckedChange = { isActive = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            CreateOrUpdateCompanyInput(
              id = initial?.id,
              name = name,
              internalCode = internalCode,
              industry = industry,
              description = description,
              managerName = managerName,
              phone = phone,
              email = email,
              address = address,
              brandColorHex = brandColorHex,
              defaultCalendar = defaultCalendar,
              isActive = isActive,
            ),
          )
        },
        enabled = !isSaving && name.isNotBlank() && internalCode.isNotBlank() && industry.isNotBlank(),
        modifier = Modifier.testTag("save_company_button"),
      ) {
        Text(if (initial == null) "ایجاد شرکت" else "ذخیره تغییرات")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("انصراف")
      }
    },
  )
}

@Composable
fun LanguageSelectorDialog(
  currentLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.selectLanguageTitle) },
    text = {
      Column(
        modifier = Modifier
          .widthIn(max = 440.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        AppLanguage.entries.forEach { lang ->
          val selected = lang == currentLanguage
          OutlinedButton(
            onClick = { onSelectLanguage(lang) },
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("language_option_${lang.code}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${lang.nativeName} (${lang.englishName})",
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              )
              if (selected) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.close)
      }
    },
  )
}

@Composable
fun GlobalAppSettingsDialog(
  themePreference: ThemePreference,
  numeralMode: NumeralMode,
  appLanguage: AppLanguage,
  lockSummary: LockSettingsSummary,
  canUseBiometric: Boolean,
  onThemeChange: (ThemePreference) -> Unit,
  onNumeralModeChange: (NumeralMode) -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onSetupPin: (pin: String, enableBio: Boolean, autoLockSec: Int) -> Unit,
  onDisableLock: () -> Unit,
  onUpdateSecurityPrefs: (enableBio: Boolean, autoLockSec: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var showPinEditor by rememberSaveable { mutableStateOf(false) }
  var newPin by rememberSaveable { mutableStateOf("") }
  var enableBio by rememberSaveable(lockSummary.isBiometricEnabled) {
    mutableStateOf(lockSummary.isBiometricEnabled)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.settingsTitle) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.md),
      ) {
        Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          AppLanguage.entries.forEach { lang ->
            FilterChip(
              selected = appLanguage == lang,
              onClick = { onLanguageChange(lang) },
              label = { Text(lang.nativeName) },
              modifier = Modifier.testTag("settings_lang_chip_${lang.code}"),
            )
          }
        }

        Text(strings.themeLabel, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          FilterChip(
            selected = themePreference == ThemePreference.SYSTEM,
            onClick = { onThemeChange(ThemePreference.SYSTEM) },
            label = { Text(strings.themeSystem) },
          )
          FilterChip(
            selected = themePreference == ThemePreference.LIGHT,
            onClick = { onThemeChange(ThemePreference.LIGHT) },
            label = { Text(strings.themeLight) },
          )
          FilterChip(
            selected = themePreference == ThemePreference.DARK,
            onClick = { onThemeChange(ThemePreference.DARK) },
            label = { Text(strings.themeDark) },
          )
        }

        Text(strings.numeralsLabel, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          FilterChip(
            selected = numeralMode == NumeralMode.PERSIAN,
            onClick = { onNumeralModeChange(NumeralMode.PERSIAN) },
            label = { Text(strings.numeralsPersian) },
          )
          FilterChip(
            selected = numeralMode == NumeralMode.LATIN,
            onClick = { onNumeralModeChange(NumeralMode.LATIN) },
            label = { Text(strings.numeralsLatin) },
          )
        }

        Text(strings.securitySection, style = MaterialTheme.typography.labelLarge)
        if (!lockSummary.isLockEnabled && !showPinEditor) {
          OutlinedButton(
            onClick = { showPinEditor = true },
            modifier = Modifier.fillMaxWidth().testTag("enable_pin_lock_button"),
          ) {
            Icon(Icons.Outlined.Lock, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.enablePinLock)
          }
        } else if (lockSummary.isLockEnabled && !showPinEditor) {
          Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            StatusBadge(
              label = strings.lockActiveBadge,
              containerColor = RayaColors.StatusSuccessBg,
              contentColor = RayaColors.StatusSuccess,
            )
            if (canUseBiometric) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("ورود با اثر انگشت / بیومتریک", style = MaterialTheme.typography.bodyMedium)
                Switch(
                  checked = enableBio,
                  onCheckedChange = {
                    enableBio = it
                    onUpdateSecurityPrefs(it, lockSummary.autoLockSeconds)
                  },
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
              OutlinedButton(
                onClick = { showPinEditor = true },
                modifier = Modifier.weight(1f),
              ) {
                Text("تغییر رمز")
              }
              OutlinedButton(
                onClick = onDisableLock,
                modifier = Modifier.weight(1f).testTag("disable_pin_lock_button"),
              ) {
                Text("غیرفعال‌سازی")
              }
            }
          }
        }

        if (showPinEditor) {
          Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            OutlinedTextField(
              value = newPin,
              onValueChange = { if (it.all(Char::isDigit) && it.length <= 8) newPin = it },
              label = { Text("رمز عددی جدید (۴ تا ۸ رقم)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("new_pin_setup_input"),
            )
            if (canUseBiometric) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("فعال‌سازی بیومتریک", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = enableBio, onCheckedChange = { enableBio = it })
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
              Button(
                onClick = {
                  onSetupPin(newPin, enableBio, lockSummary.autoLockSeconds)
                  newPin = ""
                  showPinEditor = false
                },
                enabled = newPin.length >= 4,
                modifier = Modifier.weight(1f).testTag("save_pin_setup_button"),
              ) {
                Text("ذخیره رمز")
              }
              TextButton(
                onClick = {
                  newPin = ""
                  showPinEditor = false
                },
                modifier = Modifier.weight(1f),
              ) {
                Text("انصراف")
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) {
        Text("بستن")
      }
    },
  )
}
