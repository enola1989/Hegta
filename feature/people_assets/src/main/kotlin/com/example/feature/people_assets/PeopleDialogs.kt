package com.example.feature.people_assets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.example.core.database.SavePerformanceReviewInput
import com.example.core.database.SavePersonInput
import com.example.core.database.SaveQualificationInput
import com.example.core.database.SaveWorkHistoryInput
import com.example.core.designsystem.RayaDateField
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.CalendarSystemType
import com.example.core.model.CollaborationStatus
import com.example.core.model.Department
import com.example.core.model.PerformanceCriterionScore
import com.example.core.model.PersonItem
import com.example.core.model.ProjectItem
import com.example.core.model.SkillItem
import com.example.core.model.WorkHistoryEventType
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonEditorDialog(
  initial: PersonItem?,
  departments: List<Department>,
  otherPeople: List<PersonItem>,
  calendarSystem: CalendarSystemType,
  onDismiss: () -> Unit,
  onSave: (SavePersonInput) -> Unit,
) {
  val key = initial?.id ?: "new_person"
  var fullName by rememberSaveable(key) { mutableStateOf(initial?.fullName.orEmpty()) }
  var internalCode by rememberSaveable(key) {
    mutableStateOf(initial?.internalCode ?: "EMP-${(100..999).random()}")
  }
  var jobTitle by rememberSaveable(key) { mutableStateOf(initial?.jobTitle.orEmpty()) }
  var selectedDeptId by rememberSaveable(key) { mutableStateOf(initial?.departmentId) }
  var phone by rememberSaveable(key) { mutableStateOf(initial?.phone.orEmpty()) }
  var email by rememberSaveable(key) { mutableStateOf(initial?.email.orEmpty()) }
  var address by rememberSaveable(key) { mutableStateOf(initial?.address.orEmpty()) }
  var hireDate by rememberSaveable(key) {
    mutableStateOf(initial?.hireDateIso ?: LocalDate.now().toString())
  }
  var hasEndDate by rememberSaveable(key) { mutableStateOf(initial?.endDateIso != null) }
  var endDate by rememberSaveable(key) {
    mutableStateOf(initial?.endDateIso ?: LocalDate.now().toString())
  }
  var status by rememberSaveable(key) {
    mutableStateOf(initial?.collaborationStatus ?: CollaborationStatus.ACTIVE)
  }
  var specialties by rememberSaveable(key) { mutableStateOf(initial?.specialtiesText.orEmpty()) }
  var jobDescription by rememberSaveable(key) { mutableStateOf(initial?.jobDescription.orEmpty()) }
  var selectedManagerId by rememberSaveable(key) { mutableStateOf(initial?.directManagerPersonId) }
  var managerLabel by rememberSaveable(key) { mutableStateOf(initial?.directManagerLabel.orEmpty()) }
  var notes by rememberSaveable(key) { mutableStateOf(initial?.notes.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "افزودن پرسنل جدید" else "ویرایش پرونده پرسنل") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("نام و نام خانوادگی *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("person_name_input"),
        )
        OutlinedTextField(
          value = internalCode,
          onValueChange = { internalCode = it },
          label = { Text("شناسه داخلی پرسنل *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("person_code_input"),
        )
        OutlinedTextField(
          value = jobTitle,
          onValueChange = { jobTitle = it },
          label = { Text("عنوان شغلی") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("person_job_title_input"),
        )
        if (departments.isNotEmpty()) {
          Text("واحد سازمانی:", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            FilterChip(
              selected = selectedDeptId == null,
              onClick = { selectedDeptId = null },
              label = { Text("بدون واحد") },
            )
            departments.forEach { dept ->
              FilterChip(
                selected = selectedDeptId == dept.id,
                onClick = { selectedDeptId = dept.id },
                label = { Text(dept.name) },
              )
            }
          }
        }
        Text("وضعیت همکاری:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          CollaborationStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.persianLabel) },
            )
          }
        }
        RayaDateField(
          label = "تاریخ شروع همکاری",
          isoDate = hireDate,
          calendarSystem = calendarSystem,
          onDateChange = { hireDate = it },
        )
        FilterChip(
          selected = hasEndDate,
          onClick = { hasEndDate = !hasEndDate },
          label = { Text(if (hasEndDate) "دارای تاریخ پایان همکاری" else "همکاری مستمر (بدون تاریخ پایان)") },
        )
        if (hasEndDate) {
          RayaDateField(
            label = "تاریخ پایان همکاری",
            isoDate = endDate,
            calendarSystem = calendarSystem,
            onDateChange = { endDate = it },
          )
        }
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("شماره تماس") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("ایمیل") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text("نشانی") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = specialties,
          onValueChange = { specialties = it },
          label = { Text("تخصص‌ها") },
          modifier = Modifier.fillMaxWidth().testTag("person_specialties_input"),
        )
        OutlinedTextField(
          value = jobDescription,
          onValueChange = { jobDescription = it },
          label = { Text("شرح وظایف") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = managerLabel,
          onValueChange = {
            managerLabel = it
            selectedManagerId = null
          },
          label = { Text("مدیر مستقیم") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        val candidateManagers = otherPeople.filter { it.id != initial?.id }
        if (candidateManagers.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            candidateManagers.take(4).forEach { mgr ->
              FilterChip(
                selected = selectedManagerId == mgr.id,
                onClick = {
                  selectedManagerId = mgr.id
                  managerLabel = mgr.fullName
                },
                label = { Text(mgr.fullName) },
              )
            }
          }
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("یادداشت‌ها") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SavePersonInput(
              id = initial?.id,
              internalCode = internalCode,
              fullName = fullName,
              jobTitle = jobTitle,
              departmentId = selectedDeptId,
              phone = phone,
              email = email,
              address = address,
              hireDateIso = hireDate,
              endDateIso = if (hasEndDate) endDate else null,
              collaborationStatus = status,
              specialtiesText = specialties,
              jobDescription = jobDescription,
              directManagerPersonId = selectedManagerId,
              directManagerLabel = managerLabel,
              notes = notes,
            ),
          )
        },
        enabled = fullName.isNotBlank() && internalCode.isNotBlank() && (!hasEndDate || endDate >= hireDate),
        modifier = Modifier.testTag("save_person_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSkillDialog(
  existingSkills: List<SkillItem>,
  onDismiss: () -> Unit,
  onSave: (skillName: String, category: String, level: Int, years: Int) -> Unit,
) {
  var name by rememberSaveable { mutableStateOf("") }
  var category by rememberSaveable { mutableStateOf("تخصصی") }
  var level by rememberSaveable { mutableIntStateOf(4) }
  var yearsText by rememberSaveable { mutableStateOf("2") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("افزودن مهارت به پرونده") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("نام مهارت *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("skill_name_input"),
        )
        if (existingSkills.isNotEmpty()) {
          Text("انتخاب سریع از مهارت‌های ثبت‌شده:", style = MaterialTheme.typography.labelSmall)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            existingSkills.take(6).forEach { sk ->
              FilterChip(
                selected = name == sk.name,
                onClick = {
                  name = sk.name
                  category = sk.category
                },
                label = { Text(sk.name) },
              )
            }
          }
        }
        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("دسته‌بندی مهارت") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(formatAppDigits("سطح تسلط: $level از ۵"), style = MaterialTheme.typography.labelMedium)
        Slider(
          value = level.toFloat(),
          onValueChange = { level = it.roundToInt().coerceIn(1, 5) },
          valueRange = 1f..5f,
          steps = 3,
        )
        OutlinedTextField(
          value = yearsText,
          onValueChange = { yearsText = it },
          label = { Text("سابقه تجربه (سال)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, category, level, yearsText.toIntOrNull()?.coerceAtLeast(0) ?: 0) },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("save_skill_button"),
      ) {
        Text("ثبت مهارت")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@Composable
fun AddQualificationDialog(
  personId: String,
  calendarSystem: CalendarSystemType,
  onDismiss: () -> Unit,
  onSave: (SaveQualificationInput) -> Unit,
) {
  var title by rememberSaveable { mutableStateOf("") }
  var issuer by rememberSaveable { mutableStateOf("") }
  var code by rememberSaveable { mutableStateOf("") }
  var obtainedDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
  var notes by rememberSaveable { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ثبت مدرک / گواهینامه") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان مدرک یا گواهینامه *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("qualification_title_input"),
        )
        OutlinedTextField(
          value = issuer,
          onValueChange = { issuer = it },
          label = { Text("مرجع صادرکننده") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = code,
          onValueChange = { code = it },
          label = { Text("شماره مدرک") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        RayaDateField(
          label = "تاریخ اخذ",
          isoDate = obtainedDate,
          calendarSystem = calendarSystem,
          onDateChange = { obtainedDate = it },
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("توضیحات") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveQualificationInput(
              personId = personId,
              title = title,
              issuer = issuer,
              obtainedDateIso = obtainedDate,
              certificateCode = code,
              notes = notes,
            ),
          )
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_qualification_button"),
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddWorkHistoryDialog(
  personId: String,
  projects: List<ProjectItem>,
  calendarSystem: CalendarSystemType,
  onDismiss: () -> Unit,
  onSave: (SaveWorkHistoryInput) -> Unit,
) {
  var eventType by rememberSaveable { mutableStateOf(WorkHistoryEventType.PROJECT_CONTRIBUTION) }
  var title by rememberSaveable { mutableStateOf("") }
  var roleOrDept by rememberSaveable { mutableStateOf("") }
  var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
  var eventDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
  var details by rememberSaveable { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ثبت سابقه کاری / آموزشی") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        Text("نوع سابقه:", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
          WorkHistoryEventType.entries.forEach { t ->
            FilterChip(
              selected = eventType == t,
              onClick = { eventType = t },
              label = { Text(t.persianLabel) },
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان سابقه *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("work_history_title_input"),
        )
        OutlinedTextField(
          value = roleOrDept,
          onValueChange = { roleOrDept = it },
          label = { Text("سمت / واحد مرتبط") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (projects.isNotEmpty()) {
          Text("پروژه مرتبط (اختیاری):", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            FilterChip(
              selected = selectedProjectId == null,
              onClick = { selectedProjectId = null },
              label = { Text("هیچ‌کدام") },
            )
            projects.take(6).forEach { p ->
              FilterChip(
                selected = selectedProjectId == p.id,
                onClick = { selectedProjectId = p.id },
                label = { Text(p.name) },
              )
            }
          }
        }
        RayaDateField(
          label = "تاریخ ثبت سابقه",
          isoDate = eventDate,
          calendarSystem = calendarSystem,
          onDateChange = { eventDate = it },
        )
        OutlinedTextField(
          value = details,
          onValueChange = { details = it },
          label = { Text("جزئیات و شرح") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SaveWorkHistoryInput(
              personId = personId,
              eventType = eventType,
              title = title,
              roleOrDepartment = roleOrDept,
              relatedProjectId = selectedProjectId,
              eventDateIso = eventDate,
              details = details,
            ),
          )
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.testTag("save_work_history_button"),
      ) {
        Text("ثبت")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@Composable
fun AddPerformanceReviewDialog(
  personId: String,
  calendarSystem: CalendarSystemType,
  onDismiss: () -> Unit,
  onSave: (SavePerformanceReviewInput) -> Unit,
) {
  var periodLabel by rememberSaveable { mutableStateOf("دوره فصلی جاری") }
  var reviewDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
  var reviewerLabel by rememberSaveable { mutableStateOf("") }
  var strengths by rememberSaveable { mutableStateOf("") }
  var improvements by rememberSaveable { mutableStateOf("") }
  var summaryNotes by rememberSaveable { mutableStateOf("") }
  var customCriterionName by rememberSaveable { mutableStateOf("") }

  val criteria = remember {
    mutableStateListOf(
      PerformanceCriterionScore("کیفیت کار", 85.0, 1.0),
      PerformanceCriterionScore("زمان‌بندی", 80.0, 1.0),
      PerformanceCriterionScore("مسئولیت‌پذیری", 90.0, 1.0),
      PerformanceCriterionScore("همکاری تیمی", 85.0, 1.0),
      PerformanceCriterionScore("تخصص", 88.0, 1.0),
      PerformanceCriterionScore("تحقق اهداف", 82.0, 1.0),
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ثبت ارزیابی عملکرد دوره‌ای") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      ) {
        OutlinedTextField(
          value = periodLabel,
          onValueChange = { periodLabel = it },
          label = { Text("عنوان دوره ارزیابی *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("review_period_input"),
        )
        OutlinedTextField(
          value = reviewerLabel,
          onValueChange = { reviewerLabel = it },
          label = { Text("ارزیابی‌کننده") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        RayaDateField(
          label = "تاریخ ارزیابی",
          isoDate = reviewDate,
          calendarSystem = calendarSystem,
          onDateChange = { reviewDate = it },
        )
        HorizontalDivider()
        Text("امتیاز معیارهای قابل تنظیم (۰ تا ۱۰۰):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        criteria.forEachIndexed { idx, item ->
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(item.criterionName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Text(
                formatAppDigits("${item.score.roundToInt()}%"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = item.score.toFloat(),
              onValueChange = { newVal ->
                criteria[idx] = item.copy(score = newVal.roundToInt().toDouble())
              },
              valueRange = 0f..100f,
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = customCriterionName,
            onValueChange = { customCriterionName = it },
            label = { Text("افزودن معیار اختصاصی") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = {
              val clean = customCriterionName.trim()
              if (clean.isNotEmpty() && criteria.none { it.criterionName == clean }) {
                criteria.add(PerformanceCriterionScore(clean, 80.0, 1.0))
                customCriterionName = ""
              }
            },
          ) {
            Text("افزودن")
          }
        }
        OutlinedTextField(
          value = strengths,
          onValueChange = { strengths = it },
          label = { Text("نقاط قوت") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = improvements,
          onValueChange = { improvements = it },
          label = { Text("زمینه‌های بهبود") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = summaryNotes,
          onValueChange = { summaryNotes = it },
          label = { Text("جمع‌بندی") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            SavePerformanceReviewInput(
              personId = personId,
              periodLabel = periodLabel,
              reviewDateIso = reviewDate,
              reviewerLabel = reviewerLabel,
              criteriaScores = criteria.toList(),
              strengths = strengths,
              improvements = improvements,
              summaryNotes = summaryNotes,
            ),
          )
        },
        enabled = periodLabel.isNotBlank() && criteria.isNotEmpty(),
        modifier = Modifier.testTag("save_review_button"),
      ) {
        Text("ثبت ارزیابی")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}
