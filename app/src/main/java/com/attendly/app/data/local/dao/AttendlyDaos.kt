package com.attendly.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.attendly.app.data.local.entity.AssignmentEntity
import com.attendly.app.data.local.entity.ClassSessionEntity
import com.attendly.app.data.local.entity.HolidayEntity
import com.attendly.app.data.local.entity.SaturdayOverrideEntity
import com.attendly.app.data.local.entity.SubjectEntity
import com.attendly.app.data.local.entity.TimetableSlotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY id ASC")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY id ASC")
    suspend fun getAll(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubjectEntity): Long

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM subjects")
    suspend fun deleteAll()
}

@Dao
interface TimetableSlotDao {
    @Query("SELECT * FROM timetable_slots ORDER BY dayOfWeek ASC, startTimeMinutes ASC")
    fun observeAll(): Flow<List<TimetableSlotEntity>>

    @Query("SELECT * FROM timetable_slots ORDER BY dayOfWeek ASC, startTimeMinutes ASC")
    suspend fun getAll(): List<TimetableSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TimetableSlotEntity): Long

    @Query("DELETE FROM timetable_slots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM timetable_slots")
    suspend fun deleteAll()
}

@Dao
interface ClassSessionDao {
    @Query("SELECT * FROM class_sessions ORDER BY dateEpochDay DESC, startTimeMinutes ASC")
    fun observeAll(): Flow<List<ClassSessionEntity>>

    @Query("SELECT * FROM class_sessions ORDER BY dateEpochDay DESC, startTimeMinutes ASC")
    suspend fun getAll(): List<ClassSessionEntity>

    @Query("SELECT * FROM class_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ClassSessionEntity?

    @Query(
        "SELECT * FROM class_sessions WHERE subjectId = :subjectId AND dateEpochDay = :dateEpochDay AND startTimeMinutes = :startTimeMinutes LIMIT 1"
    )
    suspend fun findBySlotTime(
        subjectId: Long,
        dateEpochDay: Long,
        startTimeMinutes: Int
    ): ClassSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ClassSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ClassSessionEntity>)

    @Query("UPDATE class_sessions SET status = :status WHERE id = :sessionId")
    suspend fun updateStatus(sessionId: Long, status: String)

    @Query("DELETE FROM class_sessions")
    suspend fun deleteAll()
}

@Dao
interface AssignmentDao {
    @Query("SELECT * FROM assignments ORDER BY isCompleted ASC, dueDateTimeIso ASC")
    fun observeAll(): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM assignments ORDER BY isCompleted ASC, dueDateTimeIso ASC")
    suspend fun getAll(): List<AssignmentEntity>

    @Query("SELECT * FROM assignments WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AssignmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AssignmentEntity): Long

    @Query("UPDATE assignments SET isCompleted = :completed WHERE id = :id")
    suspend fun updateCompleted(id: Long, completed: Boolean)

    @Query(
        "UPDATE assignments SET attachmentPath = :path, attachmentName = :name, attachmentMimeType = :mimeType WHERE id = :id"
    )
    suspend fun updateAttachment(id: Long, path: String?, name: String?, mimeType: String?)

    @Query("DELETE FROM assignments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM assignments")
    suspend fun deleteAll()
}

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays ORDER BY dateEpochDay ASC")
    fun observeAll(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays ORDER BY dateEpochDay ASC")
    suspend fun getAll(): List<HolidayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HolidayEntity): Long

    @Query("DELETE FROM holidays WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM holidays")
    suspend fun deleteAll()
}

@Dao
interface SaturdayOverrideDao {
    @Query("SELECT * FROM saturday_overrides ORDER BY saturdayEpochDay ASC")
    fun observeAll(): Flow<List<SaturdayOverrideEntity>>

    @Query("SELECT * FROM saturday_overrides ORDER BY saturdayEpochDay ASC")
    suspend fun getAll(): List<SaturdayOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SaturdayOverrideEntity)

    @Query("DELETE FROM saturday_overrides")
    suspend fun deleteAll()
}
