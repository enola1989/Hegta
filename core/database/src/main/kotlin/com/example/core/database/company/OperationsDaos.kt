package com.example.core.database.company

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ObjectiveDao {
  @Query("SELECT * FROM objectives WHERE deleted_at IS NULL ORDER BY updated_at DESC")
  fun observeAll(): Flow<List<ObjectiveEntity>>

  @Query("SELECT * FROM objectives WHERE id = :id AND deleted_at IS NULL")
  fun observeById(id: String): Flow<ObjectiveEntity?>

  @Query("SELECT * FROM objectives WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: String): ObjectiveEntity?

  @Query("SELECT * FROM objectives WHERE deleted_at IS NULL ORDER BY due_date_iso ASC")
  suspend fun getAllActive(): List<ObjectiveEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: ObjectiveEntity)

  @Update
  suspend fun update(entity: ObjectiveEntity)

  @Query("UPDATE objectives SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface KpiDao {
  @Query("SELECT * FROM kpis WHERE deleted_at IS NULL ORDER BY created_at ASC")
  fun observeAll(): Flow<List<KpiEntity>>

  @Query("SELECT * FROM kpis WHERE objective_id = :objectiveId AND deleted_at IS NULL ORDER BY created_at ASC")
  fun observeByObjective(objectiveId: String): Flow<List<KpiEntity>>

  @Query("SELECT * FROM kpis WHERE objective_id = :objectiveId AND deleted_at IS NULL ORDER BY created_at ASC")
  suspend fun getByObjective(objectiveId: String): List<KpiEntity>

  @Query("SELECT * FROM kpis WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: String): KpiEntity?

  @Query("SELECT * FROM kpis WHERE deleted_at IS NULL")
  suspend fun getAllActive(): List<KpiEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: KpiEntity)

  @Update
  suspend fun update(entity: KpiEntity)

  @Query("UPDATE kpis SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface KpiRecordDao {
  @Query("SELECT * FROM kpi_records ORDER BY recorded_date_iso DESC, created_at DESC")
  fun observeAll(): Flow<List<KpiRecordEntity>>

  @Query("SELECT * FROM kpi_records WHERE kpi_id = :kpiId ORDER BY recorded_date_iso ASC, created_at ASC")
  suspend fun getByKpi(kpiId: String): List<KpiRecordEntity>

  @Query("SELECT * FROM kpi_records WHERE kpi_id IN (:kpiIds) ORDER BY recorded_date_iso ASC, created_at ASC")
  fun observeByKpiIds(kpiIds: List<String>): Flow<List<KpiRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: KpiRecordEntity)

  @Query("DELETE FROM kpi_records WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface RiskDao {
  @Query("SELECT * FROM risks WHERE deleted_at IS NULL ORDER BY (probability_score * impact_score) DESC, updated_at DESC")
  fun observeAll(): Flow<List<RiskEntity>>

  @Query("SELECT * FROM risks WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: String): RiskEntity?

  @Query("SELECT * FROM risks WHERE deleted_at IS NULL ORDER BY (probability_score * impact_score) DESC")
  suspend fun getAllActive(): List<RiskEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: RiskEntity)

  @Update
  suspend fun update(entity: RiskEntity)

  @Query("UPDATE risks SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface IssueDao {
  @Query("SELECT * FROM issues WHERE deleted_at IS NULL ORDER BY reported_date_iso DESC, updated_at DESC")
  fun observeAll(): Flow<List<IssueEntity>>

  @Query("SELECT * FROM issues WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: String): IssueEntity?

  @Query("SELECT * FROM issues WHERE deleted_at IS NULL ORDER BY reported_date_iso DESC")
  suspend fun getAllActive(): List<IssueEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: IssueEntity)

  @Update
  suspend fun update(entity: IssueEntity)

  @Query("UPDATE issues SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface CorrectiveActionDao {
  @Query("SELECT * FROM corrective_actions ORDER BY created_at DESC")
  fun observeAll(): Flow<List<CorrectiveActionEntity>>

  @Query("SELECT * FROM corrective_actions WHERE issue_id = :issueId ORDER BY created_at DESC")
  fun observeByIssue(issueId: String): Flow<List<CorrectiveActionEntity>>

  @Query("SELECT * FROM corrective_actions WHERE risk_id = :riskId ORDER BY created_at DESC")
  fun observeByRisk(riskId: String): Flow<List<CorrectiveActionEntity>>

  @Query("SELECT * FROM corrective_actions WHERE id = :id")
  suspend fun getById(id: String): CorrectiveActionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: CorrectiveActionEntity)

  @Update
  suspend fun update(entity: CorrectiveActionEntity)

  @Query("DELETE FROM corrective_actions WHERE id = :id")
  suspend fun deleteById(id: String)
}
