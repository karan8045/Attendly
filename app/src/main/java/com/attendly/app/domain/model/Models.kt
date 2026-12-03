package com.attendly.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class Subject(
    val id: Long = 0,
    val name: String,
    val code: String,
    val colorHex: Long,
    val instructor: String = "",
    val isArchived: Boolean = false
)

data class TimetableSlot(
    val id: Long = 0,
    val subjectId: Long,
    val dayOfWeek: DayOfWeek,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val room: String = "",
    val instructor: String = "",
    val sessionType: SessionType = SessionType.LECTURE
)

data class ClassSession(
    val id: Long = 0,
    val subjectId: Long,
    val timetableSlotId: Long? = null,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val room: String = "",
    val instructor: String = "",
    val sessionType: SessionType = SessionType.LECTURE,
    val status: AttendanceStatus = AttendanceStatus.UNMARKED,
    val note: String = ""
)

data class Assignment(
    val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val dueDateTime: LocalDateTime,
    val isCompleted: Boolean = false,
    val attachmentPath: String? = null,
    val attachmentName: String? = null,
    val attachmentMimeType: String? = null
)

data class Holiday(
    val id: Long = 0,
    val date: LocalDate,
    val title: String
)

data class SaturdayOverride(
    val saturdayDate: LocalDate,
    val routineMode: SaturdayRoutineMode,
    val announcedDaysAhead: Int = 1
)

data class NotificationPreferences(
    val endOfClassReminders: Boolean = true,
    val soundAndVibration: Boolean = true,
    val weeklySummary: Boolean = true,
    val assignmentCheckIns: Boolean = true,
    val attendanceRiskAlerts: Boolean = true,
    val backupAndSystemInfo: Boolean = false
)

data class UserPreferences(
    val studentName: String = "Aarav",
    val semesterLabel: String = "Fall 2026",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationPrefs: NotificationPreferences = NotificationPreferences(),
    val seededInitialData: Boolean = false
)

data class AttendanceMetrics(
    val present: Int,
    val absent: Int,
    val unmarked: Int,
    val cancelled: Int
) {
    val conducted: Int get() = present + absent
    val percentage: Double?
        get() = if (conducted > 0) (present * 100.0) / conducted else null
    val meetsRequirement: Boolean
        get() = conducted == 0 || (4 * present >= 3 * conducted)
    val safeAbsencesRemaining: Int
        get() = if (conducted > 0 && 4 * present >= 3 * conducted) {
            ((4 * present - 3 * conducted) / 3).coerceAtLeast(0)
        } else 0
    val classesNeededFor75: Int
        get() = if (conducted > 0 && 4 * present < 3 * conducted) {
            (3 * conducted - 4 * present).coerceAtLeast(0)
        } else 0
    val riskTier: RiskTier
        get() = when {
            conducted == 0 -> RiskTier.NO_DATA
            4 * present >= 3 * conducted -> RiskTier.SAFE
            percentage!! >= 70.0 -> RiskTier.WARNING
            else -> RiskTier.CRITICAL
        }
}

data class SubjectAttendanceSummary(
    val subject: Subject,
    val metrics: AttendanceMetrics
)

data class ResolvedAgendaSlot(
    val slotId: Long?,
    val sessionId: Long?,
    val subject: Subject,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val room: String,
    val instructor: String,
    val sessionType: SessionType,
    val status: AttendanceStatus,
    val isFromSaturdayOverride: Boolean = false
)

data class OcrParsedSlot(
    val tempId: String,
    val subjectName: String,
    val subjectCode: String,
    val dayOfWeek: DayOfWeek,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val room: String = "",
    val sessionType: SessionType = SessionType.LECTURE,
    val selected: Boolean = true
)
