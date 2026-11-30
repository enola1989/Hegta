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
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.Switch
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
import com.example.core.model.AttendanceStatus
import com.example.core.model.CalendarSystemType
import com.example.core.model.DecisionStatus
import com.example.core.model.MeetingDecisionItem
import com.example.core.model.MeetingDetailBundle
import com.example.core.model.MeetingItem
import com.example.core.model.MeetingStatus
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.ProjectMemberItem
import com.example.core.model.ProjectRoleItem
import com.example.core.model.StoredFileMetadata

@Composable
fun MeetingsManagementPane(
  workspace: DocsMeetingsWorkspaceState,
  selectedMeetingId: String?,
  selectedMeetingDetail: MeetingDetailBundle?,
  searchQuery: String,
  statusFilter: MeetingStatus?,
  projectFilterId: String?,
  isWide: Boolean,
  viewModel: DocsAndMeetingsViewModel,
) {
  var showCreateDialog by rememberSaveable { mutableStateOf(false) }
  var editingMeeting by remember { mutableStateOf<MeetingItem?>(null) }

  val filteredMeetings = remember(workspace.meetings, searchQuery, statusFilter, projectFilterId) {
    workspace.meetings.filter { meeting ->
      val matchesQuery = searchQuery.isBlank() ||
        meeting.title.contains(searchQuery, ignoreCase = true) ||
        meeting.location.contains(searchQuery, ignoreCase = true) ||
        meeting.organizerLabel.contains(searchQuery, ignoreCase = true) ||
        meeting.agendaText.contains(searchQuery, ignoreCase = true)
      val matchesStatus = statusFilter == null || meeting.status == statusFilter
      val matchesProject = projectFilterId == null || meeting.projectId == projectFilterId
      matchesQuery && matchesStatus && matchesProject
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
          onValueChange = viewModel::setMeetingSearch,
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          placeholder = { Text("جستجو در عنوان، مکان، دبیر یا دستور جلسه...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("meetings_search_input"),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
        ) {
          FilterChip(
            selected = statusFilter == null,
            onClick = { viewModel.setMeetingStatusFilter(null) },
            label = { Text("همه وضعیت‌ها") },
            modifier = Modifier.testTag("meeting_filter_ALL"),
          )
          MeetingStatus.entries.forEach { st ->
            FilterChip(
              selected = statusFilter == st,
              onClick = { viewModel.setMeetingStatusFilter(if (statusFilter == st) null else st) },
              label = { Text(st.persianLabel) },
              modifier = Modifier.testTag("meeting_filter_${st.name}"),
            )
          }
        }

        if (filteredMeetings.isEmpty()) {
          RayaEmptyState(
            title = if (workspace.meetings.isEmpty()) "هنوز جلسه‌ای ثبت نشده است" else "جلسه‌ای با این فیلتر یافت نشد",
            description = "جلسات شرکت را زمان‌بندی کنید، صورت‌جلسه و مصوبات را ثبت کنید و مصوبات را به وظیفه پروژه تبدیل کنید.",
            icon = Icons.Outlined.EventNote,
            actionLabel = if (workspace.meetings.isEmpty()) "ثبت اولین جلسه" else null,
            onAction = if (workspace.meetings.isEmpty()) { { showCreateDialog = true } } else null,
            actionTestTag = "empty_add_meeting_button",
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
            contentPadding = PaddingValues(bottom = 84.dp),
          ) {
            items(filteredMeetings, key = { it.id }) { meeting ->
              MeetingListCard(
                meeting = meeting,
                isSelected = meeting.id == selectedMeetingId,
                calendarSystem = workspace.calendarSystem,
                onClick = { viewModel.selectMeeting(meeting.id) },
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
          .testTag("add_meeting_fab"),
      ) {
        Icon(Icons.Outlined.Add, contentDescription = "ثبت جلسه جدید")
      }
    }
  }

  val detailPane: @Composable () -> Unit = {
    val detail = selectedMeetingDetail
    if (detail == null) {
      RayaEmptyState(
        title = "یک جلسه را انتخاب کنید",
        description = "برای مدیریت حاضرین، ثبت صورت‌جلسه، مصوبات و تبدیل مصوبات به وظیفه پروژه، یکی از جلسات را انتخاب کنید.",
        icon = Icons.Outlined.EventNote,
      )
    } else {
      MeetingDetailPane(
        companyId = workspace.context.companyId,
        detail = detail,
        calendarSystem = workspace.calendarSystem,
        people = workspace.people,
        projects = workspace.projects,
        projectMembers = detail.meeting.projectId?.let { workspace.projectMembersByProjectId[it] }.orEmpty(),
        projectRoles = detail.meeting.projectId?.let { workspace.projectRolesByProjectId[it] }.orEmpty(),
        showBackButton = !isWide,
        onBack = { viewModel.selectMeeting(null) },
        onEdit = { editingMeeting = detail.meeting },
        onDelete = { viewModel.deleteMeeting(workspace.context.companyId, detail.meeting.id) },
        viewModel = viewModel,
      )
    }
  }

  AdaptiveTwoPaneLayout(
    showDetailOnCompact = selectedMeetingId != null,
    listPane = listPane,
    detailPane = detailPane,
  )

  if (showCreateDialog || editingMeeting != null) {
    MeetingEditorDialog(
      initial = editingMeeting,
      calendarSystem = workspace.calendarSystem,
      projects = workspace.projects,
      people = workspace.people,
      projectMembersByProjectId = workspace.projectMembersByProjectId,
      onDismiss = {
        showCreateDialog = false
        editingMeeting = null
      },
      onSave = { input ->
        viewModel.saveMeeting(workspace.context.companyId, input) {
          showCreateDialog = false
          editingMeeting = null
        }
      },
    )
  }
}

@Composable
private fun MeetingListCard(
  meeting: MeetingItem,
  isSelected: Boolean,
  calendarSystem: CalendarSystemType,
  onClick: () -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  val (bg, fg) = meetingStatusColors(meeting.status)
  RayaCard(
    accentColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("meeting_card_${meeting.title}"),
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
          text = meeting.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        StatusBadge(meeting.status.persianLabel, bg, fg)
      }
      Text(
        text = formatAppDigits(
          "${JalaliCalendarConverter.formatIsoDate(meeting.meetingDateIso, calendarSystem, numeralMode, false)} • " +
            "${meeting.startTimeLabel} تا ${meeting.endTimeLabel}" +
            if (meeting.location.isNotBlank()) " • ${meeting.location}" else "",
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (meeting.projectName.isNotBlank()) {
        StatusBadge(
          label = "پروژه: ${meeting.projectName}",
          containerColor = RayaColors.StatusInfoBg,
          contentColor = RayaColors.StatusInfo,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeetingDetailPane(
  companyId: String,
  detail: MeetingDetailBundle,
  calendarSystem: CalendarSystemType,
  people: List<PersonItem>,
  projects: List<ProjectItem>,
  projectMembers: List<ProjectMemberItem> = emptyList(),
  projectRoles: List<ProjectRoleItem> = emptyList(),
  showBackButton: Boolean,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  viewModel: DocsAndMeetingsViewModel,
) {
  val meeting = detail.meeting
  val numeralMode = LocalNumeralMode.current

  var showAttendeeDialog by rememberSaveable(meeting.id) { mutableStateOf(false) }
  var showDecisionDialog by rememberSaveable(meeting.id) { mutableStateOf(false) }
  var editingDecision by remember { mutableStateOf<MeetingDecisionItem?>(null) }
  var convertingDecisionNeedingProject by remember { mutableStateOf<MeetingDecisionItem?>(null) }

  var minutesSummary by rememberSaveable(meeting.id, detail.minutes?.updatedAtMs) {
    mutableStateOf(detail.minutes?.summaryText.orEmpty())
  }
  var minutesConfirmed by rememberSaveable(meeting.id, detail.minutes?.updatedAtMs) {
    mutableStateOf(detail.minutes?.isConfirmed ?: false)
  }
  var confirmedByLabel by rememberSaveable(meeting.id, detail.minutes?.updatedAtMs) {
    mutableStateOf(detail.minutes?.confirmedByLabel ?: meeting.organizerLabel)
  }
  var approvalNote by rememberSaveable(meeting.id, detail.minutes?.updatedAtMs) {
    mutableStateOf(detail.minutes?.approvalNote.orEmpty())
  }

  var pendingExportFile by remember { mutableStateOf<StoredFileMetadata?>(null) }
  var previewFile by remember { mutableStateOf<StoredFileMetadata?>(null) }

  val attachLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      viewModel.importMeetingAttachment(companyId, meeting.id, uri)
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
    // Meeting Header & Status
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
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (showBackButton) {
              IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت")
              }
            }
            Column {
              Text(meeting.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(
                formatAppDigits(
                  "${JalaliCalendarConverter.formatIsoDate(meeting.meetingDateIso, calendarSystem, numeralMode, false)} • ${meeting.startTimeLabel} تا ${meeting.endTimeLabel}",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Row {
            IconButton(
              onClick = onEdit,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_meeting_button"),
            ) {
              Icon(Icons.Outlined.Edit, contentDescription = "ویرایش جلسه")
            }
            IconButton(
              onClick = onDelete,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_meeting_button"),
            ) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف جلسه", tint = RayaColors.StatusDanger)
            }
          }
        }
        HorizontalDivider()
        if (meeting.location.isNotBlank()) Text("مکان / بستر برگزاری: ${meeting.location}", style = MaterialTheme.typography.bodySmall)
        if (meeting.organizerLabel.isNotBlank()) Text("برگزارکننده: ${meeting.organizerLabel}", style = MaterialTheme.typography.bodySmall)
        if (meeting.projectName.isNotBlank()) Text("پروژه مرتبط: ${meeting.projectName}", style = MaterialTheme.typography.bodySmall)
        if (meeting.agendaText.isNotBlank()) Text("دستور جلسه: ${meeting.agendaText}", style = MaterialTheme.typography.bodySmall)
        if (meeting.description.isNotBlank()) Text(meeting.description, style = MaterialTheme.typography.bodyMedium)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          MeetingStatus.entries.forEach { st ->
            FilterChip(
              selected = meeting.status == st,
              onClick = { viewModel.updateMeetingStatus(companyId, meeting.id, st) },
              label = { Text(st.persianLabel) },
            )
          }
        }
      }
    }

    // Attendees Card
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
            Icon(Icons.Outlined.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text("شرکت‌کنندگان و حضور و غیاب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { showAttendeeDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_attendee_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("افزودن")
          }
        }
        HorizontalDivider()
        if (detail.attendees.isEmpty()) {
          Text("شرکت‌کننده‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          detail.attendees.forEach { att ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(att.attendeeLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                  if (att.roleTitle.isNotBlank()) {
                    Text(att.roleTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
                IconButton(
                  onClick = { viewModel.removeMeetingAttendee(companyId, att.id) },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف شرکت‌کننده", tint = RayaColors.StatusDanger)
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
                AttendanceStatus.entries.forEach { st ->
                  FilterChip(
                    selected = att.attendanceStatus == st,
                    onClick = { viewModel.updateAttendeeStatus(companyId, att.id, st) },
                    label = { Text(st.persianLabel) },
                  )
                }
              }
            }
          }
        }
      }
    }

    // Minutes Summary & Internal Approval Card
    RayaCard {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(RayaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Text("صورت‌جلسه و جمع‌بندی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        HorizontalDivider()
        OutlinedTextField(
          value = minutesSummary,
          onValueChange = { minutesSummary = it },
          label = { Text("متن خلاصه و مشروح صورت‌جلسه") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("minutes_summary_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("تایید داخلی صورت‌جلسه", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
              "این تایید صرفاً ثبت داخلی درون‌سازمانی است و جایگزین امضای الکترونیکی قانونی نمی‌باشد.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = minutesConfirmed,
            onCheckedChange = { minutesConfirmed = it },
            modifier = Modifier.testTag("minutes_confirmed_switch"),
          )
        }
        if (minutesConfirmed) {
          OutlinedTextField(
            value = confirmedByLabel,
            onValueChange = { confirmedByLabel = it },
            label = { Text("تاییدکننده") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("minutes_confirmed_by_input"),
          )
          OutlinedTextField(
            value = approvalNote,
            onValueChange = { approvalNote = it },
            label = { Text("یادداشت تایید داخلی") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Button(
          onClick = {
            viewModel.saveMeetingMinutes(
              companyId = companyId,
              meetingId = meeting.id,
              summaryText = minutesSummary,
              isConfirmed = minutesConfirmed,
              confirmedByLabel = confirmedByLabel,
              approvalNote = approvalNote,
            )
          },
          modifier = Modifier.testTag("save_minutes_button"),
        ) {
          Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("ذخیره صورت‌جلسه")
        }
      }
    }

    // Decisions & Convert to Project Task Card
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
            Icon(Icons.Outlined.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text("مصوبات و تبدیل به وظیفه پروژه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = { showDecisionDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_decision_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("ثبت مصوبه")
          }
        }
        HorizontalDivider()
        if (detail.decisions.isEmpty()) {
          Text("مصوبه‌ای برای این جلسه ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          detail.decisions.forEachIndexed { idx, decision ->
            val (dBg, dFg) = decisionStatusColors(decision.status)
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth().testTag("decision_card_${idx}"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(RayaSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = decision.actionItemTitle.ifBlank { decision.decisionText },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                  )
                  StatusBadge(decision.status.persianLabel, dBg, dFg)
                }
                if (decision.actionItemTitle.isNotBlank()) {
                  Text(decision.decisionText, style = MaterialTheme.typography.bodySmall)
                }
                val metaText = buildString {
                  if (decision.responsibleLabel.isNotBlank()) {
                    append("مسئول: ${decision.responsibleLabel}")
                  }
                  decision.dueDateIso?.let { due ->
                    if (isNotEmpty()) append(" • ")
                    append("مهلت: ${JalaliCalendarConverter.formatIsoDate(due, calendarSystem, numeralMode, false)}")
                  }
                }
                if (metaText.isNotBlank()) {
                  Text(
                    formatAppDigits(metaText),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (decision.convertedTaskId != null) {
                    StatusBadge(
                      label = formatAppDigits(
                        "وظیفه ایجادشده: ${decision.convertedTaskCode ?: ""} ${decision.convertedTaskTitle ?: ""}".trim(),
                      ),
                      containerColor = RayaColors.StatusSuccessBg,
                      contentColor = RayaColors.StatusSuccess,
                      modifier = Modifier.testTag("converted_task_badge_${idx}"),
                    )
                  } else {
                    Button(
                      onClick = {
                        if (meeting.projectId != null) {
                          viewModel.convertDecisionToTask(companyId, decision.id)
                        } else {
                          convertingDecisionNeedingProject = decision
                        }
                      },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("convert_decision_button_${idx}"),
                    ) {
                      Icon(Icons.Outlined.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("تبدیل به وظیفه پروژه")
                    }
                  }
                  Row {
                    IconButton(
                      onClick = { editingDecision = decision },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Outlined.Edit, contentDescription = "ویرایش مصوبه")
                    }
                    IconButton(
                      onClick = { viewModel.deleteMeetingDecision(companyId, decision.id) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف مصوبه", tint = RayaColors.StatusDanger)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Meeting Attachments Card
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
            Text("پیوست‌های جلسه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = { attachLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_meeting_attachment_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("افزودن پیوست")
          }
        }
        HorizontalDivider()
        if (detail.attachments.isEmpty()) {
          Text("پیوستی برای این جلسه ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Icon(Icons.Outlined.Preview, contentDescription = "پیش‌نمایش پیوست")
              }
              IconButton(
                onClick = {
                  pendingExportFile = file
                  exportLauncher.launch(file.originalName)
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Outlined.Download, contentDescription = "خروجی پیوست")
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

  if (showAttendeeDialog) {
    MeetingAttendeeDialog(
      people = people,
      projectMembers = projectMembers,
      projectRoles = projectRoles,
      onDismiss = { showAttendeeDialog = false },
      onSave = { personId, label, role, st ->
        viewModel.addMeetingAttendee(companyId, meeting.id, personId, label, role, st) {
          showAttendeeDialog = false
        }
      },
    )
  }

  if (showDecisionDialog || editingDecision != null) {
    MeetingDecisionDialog(
      meetingId = meeting.id,
      initial = editingDecision,
      calendarSystem = calendarSystem,
      people = people,
      projectMembers = projectMembers,
      onDismiss = {
        showDecisionDialog = false
        editingDecision = null
      },
      onSave = { input ->
        viewModel.saveMeetingDecision(companyId, input) {
          showDecisionDialog = false
          editingDecision = null
        }
      },
    )
  }

  convertingDecisionNeedingProject?.let { dec ->
    ConvertDecisionProjectDialog(
      decision = dec,
      projects = projects,
      onDismiss = { convertingDecisionNeedingProject = null },
      onConfirmConvert = { projId ->
        viewModel.convertDecisionToTask(companyId, dec.id, overrideProjectId = projId) {
          convertingDecisionNeedingProject = null
        }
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

@Composable
private fun meetingStatusColors(status: MeetingStatus) = when (status) {
  MeetingStatus.SCHEDULED -> RayaColors.StatusInfoBg to RayaColors.StatusInfo
  MeetingStatus.HELD -> RayaColors.StatusSuccessBg to RayaColors.StatusSuccess
  MeetingStatus.CANCELLED -> RayaColors.StatusDangerBg to RayaColors.StatusDanger
}

@Composable
private fun decisionStatusColors(status: DecisionStatus) = when (status) {
  DecisionStatus.PENDING -> RayaColors.StatusWarningBg to RayaColors.StatusWarning
  DecisionStatus.CONVERTED_TO_TASK -> RayaColors.StatusInfoBg to RayaColors.StatusInfo
  DecisionStatus.DONE -> RayaColors.StatusSuccessBg to RayaColors.StatusSuccess
}
