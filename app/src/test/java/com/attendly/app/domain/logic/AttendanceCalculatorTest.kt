package com.attendly.app.domain.logic

import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.RiskTier
import com.attendly.app.domain.model.Subject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AttendanceCalculatorTest {

    private fun session(subjectId: Long, status: AttendanceStatus): ClassSession = ClassSession(
        subjectId = subjectId,
        date = LocalDate.of(2026, 12, 2),
        startTime = LocalTime.of(9, 0),
        endTime = LocalTime.of(10, 0),
        status = status
    )

    @Test
    fun `cancelled and unmarked sessions are excluded from conducted total and percentage`() {
        val sessions = buildList {
            repeat(63) { add(session(1L, AttendanceStatus.PRESENT)) }
            repeat(14) { add(session(1L, AttendanceStatus.ABSENT)) }
            repeat(2) { add(session(1L, AttendanceStatus.UNMARKED)) }
            repeat(3) { add(session(1L, AttendanceStatus.CANCELLED)) }
        }

        val metrics = AttendanceCalculator.calculateMetrics(sessions)
        assertEquals(63, metrics.present)
        assertEquals(14, metrics.absent)
        assertEquals(2, metrics.unmarked)
        assertEquals(3, metrics.cancelled)
        assertEquals(77, metrics.conducted)
        assertTrue(metrics.meetsRequirement) // 4*63=252 >= 3*77=231
        assertEquals(7, metrics.safeAbsencesRemaining) // (252 - 231) / 3 = 7
        assertEquals(0, metrics.classesNeededFor75)
        assertEquals(RiskTier.SAFE, metrics.riskTier)
        assertEquals("81.8%", AttendanceCalculator.formatPercentage(metrics))
    }

    @Test
    fun `zero conducted returns not enough data`() {
        val sessions = listOf(
            session(1L, AttendanceStatus.UNMARKED),
            session(1L, AttendanceStatus.CANCELLED)
        )
        val metrics = AttendanceCalculator.calculateMetrics(sessions)
        assertEquals(0, metrics.conducted)
        assertNull(metrics.percentage)
        assertEquals(RiskTier.NO_DATA, metrics.riskTier)
        assertEquals("Not enough data", AttendanceCalculator.formatPercentage(metrics))
    }

    @Test
    fun `exact 75 percent boundary 4P equals 3T`() {
        val sessions = buildList {
            repeat(3) { add(session(1L, AttendanceStatus.PRESENT)) }
            add(session(1L, AttendanceStatus.ABSENT))
        }
        val metrics = AttendanceCalculator.calculateMetrics(sessions)
        assertTrue(metrics.meetsRequirement)
        assertEquals(0, metrics.safeAbsencesRemaining)
        assertEquals(0, metrics.classesNeededFor75)
        assertEquals(RiskTier.SAFE, metrics.riskTier)
    }

    @Test
    fun `below 75 percent computes exact consecutive classes needed`() {
        // 18/25 = 72.0% -> 3*25 - 4*18 = 3
        val dsaSessions = buildList {
            repeat(18) { add(session(2L, AttendanceStatus.PRESENT)) }
            repeat(7) { add(session(2L, AttendanceStatus.ABSENT)) }
        }
        val dsaMetrics = AttendanceCalculator.calculateMetrics(dsaSessions)
        assertFalse(dsaMetrics.meetsRequirement)
        assertEquals(3, dsaMetrics.classesNeededFor75)
        assertEquals(RiskTier.WARNING, dsaMetrics.riskTier)

        // 8/13 = 61.5% -> 3*13 - 4*8 = 7
        val osSessions = buildList {
            repeat(8) { add(session(3L, AttendanceStatus.PRESENT)) }
            repeat(5) { add(session(3L, AttendanceStatus.ABSENT)) }
        }
        val osMetrics = AttendanceCalculator.calculateMetrics(osSessions)
        assertFalse(osMetrics.meetsRequirement)
        assertEquals(7, osMetrics.classesNeededFor75)
        assertEquals(RiskTier.CRITICAL, osMetrics.riskTier)
    }

    @Test
    fun `weekly recovery banner lists all subjects below 75 with exact counts`() {
        val subjects = listOf(
            Subject(1L, "Real Analysis", "MATH", 0xFF007AFF),
            Subject(2L, "Data Structures", "DSA", 0xFFFF9500),
            Subject(3L, "Operating Systems", "OS", 0xFFFF3B30)
        )
        val sessions = buildList {
            repeat(21) { add(session(1L, AttendanceStatus.PRESENT)) }
            repeat(4) { add(session(1L, AttendanceStatus.ABSENT)) }
            repeat(18) { add(session(2L, AttendanceStatus.PRESENT)) }
            repeat(7) { add(session(2L, AttendanceStatus.ABSENT)) }
            repeat(8) { add(session(3L, AttendanceStatus.PRESENT)) }
            repeat(5) { add(session(3L, AttendanceStatus.ABSENT)) }
        }

        val summaries = AttendanceCalculator.calculateSubjectSummaries(subjects, sessions)
        val alert = AttendanceCalculator.buildWeeklyRecoveryBanner(summaries)

        assertNotNull(alert)
        assertEquals(2, alert!!.belowCount)
        assertEquals("2 subjects below 75% this week", alert.headline)
        assertEquals(
            "Attend 7 consecutive Operating Systems classes and 3 consecutive Data Structures classes to meet 75%.",
            alert.detail
        )
    }
}
