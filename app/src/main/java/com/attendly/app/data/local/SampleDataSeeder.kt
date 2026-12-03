package com.attendly.app.data.local

import com.attendly.app.data.local.entity.AssignmentEntity
import com.attendly.app.data.local.entity.ClassSessionEntity
import com.attendly.app.data.local.entity.HolidayEntity
import com.attendly.app.data.local.entity.SaturdayOverrideEntity
import com.attendly.app.data.local.entity.SubjectEntity
import com.attendly.app.data.local.entity.TimetableSlotEntity
import com.attendly.app.domain.logic.ScheduleResolver
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.SessionType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SampleDataSeeder @Inject constructor(
    private val db: AttendlyDatabase
) {
    suspend fun populate() {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val upcomingSat = ScheduleResolver.upcomingSaturday(today)

        val realAnalysisId = db.subjectDao().upsert(
            SubjectEntity(
                name = "Real Analysis",
                code = "MATH",
                colorHex = 0xFF007AFF,
                instructor = "Dr. Meera Nair"
            )
        )
        val dataStructuresId = db.subjectDao().upsert(
            SubjectEntity(
                name = "Data Structures",
                code = "DSA",
                colorHex = 0xFFFF9500,
                instructor = "Prof. R. Kulkarni"
            )
        )
        val operatingSystemsId = db.subjectDao().upsert(
            SubjectEntity(
                name = "Operating Systems",
                code = "OS",
                colorHex = 0xFFFF3B30,
                instructor = "Dr. A. Verma"
            )
        )
        val linearAlgebraId = db.subjectDao().upsert(
            SubjectEntity(
                name = "Linear Algebra",
                code = "ALGB",
                colorHex = 0xFF34C759,
                instructor = "Dr. S. Iyer"
            )
        )
        val networksId = db.subjectDao().upsert(
            SubjectEntity(
                name = "Networks",
                code = "NET",
                colorHex = 0xFF636366,
                instructor = "Prof. K. Rao"
            )
        )

        // Timetable slots across Mon–Fri matching blueprint
        val slots = listOf(
            // Monday
            TimetableSlotEntity(0, realAnalysisId, DayOfWeek.MONDAY.value, 9 * 60, 10 * 60, "Room 207", "Dr. Meera Nair", SessionType.LECTURE.name),
            TimetableSlotEntity(0, dataStructuresId, DayOfWeek.MONDAY.value, 10 * 60 + 30, 11 * 60 + 30, "CS Lab 2", "Prof. R. Kulkarni", SessionType.LAB.name),
            TimetableSlotEntity(0, operatingSystemsId, DayOfWeek.MONDAY.value, 14 * 60, 15 * 60, "Lab 3", "Dr. A. Verma", SessionType.LAB.name),
            // Tuesday
            TimetableSlotEntity(0, operatingSystemsId, DayOfWeek.TUESDAY.value, 10 * 60 + 30, 11 * 60 + 30, "Lab 3", "Dr. A. Verma", SessionType.LECTURE.name),
            TimetableSlotEntity(0, linearAlgebraId, DayOfWeek.TUESDAY.value, 14 * 60, 15 * 60, "Room 104", "Dr. S. Iyer", SessionType.TUTORIAL.name),
            TimetableSlotEntity(0, realAnalysisId, DayOfWeek.TUESDAY.value, 15 * 60 + 30, 16 * 60 + 30, "Room 207", "Dr. Meera Nair", SessionType.LECTURE.name),
            // Wednesday
            TimetableSlotEntity(0, realAnalysisId, DayOfWeek.WEDNESDAY.value, 9 * 60, 10 * 60, "Room 207", "Dr. Meera Nair", SessionType.LECTURE.name),
            TimetableSlotEntity(0, dataStructuresId, DayOfWeek.WEDNESDAY.value, 10 * 60 + 30, 11 * 60 + 30, "CS Lab 2", "Prof. R. Kulkarni", SessionType.LAB.name),
            TimetableSlotEntity(0, networksId, DayOfWeek.WEDNESDAY.value, 12 * 60, 13 * 60, "Room 302", "Prof. K. Rao", SessionType.LECTURE.name),
            TimetableSlotEntity(0, linearAlgebraId, DayOfWeek.WEDNESDAY.value, 14 * 60, 15 * 60, "Room 104", "Dr. S. Iyer", SessionType.TUTORIAL.name),
            // Thursday
            TimetableSlotEntity(0, linearAlgebraId, DayOfWeek.THURSDAY.value, 9 * 60, 10 * 60, "Room 104", "Dr. S. Iyer", SessionType.LECTURE.name),
            TimetableSlotEntity(0, operatingSystemsId, DayOfWeek.THURSDAY.value, 14 * 60, 15 * 60, "Lab 3", "Dr. A. Verma", SessionType.LAB.name),
            TimetableSlotEntity(0, realAnalysisId, DayOfWeek.THURSDAY.value, 15 * 60 + 30, 16 * 60 + 30, "Room 207", "Dr. Meera Nair", SessionType.TUTORIAL.name),
            // Friday
            TimetableSlotEntity(0, dataStructuresId, DayOfWeek.FRIDAY.value, 9 * 60, 10 * 60, "CS Lab 2", "Prof. R. Kulkarni", SessionType.LECTURE.name),
            TimetableSlotEntity(0, networksId, DayOfWeek.FRIDAY.value, 11 * 60, 12 * 60, "Room 302", "Prof. K. Rao", SessionType.LECTURE.name)
        )
        slots.forEach { db.timetableSlotDao().upsert(it) }

        // Historical conducted sessions to produce realistic metrics matching the design:
        // Real Analysis: 21/25 (84.0%), Data Structures: 18/25 (72.0%), Operating Systems: 8/13 (61.5%), Linear Algebra: 13/17 (76.5%), Networks: 3/3 (100%)
        val sessions = mutableListOf<ClassSessionEntity>()
        fun addHistory(
            subjectId: Long,
            presentCount: Int,
            absentCount: Int,
            cancelledCount: Int,
            room: String,
            instructor: String,
            startOffsetDays: Int
        ) {
            var dayOffset = startOffsetDays
            repeat(presentCount) {
                sessions += ClassSessionEntity(
                    subjectId = subjectId,
                    timetableSlotId = null,
                    dateEpochDay = today.minusDays(dayOffset.toLong()).toEpochDay(),
                    startTimeMinutes = 9 * 60,
                    endTimeMinutes = 10 * 60,
                    room = room,
                    instructor = instructor,
                    sessionType = SessionType.LECTURE.name,
                    status = AttendanceStatus.PRESENT.name
                )
                dayOffset += 2
            }
            repeat(absentCount) {
                sessions += ClassSessionEntity(
                    subjectId = subjectId,
                    timetableSlotId = null,
                    dateEpochDay = today.minusDays(dayOffset.toLong()).toEpochDay(),
                    startTimeMinutes = 10 * 60 + 30,
                    endTimeMinutes = 11 * 60 + 30,
                    room = room,
                    instructor = instructor,
                    sessionType = SessionType.LECTURE.name,
                    status = AttendanceStatus.ABSENT.name
                )
                dayOffset += 2
            }
            repeat(cancelledCount) {
                sessions += ClassSessionEntity(
                    subjectId = subjectId,
                    timetableSlotId = null,
                    dateEpochDay = today.minusDays(dayOffset.toLong()).toEpochDay(),
                    startTimeMinutes = 12 * 60,
                    endTimeMinutes = 13 * 60,
                    room = room,
                    instructor = instructor,
                    sessionType = SessionType.LECTURE.name,
                    status = AttendanceStatus.CANCELLED.name
                )
                dayOffset += 3
            }
        }

        addHistory(realAnalysisId, 20, 4, 1, "Room 207", "Dr. Meera Nair", 4)
        addHistory(dataStructuresId, 18, 6, 1, "CS Lab 2", "Prof. R. Kulkarni", 5)
        addHistory(operatingSystemsId, 8, 5, 1, "Lab 3", "Dr. A. Verma", 3)
        addHistory(linearAlgebraId, 13, 4, 0, "Room 104", "Dr. S. Iyer", 4)
        addHistory(networksId, 3, 0, 0, "Room 302", "Prof. K. Rao", 6)

        // Pending unmarked sessions from yesterday (excluded from % until marked)
        sessions += ClassSessionEntity(
            subjectId = operatingSystemsId,
            timetableSlotId = null,
            dateEpochDay = yesterday.toEpochDay(),
            startTimeMinutes = 14 * 60,
            endTimeMinutes = 15 * 60,
            room = "Lab 3",
            instructor = "Dr. A. Verma",
            sessionType = SessionType.LAB.name,
            status = AttendanceStatus.UNMARKED.name
        )
        sessions += ClassSessionEntity(
            subjectId = dataStructuresId,
            timetableSlotId = null,
            dateEpochDay = yesterday.toEpochDay(),
            startTimeMinutes = 10 * 60 + 30,
            endTimeMinutes = 11 * 60 + 30,
            room = "CS Lab 2",
            instructor = "Prof. R. Kulkarni",
            sessionType = SessionType.LAB.name,
            status = AttendanceStatus.UNMARKED.name
        )

        // Today's initial status if today is a weekday
        if (today.dayOfWeek.value in 1..5) {
            sessions += ClassSessionEntity(
                subjectId = realAnalysisId,
                timetableSlotId = null,
                dateEpochDay = today.toEpochDay(),
                startTimeMinutes = 9 * 60,
                endTimeMinutes = 10 * 60,
                room = "Room 207",
                instructor = "Dr. Meera Nair",
                sessionType = SessionType.LECTURE.name,
                status = AttendanceStatus.PRESENT.name
            )
            sessions += ClassSessionEntity(
                subjectId = dataStructuresId,
                timetableSlotId = null,
                dateEpochDay = today.toEpochDay(),
                startTimeMinutes = 10 * 60 + 30,
                endTimeMinutes = 11 * 60 + 30,
                room = "CS Lab 2",
                instructor = "Prof. R. Kulkarni",
                sessionType = SessionType.LAB.name,
                status = AttendanceStatus.ABSENT.name
            )
        }

        db.classSessionDao().insertAll(sessions)

        // Assignments
        db.assignmentDao().upsert(
            AssignmentEntity(
                subjectId = realAnalysisId,
                title = "Problem Set 4",
                dueDateTimeIso = LocalDateTime.of(today.plusDays(2), LocalTime.of(10, 0)).toString(),
                isCompleted = false,
                attachmentPath = null,
                attachmentName = null,
                attachmentMimeType = null
            )
        )
        db.assignmentDao().upsert(
            AssignmentEntity(
                subjectId = dataStructuresId,
                title = "Lab 6: Binary Trees",
                dueDateTimeIso = LocalDateTime.of(today.plusDays(5), LocalTime.of(11, 30)).toString(),
                isCompleted = true,
                attachmentPath = null,
                attachmentName = null,
                attachmentMimeType = null
            )
        )

        // Upcoming Holiday (next Friday if not today, else +7 days)
        val nextFriday = today.plusDays(((DayOfWeek.FRIDAY.value - today.dayOfWeek.value + 7) % 7).toLong().let {
            if (it == 0L) 7L else it
        })
        db.holidayDao().upsert(
            HolidayEntity(
                dateEpochDay = nextFriday.toEpochDay(),
                title = "Founder's Day"
            )
        )

        // Upcoming Saturday Routine Override (defaults to Tuesday routine as in blueprint)
        db.saturdayOverrideDao().upsert(
            SaturdayOverrideEntity(
                saturdayEpochDay = upcomingSat.toEpochDay(),
                routineMode = SaturdayRoutineMode.TUESDAY.name,
                announcedDaysAhead = 2
            )
        )
    }
}
