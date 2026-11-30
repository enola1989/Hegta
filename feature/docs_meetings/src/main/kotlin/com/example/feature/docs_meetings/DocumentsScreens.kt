package com.example.feature.docs_meetings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendarConverter
import com.example.core.common.PersianFormatters
import com.example.core.designsystem.AdaptiveTwoPaneLayout
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaColors
import com.example.core.designsystem.RayaEmptyState
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.StatusBadge
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.CalendarSystemType
import com.example.core.model.DocumentDetailBundle
import com.example.core.model.DocumentItem
import com.example.core.model.DocumentType
import com.example.core.model.StoredFileMetadata

@Composable
fun DocumentsManagementPane(
  workspace: DocsMeetingsWorkspaceState,
  selectedDocumentId: String?,
  selectedDocumentDetail: DocumentDetailBundle?,
  searchQuery: String,
  typeFilter: DocumentType?,
  projectFilterId: String?,
  isWide: Boolean,
  viewModel: DocsAndMeetingsViewModel,
) {
  var showCreateDialog by rememberSaveable { mutableStateOf(false) }
  var editingDocument by remember { mutableStateOf<DocumentItem?>(null) }

  val filteredDocs = remember(workspace.documents, searchQuery, typeFilter, projectFilterId) {
    workspace.documents.filter { doc ->
      val matchesQuery = searchQuery.isBlank() ||
        doc.title.contains(searchQuery, ignoreCase = true) ||
        doc.documentNumber.contains(searchQuery, ignoreCase = true) ||
        doc.issuer.contains(searchQuery, ignoreCase = true) ||
        doc.recipient.contains(searchQuery, ignoreCase = true) ||
        doc.category.contains(searchQuery, ignoreCase = true) ||
        doc.tags.any { it.contains(searchQuery, ignoreCase = true) }
      val matchesType = typeFilter == null || doc.documentType == typeFilter
      val matchesProject = projectFilterId == null || doc.projectId == projectFilterId
      matchesQuery && matchesType && matchesProject
    }
  }

  val listPane: @Composable () -> Unit = {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = viewModel::setDocSearch,
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          placeholder = { Text("جستجو در شماره، عنوان، برچسب یا مخاطب سند...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("documents_search_input"),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          FilterChip(
            selected = typeFilter == null,
            onClick = { viewModel.setDocTypeFilter(null) },
            label = { Text("همه انواع") },
            modifier = Modifier.testTag("doc_filter_ALL"),
          )
          DocumentType.entries.forEach { type ->
            FilterChip(
              selected = typeFilter == type,
              onClick = { viewModel.setDocTypeFilter(if (typeFilter == type) null else type) },
              label = { Text(type.persianLabel) },
              modifier = Modifier.testTag("doc_filter_${type.name}"),
            )
          }
        }

        if (filteredDocs.isEmpty()) {
          RayaEmptyState(
            title = if (workspace.documents.isEmpty()) "هنوز سندی ثبت نشده است" else "سندی با این فیلتر یافت نشد",
            description = "اسناد، قراردادها، نامه‌ها، نقشه‌ها و دستورالعمل‌های شرکت را ثبت و نسخه‌گذاری کنید.",
            icon = Icons.Outlined.Description,
            actionLabel = if (workspace.documents.isEmpty()) "ثبت اولین سند" else null,
            onAction = if (workspace.documents.isEmpty()) { { showCreateDialog = true } } else null,
            actionTestTag = "empty_add_document_button",
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            contentPadding = PaddingValues(bottom = 84.dp),
          ) {
            items(filteredDocs, key = { it.id }) { doc ->
              DocumentListCard(
                doc = doc,
                isSelected = doc.id == selectedDocumentId,
                calendarSystem = workspace.calendarSystem,
                onClick = { viewModel.selectDocument(doc.id) },
              )
            }
          }
        }
      }

      FloatingActionButton(
        onClick = { showCreateDialog = true },
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(RayaSpacing.md)
          .testTag("add_document_fab"),
      ) {
        Icon(Icons.Outlined.Add, contentDescription = "ثبت سند جدید")
      }
    }
  }

  val detailPane: @Composable () -> Unit = {
    val detail = selectedDocumentDetail
    if (detail == null) {
      RayaEmptyState(
        title = "یک سند را انتخاب کنید",
        description = "برای مشاهده جزئیات، تاریخچه نسخه‌ها، پیش‌نمایش PDF/تصویر و پیوست‌ها، روی یکی از اسناد کلیک کنید.",
        icon = Icons.Outlined.Description,
      )
    } else {
      DocumentDetailPane(
        companyId = workspace.context.companyId,
        detail = detail,
        calendarSystem = workspace.calendarSystem,
        showBackButton = !isWide,
        onBack = { viewModel.selectDocument(null) },
        onEdit = { editingDocument = detail.document },
        onDelete = { viewModel.deleteDocument(workspace.context.companyId, detail.document.id) },
        viewModel = viewModel,
      )
    }
  }

  AdaptiveTwoPaneLayout(
    showDetailOnCompact = selectedDocumentId != null,
    listPane = listPane,
    detailPane = detailPane,
  )

  if (showCreateDialog || editingDocument != null) {
    DocumentEditorDialog(
      initial = editingDocument,
      calendarSystem = workspace.calendarSystem,
      projects = workspace.projects,
      people = workspace.people,
      projectMembersByProjectId = workspace.projectMembersByProjectId,
      onDismiss = {
        showCreateDialog = false
        editingDocument = null
      },
      onSave = { input ->
        viewModel.saveDocument(workspace.context.companyId, input) {
          showCreateDialog = false
          editingDocument = null
        }
      },
    )
  }
}

@Composable
private fun DocumentListCard(
  doc: DocumentItem,
  isSelected: Boolean,
  calendarSystem: CalendarSystemType,
  onClick: () -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  RayaCard(
    accentColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("document_card_${doc.documentNumber}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(RayaSpacing.md),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = doc.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        StatusBadge(
          label = doc.documentType.persianLabel,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusBadge(
          label = formatAppDigits(PersianFormatters.isolateLtr(doc.documentNumber)),
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (doc.currentVersionNumber > 0) {
          StatusBadge(
            label = formatAppDigits("نسخه ${doc.currentVersionNumber}"),
            containerColor = RayaColors.StatusSuccessBg,
            contentColor = RayaColors.StatusSuccess,
          )
        }
        if (doc.projectName.isNotBlank()) {
          StatusBadge(
            label = doc.projectName,
            containerColor = RayaColors.StatusInfoBg,
            contentColor = RayaColors.StatusInfo,
          )
        }
      }
      Text(
        text = formatAppDigits(
          "تاریخ: ${JalaliCalendarConverter.formatIsoDate(doc.docDateIso, calendarSystem, numeralMode, false)}" +
            if (doc.issuer.isNotBlank()) " • صادرکننده: ${doc.issuer}" else "",
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DocumentDetailPane(
  companyId: String,
  detail: DocumentDetailBundle,
  calendarSystem: CalendarSystemType,
  showBackButton: Boolean,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  viewModel: DocsAndMeetingsViewModel,
) {
  val doc = detail.document
  val numeralMode = LocalNumeralMode.current

  var showVersionDialog by rememberSaveable(doc.id) { mutableStateOf(false) }
  var pendingVersionNote by rememberSaveable(doc.id) { mutableStateOf("") }
  var pendingVersionCreator by rememberSaveable(doc.id) { mutableStateOf("") }
  var pendingExportFile by remember { mutableStateOf<StoredFileMetadata?>(null) }
  var previewFile by remember { mutableStateOf<StoredFileMetadata?>(null) }

  val versionFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      viewModel.importDocumentVersion(
        companyId = companyId,
        documentId = doc.id,
        uri = uri,
        changeNote = pendingVersionNote,
        createdByLabel = pendingVersionCreator,
      )
    }
  }

  val attachFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      viewModel.importDocumentAttachment(companyId, doc.id, uri)
    }
  }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("*/*"),
  ) { uri ->
    val target = pendingExportFile
    if (uri != null && target != null) {
      viewModel.exportFile(companyId, target, uri)
    }
    pendingExportFile = null
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.md),
  ) {
    // Metadata Header Card
    RayaCard {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            if (showBackButton) {
              IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت")
              }
            }
            Column {
              Text(doc.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(
                formatAppDigits(
                  "${PersianFormatters.isolateLtr(doc.documentNumber)} • ${doc.documentType.persianLabel} • ${
                    JalaliCalendarConverter.formatIsoDate(doc.docDateIso, calendarSystem, numeralMode, false)
                  }",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Row {
            IconButton(
              onClick = onEdit,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_document_button"),
            ) {
              Icon(Icons.Outlined.Edit, contentDescription = "ویرایش سند")
            }
            IconButton(
              onClick = onDelete,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_document_button"),
            ) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف سند", tint = RayaColors.StatusDanger)
            }
          }
        }
        HorizontalDivider()
        if (doc.issuer.isNotBlank()) Text("صادرکننده: ${doc.issuer}", style = MaterialTheme.typography.bodySmall)
        if (doc.recipient.isNotBlank()) Text("گیرنده: ${doc.recipient}", style = MaterialTheme.typography.bodySmall)
        if (doc.projectName.isNotBlank()) Text("پروژه مرتبط: ${doc.projectName}", style = MaterialTheme.typography.bodySmall)
        if (doc.relatedPersonLabel.isNotBlank()) Text("شخص مرتبط: ${doc.relatedPersonLabel}", style = MaterialTheme.typography.bodySmall)
        if (doc.category.isNotBlank()) Text("دسته‌بندی: ${doc.category}", style = MaterialTheme.typography.bodySmall)
        if (doc.description.isNotBlank()) Text(doc.description, style = MaterialTheme.typography.bodyMedium)
        if (doc.tags.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            doc.tags.forEach { tag ->
              StatusBadge(
                label = "#$tag",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }
    }

    // Document Versions Card
    RayaCard {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text("تاریخچه نسخه‌های فایل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = { showVersionDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_doc_version_button"),
          ) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("نسخه جدید")
          }
        }
        HorizontalDivider()
        if (detail.versions.isEmpty()) {
          Text(
            "هنوز فایلی به عنوان نسخه سند بارگذاری نشده است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          detail.versions.forEach { ver ->
            val meta = ver.attachmentMeta
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth().testTag("doc_version_row_${ver.versionNumber}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(RayaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
                  ) {
                    StatusBadge(
                      label = formatAppDigits("نسخه ${ver.versionNumber}"),
                      containerColor = MaterialTheme.colorScheme.primaryContainer,
                      contentColor = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = meta?.originalName ?: "فایل در دسترس نیست",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (ver.changeNote.isNotBlank()) {
                    Text(ver.changeNote, style = MaterialTheme.typography.bodySmall)
                  }
                  val subInfo = buildString {
                    if (meta != null) {
                      append(PersianFormatters.formatFileSize(meta.sizeBytes, numeralMode))
                      append(" • ")
                    }
                    if (ver.createdByLabel.isNotBlank()) {
                      append("توسط: ${ver.createdByLabel} • ")
                    }
                    append(JalaliCalendarConverter.formatEpochDateTime(ver.createdAtMs, calendarSystem, numeralMode = numeralMode))
                  }
                  Text(
                    text = formatAppDigits(subInfo),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (meta != null) {
                  IconButton(
                    onClick = { previewFile = meta },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("preview_version_${ver.versionNumber}"),
                  ) {
                    Icon(Icons.Outlined.Preview, contentDescription = "پیش‌نمایش فایل")
                  }
                  IconButton(
                    onClick = {
                      pendingExportFile = meta
                      exportLauncher.launch(meta.originalName)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Outlined.Download, contentDescription = "خروجی فایل")
                  }
                }
              }
            }
          }
        }
      }
    }

    // Extra Document Attachments Card
    RayaCard {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text("پیوست‌های تکمیلی سند", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { attachFileLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_doc_attachment_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("افزودن پیوست")
          }
        }
        HorizontalDivider()
        if (detail.attachments.isEmpty()) {
          Text(
            "پیوست تکمیلی ثبت نشده است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          detail.attachments.forEach { file ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(file.originalName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                  PersianFormatters.formatFileSize(file.sizeBytes, numeralMode),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = { previewFile = file },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.Preview, contentDescription = "پیش‌نمایش")
              }
              IconButton(
                onClick = {
                  pendingExportFile = file
                  exportLauncher.launch(file.originalName)
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.Download, contentDescription = "خروجی")
              }
              IconButton(
                onClick = { viewModel.deleteAttachment(companyId, file) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف پیوست", tint = RayaColors.StatusDanger)
              }
            }
          }
        }
      }
    }
  }

  if (showVersionDialog) {
    DocumentVersionUploadDialog(
      documentTitle = doc.title,
      nextVersionNumber = doc.currentVersionNumber + 1,
      onDismiss = { showVersionDialog = false },
      onPickFileAndUpload = { note, creator ->
        pendingVersionNote = note
        pendingVersionCreator = creator
        showVersionDialog = false
        versionFileLauncher.launch(arrayOf("*/*"))
      },
    )
  }

  previewFile?.let { fileMeta ->
    OfflineFilePreviewDialog(
      metadata = fileMeta,
      resolvedFile = viewModel.resolveStoredFile(companyId, fileMeta.relativePath),
      onExportRequested = { meta ->
        pendingExportFile = meta
        exportLauncher.launch(meta.originalName)
      },
      onDismiss = { previewFile = null },
    )
  }
}
