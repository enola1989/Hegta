package com.example.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.common.UuidGenerator
import com.example.core.database.company.ActivityLogEntity
import com.example.core.database.company.CalendarEntity
import com.example.core.database.company.CompanyDatabase
import com.example.core.database.company.CompanyDatabaseMigrations
import com.example.core.database.company.CompanyProfileEntity
import com.example.core.database.company.WorkScheduleEntity
import com.example.core.database.master.CompanyEntity
import com.example.core.database.master.MasterDatabase
import com.example.core.database.master.SchemaRegistryEntity
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanyContext
import com.example.core.model.CompanySessionState
import com.example.core.security.SafeLogger
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Manages the active CompanyContext and guarantees complete database & memory isolation
 * when opening or switching between independent company databases.
 */
class CompanySessionManager(
  private val context: Context,
  private val masterDatabase: MasterDatabase,
  private val storageManager: ScopedStorageManager,
  private val dispatchers: DispatcherProvider,
) {
  private val sessionMutex = Mutex()

  private val _sessionState = MutableStateFlow<CompanySessionState>(CompanySessionState.None)
  val sessionState: StateFlow<CompanySessionState> = _sessionState.asStateFlow()

  private var activeDatabase: CompanyDatabase? = null
  private var activeCompanyScope: CoroutineScope? = null

  suspend fun openCompany(companyId: String): AppResult<CompanyContext> = sessionMutex.withLock {
    withContext(dispatchers.io) {
      try {
        _sessionState.value = CompanySessionState.Switching(companyId)

        // 1. Cancel active company-scoped jobs and close previous database cleanly
        closeCurrentSessionLocked()

        // 2. Verify company exists and is active in Master registry
        val companyEntity = masterDatabase.companyDao().getCompanyById(companyId)
          ?: run {
            _sessionState.value = CompanySessionState.Error("شرکت انتخاب‌شده یافت نشد")
            return@withContext AppResult.Error("شرکت انتخاب‌شده یافت نشد")
          }

        if (!companyEntity.isActive) {
          _sessionState.value = CompanySessionState.Error("این شرکت غیرفعال است و ابتدا باید فعال شود")
          return@withContext AppResult.Error("این شرکت غیرفعال است و ابتدا باید فعال شود")
        }

        // 3. Ensure isolated directory and open company_<UUID>/company.db
        val dbFile = storageManager.getCompanyDatabaseFile(companyEntity.storageDirName)
        val db = buildCompanyDatabase(dbFile)

        // 4. Bootstrap initial profile, default calendar, and 7-day work schedule if needed
        bootstrapCompanyDatabaseIfEmpty(db, companyEntity)

        // 5. Record opening in master registry
        masterDatabase.companyDao().markCompanyOpened(companyId, System.currentTimeMillis())

        val newContext = CompanyContext(
          companyId = companyEntity.id,
          companyName = companyEntity.name,
          storageDirName = companyEntity.storageDirName,
          dbFileName = companyEntity.dbFilename,
          brandColorHex = companyEntity.brandColorHex,
          defaultCalendar = runCatching {
            CalendarSystemType.valueOf(companyEntity.defaultCalendar)
          }.getOrDefault(CalendarSystemType.JALALI),
          sessionToken = UuidGenerator.newId(),
        )

        activeDatabase = db
        activeCompanyScope = CoroutineScope(SupervisorJob() + dispatchers.io)
        _sessionState.value = CompanySessionState.Active(newContext)
        SafeLogger.info("Company session opened")
        AppResult.Success(newContext)
      } catch (e: Exception) {
        SafeLogger.error("Failed to open company session", e::class.simpleName)
        _sessionState.value = CompanySessionState.Error("خطا در باز کردن پایگاه داده شرکت")
        AppResult.Error("خطا در باز کردن پایگاه داده شرکت", e)
      }
    }
  }

  suspend fun closeCurrentCompany() = sessionMutex.withLock {
    withContext(dispatchers.io) {
      closeCurrentSessionLocked()
      _sessionState.value = CompanySessionState.None
      SafeLogger.info("Company session closed")
    }
  }

  suspend fun initializeNewCompanyDatabase(companyEntity: CompanyEntity): AppResult<Unit> =
    withContext(dispatchers.io) {
      var tempDb: CompanyDatabase? = null
      try {
        val dbFile = storageManager.getCompanyDatabaseFile(companyEntity.storageDirName)
        tempDb = buildCompanyDatabase(dbFile)
        bootstrapCompanyDatabaseIfEmpty(tempDb, companyEntity)
        masterDatabase.schemaRegistryDao().insertSchemaVersion(
          SchemaRegistryEntity(
            id = UuidGenerator.newId(),
            dbScope = "COMPANY_${companyEntity.id}",
            version = CompanyDatabase.CURRENT_VERSION,
            description = "Company schema v${CompanyDatabase.CURRENT_VERSION}",
            appliedAt = System.currentTimeMillis(),
          ),
        )
        AppResult.Success(Unit)
      } catch (e: Exception) {
        SafeLogger.error("Failed to initialize new company DB", e::class.simpleName)
        AppResult.Error("خطا در ایجاد پایگاه داده مستقل شرکت", e)
      } finally {
        tempDb?.close()
      }
    }

  fun requireActiveDatabase(expectedCompanyId: String): Pair<CompanyContext, CompanyDatabase> {
    val state = _sessionState.value
    check(state is CompanySessionState.Active) {
      "No active company session"
    }
    check(state.context.companyId == expectedCompanyId) {
      "Company context mismatch: active=${state.context.companyId}, requested=$expectedCompanyId"
    }
    val db = activeDatabase ?: error("Company database is closed")
    return state.context to db
  }

  fun currentDatabaseOrNull(): CompanyDatabase? = activeDatabase

  private fun closeCurrentSessionLocked() {
    activeCompanyScope?.cancel()
    activeCompanyScope = null
    activeDatabase?.let { db ->
      try {
        if (db.isOpen) {
          db.close()
        }
      } catch (e: Exception) {
        SafeLogger.warn("Error closing previous company database: ${e::class.simpleName}")
      }
    }
    activeDatabase = null
  }

  private fun buildCompanyDatabase(dbFile: File): CompanyDatabase {
    return Room.databaseBuilder(
      context.applicationContext,
      CompanyDatabase::class.java,
      dbFile.absolutePath,
    )
      .addMigrations(*CompanyDatabaseMigrations.ALL_MIGRATIONS)
      .addCallback(CompanyDatabase.foreignKeyCallback)
      .build()
  }

  private suspend fun bootstrapCompanyDatabaseIfEmpty(
    db: CompanyDatabase,
    company: CompanyEntity,
  ) {
    val existing = db.companyProfileDao().getProfile()
    if (existing != null) return

    val now = System.currentTimeMillis()
    db.withTransaction {
      db.companyProfileDao().upsertProfile(
        CompanyProfileEntity(
          id = UuidGenerator.newId(),
          companyUuid = company.id,
          name = company.name,
          internalCode = company.internalCode,
          industry = company.industry,
          description = company.description,
          managerName = company.managerName,
          phone = company.phone,
          email = company.email,
          address = company.address,
          foundedDateIso = company.foundedDateIso,
          logoRelativePath = company.logoRelativePath,
          badgeRelativePath = company.badgeRelativePath,
          brandColorHex = company.brandColorHex,
          defaultCalendar = company.defaultCalendar,
          createdAt = now,
          updatedAt = now,
        ),
      )

      val calendarId = UuidGenerator.newId()
      db.calendarDao().upsertCalendar(
        CalendarEntity(
          id = calendarId,
          name = "تقویم اصلی شرکت",
          scope = "COMPANY",
          calendarSystem = company.defaultCalendar,
          timezoneId = "Asia/Tehran",
          isDefault = true,
          createdAt = now,
          updatedAt = now,
        ),
      )

      // 1 = Saturday .. 7 = Friday (Saturday-Wednesday working, Thursday half/working, Friday holiday)
      val defaultSchedules = (1..7).map { day ->
        WorkScheduleEntity(
          id = UuidGenerator.newId(),
          calendarId = calendarId,
          dayOfWeek = day,
          isWorkingDay = day != 7,
          startMinuteOfDay = 510, // 08:30
          endMinuteOfDay = if (day == 6) 780 else 1020, // Thursday 13:00, others 17:00
          breakMinutes = if (day == 6) 0 else 30,
          updatedAt = now,
        )
      }
      db.calendarDao().upsertWorkSchedules(defaultSchedules)

      db.activityLogDao().insert(
        ActivityLogEntity(
          id = UuidGenerator.newId(),
          entityType = "COMPANY",
          entityId = company.id,
          action = "CREATE",
          summary = "ایجاد پایگاه داده مستقل شرکت",
          occurredAtMs = now,
        ),
      )
    }
  }
}
