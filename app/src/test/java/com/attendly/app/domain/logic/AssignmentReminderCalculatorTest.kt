package com.attendly.app.domain.logic

import com.attendly.app.domain.model.Assignment
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class AssignmentReminderCalculatorTest {

    @Test
    fun `pending assignment schedules 9am and 5pm check-ins`() {
        val now = LocalDateTime.of(2026, 12, 3, 10, 0)
        val due = LocalDateTime.of(2026, 12, 5, 10, 0)
        val assignment = Assignment(
            id = 1L,
            subjectId = 1L,
            title = "Problem Set 4",
            dueDateTime = due,
            isCompleted = false
        )

        val alerts = AssignmentReminderCalculator.computeUpcomingAlerts(assignment, now)
        assertEquals(2, alerts.size)
        // Next 5 PM today, then 9 AM tomorrow
        assertEquals(PlannedAssignmentAlert.AlertType.CHECK_IN_5PM, alerts[0].type)
        assertEquals(LocalDateTime.of(2026, 12, 3, 17, 0), alerts[0].triggerAt)
        assertEquals(PlannedAssignmentAlert.AlertType.CHECK_IN_9AM, alerts[1].type)
        assertEquals(LocalDateTime.of(2026, 12, 4, 9, 0), alerts[1].triggerAt)
    }

    @Test
    fun `completed assignment schedules 1 day before and due time alerts`() {
        val now = LocalDateTime.of(2026, 12, 3, 10, 0)
        val due = LocalDateTime.of(2026, 12, 8, 11, 30)
        val assignment = Assignment(
            id = 2L,
            subjectId = 2L,
            title = "Lab 6",
            dueDateTime = due,
            isCompleted = true
        )

        val alerts = AssignmentReminderCalculator.computeUpcomingAlerts(assignment, now)
        assertEquals(2, alerts.size)
        assertEquals(PlannedAssignmentAlert.AlertType.ONE_DAY_BEFORE, alerts[0].type)
        assertEquals(LocalDateTime.of(2026, 12, 7, 11, 30), alerts[0].triggerAt)
        assertEquals(PlannedAssignmentAlert.AlertType.DUE_TIME, alerts[1].type)
        assertEquals(due, alerts[1].triggerAt)
    }
}
