package com.example.core.database.master

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MasterCompanyDao {
  @Query(
    """
    SELECT * FROM companies
    WHERE deleted_at IS NULL
    ORDER BY is_active DESC, updated_at DESC
    """,
  )
  fun observeAllCompanies(): Flow<List<CompanyEntity>>

  @Query(
    """
    SELECT * FROM companies
    WHERE deleted_at IS NULL
      AND (name LIKE '%' || :query || '%' OR internal_code LIKE '%' || :query || '%' OR industry LIKE '%' || :query || '%')
    ORDER BY is_active DESC, updated_at DESC
    """,
  )
  fun searchCompanies(query: String): Flow<List<CompanyEntity>>

  @Query("SELECT * FROM companies WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getCompanyById(id: String): CompanyEntity?

  @Query("SELECT COUNT(*) FROM companies WHERE internal_code = :code AND id != :excludeId AND deleted_at IS NULL")
  suspend fun countByInternalCode(code: String, excludeId: String): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertCompany(entity: CompanyEntity)

  @Update
  suspend fun updateCompany(entity: CompanyEntity)

  @Query("UPDATE companies SET is_active = :isActive, updated_at = :updatedAt WHERE id = :id")
  suspend fun setCompanyActive(id: String, isActive: Boolean, updatedAt: Long)

  @Query("UPDATE companies SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDeleteCompany(id: String, deletedAt: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRegistry(entry: CompanyRegistryEntity)

  @Query("UPDATE company_registry SET last_opened_at = :openedAt WHERE company_id = :companyId")
  suspend fun markCompanyOpened(companyId: String, openedAt: Long)

  @Query("SELECT * FROM company_registry WHERE company_id = :companyId LIMIT 1")
  suspend fun getRegistryEntry(companyId: String): CompanyRegistryEntity?

  @Transaction
  suspend fun registerNewCompany(company: CompanyEntity, registry: CompanyRegistryEntity) {
    insertCompany(company)
    upsertRegistry(registry)
  }
}

@Dao
interface AppSettingsDao {
  @Query("SELECT * FROM app_settings")
  fun observeAllSettings(): Flow<List<AppSettingEntity>>

  @Query("SELECT * FROM app_settings WHERE setting_key = :key LIMIT 1")
  suspend fun getSetting(key: String): AppSettingEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSetting(setting: AppSettingEntity)
}

@Dao
interface SecuritySettingsDao {
  @Query("SELECT * FROM security_settings WHERE id = 'GLOBAL' LIMIT 1")
  fun observeSecuritySettings(): Flow<SecuritySettingsEntity?>

  @Query("SELECT * FROM security_settings WHERE id = 'GLOBAL' LIMIT 1")
  suspend fun getSecuritySettings(): SecuritySettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSecuritySettings(entity: SecuritySettingsEntity)
}

@Dao
interface SchemaRegistryDao {
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertSchemaVersion(entry: SchemaRegistryEntity)

  @Query("SELECT * FROM schema_registry WHERE db_scope = :scope ORDER BY version DESC")
  suspend fun getHistory(scope: String): List<SchemaRegistryEntity>
}
