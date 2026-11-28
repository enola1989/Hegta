package com.example.core.database

import android.net.Uri
import androidx.room.withTransaction
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.common.UuidGenerator
import com.example.core.database.company.ActivityLogEntity
import com.example.core.database.company.AttachmentEntity
import com.example.core.database.company.DepartmentEntity
import com.example.core.database.company.HolidayEntity
import com.example.core.database.company.WorkScheduleEntity
import com.example.core.model.ActivityLogEntry
import com.example.core.model.CalendarSystemType
import com.example.core.model.CompanyCalendar
import com.example.core.model.CompanyProfileDetail
import com.example.core.model.CompanyStorageFolder
import com.example.core.model.Department
import com.example.core.model.EntityOwnerType
import com.example.core.model.HolidayItem
import com.example.core.model.HolidayType
import com.example.core.model.StoredFileMetadata
import com.example.core.model.WorkScheduleDay
import com.example.core.storage.ScopedStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Provides strict CompanyContext-verified access to the active company's isolated SQLite database
 * and private directory storage.
 */
class CompanyWorkspaceRepository(
  private val sessionManager: CompanySessionManager,
  private val masterRepository: MasterRepository,
  private val storageManager: ScopedStorageManager,
  private val dispatchers: DispatcherProvider,
) {

  fun observeProfile(companyId: String): Flow<CompanyProfileDetail?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.companyProfileDao().observeProfile().map { entity ->
      entity?.let {
        CompanyProfileDetail(
          id = it.id,
          companyUuid = it.companyUuid,
          name = it.name,
          internalCode = it.internalCode,
          industry = it.industry,
          description = it.description,
          managerName = it.managerName,
          phone = it.phone,
          email = it.email,
          address = it.address,
          foundedDateIso = it.foundedDateIso,
          logoRelativePath = it.logoRelativePath,
          badgeRelativePath = it.badgeRelativePath,
          brandColorHex = it.brandColorHex,
          defaultCalendar = runCatching { CalendarSystemType.valueOf(it.defaultCalendar) }
            .getOrDefault(CalendarSystemType.JALALI),
          customSettingsJson = it.customSettingsJson,
          createdAtMs = it.createdAt,
          updatedAtMs = it.updatedAt,
        )
      }
    }
  }

  fun observeDepartments(companyId: String): Flow<List<Department>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.departmentDao().observeAll().map { list ->
      list.map {
        Department(
          id = it.id,
          parentDepartmentId = it.parentDepartmentId,
          name = it.name,
          code = it.code,
          managerName = it.managerName,
          description = it.description,
          createdAtMs = it.createdAt,
          updatedAtMs = it.updatedAt,
        )
      }
    }
  }

  suspend fun saveDepartment(
    companyId: String,
    id: String? = null,
    parentDepartmentId: String? = null,
    name: String,
    code: String,
    managerName: String = "",
    description: String = "",
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val cleanName = name.trim()
      val cleanCode = code.trim()
      if (cleanName.isBlank()) return@withContext AppResult.Error("نام واحد سازمانی الزامی است")
      if (cleanCode.isBlank()) return@withContext AppResult.Error("کد واحد سازمانی الزامی است")

      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val targetId = id ?: UuidGenerator.newId()
      if (parentDepartmentId == targetId) {
        return@withContext AppResult.Error("واحد سازمانی نمی‌تواند والد خودش باشد")
      }
      if (db.departmentDao().countByCode(cleanCode, targetId) > 0) {
        return@withContext AppResult.Error("کد واحد سازمانی تکراری است")
      }

      val now = System.currentTimeMillis()
      db.withTransaction {
        if (id == null) {
          db.departmentDao().insert(
            DepartmentEntity(
              id = targetId,
              parentDepartmentId = parentDepartmentId,
              name = cleanName,
              code = cleanCode,
              managerName = managerName.trim(),
              description = description.trim(),
              createdAt = now,
              updatedAt = now,
            ),
          )
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "DEPARTMENT",
              entityId = targetId,
              action = "CREATE",
              summary = "ایجاد واحد سازمانی «$cleanName»",
              occurredAtMs = now,
            ),
          )
        } else {
          val existing = db.departmentDao().getById(id)
            ?: throw IllegalStateException("واحد سازمانی یافت نشد")
          db.departmentDao().update(
            existing.copy(
              parentDepartmentId = parentDepartmentId,
              name = cleanName,
              code = cleanCode,
              managerName = managerName.trim(),
              description = description.trim(),
              updatedAt = now,
            ),
          )
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "DEPARTMENT",
              entityId = targetId,
              action = "UPDATE",
              summary = "ویرایش واحد سازمانی «$cleanName»",
              occurredAtMs = now,
            ),
          )
        }
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ذخیره واحد سازمانی", e)
    }
  }

  suspend fun deleteDepartment(companyId: String, departmentId: String): AppResult<Unit> =
    withContext(dispatchers.io) {
      try {
        val (_, db) = sessionManager.requireActiveDatabase(companyId)
        val now = System.currentTimeMillis()
        db.withTransaction {
          db.departmentDao().softDelete(departmentId, now)
          db.activityLogDao().insert(
            ActivityLogEntity(
              id = UuidGenerator.newId(),
              entityType = "DEPARTMENT",
              entityId = departmentId,
              action = "DELETE",
              summary = "حذف منطقی واحد سازمانی",
              occurredAtMs = now,
            ),
          )
        }
        AppResult.Success(Unit)
      } catch (e: Exception) {
        AppResult.Error("خطا در حذف واحد سازمانی", e)
      }
    }

  fun observeAttachments(companyId: String): Flow<List<StoredFileMetadata>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.attachmentDao().observeAll().map { items ->
      items.map {
        StoredFileMetadata(
          id = it.id,
          ownerEntityType = runCatching { EntityOwnerType.valueOf(it.ownerEntityType) }
            .getOrDefault(EntityOwnerType.DOCUMENT),
          ownerEntityId = it.ownerEntityId,
          originalName = it.originalName,
          storedName = it.storedName,
          relativePath = it.relativePath,
          mimeType = it.mimeType,
          sizeBytes = it.sizeBytes,
          sha256Hash = it.sha256Hash,
          versionNumber = it.versionNumber,
          category = it.category,
          createdAtMs = it.createdAt,
          updatedAtMs = it.updatedAt,
        )
      }
    }
  }

  suspend fun importCompanyFile(
    companyId: String,
    sourceUri: Uri,
    folder: CompanyStorageFolder = CompanyStorageFolder.FILES,
    ownerEntityType: EntityOwnerType = EntityOwnerType.DOCUMENT,
    ownerEntityId: String = companyId,
    category: String = "فایل شرکت",
  ): AppResult<StoredFileMetadata> = withContext(dispatchers.io) {
    val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
    val result = storageManager.importFromContentUri(
      storageDirName = ctx.storageDirName,
      folder = folder,
      sourceUri = sourceUri,
      ownerEntityType = ownerEntityType,
      ownerEntityId = ownerEntityId,
      category = category,
    )
    if (result is AppResult.Success) {
      val meta = result.data
      db.withTransaction {
        db.attachmentDao().insert(
          AttachmentEntity(
            id = meta.id,
            ownerEntityType = meta.ownerEntityType.name,
            ownerEntityId = meta.ownerEntityId,
            originalName = meta.originalName,
            storedName = meta.storedName,
            relativePath = meta.relativePath,
            mimeType = meta.mimeType,
            sizeBytes = meta.sizeBytes,
            sha256Hash = meta.sha256Hash,
            versionNumber = meta.versionNumber,
            category = meta.category,
            createdAt = meta.createdAtMs,
            updatedAt = meta.updatedAtMs,
          ),
        )
        if (ownerEntityType == EntityOwnerType.COMPANY_LOGO) {
          db.companyProfileDao().getProfile()?.let { profile ->
            db.companyProfileDao().upsertProfile(
              profile.copy(logoRelativePath = meta.relativePath, updatedAt = meta.updatedAtMs),
            )
          }
          masterRepository.updateCompanyMediaPaths(companyId, logoRelativePath = meta.relativePath)
        }
        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = "FILE",
            entityId = meta.id,
            action = "CREATE",
            summary = "افزودن فایل «${meta.originalName}»",
            occurredAtMs = meta.createdAtMs,
          ),
        )
      }
    }
    result
  }

  suspend fun exportCompanyFile(
    companyId: String,
    relativePath: String,
    targetUri: Uri,
  ): AppResult<Unit> {
    val (ctx, _) = sessionManager.requireActiveDatabase(companyId)
    return storageManager.exportToContentUri(ctx.storageDirName, relativePath, targetUri)
  }

  suspend fun deleteAttachment(
    companyId: String,
    attachmentId: String,
    relativePath: String,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val (ctx, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.withTransaction {
        db.attachmentDao().softDelete(attachmentId, now)
        db.activityLogDao().insert(
          ActivityLogEntity(
            id = UuidGenerator.newId(),
            entityType = "FILE",
            entityId = attachmentId,
            action = "DELETE",
            summary = "حذف فایل از مخزن شرکت",
            occurredAtMs = now,
          ),
        )
      }
      storageManager.deleteCompanyFile(ctx.storageDirName, relativePath)
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در حذف فایل", e)
    }
  }

  fun observeDefaultCalendar(companyId: String): Flow<CompanyCalendar?> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.calendarDao().observeDefaultCalendar().map { entity ->
      entity?.let {
        CompanyCalendar(
          id = it.id,
          name = it.name,
          scope = it.scope,
          calendarSystem = runCatching { CalendarSystemType.valueOf(it.calendarSystem) }
            .getOrDefault(CalendarSystemType.JALALI),
          timezoneId = it.timezoneId,
          isDefault = it.isDefault,
        )
      }
    }
  }

  fun observeWorkSchedules(companyId: String, calendarId: String): Flow<List<WorkScheduleDay>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.calendarDao().observeWorkSchedules(calendarId).map { list ->
      list.map {
        WorkScheduleDay(
          id = it.id,
          calendarId = it.calendarId,
          dayOfWeek = it.dayOfWeek,
          isWorkingDay = it.isWorkingDay,
          startMinuteOfDay = it.startMinuteOfDay,
          endMinuteOfDay = it.endMinuteOfDay,
          breakMinutes = it.breakMinutes,
        )
      }
    }
  }

  fun observeHolidays(companyId: String, calendarId: String): Flow<List<HolidayItem>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.calendarDao().observeHolidays(calendarId).map { list ->
      list.map {
        HolidayItem(
          id = it.id,
          calendarId = it.calendarId,
          holidayDateIso = it.holidayDateIso,
          title = it.title,
          holidayType = runCatching { HolidayType.valueOf(it.holidayType) }
            .getOrDefault(HolidayType.COMPANY),
          isRecurringYearly = it.isRecurringYearly,
        )
      }
    }
  }

  suspend fun toggleWorkingDay(
    companyId: String,
    day: WorkScheduleDay,
    isWorkingDay: Boolean,
  ) = withContext(dispatchers.io) {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    db.calendarDao().upsertWorkSchedules(
      listOf(
        WorkScheduleEntity(
          id = day.id,
          calendarId = day.calendarId,
          dayOfWeek = day.dayOfWeek,
          isWorkingDay = isWorkingDay,
          startMinuteOfDay = day.startMinuteOfDay,
          endMinuteOfDay = day.endMinuteOfDay,
          breakMinutes = day.breakMinutes,
          updatedAt = System.currentTimeMillis(),
        ),
      ),
    )
  }

  suspend fun addHoliday(
    companyId: String,
    calendarId: String,
    holidayDateIso: String,
    title: String,
    type: HolidayType = HolidayType.COMPANY,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      if (title.isBlank()) return@withContext AppResult.Error("عنوان تعطیلی الزامی است")
      val (_, db) = sessionManager.requireActiveDatabase(companyId)
      val now = System.currentTimeMillis()
      db.calendarDao().insertHoliday(
        HolidayEntity(
          id = UuidGenerator.newId(),
          calendarId = calendarId,
          holidayDateIso = holidayDateIso,
          title = title.trim(),
          holidayType = type.name,
          isRecurringYearly = false,
          createdAt = now,
          updatedAt = now,
        ),
      )
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error("خطا در ثبت تعطیلی", e)
    }
  }

  suspend fun deleteHoliday(companyId: String, holidayId: String) = withContext(dispatchers.io) {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    db.calendarDao().deleteHoliday(holidayId)
  }

  suspend fun updateCalendarSystem(
    companyId: String,
    system: CalendarSystemType,
  ) = withContext(dispatchers.io) {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    val now = System.currentTimeMillis()
    db.withTransaction {
      db.calendarDao().getDefaultCalendar()?.let { cal ->
        db.calendarDao().upsertCalendar(cal.copy(calendarSystem = system.name, updatedAt = now))
      }
      db.companyProfileDao().getProfile()?.let { profile ->
        db.companyProfileDao().upsertProfile(profile.copy(defaultCalendar = system.name, updatedAt = now))
      }
    }
  }

  fun observeRecentActivityLogs(companyId: String): Flow<List<ActivityLogEntry>> {
    val (_, db) = sessionManager.requireActiveDatabase(companyId)
    return db.activityLogDao().observeRecent(30).map { list ->
      list.map {
        ActivityLogEntry(
          id = it.id,
          entityType = it.entityType,
          entityId = it.entityId,
          action = it.action,
          summary = it.summary,
          occurredAtMs = it.occurredAtMs,
        )
      }
    }
  }

  suspend fun getCompanyStorageBytes(companyId: String): Long {
    val (ctx, _) = sessionManager.requireActiveDatabase(companyId)
    return storageManager.getCompanyStorageUsageBytes(ctx.storageDirName)
  }
}
