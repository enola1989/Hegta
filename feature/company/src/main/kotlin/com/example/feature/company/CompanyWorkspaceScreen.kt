package com.example.feature.company

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.common.PersianFormatters
import com.example.core.designsystem.AppStrings
import com.example.core.designsystem.LocalAppStrings
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaLoadingState
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.designsystem.parseHexColorOrDefault
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanyProfileDetail
import com.example.core.model.CompanyStorageFolder
import com.example.core.model.CompanySummary
import com.example.core.model.DashboardWidgetConfig
import com.example.core.model.Department
import com.example.core.model.LockSettingsSummary
import com.example.core.model.StoredFileMetadata
import com.example.core.storage.ScopedStorageManager
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyWorkspaceScreen(
  viewModel: CompanyWorkspaceViewModel,
  storageManager: ScopedStorageManager,
  lockSummary: LockSettingsSummary,
  onLockNow: () -> Unit,
  onBackToSelector: () -> Unit,
  modifier: Modifier = Modifier,
  projectsContent: @Composable (isWide: Boolean) -> Unit = {},
  peopleAndAssetsContent: @Composable (isWide: Boolean) -> Unit = {},
  docsMeetingsContent: @Composable (isWide: Boolean) -> Unit = {},
  operationsContent: @Composable (isWide: Boolean) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val data by viewModel.workspaceData.collectAsStateWithLifecycle()
  val selectedSection by viewModel.selectedSection.collectAsStateWithLifecycle()
  val activeCompanies by viewModel.activeCompanies.collectAsStateWithLifecycle()
  val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
  val dashboardWidgets by viewModel.dashboardWidgets.collectAsStateWithLifecycle()
  val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  var showSwitchMenu by remember { mutableStateOf(false) }
  var showEditProfileDialog by rememberSaveable { mutableStateOf(false) }
  var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

  BackHandler {
    if (selectedSection != WorkspaceSection.OVERVIEW) {
      viewModel.selectSection(WorkspaceSection.OVERVIEW)
    } else {
      viewModel.exitToSelector()
      onBackToSelector()
    }
  }

  LaunchedEffect(feedback) {
    feedback?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearFeedback()
    }
  }

  val workspace = data
  if (workspace == null) {
    RayaLoadingState("در حال آماده‌سازی محیط اختصاصی شرکت...")
    return
  }

  val companyAccent = parseHexColorOrDefault(workspace.context.brandColorHex)

  val logoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      viewModel.importCompanyLogo(workspace.context.companyId, uri)
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(
            onClick = {
              viewModel.exitToSelector()
              onBackToSelector()
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("workspace_back_to_selector"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت به انتخاب شرکت")
          }
        },
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
          ) {
            val logoRel = workspace.profile?.logoRelativePath
            if (!logoRel.isNullOrBlank()) {
              val logoFile = remember(workspace.context.storageDirName, logoRel) {
                runCatching {
                  storageManager.resolveCompanyFile(workspace.context.storageDirName, logoRel)
                }.getOrNull()
              }
              if (logoFile != null && logoFile.exists()) {
                AsyncImage(
                  model = logoFile,
                  contentDescription = "لوگوی شرکت",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(36.dp)
                    .clip(MaterialTheme.shapes.small),
                )
              }
            } else {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(MaterialTheme.shapes.small)
                  .background(companyAccent.copy(alpha = 0.16f))
                  .border(1.dp, companyAccent, MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = workspace.context.companyName.take(2),
                  style = MaterialTheme.typography.labelLarge,
                  color = companyAccent,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            Column {
              Text(
                text = workspace.context.companyName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = workspaceSectionTitle(selectedSection, strings),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        actions = {
          IconButton(
            onClick = { showLanguageDialog = true },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("workspace_language_button"),
          ) {
            Icon(Icons.Outlined.Language, contentDescription = strings.languageLabel)
          }
          Box {
            OutlinedButton(
              onClick = { showSwitchMenu = true },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("switch_company_button"),
            ) {
              Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.switchCompany)
            }
            DropdownMenu(
              expanded = showSwitchMenu,
              onDismissRequest = { showSwitchMenu = false },
            ) {
              activeCompanies.filter { it.isActive }.forEach { item ->
                DropdownMenuItem(
                  text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = item.name,
                        fontWeight = if (item.id == workspace.context.companyId) FontWeight.Bold else FontWeight.Normal,
                      )
                    }
                  },
                  onClick = {
                    showSwitchMenu = false
                    if (item.id != workspace.context.companyId) {
                      viewModel.switchCompany(item.id)
                    }
                  },
                )
              }
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text(strings.viewAllCompanies) },
                onClick = {
                  showSwitchMenu = false
                  viewModel.exitToSelector()
                  onBackToSelector()
                },
              )
            }
          }
          if (lockSummary.isLockEnabled) {
            IconButton(
              onClick = onLockNow,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("workspace_lock_button"),
            ) {
              Icon(Icons.Outlined.Lock, contentDescription = strings.lockAppAction)
            }
          }
        },
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      val isTabletLandscape = maxWidth >= 840.dp
      if (isTabletLandscape) {
        Row(modifier = Modifier.fillMaxSize()) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
              .fillMaxHeight()
              .verticalScroll(rememberScrollState()),
          ) {
            Spacer(Modifier.height(RayaSpacing.sm))
            WorkspaceSection.entries.forEach { section ->
              val sectionLabel = workspaceSectionTitle(section, strings)
              NavigationRailItem(
                selected = selectedSection == section,
                onClick = { viewModel.selectSection(section) },
                icon = { Icon(sectionIcon(section), contentDescription = sectionLabel) },
                label = { Text(sectionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("rail_${section.name}"),
              )
            }
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .padding(RayaSpacing.md),
          ) {
            WorkspaceContent(
              section = selectedSection,
              workspace = workspace,
              isWide = true,
              widgets = dashboardWidgets,
              onEditProfile = { showEditProfileDialog = true },
              onPickLogo = {
                logoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              viewModel = viewModel,
              projectsContent = projectsContent,
              peopleAndAssetsContent = peopleAndAssetsContent,
              docsMeetingsContent = docsMeetingsContent,
              operationsContent = operationsContent,
            )
          }
        }
      } else {
        Column(modifier = Modifier.fillMaxSize()) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(horizontal = RayaSpacing.md, vertical = RayaSpacing.sm),
          ) {
            WorkspaceContent(
              section = selectedSection,
              workspace = workspace,
              isWide = false,
              widgets = dashboardWidgets,
              onEditProfile = { showEditProfileDialog = true },
              onPickLogo = {
                logoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              viewModel = viewModel,
              projectsContent = projectsContent,
              peopleAndAssetsContent = peopleAndAssetsContent,
              docsMeetingsContent = docsMeetingsContent,
              operationsContent = operationsContent,
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = RayaSpacing.sm, vertical = RayaSpacing.xs),
              horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              WorkspaceSection.entries.forEach { section ->
                val sectionLabel = workspaceSectionTitle(section, strings)
                FilterChip(
                  selected = selectedSection == section,
                  onClick = { viewModel.selectSection(section) },
                  leadingIcon = {
                    Icon(sectionIcon(section), contentDescription = null, modifier = Modifier.size(18.dp))
                  },
                  label = { Text(sectionLabel, maxLines = 1) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("nav_${section.name}"),
                )
              }
            }
          }
        }
      }
    }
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

  if (showEditProfileDialog) {
    val profile = workspace.profile
    val summaryMatch = activeCompanies.firstOrNull { it.id == workspace.context.companyId }
    val initialSummary = summaryMatch ?: profile?.toSummary(workspace.context.storageDirName)
    if (initialSummary != null) {
      CompanyEditorDialog(
        initial = initialSummary,
        isSaving = false,
        onDismiss = { showEditProfileDialog = false },
        onSave = { input ->
          viewModel.updateCompanyProfile(input)
          showEditProfileDialog = false
        },
      )
    }
  }
}

private fun workspaceSectionTitle(section: WorkspaceSection, strings: AppStrings): String = when (section) {
  WorkspaceSection.OVERVIEW -> strings.sectionOverview
  WorkspaceSection.PROJECTS -> strings.sectionProjects
  WorkspaceSection.RESOURCES -> strings.sectionResources
  WorkspaceSection.DOCS_MEETINGS -> strings.sectionDocsMeetings
  WorkspaceSection.OPERATIONS -> strings.sectionOperations
  WorkspaceSection.DEPARTMENTS -> strings.sectionDepartments
  WorkspaceSection.FILES -> strings.sectionFiles
  WorkspaceSection.CALENDAR_SETTINGS -> strings.sectionCalendarSettings
}

private fun sectionIcon(section: WorkspaceSection) = when (section) {
  WorkspaceSection.OVERVIEW -> Icons.Outlined.Dashboard
  WorkspaceSection.PROJECTS -> Icons.Outlined.FolderSpecial
  WorkspaceSection.RESOURCES -> Icons.Outlined.Badge
  WorkspaceSection.DOCS_MEETINGS -> Icons.Outlined.Description
  WorkspaceSection.OPERATIONS -> Icons.Outlined.Assessment
  WorkspaceSection.DEPARTMENTS -> Icons.Outlined.AccountTree
  WorkspaceSection.FILES -> Icons.Outlined.FolderOpen
  WorkspaceSection.CALENDAR_SETTINGS -> Icons.Outlined.CalendarMonth
}

@Composable
private fun WorkspaceContent(
  section: WorkspaceSection,
  workspace: CompanyWorkspaceData,
  isWide: Boolean,
  widgets: List<DashboardWidgetConfig>,
  onEditProfile: () -> Unit,
  onPickLogo: () -> Unit,
  viewModel: CompanyWorkspaceViewModel,
  projectsContent: @Composable (isWide: Boolean) -> Unit,
  peopleAndAssetsContent: @Composable (isWide: Boolean) -> Unit,
  docsMeetingsContent: @Composable (isWide: Boolean) -> Unit,
  operationsContent: @Composable (isWide: Boolean) -> Unit,
) {
  when (section) {
    WorkspaceSection.OVERVIEW -> OverviewTab(
      workspace = workspace,
      isWide = isWide,
      widgets = widgets,
      onEditProfile = onEditProfile,
      onPickLogo = onPickLogo,
      onSelectSection = viewModel::selectSection,
      onSaveWidgets = viewModel::saveDashboardWidgets,
      onResetWidgets = viewModel::resetDashboardWidgets,
    )
    WorkspaceSection.PROJECTS -> projectsContent(isWide)
    WorkspaceSection.RESOURCES -> peopleAndAssetsContent(isWide)
    WorkspaceSection.DOCS_MEETINGS -> docsMeetingsContent(isWide)
    WorkspaceSection.OPERATIONS -> operationsContent(isWide)
    WorkspaceSection.DEPARTMENTS -> DepartmentsTab(
      workspace = workspace,
      onSaveDepartment = { id, parentId, name, code, manager, desc, done ->
        viewModel.saveDepartment(workspace.context.companyId, id, parentId, name, code, manager, desc, done)
      },
      onDeleteDepartment = { deptId ->
        viewModel.deleteDepartment(workspace.context.companyId, deptId)
      },
    )
    WorkspaceSection.FILES -> FilesTab(
      workspace = workspace,
      onImportFile = { uri, folder, category ->
        viewModel.importFile(workspace.context.companyId, uri, folder, category)
      },
      onExportFile = { file, targetUri ->
        viewModel.exportFile(workspace.context.companyId, file, targetUri)
      },
      onDeleteFile = { file ->
        viewModel.deleteFile(workspace.context.companyId, file)
      },
    )
    WorkspaceSection.CALENDAR_SETTINGS -> CalendarAndSettingsTab(
      workspace = workspace,
      onSetCalendarSystem = { sys -> viewModel.setCalendarSystem(workspace.context.companyId, sys) },
      onToggleWorkDay = { day, working -> viewModel.toggleWorkingDay(workspace.context.companyId, day, working) },
      onAddHoliday = { calId, iso, title -> viewModel.addHoliday(workspace.context.companyId, calId, iso, title) },
      onDeleteHoliday = { holId -> viewModel.deleteHoliday(workspace.context.companyId, holId) },
    )
  }
}

/* OverviewTab moved to DashboardOverviewTab.kt */

@Composable
internal fun ProfileInfoRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
  ) {
    Text(
      text = "$label:",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(130.dp),
    )
    Text(
      text = formatAppDigits(value),
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun DepartmentsTab(
  workspace: CompanyWorkspaceData,
  onSaveDepartment: (
    id: String?,
    parentId: String?,
    name: String,
    code: String,
    manager: String,
    desc: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteDepartment: (String) -> Unit,
) {
  var showDialog by rememberSaveable { mutableStateOf(false) }
  var editingDept by remember { mutableStateOf<Department?>(null) }

  Box(modifier = Modifier.fillMaxSize()) {
    if (workspace.departments.isEmpty()) {
      RayaEmptyState(
        title = "واحد سازمانی ثبت نشده است",
        description = "واحدهای سازمانی شرکت (مانند فنی، اجرایی، پشتیبانی) را برای ساختاردهی پروژه‌ها و افراد ثبت کنید.",
        icon = Icons.Outlined.AccountTree,
        actionLabel = "افزودن واحد سازمانی",
        onAction = { showDialog = true },
        actionTestTag = "empty_add_department_button",
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        contentPadding = PaddingValues(bottom = 84.dp),
      ) {
        items(workspace.departments, key = { it.id }) { dept ->
          val parentName = workspace.departments.firstOrNull { it.id == dept.parentDepartmentId }?.name
          RayaCard(modifier = Modifier.testTag("department_card_${dept.code}")) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(RayaSpacing.md),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
                ) {
                  Text(dept.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  StatusBadge(
                    label = formatAppDigits(PersianFormatters.isolateLtr(dept.code)),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                  )
                }
                if (!parentName.isNullOrBlank()) {
                  Text(
                    "زیرمجموعه: $parentName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (dept.managerName.isNotBlank()) {
                  Text(
                    "مسئول واحد: ${dept.managerName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (dept.description.isNotBlank()) {
                  Text(dept.description, style = MaterialTheme.typography.bodySmall)
                }
              }
              IconButton(
                onClick = { editingDept = dept },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.Edit, contentDescription = "ویرایش واحد")
              }
              IconButton(
                onClick = { onDeleteDepartment(dept.id) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف واحد", tint = RayaColors.StatusDanger)
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showDialog = true },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(RayaSpacing.md)
        .testTag("add_department_fab"),
    ) {
      Icon(Icons.Outlined.Add, contentDescription = "افزودن واحد سازمانی")
    }
  }

  if (showDialog || editingDept != null) {
    var name by rememberSaveable(editingDept?.id) { mutableStateOf(editingDept?.name.orEmpty()) }
    var code by rememberSaveable(editingDept?.id) { mutableStateOf(editingDept?.code.orEmpty()) }
    var manager by rememberSaveable(editingDept?.id) { mutableStateOf(editingDept?.managerName.orEmpty()) }
    var desc by rememberSaveable(editingDept?.id) { mutableStateOf(editingDept?.description.orEmpty()) }
    var parentId by rememberSaveable(editingDept?.id) { mutableStateOf(editingDept?.parentDepartmentId) }

    AlertDialog(
      onDismissRequest = {
        showDialog = false
        editingDept = null
      },
      title = { Text(if (editingDept == null) "افزودن واحد سازمانی" else "ویرایش واحد سازمانی") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm)) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("نام واحد *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dept_name_input"),
          )
          OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            label = { Text("کد واحد *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dept_code_input"),
          )
          OutlinedTextField(
            value = manager,
            onValueChange = { manager = it },
            label = { Text("نام مسئول واحد") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = desc,
            onValueChange = { desc = it },
            label = { Text("توضیحات") },
            modifier = Modifier.fillMaxWidth(),
          )
          val candidates = workspace.departments.filter { it.id != editingDept?.id }
          if (candidates.isNotEmpty()) {
            Text("واحد بالادستی (اختیاری)", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
              FilterChip(
                selected = parentId == null,
                onClick = { parentId = null },
                label = { Text("بدون والد") },
              )
              candidates.take(3).forEach { cand ->
                FilterChip(
                  selected = parentId == cand.id,
                  onClick = { parentId = cand.id },
                  label = { Text(cand.name) },
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveDepartment(editingDept?.id, parentId, name, code, manager, desc) {
              showDialog = false
              editingDept = null
            }
          },
          enabled = name.isNotBlank() && code.isNotBlank(),
          modifier = Modifier.testTag("save_department_button"),
        ) {
          Text("ذخیره")
        }
      },
      dismissButton = {
        TextButton(onClick = {
          showDialog = false
          editingDept = null
        }) {
          Text("انصراف")
        }
      },
    )
  }
}

@Composable
private fun FilesTab(
  workspace: CompanyWorkspaceData,
  onImportFile: (android.net.Uri, CompanyStorageFolder, String) -> Unit,
  onExportFile: (StoredFileMetadata, android.net.Uri) -> Unit,
  onDeleteFile: (StoredFileMetadata) -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  val calendarSys = workspace.calendar?.calendarSystem ?: workspace.context.defaultCalendar
  var pendingExportFile by remember { mutableStateOf<StoredFileMetadata?>(null) }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      onImportFile(uri, CompanyStorageFolder.FILES, "فایل شرکت")
    }
  }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("*/*"),
  ) { uri ->
    val target = pendingExportFile
    if (uri != null && target != null) {
      onExportFile(target, uri)
    }
    pendingExportFile = null
  }

  Box(modifier = Modifier.fillMaxSize()) {
    if (workspace.files.isEmpty()) {
      RayaEmptyState(
        title = "مخزن فایل شرکت خالی است",
        description = "فایل‌های واردشده از طریق Storage Access Framework با هش SHA-256 در پوشه ایزوله این شرکت ذخیره می‌شوند.",
        icon = Icons.Outlined.FolderOpen,
        actionLabel = "وارد کردن فایل (SAF)",
        onAction = { importLauncher.launch(arrayOf("*/*")) },
        actionTestTag = "empty_import_file_button",
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        contentPadding = PaddingValues(bottom = 84.dp),
      ) {
        items(workspace.files, key = { it.id }) { file ->
          RayaCard {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(RayaSpacing.md),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(file.originalName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  "${PersianFormatters.formatFileSize(file.sizeBytes, numeralMode)} • ${PersianFormatters.isolateLtr(file.mimeType)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  "مسیر نسبی: ${PersianFormatters.isolateLtr(file.relativePath)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  "SHA-256: ${PersianFormatters.isolateLtr(file.sha256Hash.take(16))}… • ${
                    JalaliCalendarConverter.formatEpochDateTime(file.createdAtMs, calendarSys, numeralMode = numeralMode)
                  }",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  pendingExportFile = file
                  exportLauncher.launch(file.originalName)
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.Download, contentDescription = "خروجی فایل")
              }
              IconButton(
                onClick = { onDeleteFile(file) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف فایل", tint = RayaColors.StatusDanger)
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { importLauncher.launch(arrayOf("*/*")) },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(RayaSpacing.md)
        .testTag("import_company_file_fab"),
    ) {
      Icon(Icons.Outlined.UploadFile, contentDescription = "وارد کردن فایل")
    }
  }
}

@Composable
private fun CalendarAndSettingsTab(
  workspace: CompanyWorkspaceData,
  onSetCalendarSystem: (CalendarSystemType) -> Unit,
  onToggleWorkDay: (com.example.core.model.WorkScheduleDay, Boolean) -> Unit,
  onAddHoliday: (calendarId: String, isoDate: String, title: String) -> Unit,
  onDeleteHoliday: (String) -> Unit,
) {
  val calendar = workspace.calendar
  val numeralMode = LocalNumeralMode.current
  var showHolidayDialog by rememberSaveable { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.md),
  ) {
    if (calendar != null) {
      RayaCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        ) {
          Text("سیستم تقویم اختصاصی شرکت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "تاریخ امروز: ${
              JalaliCalendarConverter.formatIsoDate(
                LocalDate.now().toString(),
                calendar.calendarSystem,
                numeralMode,
              )
            }",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            FilterChip(
              selected = calendar.calendarSystem == CalendarSystemType.JALALI,
              onClick = { onSetCalendarSystem(CalendarSystemType.JALALI) },
              label = { Text("شمسی (Jalali)") },
              modifier = Modifier.testTag("cal_jalali_chip"),
            )
            FilterChip(
              selected = calendar.calendarSystem == CalendarSystemType.GREGORIAN,
              onClick = { onSetCalendarSystem(CalendarSystemType.GREGORIAN) },
              label = { Text("میلادی (Gregorian)") },
              modifier = Modifier.testTag("cal_gregorian_chip"),
            )
          }
        }
      }

      RayaCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          Text("روزها و ساعات کاری هفته", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          HorizontalDivider()
          workspace.workSchedules.forEach { day ->
            val startStr = String.format("%02d:%02d", day.startMinuteOfDay / 60, day.startMinuteOfDay % 60)
            val endStr = String.format("%02d:%02d", day.endMinuteOfDay / 60, day.endMinuteOfDay % 60)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  JalaliCalendarConverter.persianWeekDayName(day.dayOfWeek),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  if (day.isWorkingDay) formatAppDigits("ساعات کاری: $startStr تا $endStr") else "تعطیل هفتگی",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = day.isWorkingDay,
                onCheckedChange = { onToggleWorkDay(day, it) },
              )
            }
          }
        }
      }

      RayaCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("تعطیلات اختصاصی شرکت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(
              onClick = { showHolidayDialog = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("add_holiday_button"),
            ) {
              Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("افزودن تعطیلی")
            }
          }
          HorizontalDivider()
          if (workspace.holidays.isEmpty()) {
            Text("تعطیلی اختصاصی برای این شرکت ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
          } else {
            workspace.holidays.forEach { holiday ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(holiday.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                  Text(
                    JalaliCalendarConverter.formatIsoDate(holiday.holidayDateIso, calendar.calendarSystem, numeralMode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { onDeleteHoliday(holiday.id) },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف تعطیلی", tint = RayaColors.StatusDanger)
                }
              }
            }
          }
        }
      }

      if (showHolidayDialog) {
        var title by rememberSaveable { mutableStateOf("") }
        var isoDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
        AlertDialog(
          onDismissRequest = { showHolidayDialog = false },
          title = { Text("ثبت تعطیلی اختصاصی شرکت") },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm)) {
              OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان تعطیلی *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("holiday_title_input"),
              )
              OutlinedTextField(
                value = isoDate,
                onValueChange = { isoDate = it },
                label = { Text("تاریخ میلادی (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              val preview = runCatching {
                JalaliCalendarConverter.formatIsoDate(isoDate, CalendarSystemType.JALALI, numeralMode)
              }.getOrNull()
              if (preview != null) {
                Text(
                  "معادل شمسی: $preview",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          },
          confirmButton = {
            Button(
              onClick = {
                val valid = runCatching { LocalDate.parse(isoDate) }.isSuccess
                if (valid && title.isNotBlank()) {
                  onAddHoliday(calendar.id, isoDate, title)
                  showHolidayDialog = false
                }
              },
              enabled = title.isNotBlank() && runCatching { LocalDate.parse(isoDate) }.isSuccess,
              modifier = Modifier.testTag("save_holiday_button"),
            ) {
              Text("ثبت")
            }
          },
          dismissButton = {
            TextButton(onClick = { showHolidayDialog = false }) { Text("انصراف") }
          },
        )
      }
    }
  }
}

private fun CompanyProfileDetail.toSummary(storageDirName: String): CompanySummary = CompanySummary(
  id = companyUuid,
  name = name,
  internalCode = internalCode,
  industry = industry,
  description = description,
  managerName = managerName,
  phone = phone,
  email = email,
  address = address,
  foundedDateIso = foundedDateIso,
  logoRelativePath = logoRelativePath,
  badgeRelativePath = badgeRelativePath,
  brandColorHex = brandColorHex,
  isActive = true,
  defaultCalendar = defaultCalendar,
  storageDirName = storageDirName,
  createdAtMs = createdAtMs,
  updatedAtMs = updatedAtMs,
)
