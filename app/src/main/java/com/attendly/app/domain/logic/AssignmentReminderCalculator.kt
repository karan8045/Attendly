package com.attendly.app.domain.logic

import com.attendly.app.domain.model.Assignment
import java.time.LocalDateTime
import java.time.LocalTime

data class PlannedAssignmentAlert(
    val type: AlertType,
    val triggerAt: LocalDateTime
) {
    enum class AlertType {
        CHECK_IN_9AM,
        CHECK_IN_5PM,
        ONE_DAY_BEFORE,
        DUE_TIME
    }
}

object AssignmentReminderCalculator {

    private val MORNING_CHECK_IN = LocalTime.of(9, 0)
    private val EVENING_CHECK_IN = LocalTime.of(17, 0)

    /**
     * Computes the next scheduled alerts for an assignment from [now]:
     * - While incomplete: next 9:00 AM and next 5:00 PM check-ins (before due time).
     * - Once completed: 1 day before due time + exact due/submission time (when in the future).
     */
    fun computeUpcomingAlerts(
        assignment: Assignment,
        now: LocalDateTime
    ): List<PlannedAssignmentAlert> {
        val alerts = mutableListOf<PlannedAssignmentAlert>()
        if (!assignment.isCompleted) {
            if (!assignment.dueDateTime.isAfter(now)) return emptyList()
            val todayMorning = LocalDateTime.of(now.toLocalDate(), MORNING_CHECK_IN)
            val morningTrigger = if (todayMorning.isAfter(now)) todayMorning else todayMorning.plusDays(1)
            if (!morningTrigger.isAfter(assignment.dueDateTime)) {
                alerts += PlannedAssignmentAlert(
                    PlannedAssignmentAlert.AlertType.CHECK_IN_9AM,
                    morningTrigger
                )
            }

            val todayEvening = LocalDateTime.of(now.toLocalDate(), EVENING_CHECK_IN)
            val eveningTrigger = if (todayEvening.isAfter(now)) todayEvening else todayEvening.plusDays(1)
            if (!eveningTrigger.isAfter(assignment.dueDateTime)) {
                alerts += PlannedAssignmentAlert(
                    PlannedAssignmentAlert.AlertType.CHECK_IN_5PM,
                    eveningTrigger
                )
            }
        } else {
            val oneDayBefore = assignment.dueDateTime.minusDays(1)
            if (oneDayBefore.isAfter(now)) {
                alerts += PlannedAssignmentAlert(
                    PlannedAssignmentAlert.AlertType.ONE_DAY_BEFORE,
                    oneDayBefore
                )
            }
            if (assignment.dueDateTime.isAfter(now)) {
                alerts += PlannedAssignmentAlert(
                    PlannedAssignmentAlert.AlertType.DUE_TIME,
                    assignment.dueDateTime
                )
            }
        }
        return alerts.sortedBy { it.triggerAt }
    }
}
