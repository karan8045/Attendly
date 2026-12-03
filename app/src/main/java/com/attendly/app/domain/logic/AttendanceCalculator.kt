package com.attendly.app.domain.logic

import com.attendly.app.domain.model.AttendanceMetrics
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.SubjectAttendanceSummary
import java.util.Locale

object AttendanceCalculator {

    fun calculateMetrics(sessions: List<ClassSession>): AttendanceMetrics {
        var present = 0
        var absent = 0
        var unmarked = 0
        var cancelled = 0
        for (session in sessions) {
            when (session.status) {
                AttendanceStatus.PRESENT -> present++
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.UNMARKED -> unmarked++
                AttendanceStatus.CANCELLED -> cancelled++
            }
        }
        return AttendanceMetrics(
            present = present,
            absent = absent,
            unmarked = unmarked,
            cancelled = cancelled
        )
    }

    fun calculateSubjectSummaries(
        subjects: List<Subject>,
        sessions: List<ClassSession>
    ): List<SubjectAttendanceSummary> {
        val grouped = sessions.groupBy { it.subjectId }
        return subjects
            .filterNot { it.isArchived }
            .map { subject ->
                SubjectAttendanceSummary(
                    subject = subject,
                    metrics = calculateMetrics(grouped[subject.id].orEmpty())
                )
            }
    }

    fun formatPercentage(metrics: AttendanceMetrics): String {
        val pct = metrics.percentage ?: return "Not enough data"
        return String.format(Locale.US, "%.1f%%", pct)
    }

    fun smartGuidance(metrics: AttendanceMetrics): String {
        if (metrics.conducted == 0) {
            return "Not enough data — mark your first class to start tracking."
        }
        return if (metrics.meetsRequirement) {
            val safe = metrics.safeAbsencesRemaining
            if (safe == 0) {
                "Right on the 75% threshold — attend the next class to build a buffer."
            } else {
                val noun = if (safe == 1) "class" else "classes"
                "You can safely miss up to $safe more $noun and stay above 75%."
            }
        } else {
            val needed = metrics.classesNeededFor75
            val noun = if (needed == 1) "class" else "classes"
            "Attend the next $needed $noun to reach 75%."
        }
    }

    fun subjectShortGuidance(metrics: AttendanceMetrics): String {
        if (metrics.conducted == 0) return "Not enough data"
        return if (metrics.meetsRequirement) {
            val safe = metrics.safeAbsencesRemaining
            if (safe == 0) "On 75% border"
            else "Can miss $safe more ${if (safe == 1) "class" else "classes"}"
        } else {
            val needed = metrics.classesNeededFor75
            val prefix = if ((metrics.percentage ?: 0.0) < 70.0) "Critical · " else ""
            "${prefix}Attend next $needed ${if (needed == 1) "class" else "classes"}"
        }
    }

    fun simulateFuture(
        current: AttendanceMetrics,
        attendCount: Int,
        missCount: Int
    ): AttendanceMetrics {
        val safeAttend = attendCount.coerceAtLeast(0)
        val safeMiss = missCount.coerceAtLeast(0)
        return AttendanceMetrics(
            present = current.present + safeAttend,
            absent = current.absent + safeMiss,
            unmarked = current.unmarked,
            cancelled = current.cancelled
        )
    }

    fun buildWeeklyRecoveryBanner(summaries: List<SubjectAttendanceSummary>): WeeklyRecoveryAlert? {
        val below75 = summaries
            .filter { it.metrics.conducted > 0 && !it.metrics.meetsRequirement }
            .sortedBy { it.metrics.percentage ?: 100.0 }
        if (below75.isEmpty()) return null

        val parts = below75.map { summary ->
            val n = summary.metrics.classesNeededFor75
            val clsWord = if (n == 1) "class" else "classes"
            "$n consecutive ${summary.subject.name} $clsWord"
        }
        val joined = when (parts.size) {
            1 -> parts[0]
            2 -> "${parts[0]} and ${parts[1]}"
            else -> parts.dropLast(1).joinToString(", ") + ", and ${parts.last()}"
        }
        val subjectWord = if (below75.size == 1) "subject" else "subjects"
        return WeeklyRecoveryAlert(
            belowCount = below75.size,
            headline = "${below75.size} $subjectWord below 75% this week",
            detail = "Attend $joined to meet 75%.",
            subjects = below75
        )
    }
}

data class WeeklyRecoveryAlert(
    val belowCount: Int,
    val headline: String,
    val detail: String,
    val subjects: List<SubjectAttendanceSummary>
)
