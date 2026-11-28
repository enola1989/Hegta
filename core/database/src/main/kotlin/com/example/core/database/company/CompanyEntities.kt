package com.example.core.database.company

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "company_profile")
data class CompanyProfileEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "company_uuid") val companyUuid: String,
  val name: String,
  @ColumnInfo(name = "internal_code") val internalCode: String,
  val industry: String,
  val description: String = "",
  @ColumnInfo(name = "manager_name") val managerName: String = "",
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  @ColumnInfo(name = "founded_date_iso") val foundedDateIso: String? = null,
  @ColumnInfo(name = "logo_rel_path") val logoRelativePath: String? = null,
  @ColumnInfo(name = "badge_rel_path") val badgeRelativePath: String? = null,
  @ColumnInfo(name = "brand_color_hex") val brandColorHex: String = "#134E4A",
  @ColumnInfo(name = "default_calendar") val defaultCalendar: String = "JALALI",
  @ColumnInfo(name = "custom_settings_json") val customSettingsJson: String = "{}",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "departments",
  foreignKeys = [
    ForeignKey(
      entity = DepartmentEntity::class,
      parentColumns = ["id"],
      childColumns = ["parent_department_id"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index(value = ["code"], unique = true),
    Index(value = ["parent_department_id"]),
    Index(value = ["deleted_at"]),
  ],
)
data class DepartmentEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "parent_department_id") val parentDepartmentId: String? = null,
  val name: String,
  val code: String,
  @ColumnInfo(name = "manager_name") val managerName: String = "",
  val description: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "attachments",
  indices = [
    Index(value = ["owner_entity_type", "owner_entity_id", "deleted_at"]),
    Index(value = ["sha256_hash"]),
  ],
)
data class AttachmentEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "owner_entity_type") val ownerEntityType: String,
  @ColumnInfo(name = "owner_entity_id") val ownerEntityId: String,
  @ColumnInfo(name = "original_name") val originalName: String,
  @ColumnInfo(name = "stored_name") val storedName: String,
  @ColumnInfo(name = "relative_path") val relativePath: String,
  @ColumnInfo(name = "mime_type") val mimeType: String,
  @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
  @ColumnInfo(name = "sha256_hash") val sha256Hash: String,
  @ColumnInfo(name = "version_number") val versionNumber: Int = 1,
  val category: String = "عمومی",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "calendars",
  indices = [Index(value = ["scope", "is_default"])],
)
data class CalendarEntity(
  @PrimaryKey val id: String,
  val name: String,
  val scope: String = "COMPANY",
  @ColumnInfo(name = "calendar_system") val calendarSystem: String = "JALALI",
  @ColumnInfo(name = "timezone_id") val timezoneId: String = "Asia/Tehran",
  @ColumnInfo(name = "is_default") val isDefault: Boolean = true,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "holidays",
  foreignKeys = [
    ForeignKey(
      entity = CalendarEntity::class,
      parentColumns = ["id"],
      childColumns = ["calendar_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index(value = ["calendar_id", "holiday_date_iso"])],
)
data class HolidayEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "calendar_id") val calendarId: String,
  @ColumnInfo(name = "holiday_date_iso") val holidayDateIso: String,
  val title: String,
  @ColumnInfo(name = "holiday_type") val holidayType: String = "COMPANY",
  @ColumnInfo(name = "is_recurring_yearly") val isRecurringYearly: Boolean = false,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "work_schedules",
  foreignKeys = [
    ForeignKey(
      entity = CalendarEntity::class,
      parentColumns = ["id"],
      childColumns = ["calendar_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index(value = ["calendar_id", "day_of_week"], unique = true)],
)
data class WorkScheduleEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "calendar_id") val calendarId: String,
  @ColumnInfo(name = "day_of_week") val dayOfWeek: Int,
  @ColumnInfo(name = "is_working_day") val isWorkingDay: Boolean = true,
  @ColumnInfo(name = "start_minute_of_day") val startMinuteOfDay: Int = 510,
  @ColumnInfo(name = "end_minute_of_day") val endMinuteOfDay: Int = 1020,
  @ColumnInfo(name = "break_minutes") val breakMinutes: Int = 30,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "activity_logs",
  indices = [Index(value = ["entity_type", "entity_id", "occurred_at_ms"])],
)
data class ActivityLogEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "entity_type") val entityType: String,
  @ColumnInfo(name = "entity_id") val entityId: String,
  val action: String,
  val summary: String,
  @ColumnInfo(name = "occurred_at_ms") val occurredAtMs: Long,
)
