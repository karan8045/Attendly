package com.attendly.app.domain.logic

import com.attendly.app.domain.model.SessionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

class OcrTimetableTextParserTest {

    @Test
    fun `parses multi-day timetable lines with rooms and 12h or 24h times`() {
        val raw = """
            Monday
            09:00 - 10:00 Real Analysis Room 207
            10:30 AM - 11:30 AM Data Structures Lab CS Lab 2
            Wednesday
            14:00 - 15:00 Linear Algebra Tut Room 104
        """.trimIndent()

        val parsed = OcrTimetableTextParser.parse(raw)
        assertEquals(3, parsed.size)

        assertEquals(DayOfWeek.MONDAY, parsed[0].dayOfWeek)
        assertEquals(LocalTime.of(9, 0), parsed[0].startTime)
        assertEquals(LocalTime.of(10, 0), parsed[0].endTime)
        assertEquals("Real Analysis", parsed[0].subjectName)
        assertEquals("Room 207", parsed[0].room)
        assertEquals(SessionType.LECTURE, parsed[0].sessionType)

        assertEquals(DayOfWeek.MONDAY, parsed[1].dayOfWeek)
        assertEquals(LocalTime.of(10, 30), parsed[1].startTime)
        assertEquals(LocalTime.of(11, 30), parsed[1].endTime)
        assertEquals(SessionType.LAB, parsed[1].sessionType)

        assertEquals(DayOfWeek.WEDNESDAY, parsed[2].dayOfWeek)
        assertEquals(LocalTime.of(14, 0), parsed[2].startTime)
        assertEquals(LocalTime.of(15, 0), parsed[2].endTime)
        assertEquals(SessionType.TUTORIAL, parsed[2].sessionType)
    }
}
