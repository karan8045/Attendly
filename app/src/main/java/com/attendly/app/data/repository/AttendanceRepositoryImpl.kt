package com.attendly.app.data.repository

import androidx.room.withTransaction
import com.attendly.app.data.local.AttendlyDatabase
import com.attendly.app.data.local.SampleDataSeeder
import com.attendly.app.data.local.entity.ClassSessionEntity
import com.attendly.app.data.local.entity.SaturdayOverrideEntity
import com.attendly.app.data.local.entity.SubjectEntity
import com.attendly.app.data.local.entity.TimetableSlotEntity
import com.attendly.app.data.local.entity.toDomain
import com.attendly.app.data.local.entity.toEntity
import com.attendly.app.data.storage.LocalAttachmentStorage
import com.attendly.app.domain.model.Assignment
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.Holiday
import com.attendly.app.domain.model.OcrParsedSlot
import com.attendly.app.domain.model.SaturdayOverride
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.SessionType
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.TimetableSlot
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AttendanceRepositoryImpl @Inject constructor(
    private val db: AttendlyDatabase,
    private val attachmentStorage: LocalAttachmentStorage,
    private val sampleDataSeeder: SampleDataSeeder,
    private val preferencesRepository: PreferencesRepository
) : AttendanceRepository {

    private val subjectPalette = listOf(
        0xFF007AFF,
        0xFFFF9500,
        0xFFFF3B30,
        0xFF34C759,
        0xFF5856D6,
        0xFFAF52DE
    )

    override fun observeSubjects(): Flow<List<Subject>> =
        db.subjectDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTimetableSlots(): Flow<List<TimetableSlot>> =
        db.timetableSlotDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeSessions(): Flow<List<ClassSession>> =
        db.classSessionDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeAssignments(): Flow<List<Assignment>> =
        db.assignmentDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeHolidays(): Flow<List<Holiday>> =
        db.holidayDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeSaturdayOverrides(): Flow<List<SaturdayOverride>> =
        db.saturdayOverrideDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getSubjectsSnapshot(): List<Subject> =
        db.subjectDao().getAll().map { it.toDomain() }

    override suspend fun getTimetableSlotsSnapshot(): List<TimetableSlot> =
        db.timetableSlotDao().getAll().map { it.toDomain() }

    override suspend fun getSessionsSnapshot(): List<ClassSession> =
        db.classSessionDao().getAll().map { it.toDomain() }

    override suspend fun getAssignmentsSnapshot(): List<Assignment> =
        db.assignmentDao().getAll().map { it.toDomain() }

    override suspend fun getHolidaysSnapshot(): List<Holiday> =
        db.holidayDao().getAll().map { it.toDomain() }

    override suspend fun getSaturdayOverridesSnapshot(): List<SaturdayOverride> =
        db.saturdayOverrideDao().getAll().map { it.toDomain() }

    override suspend fun upsertSubject(subject: Subject): Long =
        db.subjectDao().upsert(subject.toEntity())

    override suspend fun deleteSubject(subjectId: Long) {
        val assignments = db.assignmentDao().getAll().filter { it.subjectId == subjectId }
        assignments.forEach { attachmentStorage.deleteFile(it.attachmentPath) }
        db.subjectDao().deleteById(subjectId)
    }

    override suspend fun upsertTimetableSlot(slot: TimetableSlot): Long =
        db.timetableSlotDao().upsert(slot.toEntity())

    override suspend fun deleteTimetableSlot(slotId: Long) {
        db.timetableSlotDao().deleteById(slotId)
    }

    override suspend fun markSessionAttendance(
        subjectId: Long,
        timetableSlotId: Long?,
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        room: String,
        instructor: String,
        sessionType: SessionType,
        status: AttendanceStatus,
        existingSessionId: Long?
    ): Long {
        val startMinutes = startTime.hour * 60 + startTime.minute
        val endMinutes = endTime.hour * 60 + endTime.minute
        val existing = when {
            existingSessionId != null -> db.classSessionDao().getById(existingSessionId)
            else -> db.classSessionDao().findBySlotTime(subjectId, date.toEpochDay(), startMinutes)
        }
        return if (existing != null) {
            db.classSessionDao().updateStatus(existing.id, status.name)
            existing.id
        } else {
            db.classSessionDao().upsert(
                ClassSessionEntity(
                    subjectId = subjectId,
                    timetableSlotId = timetableSlotId,
                    dateEpochDay = date.toEpochDay(),
                    startTimeMinutes = startMinutes,
                    endTimeMinutes = endMinutes,
                    room = room,
                    instructor = instructor,
                    sessionType = sessionType.name,
                    status = status.name
                )
            )
        }
    }

    override suspend fun markSessionStatusById(sessionId: Long, status: AttendanceStatus) {
        db.classSessionDao().updateStatus(sessionId, status.name)
    }

    override suspend fun upsertAssignment(assignment: Assignment): Long {
        if (assignment.isCompleted && assignment.attachmentPath != null) {
            attachmentStorage.deleteFile(assignment.attachmentPath)
            return db.assignmentDao().upsert(
                assignment.copy(
                    attachmentPath = null,
                    attachmentName = null,
                    attachmentMimeType = null
                ).toEntity()
            )
        }
        return db.assignmentDao().upsert(assignment.toEntity())
    }

    override suspend fun setAssignmentCompleted(assignmentId: Long, completed: Boolean) {
        val existing = db.assignmentDao().getById(assignmentId) ?: return
        if (completed && !existing.attachmentPath.isNullOrBlank()) {
            // Auto-delete local attachment once marked completed
            attachmentStorage.deleteFile(existing.attachmentPath)
            db.assignmentDao().updateAttachment(assignmentId, null, null, null)
        }
        db.assignmentDao().updateCompleted(assignmentId, completed)
    }

    override suspend fun attachAssignmentFile(
        assignmentId: Long,
        path: String,
        name: String,
        mimeType: String?
    ) {
        val existing = db.assignmentDao().getById(assignmentId)
        if (existing?.attachmentPath != null && existing.attachmentPath != path) {
            attachmentStorage.deleteFile(existing.attachmentPath)
        }
        db.assignmentDao().updateAttachment(assignmentId, path, name, mimeType)
    }

    override suspend fun deleteAssignmentAttachment(assignmentId: Long) {
        val existing = db.assignmentDao().getById(assignmentId) ?: return
        attachmentStorage.deleteFile(existing.attachmentPath)
        db.assignmentDao().updateAttachment(assignmentId, null, null, null)
    }

    override suspend fun deleteAssignment(assignmentId: Long) {
        val existing = db.assignmentDao().getById(assignmentId)
        attachmentStorage.deleteFile(existing?.attachmentPath)
        db.assignmentDao().deleteById(assignmentId)
    }

    override suspend fun upsertHoliday(holiday: Holiday): Long =
        db.holidayDao().upsert(holiday.toEntity())

    override suspend fun deleteHoliday(holidayId: Long) {
        db.holidayDao().deleteById(holidayId)
    }

    override suspend fun setSaturdayOverride(
        saturdayDate: LocalDate,
        routineMode: SaturdayRoutineMode,
        announcedDaysAhead: Int
    ) {
        db.saturdayOverrideDao().upsert(
            SaturdayOverrideEntity(
                saturdayEpochDay = saturdayDate.toEpochDay(),
                routineMode = routineMode.name,
                announcedDaysAhead = announcedDaysAhead
            )
        )
    }

    override suspend fun importOcrSlots(slots: List<OcrParsedSlot>): Int {
        val selected = slots.filter { it.selected }
        if (selected.isEmpty()) return 0

        var imported = 0
        db.withTransaction {
            val existingSubjects = db.subjectDao().getAll().toMutableList()
            for (slot in selected) {
                var subject = existingSubjects.firstOrNull {
                    it.name.equals(slot.subjectName, ignoreCase = true) ||
                        it.code.equals(slot.subjectCode, ignoreCase = true)
                }
                if (subject == null) {
                    val color = subjectPalette[existingSubjects.size % subjectPalette.size]
                    val id = db.subjectDao().upsert(
                        SubjectEntity(
                            name = slot.subjectName,
                            code = slot.subjectCode,
                            colorHex = color,
                            instructor = ""
                        )
                    )
                    subject = SubjectEntity(
                        id = id,
                        name = slot.subjectName,
                        code = slot.subjectCode,
                        colorHex = color,
                        instructor = ""
                    )
                    existingSubjects.add(subject)
                }

                db.timetableSlotDao().upsert(
                    TimetableSlotEntity(
                        subjectId = subject.id,
                        dayOfWeek = slot.dayOfWeek.value,
                        startTimeMinutes = slot.startTime.hour * 60 + slot.startTime.minute,
                        endTimeMinutes = slot.endTime.hour * 60 + slot.endTime.minute,
                        room = slot.room,
                        instructor = subject.instructor,
                        sessionType = slot.sessionType.name
                    )
                )
                imported++
            }
        }
        return imported
    }

    override suspend fun seedSampleDataIfNeeded() {
        val prefs = preferencesRepository.getPreferencesSnapshot()
        if (prefs.seededInitialData) return
        val existingSubjects = db.subjectDao().getAll()
        if (existingSubjects.isEmpty()) {
            db.withTransaction {
                sampleDataSeeder.populate()
            }
        }
        preferencesRepository.markInitialDataSeeded()
    }

    override suspend fun resetWithSampleData() {
        attachmentStorage.clearAll()
        db.withTransaction {
            db.classSessionDao().deleteAll()
            db.timetableSlotDao().deleteAll()
            db.assignmentDao().deleteAll()
            db.holidayDao().deleteAll()
            db.saturdayOverrideDao().deleteAll()
            db.subjectDao().deleteAll()
            sampleDataSeeder.populate()
        }
        preferencesRepository.markInitialDataSeeded()
    }

    override suspend fun clearAllData() {
        attachmentStorage.clearAll()
        db.withTransaction {
            db.classSessionDao().deleteAll()
            db.timetableSlotDao().deleteAll()
            db.assignmentDao().deleteAll()
            db.holidayDao().deleteAll()
            db.saturdayOverrideDao().deleteAll()
            db.subjectDao().deleteAll()
        }
    }
}
