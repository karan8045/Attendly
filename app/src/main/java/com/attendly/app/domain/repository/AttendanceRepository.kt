package com.attendly.app.domain.repository

import com.attendly.app.domain.model.Assignment
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.Holiday
import com.attendly.app.domain.model.OcrParsedSlot
import com.attendly.app.domain.model.SaturdayOverride
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.TimetableSlot
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

interface AttendanceRepository {
    fun observeSubjects(): Flow<List<Subject>>
    fun observeTimetableSlots(): Flow<List<TimetableSlot>>
    fun observeSessions(): Flow<List<ClassSession>>
    fun observeAssignments(): Flow<List<Assignment>>
    fun observeHolidays(): Flow<List<Holiday>>
    fun observeSaturdayOverrides(): Flow<List<SaturdayOverride>>

    suspend fun getSubjectsSnapshot(): List<Subject>
    suspend fun getTimetableSlotsSnapshot(): List<TimetableSlot>
    suspend fun getSessionsSnapshot(): List<ClassSession>
    suspend fun getAssignmentsSnapshot(): List<Assignment>
    suspend fun getHolidaysSnapshot(): List<Holiday>
    suspend fun getSaturdayOverridesSnapshot(): List<SaturdayOverride>

    suspend fun upsertSubject(subject: Subject): Long
    suspend fun deleteSubject(subjectId: Long)

    suspend fun upsertTimetableSlot(slot: TimetableSlot): Long
    suspend fun deleteTimetableSlot(slotId: Long)

    suspend fun markSessionAttendance(
        subjectId: Long,
        timetableSlotId: Long?,
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        room: String,
        instructor: String,
        sessionType: com.attendly.app.domain.model.SessionType,
        status: AttendanceStatus,
        existingSessionId: Long? = null
    ): Long

    suspend fun markSessionStatusById(sessionId: Long, status: AttendanceStatus)

    suspend fun upsertAssignment(assignment: Assignment): Long
    suspend fun setAssignmentCompleted(assignmentId: Long, completed: Boolean)
    suspend fun attachAssignmentFile(
        assignmentId: Long,
        path: String,
        name: String,
        mimeType: String?
    )
    suspend fun deleteAssignmentAttachment(assignmentId: Long)
    suspend fun deleteAssignment(assignmentId: Long)

    suspend fun upsertHoliday(holiday: Holiday): Long
    suspend fun deleteHoliday(holidayId: Long)

    suspend fun setSaturdayOverride(
        saturdayDate: LocalDate,
        routineMode: SaturdayRoutineMode,
        announcedDaysAhead: Int = 1
    )

    suspend fun importOcrSlots(slots: List<OcrParsedSlot>): Int
    suspend fun seedSampleDataIfNeeded()
    suspend fun resetWithSampleData()
    suspend fun clearAllData()
}
