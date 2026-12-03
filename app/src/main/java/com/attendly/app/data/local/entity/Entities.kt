package com.attendly.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.attendly.app.domain.model.Assignment
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.Holiday
import com.attendly.app.domain.model.SaturdayOverride
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.SessionType
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.TimetableSlot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String,
    val colorHex: Long,
    val instructor: String,
    val isArchived: Boolean = false
)

@Entity(
    tableName = "timetable_slots",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("subjectId"), Index("dayOfWeek")]
)
data class TimetableSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val dayOfWeek: Int,
    val startTimeMinutes: Int,
    val endTimeMinutes: Int,
    val room: String,
    val instructor: String,
    val sessionType: String
)

@Entity(
    tableName = "class_sessions",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("subjectId"), Index("dateEpochDay")]
)
data class ClassSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val timetableSlotId: Long?,
    val dateEpochDay: Long,
    val startTimeMinutes: Int,
    val endTimeMinutes: Int,
    val room: String,
    val instructor: String,
    val sessionType: String,
    val status: String,
    val note: String = ""
)

@Entity(
    tableName = "assignments",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("subjectId")]
)
data class AssignmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val dueDateTimeIso: String,
    val isCompleted: Boolean = false,
    val attachmentPath: String? = null,
    val attachmentName: String? = null,
    val attachmentMimeType: String? = null
)

@Entity(tableName = "holidays", indices = [Index("dateEpochDay", unique = true)])
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val title: String
)

@Entity(tableName = "saturday_overrides")
data class SaturdayOverrideEntity(
    @PrimaryKey val saturdayEpochDay: Long,
    val routineMode: String,
    val announcedDaysAhead: Int = 1
)

fun SubjectEntity.toDomain() = Subject(
    id = id,
    name = name,
    code = code,
    colorHex = colorHex,
    instructor = instructor,
    isArchived = isArchived
)

fun Subject.toEntity() = SubjectEntity(
    id = id,
    name = name,
    code = code,
    colorHex = colorHex,
    instructor = instructor,
    isArchived = isArchived
)

fun TimetableSlotEntity.toDomain() = TimetableSlot(
    id = id,
    subjectId = subjectId,
    dayOfWeek = DayOfWeek.of(dayOfWeek.coerceIn(1, 7)),
    startTime = LocalTime.ofSecondOfDay((startTimeMinutes.coerceIn(0, 1439) * 60).toLong()),
    endTime = LocalTime.ofSecondOfDay((endTimeMinutes.coerceIn(0, 1439) * 60).toLong()),
    room = room,
    instructor = instructor,
    sessionType = runCatching { SessionType.valueOf(sessionType) }.getOrDefault(SessionType.LECTURE)
)

fun TimetableSlot.toEntity() = TimetableSlotEntity(
    id = id,
    subjectId = subjectId,
    dayOfWeek = dayOfWeek.value,
    startTimeMinutes = startTime.hour * 60 + startTime.minute,
    endTimeMinutes = endTime.hour * 60 + endTime.minute,
    room = room,
    instructor = instructor,
    sessionType = sessionType.name
)

fun ClassSessionEntity.toDomain() = ClassSession(
    id = id,
    subjectId = subjectId,
    timetableSlotId = timetableSlotId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    startTime = LocalTime.ofSecondOfDay((startTimeMinutes.coerceIn(0, 1439) * 60).toLong()),
    endTime = LocalTime.ofSecondOfDay((endTimeMinutes.coerceIn(0, 1439) * 60).toLong()),
    room = room,
    instructor = instructor,
    sessionType = runCatching { SessionType.valueOf(sessionType) }.getOrDefault(SessionType.LECTURE),
    status = runCatching { AttendanceStatus.valueOf(status) }.getOrDefault(AttendanceStatus.UNMARKED),
    note = note
)

fun ClassSession.toEntity() = ClassSessionEntity(
    id = id,
    subjectId = subjectId,
    timetableSlotId = timetableSlotId,
    dateEpochDay = date.toEpochDay(),
    startTimeMinutes = startTime.hour * 60 + startTime.minute,
    endTimeMinutes = endTime.hour * 60 + endTime.minute,
    room = room,
    instructor = instructor,
    sessionType = sessionType.name,
    status = status.name,
    note = note
)

fun AssignmentEntity.toDomain() = Assignment(
    id = id,
    subjectId = subjectId,
    title = title,
    dueDateTime = LocalDateTime.parse(dueDateTimeIso),
    isCompleted = isCompleted,
    attachmentPath = attachmentPath,
    attachmentName = attachmentName,
    attachmentMimeType = attachmentMimeType
)

fun Assignment.toEntity() = AssignmentEntity(
    id = id,
    subjectId = subjectId,
    title = title,
    dueDateTimeIso = dueDateTime.toString(),
    isCompleted = isCompleted,
    attachmentPath = attachmentPath,
    attachmentName = attachmentName,
    attachmentMimeType = attachmentMimeType
)

fun HolidayEntity.toDomain() = Holiday(
    id = id,
    date = LocalDate.ofEpochDay(dateEpochDay),
    title = title
)

fun Holiday.toEntity() = HolidayEntity(
    id = id,
    dateEpochDay = date.toEpochDay(),
    title = title
)

fun SaturdayOverrideEntity.toDomain() = SaturdayOverride(
    saturdayDate = LocalDate.ofEpochDay(saturdayEpochDay),
    routineMode = runCatching { SaturdayRoutineMode.valueOf(routineMode) }
        .getOrDefault(SaturdayRoutineMode.OFF),
    announcedDaysAhead = announcedDaysAhead
)

fun SaturdayOverride.toEntity() = SaturdayOverrideEntity(
    saturdayEpochDay = saturdayDate.toEpochDay(),
    routineMode = routineMode.name,
    announcedDaysAhead = announcedDaysAhead
)
