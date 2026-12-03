package com.attendly.app.domain.logic

import com.attendly.app.domain.model.Holiday
import com.attendly.app.domain.model.SaturdayOverride
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.SessionType
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.TimetableSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class ScheduleResolverTest {

    private val subjects = listOf(
        Subject(1L, "Real Analysis", "MATH", 0xFF007AFF),
        Subject(2L, "Data Structures", "DSA", 0xFFFF9500)
    )

    private val slots = listOf(
        TimetableSlot(
            id = 10L,
            subjectId = 1L,
            dayOfWeek = DayOfWeek.TUESDAY,
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(10, 0),
            room = "Room 207",
            sessionType = SessionType.LECTURE
        ),
        TimetableSlot(
            id = 11L,
            subjectId = 2L,
            dayOfWeek = DayOfWeek.TUESDAY,
            startTime = LocalTime.of(10, 30),
            endTime = LocalTime.of(11, 30),
            room = "CS Lab 2",
            sessionType = SessionType.LAB
        )
    )

    @Test
    fun `saturday off returns no scheduled slots`() {
        val sat = LocalDate.of(2026, 12, 5) // Saturday
        val overrides = listOf(SaturdayOverride(sat, SaturdayRoutineMode.OFF))

        val agenda = ScheduleResolver.resolveDayAgenda(
            date = sat,
            subjects = subjects,
            timetableSlots = slots,
            sessions = emptyList(),
            holidays = emptyList(),
            saturdayOverrides = overrides
        )
        assertTrue(agenda.isEmpty())
    }

    @Test
    fun `saturday override following tuesday resolves tuesday classes`() {
        val sat = LocalDate.of(2026, 12, 5) // Saturday
        val overrides = listOf(SaturdayOverride(sat, SaturdayRoutineMode.TUESDAY))

        val agenda = ScheduleResolver.resolveDayAgenda(
            date = sat,
            subjects = subjects,
            timetableSlots = slots,
            sessions = emptyList(),
            holidays = emptyList(),
            saturdayOverrides = overrides
        )
        assertEquals(2, agenda.size)
        assertTrue(agenda.all { it.isFromSaturdayOverride })
        assertEquals("Real Analysis", agenda[0].subject.name)
        assertEquals("Data Structures", agenda[1].subject.name)
    }

    @Test
    fun `holiday skips scheduled slots on that date`() {
        val tuesday = LocalDate.of(2026, 12, 1)
        val holidays = listOf(Holiday(1L, tuesday, "Founder's Day"))

        val agenda = ScheduleResolver.resolveDayAgenda(
            date = tuesday,
            subjects = subjects,
            timetableSlots = slots,
            sessions = emptyList(),
            holidays = holidays,
            saturdayOverrides = emptyList()
        )
        assertTrue(agenda.isEmpty())
    }
}
