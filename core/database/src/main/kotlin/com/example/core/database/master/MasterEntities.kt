package com.example.core.database.master

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "companies",
  indices = [
    Index(value = ["internal_code"], unique = true),
    Index(value = ["is_active", "deleted_at"]),
  ],
)
data class CompanyEntity(
  @PrimaryKey val id: String,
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
  @ColumnInfo(name = "is_active") val isActive: Boolean = true,
  @ColumnInfo(name = "default_calendar") val defaultCalendar: String = "JALALI",
  @ColumnInfo(name = "storage_dir_name") val storageDirName: String,
  @ColumnInfo(name = "db_filename") val dbFilename: String = "company.db",
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
  @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
  tableName = "company_registry",
  foreignKeys = [
    ForeignKey(
      entity = CompanyEntity::class,
      parentColumns = ["id"],
      childColumns = ["company_id"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["storage_dir_name"], unique = true),
  ],
)
data class CompanyRegistryEntity(
  @PrimaryKey @ColumnInfo(name = "company_id") val companyId: String,
  @ColumnInfo(name = "storage_dir_name") val storageDirName: String,
  @ColumnInfo(name = "db_filename") val dbFilename: String = "company.db",
  @ColumnInfo(name = "schema_version") val schemaVersion: Int = 1,
  @ColumnInfo(name = "last_opened_at") val lastOpenedAt: Long? = null,
  @ColumnInfo(name = "is_initialized") val isInitialized: Boolean = true,
  @ColumnInfo(name = "integrity_hash") val integrityHash: String? = null,
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
  @PrimaryKey @ColumnInfo(name = "setting_key") val settingKey: String,
  @ColumnInfo(name = "setting_value") val settingValue: String,
  val category: String = "UI",
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "security_settings")
data class SecuritySettingsEntity(
  @PrimaryKey val id: String = "GLOBAL",
  @ColumnInfo(name = "is_lock_enabled") val isLockEnabled: Boolean = false,
  @ColumnInfo(name = "pin_hash") val pinHash: String? = null,
  @ColumnInfo(name = "pin_salt") val pinSalt: String? = null,
  @ColumnInfo(name = "kdf_iterations") val kdfIterations: Int = 120_000,
  @ColumnInfo(name = "biometric_enabled") val biometricEnabled: Boolean = false,
  @ColumnInfo(name = "auto_lock_seconds") val autoLockSeconds: Int = 300,
  @ColumnInfo(name = "max_attempts") val maxAttempts: Int = 5,
  @ColumnInfo(name = "failed_attempts") val failedAttempts: Int = 0,
  @ColumnInfo(name = "locked_until_elapsed_ms") val lockedUntilElapsedMs: Long = 0L,
  @ColumnInfo(name = "recovery_hash") val recoveryHash: String? = null,
  @ColumnInfo(name = "recovery_salt") val recoverySalt: String? = null,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "backup_history",
  indices = [Index(value = ["company_id", "created_at"])],
)
data class BackupHistoryEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "company_id") val companyId: String? = null,
  @ColumnInfo(name = "company_name_snapshot") val companyNameSnapshot: String,
  @ColumnInfo(name = "backup_type") val backupType: String,
  @ColumnInfo(name = "export_format") val exportFormat: String,
  @ColumnInfo(name = "file_name") val fileName: String,
  @ColumnInfo(name = "target_uri_or_path") val targetUriOrPath: String,
  @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
  @ColumnInfo(name = "sha256_hash") val sha256Hash: String,
  @ColumnInfo(name = "is_encrypted") val isEncrypted: Boolean = true,
  val status: String,
  @ColumnInfo(name = "error_summary") val errorSummary: String? = null,
  @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
  tableName = "schema_registry",
  indices = [Index(value = ["db_scope", "version"], unique = true)],
)
data class SchemaRegistryEntity(
  @PrimaryKey val id: String,
  @ColumnInfo(name = "db_scope") val dbScope: String,
  val version: Int,
  val description: String,
  @ColumnInfo(name = "applied_at") val appliedAt: Long,
)
