package com.example.core.database.company

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
  @Query("SELECT * FROM people WHERE deleted_at IS NULL ORDER BY full_name ASC")
  fun observeAll(): Flow<List<PersonEntity>>

  @Query("SELECT * FROM people WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  fun observeById(id: String): Flow<PersonEntity?>

  @Query("SELECT * FROM people WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): PersonEntity?

  @Query("SELECT * FROM people WHERE deleted_at IS NULL ORDER BY full_name ASC")
  suspend fun getAllActive(): List<PersonEntity>

  @Query("SELECT * FROM people WHERE full_name = :name AND deleted_at IS NULL LIMIT 1")
  suspend fun findByExactName(name: String): PersonEntity?

  @Query("SELECT COUNT(*) FROM people WHERE internal_code = :code AND id != :excludeId AND deleted_at IS NULL")
  suspend fun countByCode(code: String, excludeId: String): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: PersonEntity)

  @Update
  suspend fun update(entity: PersonEntity)

  @Query("UPDATE people SET photo_relative_path = :photoPath, updated_at = :now WHERE id = :id")
  suspend fun updatePhotoPath(id: String, photoPath: String?, now: Long)

  @Query("UPDATE people SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface SkillDao {
  @Query("SELECT * FROM skills ORDER BY name ASC")
  fun observeAll(): Flow<List<SkillEntity>>

  @Query("SELECT * FROM skills WHERE name = :name LIMIT 1")
  suspend fun findByName(name: String): SkillEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: SkillEntity)
}

@Dao
interface PersonSkillDao {
  @Query("SELECT * FROM person_skills WHERE person_id = :personId ORDER BY proficiency_level DESC")
  fun observeByPerson(personId: String): Flow<List<PersonSkillEntity>>

  @Query("SELECT * FROM person_skills WHERE person_id = :personId AND skill_id = :skillId LIMIT 1")
  suspend fun findByPersonAndSkill(personId: String, skillId: String): PersonSkillEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: PersonSkillEntity)

  @Query("DELETE FROM person_skills WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface QualificationDao {
  @Query("SELECT * FROM qualifications WHERE person_id = :personId ORDER BY obtained_date_iso DESC")
  fun observeByPerson(personId: String): Flow<List<QualificationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: QualificationEntity)

  @Query("DELETE FROM qualifications WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface WorkHistoryDao {
  @Query("SELECT * FROM work_history WHERE person_id = :personId ORDER BY event_date_iso DESC, created_at DESC")
  fun observeByPerson(personId: String): Flow<List<WorkHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: WorkHistoryEntity)

  @Query("DELETE FROM work_history WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface PerformanceReviewDao {
  @Query("SELECT * FROM performance_reviews WHERE person_id = :personId ORDER BY review_date_iso DESC, created_at DESC")
  fun observeByPerson(personId: String): Flow<List<PerformanceReviewEntity>>

  @Query("SELECT * FROM performance_reviews ORDER BY review_date_iso DESC")
  suspend fun getAll(): List<PerformanceReviewEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: PerformanceReviewEntity)

  @Query("DELETE FROM performance_reviews WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface AssetCategoryDao {
  @Query("SELECT * FROM asset_categories ORDER BY name ASC")
  fun observeAll(): Flow<List<AssetCategoryEntity>>

  @Query("SELECT * FROM asset_categories WHERE name = :name LIMIT 1")
  suspend fun findByName(name: String): AssetCategoryEntity?

  @Query("SELECT * FROM asset_categories WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): AssetCategoryEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: AssetCategoryEntity)

  @Query("DELETE FROM asset_categories WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface AssetDao {
  @Query("SELECT * FROM assets WHERE deleted_at IS NULL ORDER BY name ASC")
  fun observeAll(): Flow<List<AssetEntity>>

  @Query("SELECT * FROM assets WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  fun observeById(id: String): Flow<AssetEntity?>

  @Query("SELECT * FROM assets WHERE custodian_person_id = :personId AND deleted_at IS NULL ORDER BY name ASC")
  fun observeByCustodian(personId: String): Flow<List<AssetEntity>>

  @Query("SELECT * FROM assets WHERE assigned_project_id = :projectId AND deleted_at IS NULL ORDER BY name ASC")
  fun observeByProject(projectId: String): Flow<List<AssetEntity>>

  @Query("SELECT * FROM assets WHERE assigned_task_id = :taskId AND deleted_at IS NULL ORDER BY name ASC")
  fun observeByTask(taskId: String): Flow<List<AssetEntity>>

  @Query("SELECT * FROM assets WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): AssetEntity?

  @Query("SELECT * FROM assets WHERE deleted_at IS NULL ORDER BY name ASC")
  suspend fun getAllActive(): List<AssetEntity>

  @Query("SELECT COUNT(*) FROM assets WHERE asset_code = :code AND id != :excludeId AND deleted_at IS NULL")
  suspend fun countByCode(code: String, excludeId: String): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: AssetEntity)

  @Update
  suspend fun update(entity: AssetEntity)

  @Query("UPDATE assets SET photo_relative_path = :photoPath, updated_at = :now WHERE id = :id")
  suspend fun updatePhotoPath(id: String, photoPath: String?, now: Long)

  @Query("UPDATE assets SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface AssetAssignmentDao {
  @Query("SELECT * FROM asset_assignments WHERE asset_id = :assetId ORDER BY assigned_date_iso DESC, created_at DESC")
  fun observeByAsset(assetId: String): Flow<List<AssetAssignmentEntity>>

  @Query("SELECT * FROM asset_assignments WHERE asset_id = :assetId AND returned_date_iso IS NULL ORDER BY created_at DESC LIMIT 1")
  suspend fun getActiveAssignment(assetId: String): AssetAssignmentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: AssetAssignmentEntity)

  @Update
  suspend fun update(entity: AssetAssignmentEntity)
}

@Dao
interface AssetMaintenanceDao {
  @Query("SELECT * FROM asset_maintenance WHERE asset_id = :assetId ORDER BY reported_date_iso DESC, created_at DESC")
  fun observeByAsset(assetId: String): Flow<List<AssetMaintenanceEntity>>

  @Query("SELECT * FROM asset_maintenance ORDER BY reported_date_iso DESC, created_at DESC")
  fun observeAll(): Flow<List<AssetMaintenanceEntity>>

  @Query("SELECT * FROM asset_maintenance ORDER BY reported_date_iso DESC, created_at DESC")
  suspend fun getAll(): List<AssetMaintenanceEntity>

  @Query("SELECT * FROM asset_maintenance WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): AssetMaintenanceEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: AssetMaintenanceEntity)

  @Update
  suspend fun update(entity: AssetMaintenanceEntity)

  @Query("DELETE FROM asset_maintenance WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface AssetHistoryDao {
  @Query("SELECT * FROM asset_history WHERE asset_id = :assetId ORDER BY created_at DESC")
  fun observeByAsset(assetId: String): Flow<List<AssetHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: AssetHistoryEntity)
}
