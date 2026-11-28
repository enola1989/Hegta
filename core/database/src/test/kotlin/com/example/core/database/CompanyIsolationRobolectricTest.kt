package com.example.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.database.master.MasterDatabase
import com.example.core.model.CalendarSystemType
import com.example.core.model.PinVerificationResult
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompanyIsolationRobolectricTest {

  private lateinit var context: Context
  private lateinit var masterDb: MasterDatabase
  private lateinit var storageManager: ScopedStorageManager
  private lateinit var sessionManager: CompanySessionManager
  private lateinit var masterRepo: MasterRepository
  private lateinit var workspaceRepo: CompanyWorkspaceRepository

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
    workspaceRepo = CompanyWorkspaceRepository(sessionManager, masterRepo, storageManager, testDispatchers)
  }

  @After
  fun tearDown() {
    runBlocking {
      sessionManager.closeCurrentCompany()
    }
    masterDb.close()
    storageManager.appPrivateRoot.deleteRecursively()
  }

  @Test
  fun `companies have completely isolated SQLite databases and switching enforces context`() = runBlocking {
    val resA = masterRepo.createOrUpdateCompany(
      CreateOrUpdateCompanyInput(
        name = "شرکت آلفا",
        internalCode = "ALPHA-01",
        industry = "فناوری اطلاعات",
        defaultCalendar = CalendarSystemType.JALALI,
      ),
    )
    val resB = masterRepo.createOrUpdateCompany(
      CreateOrUpdateCompanyInput(
        name = "شرکت بتا",
        internalCode = "BETA-02",
        industry = "عمران",
        defaultCalendar = CalendarSystemType.GREGORIAN,
      ),
    )

    assertTrue(resA is AppResult.Success)
    assertTrue(resB is AppResult.Success)
    val companyA = (resA as AppResult.Success).data
    val companyB = (resB as AppResult.Success).data

    // Verify independent database files exist
    assertTrue(storageManager.getCompanyDatabaseFile(companyA.storageDirName).exists())
    assertTrue(storageManager.getCompanyDatabaseFile(companyB.storageDirName).exists())

    // Open Company A and add a department
    assertTrue(sessionManager.openCompany(companyA.id) is AppResult.Success)
    assertTrue(
      workspaceRepo.saveDepartment(
        companyId = companyA.id,
        name = "واحد مهندسی نرم‌افزار",
        code = "ENG-1",
      ) is AppResult.Success,
    )
    val deptsA = workspaceRepo.observeDepartments(companyA.id).first()
    assertEquals(1, deptsA.size)

    // Switch to Company B -> Company B must have 0 departments, and Company A context must be rejected
    assertTrue(sessionManager.openCompany(companyB.id) is AppResult.Success)
    val deptsB = workspaceRepo.observeDepartments(companyB.id).first()
    assertEquals(0, deptsB.size)

    var contextMismatchDetected = false
    try {
      workspaceRepo.observeDepartments(companyA.id)
    } catch (_: IllegalStateException) {
      contextMismatchDetected = true
    }
    assertTrue("Expected CompanyContext mismatch exception", contextMismatchDetected)

    // Soft delete in Company A after switching back leaves active list clean
    assertTrue(sessionManager.openCompany(companyA.id) is AppResult.Success)
    workspaceRepo.deleteDepartment(companyA.id, deptsA.first().id)
    assertEquals(0, workspaceRepo.observeDepartments(companyA.id).first().size)
  }

  @Test
  fun `PIN setup, lockout after 5 failures, and recovery reset work reliably`() = runBlocking {
    val setupRes = masterRepo.configurePin("2580".toCharArray(), enableBiometric = false)
    assertTrue(setupRes is AppResult.Success)
    val recoveryCode = (setupRes as AppResult.Success).data

    // 4 wrong attempts -> Invalid with remaining attempts
    repeat(4) { idx ->
      val res = masterRepo.verifyPin("0000".toCharArray(), elapsedRealtimeMs = 10_000L)
      assertTrue(res is PinVerificationResult.Invalid)
      assertEquals(4 - idx, (res as PinVerificationResult.Invalid).remainingAttempts)
    }

    // 5th wrong attempt triggers lockout
    val fifth = masterRepo.verifyPin("0000".toCharArray(), elapsedRealtimeMs = 10_000L)
    assertTrue(fifth is PinVerificationResult.Invalid)
    assertEquals(30L, (fifth as PinVerificationResult.Invalid).lockoutSeconds)

    // Attempt during lockout is blocked even with correct PIN
    val blocked = masterRepo.verifyPin("2580".toCharArray(), elapsedRealtimeMs = 15_000L)
    assertTrue(blocked is PinVerificationResult.LockedOut)

    // Reset with recovery code unlocks and sets new PIN
    val resetRes = masterRepo.resetPinWithRecoveryCode(recoveryCode, "9988".toCharArray())
    assertTrue(resetRes is AppResult.Success)
    assertTrue(masterRepo.verifyPin("9988".toCharArray(), elapsedRealtimeMs = 50_000L) is PinVerificationResult.Success)
  }
}
