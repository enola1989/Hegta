package com.example.core.database

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.database.company.CompanyDatabase
import com.example.core.database.company.CompanyDatabaseMigrations
import com.example.core.database.master.MasterDatabase
import com.example.core.model.AttendanceStatus
import com.example.core.model.DecisionStatus
import com.example.core.model.DocumentType
import com.example.core.model.EntityOwnerType
import com.example.core.model.MeetingStatus
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DocsAndMeetingsMigrationAndRepoTest {

  @get:Rule
  val migrationHelper = MigrationTestHelper(
    InstrumentationRegistry.getInstrumentation(),
    CompanyDatabase::class.java,
    emptyList(),
    FrameworkSQLiteOpenHelperFactory(),
  )

  private lateinit var context: Context
  private lateinit var masterDb: MasterDatabase
  private lateinit var storageManager: ScopedStorageManager
  private lateinit var sessionManager: CompanySessionManager
  private lateinit var masterRepo: MasterRepository
  private lateinit var projectRepo: ProjectRepository
  private lateinit var peopleRepo: PeopleAndAssetsRepository
  private lateinit var docsRepo: DocsAndMeetingsRepository

  private val testDispatchers = object : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Unconfined
    override val io: CoroutineDispatcher = Dispatchers.Unconfined
    override val default: CoroutineDispatcher = Dispatchers.Unconfined
  }

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    storageManager = ScopedStorageManager(context, testDispatchers)
    storageManager.appPrivateRoot.deleteRecursively()
    masterDb = Room.inMemoryDatabaseBuilder(context, MasterDatabase::class.java)
      .allowMainThreadQueries()
      .addCallback(MasterDatabase.foreignKeyCallback)
      .build()
    sessionManager = CompanySessionManager(context, masterDb, storageManager, testDispatchers)
    masterRepo = MasterRepository(masterDb, storageManager, sessionManager, testDispatchers)
    projectRepo = ProjectRepository(sessionManager, testDispatchers)
    peopleRepo = PeopleAndAssetsRepository(sessionManager, storageManager, testDispatchers)
    docsRepo = DocsAndMeetingsRepository(sessionManager, storageManager, testDispatchers)
  }

  @After
  fun tearDown() {
    runBlocking { sessionManager.closeCurrentCompany() }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `AC-21 migration 3 to 4 preserves v3 projects and people and creates Phase 4 tables`() {
    val dbName = "migration_company_v3_v4.db"
    migrationHelper.createDatabase(dbName, 3).apply {
      execSQL(
        """
        INSERT INTO projects (
          id, code, name, description, manager_person_id, manager_label, calendar_id,
          start_date_iso, planned_end_date_iso, actual_end_date_iso, priority, status,
          progress_percent, progress_mode, is_template, created_at, updated_at, deleted_at
        ) VALUES (
          'proj-v3-1', 'PRJ-V3', 'پروژه نسخه ۳', '', NULL, 'مدیر پروژه', NULL,
          '2026-01-01', '2026-09-01', NULL, 'HIGH', 'ACTIVE',
          50.0, 'WEIGHTED_AUTO', 0, 1000, 1000, NULL
        )
        """.trimIndent(),
      )
      execSQL(
        """
        INSERT INTO people (
          id, internal_code, full_name, job_title, department_id, department_label,
          phone, email, address, hire_date_iso, end_date_iso, collaboration_status,
          specialties_text, job_description, direct_manager_person_id, direct_manager_label,
          photo_relative_path, notes, created_at, updated_at, deleted_at
        ) VALUES (
          'person-v3-1', 'EMP-301', 'بهرام کریمی', 'مدیر فنی', NULL, '',
          '', '', '', '2024-01-01', NULL, 'ACTIVE',
          '', '', NULL, '', NULL, '', 1000, 1000, NULL
        )
        """.trimIndent(),
      )
      close()
    }

    val migratedDb = migrationHelper.runMigrationsAndValidate(
      dbName,
      4,
      true,
      CompanyDatabaseMigrations.MIGRATION_3_4,
    )

    migratedDb.query("SELECT name FROM projects WHERE id = 'proj-v3-1'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("پروژه نسخه ۳", cursor.getString(0))
    }
    migratedDb.query("SELECT full_name FROM people WHERE id = 'person-v3-1'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("بهرام کریمی", cursor.getString(0))
    }

    migratedDb.execSQL(
      """
      INSERT INTO documents (
        id, document_number, title, document_type, doc_date_iso, issuer, recipient,
        project_id, project_label, related_person_id, related_person_label,
        category, tags_json, description, current_version_number,
        created_at, updated_at, deleted_at
      ) VALUES (
        'doc-v4-1', 'DOC-400', 'قرارداد نمونه', 'CONTRACT', '2026-03-01', 'شرکت', 'پیمانکار',
        'proj-v3-1', 'پروژه نسخه ۳', 'person-v3-1', 'بهرام کریمی',
        'حقوقی', '["قرارداد"]', '', 1, 2000, 2000, NULL
      )
      """.trimIndent(),
    )
    migratedDb.query("SELECT title FROM documents WHERE id = 'doc-v4-1'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("قرارداد نمونه", cursor.getString(0))
    }
    migratedDb.close()
  }

  @Test
  fun `documents versioning stores files inside isolated Documents folder outside sqlite`() = runBlocking {
    val company = (
      masterRepo.createOrUpdateCompany(
        CreateOrUpdateCompanyInput(
          name = "شرکت اسناد رایا",
          internalCode = "DOC-CO",
          industry = "ساختمان",
        ),
      ) as AppResult.Success
      ).data
    sessionManager.openCompany(company.id)

    val projectId = (
      projectRepo.saveProject(
        company.id,
        SaveProjectInput(
          code = "PRJ-DOC",
          name = "پروژه قراردادها",
          startDateIso = "2026-01-01",
          plannedEndDateIso = "2026-12-30",
        ),
      ) as AppResult.Success
      ).data.id

    val docId = (
      docsRepo.saveDocument(
        company.id,
        SaveDocumentInput(
          documentNumber = "CNT-1405-01",
          title = "قرارداد اجرای فاز اول",
          documentType = DocumentType.CONTRACT,
          docDateIso = "2026-04-10",
          issuer = "دفتر مرکزی",
          recipient = "پیمانکار اجرایی",
          projectId = projectId,
          tags = listOf("قرارداد", "فاز_اول"),
        ),
      ) as AppResult.Success
      ).data

    val tempV1 = File(context.cacheDir, "contract_v1.txt").apply {
      writeText("Contract version 1 text payload")
    }
    val tempV2 = File(context.cacheDir, "contract_v2.pdf").apply {
      writeText("%PDF-1.4 sample payload v2")
    }

    val v1 = (
      docsRepo.importDocumentVersion(
        companyId = company.id,
        documentId = docId,
        sourceUri = Uri.fromFile(tempV1),
        changeNote = "پیش‌نویس اولیه",
        createdByLabel = "نگارنده",
      ) as AppResult.Success
      ).data
    val v2 = (
      docsRepo.importDocumentVersion(
        companyId = company.id,
        documentId = docId,
        sourceUri = Uri.fromFile(tempV2),
        changeNote = "اصلاحیه نهایی",
        createdByLabel = "مدیر حقوقی",
      ) as AppResult.Success
      ).data

    assertEquals(1, v1.versionNumber)
    assertEquals(2, v2.versionNumber)
    assertTrue(v1.attachmentMeta!!.relativePath.startsWith("Documents/"))
    assertTrue(v2.attachmentMeta!!.relativePath.startsWith("Documents/"))

    val detail = docsRepo.observeDocumentDetail(company.id, docId).first()
    assertNotNull(detail)
    assertEquals(2, detail!!.document.currentVersionNumber)
    assertEquals(2, detail.versions.size)
    assertEquals("پروژه قراردادها", detail.document.projectName)
    assertTrue(docsRepo.resolveStoredFile(company.id, v2.attachmentMeta!!.relativePath)!!.exists())
  }

  @Test
  fun `meeting minutes and atomic decision to task conversion integrates with project tasks and isolates companies`() = runBlocking {
    val companyA = (
      masterRepo.createOrUpdateCompany(
        CreateOrUpdateCompanyInput(name = "شرکت آلفا", internalCode = "ALPHA-4", industry = "فناوری"),
      ) as AppResult.Success
      ).data
    val companyB = (
      masterRepo.createOrUpdateCompany(
        CreateOrUpdateCompanyInput(name = "شرکت بتا", internalCode = "BETA-4", industry = "فناوری"),
      ) as AppResult.Success
      ).data

    sessionManager.openCompany(companyA.id)

    val projectId = (
      projectRepo.saveProject(
        companyA.id,
        SaveProjectInput(
          code = "PRJ-MTG",
          name = "پروژه هماهنگی",
          startDateIso = "2026-01-01",
          plannedEndDateIso = "2026-12-30",
        ),
      ) as AppResult.Success
      ).data.id

    val personId = (
      peopleRepo.savePerson(
        companyA.id,
        SavePersonInput(
          internalCode = "P-401",
          fullName = "مهسا تهرانی",
          hireDateIso = "2024-01-01",
        ),
      ) as AppResult.Success
      ).data.id

    val meetingId = (
      docsRepo.saveMeeting(
        companyA.id,
        SaveMeetingInput(
          title = "جلسه بازنگری فنی",
          meetingDateIso = "2026-05-10",
          startTimeLabel = "10:00",
          endTimeLabel = "11:30",
          location = "اتاق جلسات ۲",
          organizerPersonId = personId,
          projectId = projectId,
          agendaText = "بررسی برنامه تحویل",
          status = MeetingStatus.HELD,
        ),
      ) as AppResult.Success
      ).data

    val attRes = docsRepo.addMeetingAttendee(
      companyId = companyA.id,
      meetingId = meetingId,
      personId = personId,
      attendeeLabel = "مهسا تهرانی",
      roleTitle = "سرپرست تیم",
      status = AttendanceStatus.PRESENT,
    )
    assertTrue(attRes is AppResult.Success)

    val minRes = docsRepo.saveMeetingMinutes(
      companyId = companyA.id,
      meetingId = meetingId,
      summaryText = "جمع‌بندی زمان‌بندی فاز اجرایی تایید شد.",
      isConfirmed = true,
      confirmedByLabel = "مهسا تهرانی",
      approvalNote = "تایید در پایان جلسه",
    )
    assertTrue(minRes is AppResult.Success)

    val decisionId = (
      docsRepo.saveMeetingDecision(
        companyA.id,
        SaveMeetingDecisionInput(
          meetingId = meetingId,
          decisionText = "تهیه چک‌لیست تحویل سرورها تا پایان هفته",
          actionItemTitle = "تدوین چک‌لیست تحویل",
          responsiblePersonId = personId,
          dueDateIso = "2026-05-15",
        ),
      ) as AppResult.Success
      ).data

    val attachFile = File(context.cacheDir, "agenda_ref.txt").apply { writeText("Agenda reference") }
    val attachRes = docsRepo.importEntityAttachment(
      companyId = companyA.id,
      ownerType = EntityOwnerType.MEETING,
      ownerId = meetingId,
      sourceUri = Uri.fromFile(attachFile),
    )
    assertTrue(attachRes is AppResult.Success)

    // Convert decision atomically to a real TaskEntity
    val convertedTaskId = (
      docsRepo.convertDecisionToTask(companyA.id, decisionId) as AppResult.Success
      ).data

    val meetingDetail = docsRepo.observeMeetingDetail(companyA.id, meetingId).first()
    assertNotNull(meetingDetail)
    assertEquals(1, meetingDetail!!.attendees.size)
    assertTrue(meetingDetail.minutes!!.isConfirmed)
    assertEquals(1, meetingDetail.attachments.size)

    val decision = meetingDetail.decisions.single()
    assertEquals(DecisionStatus.CONVERTED_TO_TASK, decision.status)
    assertEquals(convertedTaskId, decision.convertedTaskId)
    assertEquals("تدوین چک‌لیست تحویل", decision.convertedTaskTitle)

    val projectDetail = projectRepo.observeProjectDetail(companyA.id, projectId).first()
    assertNotNull(projectDetail)
    assertTrue(projectDetail!!.tasks.any { it.id == convertedTaskId && it.title == "تدوین چک‌لیست تحویل" })
    assertTrue(projectDetail.relatedMeetings.any { it.id == meetingId })

    // Cross-company isolation check (AC-02)
    sessionManager.openCompany(companyB.id)
    assertTrue(docsRepo.observeDocuments(companyB.id).first().isEmpty())
    assertTrue(docsRepo.observeMeetings(companyB.id).first().isEmpty())
  }
}
