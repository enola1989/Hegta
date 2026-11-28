package com.example.core.database.company

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CompanyProfileDao {
  @Query("SELECT * FROM company_profile LIMIT 1")
  fun observeProfile(): Flow<CompanyProfileEntity?>

  @Query("SELECT * FROM company_profile LIMIT 1")
  suspend fun getProfile(): CompanyProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(entity: CompanyProfileEntity)
}

@Dao
interface DepartmentDao {
  @Query("SELECT * FROM departments WHERE deleted_at IS NULL ORDER BY name ASC")
  fun observeAll(): Flow<List<DepartmentEntity>>

  @Query("SELECT * FROM departments WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): DepartmentEntity?

  @Query("SELECT * FROM departments WHERE deleted_at IS NULL ORDER BY name ASC")
  suspend fun getAllActive(): List<DepartmentEntity>

  @Query("SELECT COUNT(*) FROM departments WHERE code = :code AND id != :excludeId AND deleted_at IS NULL")
  suspend fun countByCode(code: String, excludeId: String): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: DepartmentEntity)

  @Update
  suspend fun update(entity: DepartmentEntity)

  @Query("UPDATE departments SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface AttachmentDao {
  @Query("SELECT * FROM attachments WHERE deleted_at IS NULL ORDER BY created_at DESC")
  fun observeAll(): Flow<List<AttachmentEntity>>

  @Query(
    """
    SELECT * FROM attachments
    WHERE owner_entity_type = :ownerType AND owner_entity_id = :ownerId AND deleted_at IS NULL
    ORDER BY created_at DESC
    """,
  )
  fun observeForOwner(ownerType: String, ownerId: String): Flow<List<AttachmentEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: AttachmentEntity)

  @Query("UPDATE attachments SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)

  @Query("SELECT COUNT(*) FROM attachments WHERE deleted_at IS NULL")
  fun observeCount(): Flow<Int>
}

@Dao
interface CompanyCalendarDao {
  @Query("SELECT * FROM calendars WHERE is_default = 1 LIMIT 1")
  fun observeDefaultCalendar(): Flow<CalendarEntity?>

  @Query("SELECT * FROM calendars WHERE is_default = 1 LIMIT 1")
  suspend fun getDefaultCalendar(): CalendarEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCalendar(entity: CalendarEntity)

  @Query("SELECT * FROM work_schedules WHERE calendar_id = :calendarId ORDER BY day_of_week ASC")
  fun observeWorkSchedules(calendarId: String): Flow<List<WorkScheduleEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWorkSchedules(items: List<WorkScheduleEntity>)

  @Query("SELECT * FROM holidays WHERE calendar_id = :calendarId ORDER BY holiday_date_iso ASC")
  fun observeHolidays(calendarId: String): Flow<List<HolidayEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHoliday(entity: HolidayEntity)

  @Query("DELETE FROM holidays WHERE id = :id")
  suspend fun deleteHoliday(id: String)
}

@Dao
interface ActivityLogDao {
  @Query("SELECT * FROM activity_logs ORDER BY occurred_at_ms DESC LIMIT :limit")
  fun observeRecent(limit: Int = 50): Flow<List<ActivityLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: ActivityLogEntity)
}
