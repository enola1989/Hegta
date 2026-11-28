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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.core.model.CollaborationStatus
import com.example.core.model.PersonDetailBundle
import com.example.core.model.PersonItem
import com.example.core.model.StoredFileMetadata
import com.example.core.storage.ScopedStorageManager
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeopleManagementPane(
  workspace: ResourcesWorkspaceState,
  selectedPersonId: String?,
  selectedPersonDetail: PersonDetailBundle?,
  searchQuery: String,
  statusFilter: CollaborationStatus?,
  storageManager: ScopedStorageManager,
  isWide: Boolean,
  viewModel: PeopleAndAssetsViewModel,
) {
  val companyId = workspace.context.companyId
  var showPersonEditor by rememberSaveable { mutableStateOf(false) }
  var editingPerson by remember { mutableStateOf<PersonItem?>(null) }

  val filteredPeople = remember(workspace.people, searchQuery, statusFilter) {
    val q = searchQuery.trim().lowercase()
    workspace.people.filter { p ->
      val matchesStatus = statusFilter == null || p.collaborationStatus == statusFilter
      val matchesQuery = q.isEmpty() ||
        p.fullName.lowercase().contains(q) ||
        p.internalCode.lowercase().contains(q) ||
        p.jobTitle.lowercase().contains(q) ||
        p.specialtiesText.lowercase().contains(q) ||
        p.departmentName.lowercase().contains(q)
      matchesStatus && matchesQuery
    }
  }

  AdaptiveTwoPaneLayout(
    showDetailOnCompact = !isWide && selectedPersonId != null && selectedPersonDetail != null,
    listPane = {
      Box(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
        ) {
          val activeCount = workspace.people.count { it.collaborationStatus == CollaborationStatus.ACTIVE }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            MetricTile(
              title = "کل پرسنل",
              value = workspace.people.size.toString(),
              icon = Icons.Outlined.Group,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              title = "همکاری فعال",
              value = activeCount.toString(),
              icon = Icons.Outlined.Badge,
              accentColor = RayaColors.StatusSuccess,
              modifier = Modifier.weight(1f),
            )
          }

          RayaSearchField(
            query = searchQuery,
            onQueryChange = viewModel::updatePersonSearch,
            placeholder = "جست‌وجوی نام، کد پرسنلی، سمت یا تخصص...",
            testTag = "people_search_field",
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          ) {
            FilterChip(
              selected = statusFilter == null,
              onClick = { viewModel.setPersonStatusFilter(null) },
              label = { Text("همه (${formatAppDigits(workspace.people.size.toString())})") },
            )
            CollaborationStatus.entries.forEach { st ->
              FilterChip(
                selected = statusFilter == st,
                onClick = { viewModel.setPersonStatusFilter(st) },
                label = { Text(st.persianLabel) },
              )
            }
          }

          if (filteredPeople.isEmpty()) {
            RayaEmptyState(
              title = if (workspace.people.isEmpty()) "هنوز شخصی ثبت نشده است" else "شخصی با این فیلتر یافت نشد",
              description = "افراد صرفاً به‌عنوان منبع انسانی و بدون حساب کاربری لاگین برای پروژه‌ها، تخصص‌ها، سوابق و تجهیزات ثبت می‌شوند.",
              icon = Icons.Outlined.Group,
              actionLabel = if (workspace.people.isEmpty()) "افزودن اولین پرسنل" else null,
              onAction = if (workspace.people.isEmpty()) {
                {
                  editingPerson = null
                  showPersonEditor = true
                }
              } else {
                null
              },
              actionTestTag = "empty_add_person_button",
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              contentPadding = PaddingValues(bottom = 84.dp),
            ) {
              items(filteredPeople, key = { it.id }) { person ->
                val isSelected = person.id == selectedPersonId
                val (stBg, stFg) = collaborationStatusColors(person.collaborationStatus)
                RayaCard(
                  onClick = { viewModel.selectPerson(person.id) },
                  accentColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("person_card_${person.internalCode}"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(RayaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
                  ) {
                    PersonAvatar(
                      person = person,
                      storageDirName = workspace.context.storageDirName,
                      storageManager = storageManager,
                      sizeDp = 46,
                    )
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = person.fullName,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f),
                        )
                        StatusBadge(person.collaborationStatus.persianLabel, stBg, stFg)
                      }
                      Text(
                        text = formatAppDigits(
                          listOfNotNull(
                            PersianFormatters.isolateLtr(person.internalCode),
                            person.jobTitle.takeIf { it.isNotBlank() },
                            person.departmentName.takeIf { it.isNotBlank() },
                          ).joinToString(" • "),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (person.specialtiesText.isNotBlank()) {
                        Text(
                          text = person.specialtiesText,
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
            editingPerson = null
            showPersonEditor = true
          },
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(RayaSpacing.md)
            .testTag("add_person_fab"),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = "افزودن پرسنل")
        }
      }
    },
    detailPane = {
      val detail = selectedPersonDetail
      if (detail == null) {
        RayaEmptyState(
          title = "پرونده‌ای انتخاب نشده است",
          description = "از فهرست کنار یک نفر را انتخاب کنید تا مهارت‌ها، مدارک، سوابق کاری، ارزیابی عملکرد، وظایف و تجهیزات تحویلی او نمایش داده شود.",
          icon = Icons.Outlined.Badge,
        )
      } else {
        PersonDetailPane(
          bundle = detail,
          workspace = workspace,
          storageManager = storageManager,
          showBackButton = !isWide,
          onBack = { viewModel.selectPerson(null) },
          onEdit = {
            editingPerson = detail.person
            showPersonEditor = true
          },
          onDelete = { viewModel.deletePerson(companyId, detail.person.id) },
          onPickPhoto = { uri -> viewModel.importPersonPhoto(companyId, detail.person.id, uri) },
          onAddSkill = { name, cat, level, years ->
            viewModel.addSkillToPerson(companyId, detail.person.id, name, cat, level, years)
          },
          onRemoveSkill = { linkId -> viewModel.removePersonSkill(companyId, linkId) },
          onSaveQualification = { input -> viewModel.saveQualification(companyId, input) },
          onDeleteQualification = { id -> viewModel.deleteQualification(companyId, id) },
          onSaveWorkHistory = { input -> viewModel.saveWorkHistory(companyId, input) },
          onDeleteWorkHistory = { id -> viewModel.deleteWorkHistory(companyId, id) },
          onSavePerformanceReview = { input -> viewModel.savePerformanceReview(companyId, input) },
          onDeletePerformanceReview = { id -> viewModel.deletePerformanceReview(companyId, id) },
          onImportFile = { uri -> viewModel.importPersonFile(companyId, detail.person.id, uri) },
          onExportFile = { file, uri -> viewModel.exportAttachedFile(companyId, file, uri) },
          onDeleteFile = { file -> viewModel.deleteAttachedFile(companyId, file) },
        )
      }
    },
  )

  if (showPersonEditor) {
    PersonEditorDialog(
      initial = editingPerson,
      departments = workspace.departments,
      otherPeople = workspace.people,
      calendarSystem = workspace.calendarSystem,
      onDismiss = { showPersonEditor = false },
      onSave = { input ->
        viewModel.savePerson(companyId, input)
        showPersonEditor = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonDetailPane(
  bundle: PersonDetailBundle,
  workspace: ResourcesWorkspaceState,
  storageManager: ScopedStorageManager,
  showBackButton: Boolean,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onPickPhoto: (android.net.Uri) -> Unit,
  onAddSkill: (name: String, category: String, level: Int, years: Int) -> Unit,
  onRemoveSkill: (String) -> Unit,
  onSaveQualification: (com.example.core.database.SaveQualificationInput) -> Unit,
  onDeleteQualification: (String) -> Unit,
  onSaveWorkHistory: (com.example.core.database.SaveWorkHistoryInput) -> Unit,
  onDeleteWorkHistory: (String) -> Unit,
  onSavePerformanceReview: (com.example.core.database.SavePerformanceReviewInput) -> Unit,
  onDeletePerformanceReview: (String) -> Unit,
  onImportFile: (android.net.Uri) -> Unit,
  onExportFile: (StoredFileMetadata, android.net.Uri) -> Unit,
  onDeleteFile: (StoredFileMetadata) -> Unit,
) {
  val person = bundle.person
  val numeralMode = LocalNumeralMode.current
  val calendarSystem = workspace.calendarSystem
  val (stBg, stFg) = collaborationStatusColors(person.collaborationStatus)

  var showAddSkillDialog by rememberSaveable { mutableStateOf(false) }
  var showAddQualDialog by rememberSaveable { mutableStateOf(false) }
  var showAddHistoryDialog by rememberSaveable { mutableStateOf(false) }
  var showAddReviewDialog by rememberSaveable { mutableStateOf(false) }
  var pendingExportFile by remember { mutableStateOf<StoredFileMetadata?>(null) }

  val photoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) onPickPhoto(uri)
  }

  val importFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) onImportFile(uri)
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
    // 1. Header & Basic Info Card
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
            PersonAvatar(
              person = person,
              storageDirName = workspace.context.storageDirName,
              storageManager = storageManager,
              sizeDp = 56,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(person.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = formatAppDigits(
                  listOfNotNull(
                    PersianFormatters.isolateLtr(person.internalCode),
                    person.jobTitle.takeIf { it.isNotBlank() },
                  ).joinToString(" • "),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              StatusBadge(person.collaborationStatus.persianLabel, stBg, stFg)
            }
          }
          Row {
            IconButton(
              onClick = {
                photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("person_photo_button"),
            ) {
              Icon(Icons.Outlined.PhotoCamera, contentDescription = "تصویر پرسنلی")
            }
            IconButton(
              onClick = onEdit,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_person_button"),
            ) {
              Icon(Icons.Outlined.Edit, contentDescription = "ویرایش")
            }
            IconButton(
              onClick = onDelete,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_person_button"),
            ) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = RayaColors.StatusDanger)
            }
          }
        }

        HorizontalDivider()
        if (person.departmentName.isNotBlank()) Text("واحد سازمانی: ${person.departmentName}", style = MaterialTheme.typography.bodyMedium)
        if (person.directManagerLabel.isNotBlank()) Text("مدیر مستقیم: ${person.directManagerLabel}", style = MaterialTheme.typography.bodyMedium)
        if (person.phone.isNotBlank()) Text("شماره تماس: ${formatAppDigits(PersianFormatters.isolateLtr(person.phone))}", style = MaterialTheme.typography.bodySmall)
        if (person.email.isNotBlank()) Text("ایمیل: ${PersianFormatters.isolateLtr(person.email)}", style = MaterialTheme.typography.bodySmall)
        if (person.address.isNotBlank()) Text("نشانی: ${person.address}", style = MaterialTheme.typography.bodySmall)
        Text(
          text = formatAppDigits(
            "شروع همکاری: ${JalaliCalendarConverter.formatIsoDate(person.hireDateIso, calendarSystem, numeralMode, false)}" +
              (person.endDateIso?.let { " • پایان: ${JalaliCalendarConverter.formatIsoDate(it, calendarSystem, numeralMode, false)}" } ?: ""),
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (person.specialtiesText.isNotBlank()) Text("تخصص‌ها: ${person.specialtiesText}", style = MaterialTheme.typography.bodySmall)
        if (person.jobDescription.isNotBlank()) Text("شرح وظایف: ${person.jobDescription}", style = MaterialTheme.typography.bodySmall)
        if (person.notes.isNotBlank()) Text("یادداشت: ${person.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    // 2. Real Project & Task Metrics Card
    val m = bundle.taskMetrics
    RayaCard {
      Column(
        modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(6.dp))
          Text("عملکرد و مشارکت واقعی در پروژه‌ها و وظایف", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          MetricTile("پروژه‌ها", m.participatedProjectsCount.toString(), Icons.Outlined.Group, modifier = Modifier.weight(1f))
          MetricTile("وظایف تکمیل", "${m.completedTasksCount}/${m.assignedTasksCount}", Icons.Outlined.TaskAlt, RayaColors.StatusSuccess, modifier = Modifier.weight(1f))
          MetricTile("تأخیر/عقب‌افتاده", m.overdueTasksCount.toString(), Icons.Outlined.History, if (m.overdueTasksCount > 0) RayaColors.StatusDanger else RayaColors.StatusNeutral, modifier = Modifier.weight(1f))
        }
        Text(
          text = formatAppDigits("مجموع زمان ثبت‌شده روی وظایف: ${m.actualMinutesLogged} دقیقه (${m.actualMinutesLogged / 60} ساعت و ${m.actualMinutesLogged % 60} دقیقه)"),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (m.participatedProjectNames.isNotEmpty()) {
          Text("پروژه‌های فعال/مرتبط: ${m.participatedProjectNames.joinToString("، ")}", style = MaterialTheme.typography.bodySmall)
        }
      }
    }

    // 3. Skills & Competencies Card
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
            Icon(Icons.Outlined.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(formatAppDigits("مهارت‌ها (${bundle.skills.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { showAddSkillDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_skill_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("افزودن مهارت")
          }
        }
        HorizontalDivider()
        if (bundle.skills.isEmpty()) {
          Text("مهارتی برای این شخص ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.skills.forEach { sk ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${sk.skillName} (${sk.skillCategory})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
                  LinearProgressIndicator(
                    progress = { (sk.proficiencyLevel / 5f).coerceIn(0f, 1f) },
                    modifier = Modifier.width(96.dp).height(6.dp),
                  )
                  Text(
                    formatAppDigits("سطح ${sk.proficiencyLevel}/5 • ${sk.yearsExperience} سال تجربه"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              IconButton(onClick = { onRemoveSkill(sk.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف مهارت", tint = RayaColors.StatusDanger)
              }
            }
          }
        }
      }
    }

    // 4. Qualifications & Certificates Card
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
            Icon(Icons.Outlined.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(formatAppDigits("مدارک و صلاحیت‌ها (${bundle.qualifications.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { showAddQualDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_qualification_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("افزودن مدرک")
          }
        }
        HorizontalDivider()
        if (bundle.qualifications.isEmpty()) {
          Text("مدرک یا گواهینامه‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.qualifications.forEach { q ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(q.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                  formatAppDigits(
                    listOfNotNull(
                      q.issuer.takeIf { it.isNotBlank() },
                      q.certificateCode.takeIf { it.isNotBlank() }?.let { "کد: $it" },
                      JalaliCalendarConverter.formatIsoDate(q.obtainedDateIso, calendarSystem, numeralMode, false),
                    ).joinToString(" • "),
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { onDeleteQualification(q.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف مدرک", tint = RayaColors.StatusDanger)
              }
            }
          }
        }
      }
    }

    // 5. Work History & Timeline Card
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
            Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(formatAppDigits("سوابق کاری، پروژه‌ها و آموزش‌ها (${bundle.workHistory.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { showAddHistoryDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_work_history_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("ثبت سابقه")
          }
        }
        HorizontalDivider()
        if (bundle.workHistory.isEmpty()) {
          Text("سابقه کاری ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.workHistory.forEach { entry ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(RayaSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("${entry.title} (${entry.eventType.persianLabel})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                  Text(
                    formatAppDigits(
                      listOfNotNull(
                        JalaliCalendarConverter.formatIsoDate(entry.eventDateIso, calendarSystem, numeralMode, false),
                        entry.roleOrDepartment.takeIf { it.isNotBlank() },
                        entry.relatedProjectName.takeIf { it.isNotBlank() }?.let { "پروژه: $it" },
                      ).joinToString(" • "),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (entry.details.isNotBlank()) {
                    Text(entry.details, style = MaterialTheme.typography.bodySmall)
                  }
                }
                IconButton(onClick = { onDeleteWorkHistory(entry.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف سابقه", tint = RayaColors.StatusDanger)
                }
              }
            }
          }
        }
      }
    }

    // 6. Configurable Performance Reviews Card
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
            Icon(Icons.Outlined.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(formatAppDigits("ارزیابی عملکرد دوره‌ای (${bundle.reviews.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = { showAddReviewDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_review_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("ارزیابی جدید")
          }
        }
        HorizontalDivider()
        if (bundle.reviews.isEmpty()) {
          Text("هنوز ارزیابی عملکردی ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.reviews.forEach { rev ->
            RayaCard(accentColor = MaterialTheme.colorScheme.primary) {
              Column(modifier = Modifier.fillMaxWidth().padding(RayaSpacing.sm), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(rev.periodLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      formatAppDigits(
                        "${JalaliCalendarConverter.formatIsoDate(rev.reviewDateIso, calendarSystem, numeralMode, false)}" +
                          (rev.reviewerLabel.takeIf { it.isNotBlank() }?.let { " • ارزیاب: $it" } ?: ""),
                      ),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(
                      formatAppDigits("امتیاز کل: ${rev.overallScorePercent.roundToInt()}%"),
                      RayaColors.StatusSuccessBg,
                      RayaColors.StatusSuccess,
                    )
                    IconButton(onClick = { onDeletePerformanceReview(rev.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف ارزیابی", tint = RayaColors.StatusDanger)
                    }
                  }
                }
                Text(
                  formatAppDigits("وضعیت واقعی وظایف در زمان ثبت: ${rev.taskCompletedSnapshotCount} تکمیل‌شده • ${rev.taskOnTimeSnapshotCount} به‌موقع"),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  rev.criteriaScores.forEach { c ->
                    StatusBadge(
                      formatAppDigits("${c.criterionName}: ${c.score.roundToInt()}%"),
                      MaterialTheme.colorScheme.surfaceVariant,
                      MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                if (rev.strengths.isNotBlank()) Text("نقاط قوت: ${rev.strengths}", style = MaterialTheme.typography.bodySmall)
                if (rev.improvements.isNotBlank()) Text("نکات بهبود: ${rev.improvements}", style = MaterialTheme.typography.bodySmall)
                if (rev.summaryNotes.isNotBlank()) Text("جمع‌بندی: ${rev.summaryNotes}", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }
    }

    // 7. Assigned Assets Summary Card
    RayaCard {
      Column(
        modifier = Modifier.fillMaxWidth().padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(6.dp))
          Text(formatAppDigits("تجهیزات در اختیار / تحت مسئولیت (${bundle.assignedAssets.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider()
        if (bundle.assignedAssets.isEmpty()) {
          Text("در حال حاضر تجهیزی به این شخص تحویل داده نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.assignedAssets.forEach { asset ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${asset.name} (${PersianFormatters.isolateLtr(asset.assetCode)})", style = MaterialTheme.typography.bodyMedium)
              Text(asset.status.persianLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }

    // 8. Attached Files Card (SAF)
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
            Text(formatAppDigits("فایل‌ها و مدارک پیوست (${bundle.attachedFiles.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { importFileLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("import_person_file_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("پیوست فایل")
          }
        }
        HorizontalDivider()
        if (bundle.attachedFiles.isEmpty()) {
          Text("فایلی به این پرونده پیوست نشده است.", style = MaterialTheme.typography.bodySmall)
        } else {
          bundle.attachedFiles.forEach { file ->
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

  if (showAddSkillDialog) {
    AddSkillDialog(
      existingSkills = workspace.skills,
      onDismiss = { showAddSkillDialog = false },
      onSave = { name, cat, level, years ->
        onAddSkill(name, cat, level, years)
        showAddSkillDialog = false
      },
    )
  }

  if (showAddQualDialog) {
    AddQualificationDialog(
      personId = person.id,
      calendarSystem = calendarSystem,
      onDismiss = { showAddQualDialog = false },
      onSave = { input ->
        onSaveQualification(input)
        showAddQualDialog = false
      },
    )
  }

  if (showAddHistoryDialog) {
    AddWorkHistoryDialog(
      personId = person.id,
      projects = workspace.projects,
      calendarSystem = calendarSystem,
      onDismiss = { showAddHistoryDialog = false },
      onSave = { input ->
        onSaveWorkHistory(input)
        showAddHistoryDialog = false
      },
    )
  }

  if (showAddReviewDialog) {
    AddPerformanceReviewDialog(
      personId = person.id,
      calendarSystem = calendarSystem,
      onDismiss = { showAddReviewDialog = false },
      onSave = { input ->
        onSavePerformanceReview(input)
        showAddReviewDialog = false
      },
    )
  }
}

@Composable
private fun PersonAvatar(
  person: PersonItem,
  storageDirName: String,
  storageManager: ScopedStorageManager,
  sizeDp: Int,
) {
  val relPath = person.photoRelativePath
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
      contentDescription = "تصویر ${person.fullName}",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(sizeDp.dp)
        .clip(CircleShape)
        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
  } else {
    Box(
      modifier = Modifier
        .size(sizeDp.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = person.fullName.trim().take(2).ifEmpty { "پ" },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

private fun collaborationStatusColors(status: CollaborationStatus): Pair<Color, Color> = when (status) {
  CollaborationStatus.ACTIVE -> RayaColors.StatusSuccessBg to RayaColors.StatusSuccess
  CollaborationStatus.ON_LEAVE -> RayaColors.StatusWarningBg to RayaColors.StatusWarning
  CollaborationStatus.ENDED -> RayaColors.StatusNeutralBg to RayaColors.StatusNeutral
}
