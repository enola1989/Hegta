package com.example.core.database.company

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
  @Query("SELECT * FROM projects WHERE deleted_at IS NULL ORDER BY updated_at DESC")
  fun observeAll(): Flow<List<ProjectEntity>>

  @Query("SELECT * FROM projects WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  fun observeById(id: String): Flow<ProjectEntity?>

  @Query("SELECT * FROM projects WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): ProjectEntity?

  @Query("SELECT * FROM projects WHERE deleted_at IS NULL ORDER BY updated_at DESC")
  suspend fun getAllActive(): List<ProjectEntity>

  @Query("SELECT COUNT(*) FROM projects WHERE code = :code AND id != :excludeId")
  suspend fun countByCode(code: String, excludeId: String): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: ProjectEntity)

  @Update
  suspend fun update(entity: ProjectEntity)

  @Query("UPDATE projects SET progress_percent = :progress, updated_at = :updatedAt WHERE id = :id")
  suspend fun updateProgress(id: String, progress: Double, updatedAt: Long)

  @Query("UPDATE projects SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface ProjectMemberDao {
  @Query("SELECT * FROM project_members WHERE project_id = :projectId ORDER BY member_label ASC")
  fun observeByProject(projectId: String): Flow<List<ProjectMemberEntity>>

  @Query("SELECT * FROM project_members")
  fun observeAll(): Flow<List<ProjectMemberEntity>>

  @Query("SELECT * FROM project_members WHERE project_id = :projectId")
  suspend fun getByProject(projectId: String): List<ProjectMemberEntity>

  @Query("SELECT * FROM project_members WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): ProjectMemberEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: ProjectMemberEntity)

  @Query("DELETE FROM project_members WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface ProjectRoleDao {
  @Query("SELECT * FROM project_roles WHERE project_id = :projectId ORDER BY title ASC")
  fun observeByProject(projectId: String): Flow<List<ProjectRoleEntity>>

  @Query("SELECT * FROM project_roles ORDER BY title ASC")
  fun observeAll(): Flow<List<ProjectRoleEntity>>

  @Query("SELECT * FROM project_roles WHERE project_id = :projectId ORDER BY title ASC")
  suspend fun getByProject(projectId: String): List<ProjectRoleEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(entity: ProjectRoleEntity)

  @Query("DELETE FROM project_roles WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface PhaseDao {
  @Query("SELECT * FROM phases WHERE project_id = :projectId AND deleted_at IS NULL ORDER BY sort_order ASC, start_date_iso ASC")
  fun observeByProject(projectId: String): Flow<List<PhaseEntity>>

  @Query("SELECT * FROM phases WHERE project_id = :projectId AND deleted_at IS NULL ORDER BY sort_order ASC, start_date_iso ASC")
  suspend fun getByProject(projectId: String): List<PhaseEntity>

  @Query("SELECT * FROM phases WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): PhaseEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: PhaseEntity)

  @Update
  suspend fun update(entity: PhaseEntity)

  @Query("UPDATE phases SET progress_percent = :progress, updated_at = :updatedAt WHERE id = :id")
  suspend fun updateProgress(id: String, progress: Double, updatedAt: Long)

  @Query("UPDATE phases SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface WorkPackageDao {
  @Query("SELECT * FROM work_packages WHERE project_id = :projectId AND deleted_at IS NULL ORDER BY start_date_iso ASC")
  fun observeByProject(projectId: String): Flow<List<WorkPackageEntity>>

  @Query("SELECT * FROM work_packages WHERE project_id = :projectId AND deleted_at IS NULL")
  suspend fun getByProject(projectId: String): List<WorkPackageEntity>

  @Query("SELECT * FROM work_packages WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): WorkPackageEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: WorkPackageEntity)

  @Update
  suspend fun update(entity: WorkPackageEntity)

  @Query("UPDATE work_packages SET progress_percent = :progress, updated_at = :updatedAt WHERE id = :id")
  suspend fun updateProgress(id: String, progress: Double, updatedAt: Long)

  @Query("UPDATE work_packages SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface TaskDao {
  @Query("SELECT * FROM tasks WHERE deleted_at IS NULL ORDER BY due_date_iso ASC, updated_at DESC")
  fun observeAll(): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE deleted_at IS NULL")
  suspend fun getAllActive(): List<TaskEntity>

  @Query("SELECT * FROM tasks WHERE project_id = :projectId AND deleted_at IS NULL ORDER BY due_date_iso ASC, created_at ASC")
  fun observeByProject(projectId: String): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE project_id = :projectId AND deleted_at IS NULL")
  suspend fun getByProject(projectId: String): List<TaskEntity>

  @Query("SELECT * FROM tasks WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  fun observeById(id: String): Flow<TaskEntity?>

  @Query("SELECT * FROM tasks WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): TaskEntity?

  @Query("SELECT COUNT(*) FROM tasks WHERE task_code = :code AND id != :excludeId")
  suspend fun countByCode(code: String, excludeId: String): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: TaskEntity)

  @Update
  suspend fun update(entity: TaskEntity)

  @Query("UPDATE tasks SET progress_percent = :progress, updated_at = :updatedAt WHERE id = :id")
  suspend fun updateProgress(id: String, progress: Double, updatedAt: Long)

  @Query("UPDATE tasks SET actual_minutes = :minutes, updated_at = :updatedAt WHERE id = :id")
  suspend fun updateActualMinutes(id: String, minutes: Int, updatedAt: Long)

  @Query("UPDATE tasks SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface SubtaskDao {
  @Query("SELECT * FROM subtasks WHERE deleted_at IS NULL ORDER BY depth_level ASC, sort_order ASC")
  fun observeAll(): Flow<List<SubtaskEntity>>

  @Query("SELECT * FROM subtasks WHERE task_id = :taskId AND deleted_at IS NULL ORDER BY depth_level ASC, sort_order ASC")
  fun observeByTask(taskId: String): Flow<List<SubtaskEntity>>

  @Query("SELECT * FROM subtasks WHERE task_id = :taskId AND deleted_at IS NULL ORDER BY depth_level ASC, sort_order ASC")
  suspend fun getByTask(taskId: String): List<SubtaskEntity>

  @Query(
    """
    SELECT s.* FROM subtasks s
    INNER JOIN tasks t ON s.task_id = t.id
    WHERE t.project_id = :projectId AND t.deleted_at IS NULL AND s.deleted_at IS NULL
    ORDER BY s.depth_level ASC, s.sort_order ASC
    """,
  )
  fun observeByProject(projectId: String): Flow<List<SubtaskEntity>>

  @Query(
    """
    SELECT s.* FROM subtasks s
    INNER JOIN tasks t ON s.task_id = t.id
    WHERE t.project_id = :projectId AND t.deleted_at IS NULL AND s.deleted_at IS NULL
    """,
  )
  suspend fun getByProject(projectId: String): List<SubtaskEntity>

  @Query("SELECT * FROM subtasks WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): SubtaskEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: SubtaskEntity)

  @Update
  suspend fun update(entity: SubtaskEntity)

  @Query("UPDATE subtasks SET progress_percent = :progress, updated_at = :updatedAt WHERE id = :id")
  suspend fun updateProgress(id: String, progress: Double, updatedAt: Long)

  @Query("UPDATE subtasks SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id OR parent_subtask_id = :id")
  suspend fun softDeleteSubtreeRoot(id: String, deletedAt: Long)
}

@Dao
interface TaskDependencyDao {
  @Query(
    """
    SELECT d.* FROM task_dependencies d
    INNER JOIN tasks p ON d.predecessor_task_id = p.id
    INNER JOIN tasks s ON d.successor_task_id = s.id
    WHERE p.project_id = :projectId AND s.project_id = :projectId
      AND p.deleted_at IS NULL AND s.deleted_at IS NULL
    """,
  )
  fun observeByProject(projectId: String): Flow<List<TaskDependencyEntity>>

  @Query(
    """
    SELECT d.* FROM task_dependencies d
    INNER JOIN tasks p ON d.predecessor_task_id = p.id
    INNER JOIN tasks s ON d.successor_task_id = s.id
    WHERE p.deleted_at IS NULL AND s.deleted_at IS NULL
    """,
  )
  suspend fun getAllActive(): List<TaskDependencyEntity>

  @Query("SELECT * FROM task_dependencies WHERE successor_task_id = :taskId")
  fun observePredecessorsOf(taskId: String): Flow<List<TaskDependencyEntity>>

  @Query("SELECT * FROM task_dependencies WHERE predecessor_task_id = :taskId")
  fun observeSuccessorsOf(taskId: String): Flow<List<TaskDependencyEntity>>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: TaskDependencyEntity)

  @Query("DELETE FROM task_dependencies WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface TaskAssigneeDao {
  @Query("SELECT * FROM task_assignees")
  fun observeAll(): Flow<List<TaskAssigneeEntity>>

  @Query("SELECT * FROM task_assignees")
  suspend fun getAll(): List<TaskAssigneeEntity>

  @Query("SELECT * FROM task_assignees WHERE task_id = :taskId ORDER BY role_type ASC, assignee_label ASC")
  fun observeByTask(taskId: String): Flow<List<TaskAssigneeEntity>>

  @Query("SELECT * FROM task_assignees WHERE task_id = :taskId")
  suspend fun getByTask(taskId: String): List<TaskAssigneeEntity>

  @Query(
    """
    SELECT a.* FROM task_assignees a
    INNER JOIN tasks t ON a.task_id = t.id
    WHERE t.project_id = :projectId AND t.deleted_at IS NULL
    """,
  )
  fun observeByProject(projectId: String): Flow<List<TaskAssigneeEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(items: List<TaskAssigneeEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(item: TaskAssigneeEntity)

  @Query("DELETE FROM task_assignees WHERE task_id = :taskId")
  suspend fun deleteAllForTask(taskId: String)

  @Query("DELETE FROM task_assignees WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface TaskChecklistDao {
  @Query("SELECT * FROM task_checklists WHERE task_id = :taskId ORDER BY sort_order ASC, created_at ASC")
  fun observeByTask(taskId: String): Flow<List<TaskChecklistEntity>>

  @Query("SELECT * FROM task_checklists WHERE task_id = :taskId ORDER BY sort_order ASC")
  suspend fun getByTask(taskId: String): List<TaskChecklistEntity>

  @Query(
    """
    SELECT c.* FROM task_checklists c
    INNER JOIN tasks t ON c.task_id = t.id
    WHERE t.project_id = :projectId AND t.deleted_at IS NULL
    """,
  )
  suspend fun getByProject(projectId: String): List<TaskChecklistEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: TaskChecklistEntity)

  @Query("UPDATE task_checklists SET is_checked = :checked, updated_at = :updatedAt WHERE id = :id")
  suspend fun setChecked(id: String, checked: Boolean, updatedAt: Long)

  @Query("DELETE FROM task_checklists WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface TaskTimeEntryDao {
  @Query("SELECT * FROM task_time_entries WHERE task_id = :taskId ORDER BY work_date_iso DESC, created_at DESC")
  fun observeByTask(taskId: String): Flow<List<TaskTimeEntryEntity>>

  @Query("SELECT COALESCE(SUM(duration_minutes), 0) FROM task_time_entries WHERE task_id = :taskId")
  suspend fun sumMinutesForTask(taskId: String): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: TaskTimeEntryEntity)

  @Query("DELETE FROM task_time_entries WHERE id = :id")
  suspend fun deleteById(id: String)
}
