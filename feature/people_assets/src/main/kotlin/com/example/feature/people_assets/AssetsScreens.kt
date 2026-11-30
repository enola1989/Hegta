package com.example.feature.people_assets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.common.PersianFormatters
import com.example.core.designsystem.AdaptiveTwoPaneLayout
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.MetricTile
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaSearchField
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.AssetDetailBundle
import com.example.core.model.AssetItem
import com.example.core.model.AssetStatus
import com.example.core.model.MaintenanceStatus
import com.example.core.model.StoredFileMetadata
import com.example.core.storage.ScopedStorageManager
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssetsManagementPane(
  workspace: ResourcesWorkspaceState,
  selectedAssetId: String?,
  selectedAssetDetail: AssetDetailBundle?,
  searchQuery: String,
  statusFilter: AssetStatus?,
  storageManager: ScopedStorageManager,
  isWide: Boolean,
  viewModel: PeopleAndAssetsViewModel,
) {
  val companyId = workspace.context.companyId
  var showAssetEditor by rememberSaveable { mutableStateOf(false) }
  var editingAsset by remember { mutableStateOf<AssetItem?>(null) }

  val alertThresholdIso = remember { LocalDate.now().plusDays(14).toString() }
  val serviceDueAssets = remember(workspace.assets, alertThresholdIso) {
    workspace.assets.filter { asset ->
      asset.status != AssetStatus.SCRAPPED &&
        !asset.nextServiceDateIso.isNullOrBlank() &&
        asset.nextServiceDateIso!! <= alertThresholdIso
    }
  }

  val filteredAssets = remember(workspace.assets, searchQuery, statusFilter) {
    val q = searchQuery.trim().lowercase()
    workspace.assets.filter { a ->
      val matchesStatus = statusFilter == null || a.status == statusFilter
      val matchesQuery = q.isEmpty() ||
        a.name.lowercase().contains(q) ||
        a.assetCode.lowercase().contains(q) ||
        a.serialNumber.lowercase().contains(q) ||
        a.categoryName.lowercase().contains(q) ||
        a.custodianLabel.lowercase().contains(q) ||
        a.location.lowercase().contains(q)
      matchesStatus && matchesQuery
    }
  }

  AdaptiveTwoPaneLayout(
    showDetailOnCompact = !isWide && selectedAssetId != null && selectedAssetDetail != null,
    listPane = {
      Box(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        ) {
          val inUseCount = workspace.assets.count { it.status == AssetStatus.IN_USE }
          val maintCount = workspace.assets.count { it.status == AssetStatus.UNDER_MAINTENANCE }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            MetricTile("کل تجهیزات", workspace.assets.size.toString(), Icons.Outlined.Inventory2, modifier = Modifier.weight(1f))
            MetricTile("در حال استفاده", inUseCount.toString(), Icons.Outlined.PrecisionManufacturing, RayaColors.StatusInfo, modifier = Modifier.weight(1f))
            MetricTile("در تعمیر", maintCount.toString(), Icons.Outlined.Build, if (maintCount > 0) RayaColors.StatusWarning else RayaColors.StatusNeutral, modifier = Modifier.weight(1f))
          }

          if (serviceDueAssets.isNotEmpty()) {
            RayaCard(accentColor = RayaColors.StatusWarning, modifier = Modifier.testTag("service_due_banner")) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(RayaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              ) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = RayaColors.StatusWarning)
                Text(
                  text = formatAppDigits("هشدار سرویس دوره‌ای: ${serviceDueAssets.size} تجهیز در آستانه یا موعد سرویس است (${serviceDueAssets.take(2).joinToString("، ") { it.name }})"),
                  style = MaterialTheme.typography.bodySmall,
                  color = RayaColors.StatusWarning,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          RayaSearchField(
            query = searchQuery,
            onQueryChange = viewModel::updateAssetSearch,
            placeholder = "جست‌وجوی نام، کد دارایی، سریال، دسته‌بندی یا مسئول...",
            testTag = "assets_search_field",
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = statusFilter == null,
              onClick = { viewModel.setAssetStatusFilter(null) },
              label = { Text("همه (${formatAppDigits(workspace.assets.size.toString())})") },
            )
            AssetStatus.entries.forEach { st ->
              FilterChip(
                selected = statusFilter == st,
                onClick = { viewModel.setAssetStatusFilter(st) },
                label = { Text(st.persianLabel) },
                modifier = Modifier.testTag("asset_status_filter_${st.name}"),
              )
            }
          }

          if (filteredAssets.isEmpty()) {
            RayaEmptyState(
              title = if (workspace.assets.isEmpty()) "هنوز تجهیزی ثبت نشده است" else "تجهیزی با این فیلتر یافت نشد",
              description = "دارایی‌ها، ابزار دقیق، ماشین‌آلات و تجهیزات فنی شرکت را همراه با وضعیت، تحویل به پروژه/شخص و سوابق تعمیر مدیریت کنید.",
              icon = Icons.Outlined.PrecisionManufacturing,
              actionLabel = if (workspace.assets.isEmpty()) "ثبت اولین تجهیز" else null,
              onAction = if (workspace.assets.isEmpty()) {
                {
                  editingAsset = null
                  showAssetEditor = true
                }
              } else {
                null
              },
              actionTestTag = "empty_add_asset_button",
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              contentPadding = PaddingValues(bottom = 84.dp),
            ) {
              items(filteredAssets, key = { it.id }) { asset ->
                val isSelected = asset.id == selectedAssetId
                val (stBg, stFg) = assetStatusColors(asset.status)
                RayaCard(
                  onClick = { viewModel.selectAsset(asset.id) },
                  accentColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_card_${asset.assetCode}"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(RayaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
                  ) {
                    AssetThumbnail(
                      asset = asset,
                      storageDirName = workspace.context.storageDirName,
                      storageManager = storageManager,
                      sizeDp = 46,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = asset.name,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f),
                        )
                        StatusBadge(asset.status.persianLabel, stBg, stFg)
                      }
                      Text(
                        text = formatAppDigits(
                          listOfNotNull(
                            PersianFormatters.isolateLtr(asset.assetCode),
                            asset.categoryName.takeIf { it.isNotBlank() },
                            asset.location.takeIf { it.isNotBlank() },
                          ).joinToString(" • "),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      val assignmentLine = listOfNotNull(
                        asset.assignedProjectName.takeIf { it.isNotBlank() }?.let { "پروژه: $it" },
                        asset.custodianLabel.takeIf { it.isNotBlank() }?.let { "مسئول: $it" },
                      ).joinToString(" • ")
                      if (assignmentLine.isNotBlank()) {
                        Text(
                          text = assignmentLine,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.primary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        FloatingActionButton(
          onClick = {
            editingAsset = null
            showAssetEditor = true
          },
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(RayaSpacing.md)
            .testTag("add_asset_fab"),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = "ثبت تجهیز")
        }
      }
    },
    detailPane = {
      val detail = selectedAssetDetail
      if (detail == null) {
        RayaEmptyState(
          title = "تجهیزی انتخاب نشده است",
          description = "از فهرست کنار یک تجهیز را انتخاب کنید تا مشخصات فنی، وضعیت تخصیص به پروژه‌ها، تاریخچه تعمیرات، سرویس دوره‌ای و فایل‌های فنی آن نمایش داده شود.",
          icon = Icons.Outlined.PrecisionManufacturing,
        )
      } else {
        AssetDetailPane(
          bundle = detail,
          workspace = workspace,
          storageManager = storageManager,
          showBackButton = !isWide,
          onBack = { viewModel.selectAsset(null) },
          onEdit = {
            editingAsset = detail.asset
            showAssetEditor = true
          },
          onDelete = { viewModel.deleteAsset(companyId, detail.asset.id) },
          onPickPhoto = { uri -> viewModel.importAssetPhoto(companyId, detail.asset.id, uri) },
          onAssign = { input -> viewModel.assignAsset(companyId, input) },
          onReturn = {
            viewModel.returnAsset(
              companyId = companyId,
              assetId = detail.asset.id,
              returnedDateIso = LocalDate.now().toString(),
              notes = "بازگشت ثبت‌شده از کارت تجهیز",
            )
          },
          onSaveMaintenance = { input -> viewModel.saveMaintenanceRecord(companyId, input) },
          onImportTechnicalFile = { uri -> viewModel.importAssetTechnicalFile(companyId, detail.asset.id, uri) },
          onExportFile = { file, uri -> viewModel.exportAttachedFile(companyId, file, uri) },
          onDeleteFile = { file -> viewModel.deleteAttachedFile(companyId, file) },
        )
      }
    },
  )

  if (showAssetEditor) {
    AssetEditorDialog(
      initial = editingAsset,
      categories = workspace.assetCategories,
      people = workspace.people,
      calendarSystem = workspace.calendarSystem,
      onDismiss = { showAssetEditor = false },
      onSave = { input ->
        viewModel.saveAsset(companyId, input)
        showAssetEditor = false
      },
    )
  }
}

@Composable
private fun AssetDetailPane(
  bundle: AssetDetailBundle,
  workspace: ResourcesWorkspaceState,
  storageManager: ScopedStorageManager,
  showBackButton: Boolean,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onPickPhoto: (android.net.Uri) -> Unit,
  onAssign: (com.example.core.database.AssignAssetInput) -> Unit,
  onReturn: () -> Unit,
  onSaveMaintenance: (com.example.core.database.SaveMaintenanceInput) -> Unit,
  onImportTechnicalFile: (android.net.Uri) -> Unit,
  onExportFile: (StoredFileMetadata, android.net.Uri) -> Unit,
  onDeleteFile: (StoredFileMetadata) -> Unit,
) {
  val asset = bundle.asset
  val numeralMode = LocalNumeralMode.current
  val calendarSystem = workspace.calendarSystem
  val (stBg, stFg) = assetStatusColors(asset.status)

  var showAssignDialog by rememberSaveable { mutableStateOf(false) }
  var showMaintenanceDialog by rememberSaveable { mutableStateOf(false) }
  var pendingExportFile by remember { mutableStateOf<StoredFileMetadata?>(null) }

  val photoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) onPickPhoto(uri)
  }

  val importTechLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) onImportTechnicalFile(uri)
  }

  val exportFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("*/*"),
  ) { uri ->
    val target = pendingExportFile
    if (uri != null && target != null) {
      onExportFile(target, uri)
    }
    pendingExportFile = null
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
  ) {
    // 1. Header & Quick Assignment/Maintenance Actions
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
            modifier = Modifier.weight(1f),
          ) {
            if (showBackButton) {
              IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت")
              }
            }
            AssetThumbnail(
              asset = asset,
              storageDirName = workspace.context.storageDirName,
              storageManager = storageManager,
              sizeDp = 56,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(asset.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = formatAppDigits(
                  listOfNotNull(
                    PersianFormatters.isolateLtr(asset.assetCode),
                    asset.categoryName.takeIf { it.isNotBlank() },
                  ).joinToString(" • "),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              StatusBadge(asset.status.persianLabel, stBg, stFg)
            }
          }
          Row {
            IconButton(
              onClick = {
                photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Outlined.PhotoCamera, contentDescription = "تصویر تجهیز")
            }
            IconButton(
              onClick = onEdit,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_asset_button"),
            ) {
              Icon(Icons.Outlined.Edit, contentDescription = "ویرایش تجهیز")
            }
            IconButton(
              onClick = onDelete,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_asset_button"),
            ) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف تجهیز", tint = RayaColors.StatusDanger)
            }
          }
        }

        HorizontalDivider()
        if (asset.serialNumber.isNotBlank()) Text("شماره سریال: ${PersianFormatters.isolateLtr(asset.serialNumber)}", style = MaterialTheme.typography.bodySmall)
        if (asset.brand.isNotBlank() || asset.model.isNotBlank()) {
          Text("برند / مدل: ${listOf(asset.brand, asset.model).filter { it.isNotBlank() }.joinToString(" — ")}", style = MaterialTheme.typography.bodySmall)
        }
        if (asset.technicalSpecs.isNotBlank()) Text("مشخصات فنی: ${asset.technicalSpecs}", style = MaterialTheme.typography.bodySmall)
        if (asset.location.isNotBlank()) Text("محل استقرار: ${asset.location}", style = MaterialTheme.typography.bodySmall)
        if (asset.custodianLabel.isNotBlank()) Text("مسئول تجهیز: ${asset.custodianLabel}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        if (asset.assignedProjectName.isNotBlank() || asset.assignedTaskTitle.isNotBlank()) {
          Text(
            text = "تخصیص فعلی: ${listOf(asset.assignedProjectName, asset.assignedTaskTitle).filter { it.isNotBlank() }.joinToString(" ← ")}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        if (asset.warrantyInfo.isNotBlank() || !asset.warrantyExpiryIso.isNullOrBlank()) {
          val exp = asset.warrantyExpiryIso?.let { JalaliCalendarConverter.formatIsoDate(it, calendarSystem, numeralMode, false) }
          Text(
            text = formatAppDigits("گارانتی: ${listOfNotNull(asset.warrantyInfo.takeIf { it.isNotBlank() }, exp?.let { "تا $it" }).joinToString(" • ")}"),
            style = MaterialTheme.typography.bodySmall,
          )
        }
        val serviceSummary = listOfNotNull(
          asset.lastServiceDateIso?.let { "آخرین سرویس: ${JalaliCalendarConverter.formatIsoDate(it, calendarSystem, numeralMode, false)}" },
          asset.nextServiceDateIso?.let { "سرویس بعدی: ${JalaliCalendarConverter.formatIsoDate(it, calendarSystem, numeralMode, false)}" },
          asset.serviceIntervalDays?.let { "دوره: $it روز" },
        ).joinToString(" • ")
        if (serviceSummary.isNotBlank()) {
          Text(
            text = formatAppDigits(serviceSummary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (asset.notes.isNotBlank()) Text("یادداشت: ${asset.notes}", style = MaterialTheme.typography.bodySmall)

        HorizontalDivider()
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          Button(
            onClick = { showAssignDialog = true },
            enabled = asset.status != AssetStatus.SCRAPPED,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("assign_asset_button"),
          ) {
            Icon(Icons.Outlined.AssignmentInd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("تخصیص به پروژه/شخص")
          }
          if (asset.status == AssetStatus.IN_USE || asset.assignedProjectId != null) {
            OutlinedButton(
              onClick = onReturn,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("return_asset_button"),
            ) {
              Icon(Icons.Outlined.AssignmentReturn, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("ثبت بازگشت")
            }
          }
        }
      }
    }

    // 2. Assignment History Card
    RayaCard {
      Column(
        modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.AssignmentInd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(6.dp))
          Text(formatAppDigits("سوابق تحویل و تخصیص (${bundle.assignments.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider()
        if (bundle.assignments.isEmpty()) {
          Text("سابقه تحویل یا تخصیصی ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.assignments.forEach { a ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(RayaSpacing.xs), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = listOf(a.projectName, a.taskTitle, a.personLabel).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "تحویل ثبت‌شده" },
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = formatAppDigits(
                    "تاریخ تحویل: ${JalaliCalendarConverter.formatIsoDate(a.assignedDateIso, calendarSystem, numeralMode, false)}" +
                      (a.returnedDateIso?.let { " • بازگشت: ${JalaliCalendarConverter.formatIsoDate(it, calendarSystem, numeralMode, false)}" } ?: " • در اختیار"),
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (a.conditionNotes.isNotBlank()) Text(a.conditionNotes, style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }
    }

    // 3. Maintenance, Breakdown & Preventive Service Card
    RayaCard {
      Column(
        modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Handyman, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(formatAppDigits("خرابی، تعمیرات و سرویس دوره‌ای (${bundle.maintenanceRecords.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = { showMaintenanceDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_maintenance_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("ثبت تعمیر/سرویس")
          }
        }
        HorizontalDivider()
        if (bundle.maintenanceRecords.isEmpty()) {
          Text("سابقه خرابی یا سرویس فنی ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.maintenanceRecords.forEach { rec ->
            val (mBg, mFg) = maintenanceStatusColors(rec.maintenanceStatus)
            RayaCard(accentColor = mFg) {
              Column(modifier = Modifier.fillMaxWidth().padding(RayaSpacing.sm), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(rec.recordType.persianLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  StatusBadge(rec.maintenanceStatus.persianLabel, mBg, mFg)
                }
                Text(rec.issueDescription, style = MaterialTheme.typography.bodyMedium)
                Text(
                  text = formatAppDigits(
                    "تاریخ: ${JalaliCalendarConverter.formatIsoDate(rec.reportedDateIso, calendarSystem, numeralMode, false)}" +
                      (rec.handlerLabel.takeIf { it.isNotBlank() }?.let { " • مسئول رسیدگی: $it" } ?: ""),
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (rec.actionsTaken.isNotBlank()) Text("اقدامات انجام‌شده: ${rec.actionsTaken}", style = MaterialTheme.typography.bodySmall)
                if (rec.replacedParts.isNotBlank()) Text("قطعات تعویضی: ${rec.replacedParts}", style = MaterialTheme.typography.bodySmall)
                if (rec.nonFinancialCostNote.isNotBlank()) Text("یادداشت هزینه/قطعه (غیرمالی): ${rec.nonFinancialCostNote}", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }
    }

    // 4. Asset History Timeline
    RayaCard {
      Column(
        modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(6.dp))
          Text(formatAppDigits("تاریخچه کامل تجهیز (${bundle.historyEntries.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider()
        if (bundle.historyEntries.isEmpty()) {
          Text("رویدادی ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.historyEntries.forEach { entry ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Column(modifier = Modifier.weight(1f)) {
                Text(entry.eventTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                if (entry.details.isNotBlank()) Text(entry.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(
                text = JalaliCalendarConverter.formatIsoDate(entry.eventDateIso, calendarSystem, numeralMode, false),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // 5. Technical Files Card (SAF)
    RayaCard {
      Column(
        modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(formatAppDigits("مستندات و فایل‌های فنی (${bundle.technicalFiles.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { importTechLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("import_asset_file_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("پیوست فایل فنی")
          }
        }
        HorizontalDivider()
        if (bundle.technicalFiles.isEmpty()) {
          Text("فایل فنی یا کاتالوگی پیوست نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.technicalFiles.forEach { file ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(file.originalName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                  PersianFormatters.formatFileSize(file.sizeBytes, numeralMode),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row {
                IconButton(
                  onClick = {
                    pendingExportFile = file
                    exportFileLauncher.launch(file.originalName)
                  },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Outlined.Download, contentDescription = "ذخیره خروجی")
                }
                IconButton(onClick = { onDeleteFile(file) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف پیوست", tint = RayaColors.StatusDanger)
                }
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(RayaSpacing.lg))
  }

  if (showAssignDialog) {
    AssignAssetDialog(
      assetId = asset.id,
      projects = workspace.projects,
      tasks = workspace.allTasks,
      people = workspace.people,
      calendarSystem = calendarSystem,
      projectMembersByProjectId = workspace.projectMembersByProjectId,
      onDismiss = { showAssignDialog = false },
      onConfirm = { input ->
        onAssign(input)
        showAssignDialog = false
      },
    )
  }

  if (showMaintenanceDialog) {
    AddMaintenanceDialog(
      assetId = asset.id,
      people = workspace.people,
      calendarSystem = calendarSystem,
      onDismiss = { showMaintenanceDialog = false },
      onSave = { input ->
        onSaveMaintenance(input)
        showMaintenanceDialog = false
      },
    )
  }
}

@Composable
private fun AssetThumbnail(
  asset: AssetItem,
  storageDirName: String,
  storageManager: ScopedStorageManager,
  sizeDp: Int,
) {
  val relPath = asset.photoRelativePath
  val photoFile = remember(storageDirName, relPath) {
    if (!relPath.isNullOrBlank()) {
      runCatching { storageManager.resolveCompanyFile(storageDirName, relPath) }.getOrNull()
    } else {
      null
    }
  }
  if (photoFile != null && photoFile.exists()) {
    AsyncImage(
      model = photoFile,
      contentDescription = "تصویر ${asset.name}",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(sizeDp.dp)
        .clip(MaterialTheme.shapes.small)
        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
    )
  } else {
    Box(
      modifier = Modifier
        .size(sizeDp.dp)
        .clip(MaterialTheme.shapes.small)
        .background(MaterialTheme.colorScheme.secondaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Outlined.PrecisionManufacturing,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
      )
    }
  }
}

private fun assetStatusColors(status: AssetStatus): Pair<Color, Color> = when (status) {
  AssetStatus.ACTIVE, AssetStatus.READY -> RayaColors.StatusSuccessBg to RayaColors.StatusSuccess
  AssetStatus.IN_USE -> RayaColors.StatusInfoBg to RayaColors.StatusInfo
  AssetStatus.RESERVED -> RayaColors.StatusWarningBg to RayaColors.StatusWarning
  AssetStatus.UNDER_MAINTENANCE -> RayaColors.StatusWarningBg to RayaColors.StatusWarning
  AssetStatus.OUT_OF_SERVICE, AssetStatus.SCRAPPED -> RayaColors.StatusDangerBg to RayaColors.StatusDanger
}

private fun maintenanceStatusColors(status: MaintenanceStatus): Pair<Color, Color> = when (status) {
  MaintenanceStatus.OPEN -> RayaColors.StatusWarningBg to RayaColors.StatusWarning
  MaintenanceStatus.IN_PROGRESS -> RayaColors.StatusInfoBg to RayaColors.StatusInfo
  MaintenanceStatus.COMPLETED -> RayaColors.StatusSuccessBg to RayaColors.StatusSuccess
}
