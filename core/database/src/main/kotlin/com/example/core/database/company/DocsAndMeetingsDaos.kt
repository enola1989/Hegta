package com.example.core.database.company

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
  @Query("SELECT * FROM documents WHERE deleted_at IS NULL ORDER BY doc_date_iso DESC, updated_at DESC")
  fun observeAll(): Flow<List<DocumentEntity>>

  @Query("SELECT * FROM documents WHERE project_id = :projectId AND deleted_at IS NULL ORDER BY doc_date_iso DESC, updated_at DESC")
  fun observeByProject(projectId: String): Flow<List<DocumentEntity>>

  @Query("SELECT * FROM documents WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  fun observeById(id: String): Flow<DocumentEntity?>

  @Query("SELECT * FROM documents WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): DocumentEntity?

  @Query("SELECT * FROM documents WHERE deleted_at IS NULL ORDER BY doc_date_iso DESC")
  suspend fun getAllActive(): List<DocumentEntity>

  @Query("SELECT COUNT(*) FROM documents WHERE document_number = :number AND id != :excludeId")
  suspend fun countByDocumentNumber(number: String, excludeId: String): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: DocumentEntity)

  @Update
  suspend fun update(entity: DocumentEntity)

  @Query("UPDATE documents SET current_version_number = :versionNumber, updated_at = :updatedAt WHERE id = :documentId")
  suspend fun updateCurrentVersion(documentId: String, versionNumber: Int, updatedAt: Long)

  @Query("UPDATE documents SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface DocumentVersionDao {
  @Query("SELECT * FROM document_versions WHERE document_id = :documentId ORDER BY version_number DESC")
  fun observeByDocument(documentId: String): Flow<List<DocumentVersionEntity>>

  @Query("SELECT COALESCE(MAX(version_number), 0) FROM document_versions WHERE document_id = :documentId")
  suspend fun getMaxVersionNumber(documentId: String): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: DocumentVersionEntity)
}

@Dao
interface MeetingDao {
  @Query("SELECT * FROM meetings WHERE deleted_at IS NULL ORDER BY meeting_date_iso DESC, start_time_ms DESC, updated_at DESC")
  fun observeAll(): Flow<List<MeetingEntity>>

  @Query("SELECT * FROM meetings WHERE project_id = :projectId AND deleted_at IS NULL ORDER BY meeting_date_iso DESC, start_time_ms DESC")
  fun observeByProject(projectId: String): Flow<List<MeetingEntity>>

  @Query("SELECT * FROM meetings WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  fun observeById(id: String): Flow<MeetingEntity?>

  @Query("SELECT * FROM meetings WHERE id = :id AND deleted_at IS NULL LIMIT 1")
  suspend fun getById(id: String): MeetingEntity?

  @Query("SELECT * FROM meetings WHERE deleted_at IS NULL ORDER BY meeting_date_iso DESC")
  suspend fun getAllActive(): List<MeetingEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: MeetingEntity)

  @Update
  suspend fun update(entity: MeetingEntity)

  @Query("UPDATE meetings SET status = :status, updated_at = :updatedAt WHERE id = :id")
  suspend fun updateStatus(id: String, status: String, updatedAt: Long)

  @Query("UPDATE meetings SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
  suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface MeetingAttendeeDao {
  @Query("SELECT * FROM meeting_attendees WHERE meeting_id = :meetingId ORDER BY created_at ASC")
  fun observeByMeeting(meetingId: String): Flow<List<MeetingAttendeeEntity>>

  @Query("SELECT * FROM meeting_attendees WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): MeetingAttendeeEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: MeetingAttendeeEntity)

  @Query("UPDATE meeting_attendees SET attendance_status = :status WHERE id = :id")
  suspend fun updateStatus(id: String, status: String)

  @Query("DELETE FROM meeting_attendees WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface MeetingMinutesDao {
  @Query("SELECT * FROM meeting_minutes WHERE meeting_id = :meetingId LIMIT 1")
  fun observeByMeeting(meetingId: String): Flow<MeetingMinutesEntity?>

  @Query("SELECT * FROM meeting_minutes WHERE meeting_id = :meetingId LIMIT 1")
  suspend fun getByMeeting(meetingId: String): MeetingMinutesEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: MeetingMinutesEntity)
}

@Dao
interface MeetingDecisionDao {
  @Query("SELECT * FROM meeting_decisions WHERE meeting_id = :meetingId ORDER BY created_at ASC")
  fun observeByMeeting(meetingId: String): Flow<List<MeetingDecisionEntity>>

  @Query("SELECT * FROM meeting_decisions WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): MeetingDecisionEntity?

  @Query("SELECT * FROM meeting_decisions ORDER BY created_at DESC")
  suspend fun getAll(): List<MeetingDecisionEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: MeetingDecisionEntity)

  @Update
  suspend fun update(entity: MeetingDecisionEntity)

  @Query("DELETE FROM meeting_decisions WHERE id = :id")
  suspend fun deleteById(id: String)
}
