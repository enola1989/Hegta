package com.example.core.database

import android.os.SystemClock
import androidx.room.withTransaction
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.common.UuidGenerator
import com.example.core.database.master.AppSettingEntity
import com.example.core.database.master.CompanyEntity
import com.example.core.database.master.CompanyRegistryEntity
import com.example.core.database.master.MasterDatabase
import com.example.core.database.master.SchemaRegistryEntity
import com.example.core.database.master.SecuritySettingsEntity
import com.example.core.model.AppLanguage
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanySummary
import com.example.core.model.DashboardWidgetConfig
import com.example.core.model.DashboardWidgetType
import com.example.core.model.LockSettingsSummary
import com.example.core.model.NumeralMode
import com.example.core.model.PinVerificationResult
import com.example.core.model.ThemePreference
import com.example.core.security.PinHasher
import com.example.core.security.SafeLogger
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class CreateOrUpdateCompanyInput(
  val id: String? = null,
  val name: String,
  val internalCode: String,
  val industry: String,
  val description: String = "",
  val managerName: String = "",
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val foundedDateIso: String? = null,
  val brandColorHex: String = "#134E4A",
  val defaultCalendar: CalendarSystemType = CalendarSystemType.JALALI,
  val isActive: Boolean = true,
)

class MasterRepository(
  private val masterDb: MasterDatabase,
  private val storageManager: ScopedStorageManager,
  private val sessionManager: CompanySessionManager,
  private val dispatchers: DispatcherProvider,
) {
  companion object {
    private const val KEY_THEME = "theme_preference"
    private const val KEY_NUMERALS = "numeral_mode"
    private const val KEY_LANGUAGE = "app_language"
    private const val KEY_DASHBOARD_WIDGETS = "dashboard_widgets_config"
    private val settingsJson = Json { ignoreUnknownKeys = true }
  }

  fun observeCompanies(searchQuery: String = ""): Flow<List<CompanySummary>> {
    val flow = if (searchQuery.isBlank()) {
      masterDb.companyDao().observeAllCompanies()
    } else {
      masterDb.companyDao().searchCompanies(searchQuery.trim())
    }
    return flow.map { list -> list.map { it.toSummary() } }
  }

  fun observeThemePreference(): Flow<ThemePreference> {
    return masterDb.appSettingsDao().observeAllSettings().map { list ->
      val raw = list.firstOrNull { it.settingKey == KEY_THEME }?.settingValue
      runCatching { ThemePreference.valueOf(raw ?: "") }.getOrDefault(ThemePreference.SYSTEM)
    }
  }

  fun observeNumeralMode(): Flow<NumeralMode> {
    return masterDb.appSettingsDao().observeAllSettings().map { list ->
      val raw = list.firstOrNull { it.settingKey == KEY_NUMERALS }?.settingValue
      runCatching { NumeralMode.valueOf(raw ?: "") }.getOrDefault(NumeralMode.PERSIAN)
    }
  }

  fun observeAppLanguage(): Flow<AppLanguage> {
    return masterDb.appSettingsDao().observeAllSettings().map { list ->
      val raw = list.firstOrNull { it.settingKey == KEY_LANGUAGE }?.settingValue
      AppLanguage.fromCode(raw)
    }
  }

  fun observeDashboardWidgets(): Flow<List<DashboardWidgetConfig>> {
    val defaults = DashboardWidgetType.entries.map {
      DashboardWidgetConfig(type = it, visible = true, orderIndex = it.ordinal)
    }
    return masterDb.appSettingsDao().observeAllSettings().map { list ->
      val raw = list.firstOrNull { it.settingKey == KEY_DASHBOARD_WIDGETS }?.settingValue
      if (raw.isNullOrBlank()) {
        defaults
      } else {
        val decoded = runCatching {
          settingsJson.decodeFromString<List<DashboardWidgetConfig>>(raw)
        }.getOrNull()
        if (decoded.isNullOrEmpty()) {
          defaults
        } else {
          val existingTypes = decoded.map { it.type }.toSet()
          val missing = defaults.filterNot { it.type in existingTypes }
          (decoded + missing).sortedBy { it.orderIndex }
        }
      }
    }
  }

  suspend fun setThemePreference(preference: ThemePreference) = withContext(dispatchers.io) {
    masterDb.appSettingsDao().upsertSetting(
      AppSettingEntity(
        settingKey = KEY_THEME,
        settingValue = preference.name,
        category = "UI",
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun setNumeralMode(mode: NumeralMode) = withContext(dispatchers.io) {
    masterDb.appSettingsDao().upsertSetting(
      AppSettingEntity(
        settingKey = KEY_NUMERALS,
        settingValue = mode.name,
        category = "LOCALE",
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun setAppLanguage(
    language: AppLanguage,
    autoAlignNumeralMode: Boolean = true,
  ) = withContext(dispatchers.io) {
    val now = System.currentTimeMillis()
    masterDb.appSettingsDao().upsertSetting(
      AppSettingEntity(
        settingKey = KEY_LANGUAGE,
        settingValue = language.code,
        category = "LOCALE",
        updatedAt = now,
      ),
    )
    if (autoAlignNumeralMode) {
      masterDb.appSettingsDao().upsertSetting(
        AppSettingEntity(
          settingKey = KEY_NUMERALS,
          settingValue = language.defaultNumeralMode.name,
          category = "LOCALE",
          updatedAt = now,
        ),
      )
    }
  }

  suspend fun saveDashboardWidgets(configs: List<DashboardWidgetConfig>) = withContext(dispatchers.io) {
    val normalized = configs.mapIndexed { idx, item -> item.copy(orderIndex = idx) }
    masterDb.appSettingsDao().upsertSetting(
      AppSettingEntity(
        settingKey = KEY_DASHBOARD_WIDGETS,
        settingValue = settingsJson.encodeToString(normalized),
        category = "DASHBOARD",
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun resetDashboardWidgets() = withContext(dispatchers.io) {
    val defaults = DashboardWidgetType.entries.map {
      DashboardWidgetConfig(type = it, visible = true, orderIndex = it.ordinal)
    }
    saveDashboardWidgets(defaults)
  }

  suspend fun createOrUpdateCompany(input: CreateOrUpdateCompanyInput): AppResult<CompanySummary> =
    withContext(dispatchers.io) {
      try {
        val cleanName = input.name.trim()
        val cleanCode = input.internalCode.trim()
        val cleanIndustry = input.industry.trim()
        if (cleanName.isBlank()) return@withContext AppResult.Error("نام شرکت الزامی است")
        if (cleanCode.isBlank()) return@withContext AppResult.Error("شناسه داخلی شرکت الزامی است")
        if (cleanIndustry.isBlank()) return@withContext AppResult.Error("حوزه فعالیت شرکت الزامی است")

        val now = System.currentTimeMillis()
        val targetId = input.id ?: UuidGenerator.newId()
        val duplicateCount = masterDb.companyDao().countByInternalCode(cleanCode, targetId)
        if (duplicateCount > 0) {
          return@withContext AppResult.Error("شناسه داخلی تکراری است؛ لطفاً شناسه یکتا وارد کنید")
        }

        if (input.id == null) {
          val storageDirName = storageManager.companyStorageDirName(targetId)
          storageManager.ensureCompanyDirectories(storageDirName)
          val entity = CompanyEntity(
            id = targetId,
            name = cleanName,
            internalCode = cleanCode,
            industry = cleanIndustry,
            description = input.description.trim(),
            managerName = input.managerName.trim(),
            phone = input.phone.trim(),
            email = input.email.trim(),
            address = input.address.trim(),
            foundedDateIso = input.foundedDateIso,
            brandColorHex = input.brandColorHex,
            isActive = input.isActive,
            defaultCalendar = input.defaultCalendar.name,
            storageDirName = storageDirName,
            createdAt = now,
            updatedAt = now,
          )
          val registry = CompanyRegistryEntity(
            companyId = targetId,
            storageDirName = storageDirName,
            dbFilename = entity.dbFilename,
            schemaVersion = 1,
            isInitialized = true,
          )
          masterDb.companyDao().registerNewCompany(entity, registry)
          val initResult = sessionManager.initializeNewCompanyDatabase(entity)
          if (initResult is AppResult.Error) {
            return@withContext AppResult.Error(initResult.message, initResult.cause)
          }
          SafeLogger.info("New company registered")
          AppResult.Success(entity.toSummary())
        } else {
          val existing = masterDb.companyDao().getCompanyById(input.id)
            ?: return@withContext AppResult.Error("شرکت برای ویرایش یافت نشد")
          val updated = existing.copy(
            name = cleanName,
            internalCode = cleanCode,
            industry = cleanIndustry,
            description = input.description.trim(),
            managerName = input.managerName.trim(),
            phone = input.phone.trim(),
            email = input.email.trim(),
            address = input.address.trim(),
            foundedDateIso = input.foundedDateIso,
            brandColorHex = input.brandColorHex,
            isActive = input.isActive,
            defaultCalendar = input.defaultCalendar.name,
            updatedAt = now,
          )
          masterDb.companyDao().updateCompany(updated)
          // Sync mirror profile if this company is currently open
          val activeDb = sessionManager.currentDatabaseOrNull()
          val currentState = sessionManager.sessionState.value
          if (activeDb != null &&
            currentState is com.example.core.model.CompanySessionState.Active &&
            currentState.context.companyId == updated.id
          ) {
            activeDb.companyProfileDao().getProfile()?.let { profile ->
              activeDb.companyProfileDao().upsertProfile(
                profile.copy(
                  name = updated.name,
                  internalCode = updated.internalCode,
                  industry = updated.industry,
                  description = updated.description,
                  managerName = updated.managerName,
                  phone = updated.phone,
                  email = updated.email,
                  address = updated.address,
                  foundedDateIso = updated.foundedDateIso,
                  brandColorHex = updated.brandColorHex,
                  defaultCalendar = updated.defaultCalendar,
                  updatedAt = now,
                ),
              )
            }
          }
          AppResult.Success(updated.toSummary())
        }
      } catch (e: Exception) {
        SafeLogger.error("Failed to save company", e::class.simpleName)
        AppResult.Error("خطا در ذخیره اطلاعات شرکت", e)
      }
    }

  suspend fun toggleCompanyActive(companyId: String, isActive: Boolean): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        masterDb.companyDao().setCompanyActive(companyId, isActive, System.currentTimeMillis())
        val state = sessionManager.sessionState.value
        if (!isActive &&
          state is com.example.core.model.CompanySessionState.Active &&
          state.context.companyId == companyId
        ) {
          sessionManager.closeCurrentCompany()
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در تغییر وضعیت شرکت", e)
      }
    }

  suspend fun updateCompanyMediaPaths(
    companyId: String,
    logoRelativePath: String? = null,
    badgeRelativePath: String? = null,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val existing = masterDb.companyDao().getCompanyById(companyId)
        ?: return@withContext AppResult.Error("شرکت یافت نشد")
      val now = System.currentTimeMillis()
      val updated = existing.copy(
        logoRelativePath = logoRelativePath ?: existing.logoRelativePath,
        badgeRelativePath = badgeRelativePath ?: existing.badgeRelativePath,
        updatedAt = now,
      )
      masterDb.companyDao().updateCompany(updated)
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در به‌روزرسانی تصویر شرکت", e)
    }
  }

  // --- Security & PIN Lock Operations ---

  fun observeSecuritySummary(): Flow<LockSettingsSummary> {
    return masterDb.securitySettingsDao().observeSecuritySettings().map { entity ->
      if (entity == null) {
        LockSettingsSummary()
      } else {
        LockSettingsSummary(
          isLockEnabled = entity.isLockEnabled,
          isBiometricEnabled = entity.biometricEnabled,
          autoLockSeconds = entity.autoLockSeconds,
          maxFailedAttempts = entity.maxAttempts,
          failedAttemptsCount = entity.failedAttempts,
          lockedUntilElapsedMs = entity.lockedUntilElapsedMs,
          hasRecoveryCode = !entity.recoveryHash.isNullOrBlank(),
        )
      }
    }
  }

  suspend fun getSecuritySettings(): SecuritySettingsEntity {
    return masterDb.securitySettingsDao().getSecuritySettings() ?: SecuritySettingsEntity(
      updatedAt = System.currentTimeMillis(),
    ).also {
      masterDb.securitySettingsDao().upsertSecuritySettings(it)
      masterDb.schemaRegistryDao().insertSchemaVersion(
        SchemaRegistryEntity(
          id = UuidGenerator.newId(),
          dbScope = "MASTER",
          version = MasterDatabase.CURRENT_VERSION,
          description = "Initial master schema v1",
          appliedAt = System.currentTimeMillis(),
        ),
      )
    }
  }

  suspend fun configurePin(
    pin: CharArray,
    enableBiometric: Boolean,
    autoLockSeconds: Int = 300,
  ): AppResult<String> = withContext(dispatchers.io) {
    try {
      require(pin.size >= 4) { "رمز عبور باید حداقل ۴ رقم باشد" }
      val pinDerived = PinHasher.hashSecret(pin)
      val recoveryCode = PinHasher.generateRecoveryCode()
      val recoveryChars = recoveryCode.replace("-", "").toCharArray()
      val recoveryDerived = PinHasher.hashSecret(recoveryChars)
      recoveryChars.fill('\u0000')
      pin.fill('\u0000')

      val current = getSecuritySettings()
      masterDb.securitySettingsDao().upsertSecuritySettings(
        current.copy(
          isLockEnabled = true,
          pinHash = pinDerived.hashBase64,
          pinSalt = pinDerived.saltBase64,
          kdfIterations = pinDerived.iterations,
          biometricEnabled = enableBiometric,
          autoLockSeconds = autoLockSeconds,
          failedAttempts = 0,
          lockedUntilElapsedMs = 0L,
          recoveryHash = recoveryDerived.hashBase64,
          recoverySalt = recoveryDerived.saltBase64,
          updatedAt = System.currentTimeMillis(),
        ),
      )
      SafeLogger.info("App PIN configured")
      AppResult.Success(recoveryCode)
    } catch (e: Exception) {
      pin.fill('\u0000')
      AppResult.Error(e.message ?: "خطا در تنظیم رمز ورود", e)
    }
  }

  suspend fun disableLock(): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val current = getSecuritySettings()
      masterDb.securitySettingsDao().upsertSecuritySettings(
        current.copy(
          isLockEnabled = false,
          biometricEnabled = false,
          failedAttempts = 0,
          lockedUntilElapsedMs = 0L,
          updatedAt = System.currentTimeMillis(),
        ),
      )
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در غیرفعال کردن قفل برنامه", e)
    }
  }

  suspend fun updateSecurityPreferences(
    biometricEnabled: Boolean,
    autoLockSeconds: Int,
  ) = withContext(dispatchers.io) {
    val current = getSecuritySettings()
    masterDb.securitySettingsDao().upsertSecuritySettings(
      current.copy(
        biometricEnabled = biometricEnabled,
        autoLockSeconds = autoLockSeconds.coerceIn(30, 3600),
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun verifyPin(
    candidate: CharArray,
    elapsedRealtimeMs: Long = SystemClock.elapsedRealtime(),
  ): PinVerificationResult = withContext(dispatchers.io) {
    try {
      val settings = getSecuritySettings()
      if (!settings.isLockEnabled || settings.pinHash == null || settings.pinSalt == null) {
        return@withContext PinVerificationResult.Success
      }

      if (settings.lockedUntilElapsedMs > elapsedRealtimeMs) {
        val remainingSec = ((settings.lockedUntilElapsedMs - elapsedRealtimeMs) / 1000L) + 1L
        return@withContext PinVerificationResult.LockedOut(remainingSec)
      }

      val isMatch = PinHasher.verifySecret(
        candidate = candidate,
        expectedHashBase64 = settings.pinHash,
        saltBase64 = settings.pinSalt,
        iterations = settings.kdfIterations,
      )

      if (isMatch) {
        masterDb.securitySettingsDao().upsertSecuritySettings(
          settings.copy(
            failedAttempts = 0,
            lockedUntilElapsedMs = 0L,
            updatedAt = System.currentTimeMillis(),
          ),
        )
        PinVerificationResult.Success
      } else {
        val nextFailed = settings.failedAttempts + 1
        val lockoutDurationSec = if (nextFailed >= settings.maxAttempts) {
          val multiplier = (nextFailed - settings.maxAttempts + 1).coerceAtMost(5)
          30L * multiplier
        } else {
          0L
        }
        val lockedUntil = if (lockoutDurationSec > 0L) {
          elapsedRealtimeMs + lockoutDurationSec * 1000L
        } else {
          0L
        }
        masterDb.securitySettingsDao().upsertSecuritySettings(
          settings.copy(
            failedAttempts = nextFailed,
            lockedUntilElapsedMs = lockedUntil,
            updatedAt = System.currentTimeMillis(),
          ),
        )
        val remaining = (settings.maxAttempts - nextFailed).coerceAtLeast(0)
        PinVerificationResult.Invalid(
          remainingAttempts = remaining,
          lockoutSeconds = lockoutDurationSec,
        )
      }
    } finally {
      candidate.fill('\u0000')
    }
  }

  suspend fun resetPinWithRecoveryCode(
    recoveryCode: String,
    newPin: CharArray,
  ): AppResult<String> = withContext(dispatchers.io) {
    try {
      val settings = getSecuritySettings()
      val hash = settings.recoveryHash
      val salt = settings.recoverySalt
      if (hash.isNullOrBlank() || salt.isNullOrBlank()) {
        return@withContext AppResult.Error("کد بازیابی تنظیم نشده است")
      }
      val normalized = recoveryCode.replace("-", "").trim().uppercase().toCharArray()
      val ok = PinHasher.verifySecret(normalized, hash, salt, settings.kdfIterations)
      normalized.fill('\u0000')
      if (!ok) {
        return@withContext AppResult.Error("کد بازیابی نامعتبر است")
      }
      configurePin(newPin, settings.biometricEnabled, settings.autoLockSeconds)
    } catch (e: Exception) {
      newPin.fill('\u0000')
      AppResult.Error("خطا در بازنشانی رمز", e)
    }
  }

  private fun CompanyEntity.toSummary(): CompanySummary = CompanySummary(
    id = id,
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
    isActive = isActive,
    defaultCalendar = runCatching { CalendarSystemType.valueOf(defaultCalendar) }
      .getOrDefault(CalendarSystemType.JALALI),
    storageDirName = storageDirName,
    dbFileName = dbFilename,
    createdAtMs = createdAt,
    updatedAtMs = updatedAt,
  )
}
