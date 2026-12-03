package com.attendly.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.model.Assignment
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.ThemeMode
import com.attendly.app.domain.model.UserPreferences
import com.attendly.app.ui.AttendlyUiState
import com.attendly.app.ui.screens.HomeScreen
import com.attendly.app.ui.theme.AttendlyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class AttendlyUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeDashboard_displaysRecoveryBanner_andHandlesSaturdayAndAssignmentActions() {
        val subjects = listOf(
            Subject(1L, "Real Analysis", "MATH", 0xFF007AFF),
            Subject(2L, "Data Structures", "DSA", 0xFFFF9500)
        )
        val sessions = buildList {
            repeat(21) {
                add(
                    ClassSession(
                        id = it.toLong() + 1,
                        subjectId = 1L,
                        date = LocalDate.now().minusDays(2),
                        startTime = LocalTime.of(9, 0),
                        endTime = LocalTime.of(10, 0),
                        status = AttendanceStatus.PRESENT
                    )
                )
            }
            repeat(4) {
                add(
                    ClassSession(
                        id = 100L + it,
                        subjectId = 1L,
                        date = LocalDate.now().minusDays(3),
                        startTime = LocalTime.of(9, 0),
                        endTime = LocalTime.of(10, 0),
                        status = AttendanceStatus.ABSENT
                    )
                )
            }
            repeat(18) {
                add(
                    ClassSession(
                        id = 200L + it,
                        subjectId = 2L,
                        date = LocalDate.now().minusDays(2),
                        startTime = LocalTime.of(10, 30),
                        endTime = LocalTime.of(11, 30),
                        status = AttendanceStatus.PRESENT
                    )
                )
            }
            repeat(7) {
                add(
                    ClassSession(
                        id = 300L + it,
                        subjectId = 2L,
                        date = LocalDate.now().minusDays(3),
                        startTime = LocalTime.of(10, 30),
                        endTime = LocalTime.of(11, 30),
                        status = AttendanceStatus.ABSENT
                    )
                )
            }
        }
        val summaries = AttendanceCalculator.calculateSubjectSummaries(subjects, sessions)
        val uiState = AttendlyUiState(
            isLoading = false,
            preferences = UserPreferences(themeMode = ThemeMode.LIGHT),
            subjects = subjects,
            sessions = sessions,
            assignments = listOf(
                Assignment(
                    id = 1L,
                    subjectId = 1L,
                    title = "Problem Set 4",
                    dueDateTime = LocalDateTime.now().plusDays(2),
                    isCompleted = false,
                    attachmentPath = "/tmp/ps4.pdf",
                    attachmentName = "Problem_Set_4.pdf"
                )
            ),
            overallMetrics = AttendanceCalculator.calculateMetrics(sessions),
            subjectSummaries = summaries,
            weeklyRecoveryAlert = AttendanceCalculator.buildWeeklyRecoveryBanner(summaries),
            upcomingSaturday = LocalDate.of(2026, 12, 5),
            upcomingSaturdayMode = SaturdayRoutineMode.OFF
        )

        var selectedSatMode: SaturdayRoutineMode? = null
        var completedClicked = false

        composeRule.setContent {
            AttendlyTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    uiState = uiState,
                    onToggleTheme = {},
                    onOpenNotificationSettings = {},
                    onSelectSaturdayRoutine = { _, mode -> selectedSatMode = mode },
                    onMarkPendingSession = { _, _ -> },
                    onMarkTodaySlot = { _, _ -> },
                    onSetAssignmentCompleted = { _, completed -> completedClicked = completed },
                    onAttachAssignmentFile = { _, _ -> },
                    onOpenAssignmentAttachment = {},
                    onDeleteAssignmentAttachment = {},
                    onAddAssignment = { _, _, _ -> },
                    onAddSubject = { _, _, _, _, _ -> },
                    onDeleteSubject = {},
                    onUpdateSessionStatus = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("1 subject below 75% this week").assertIsDisplayed()
        composeRule.onNodeWithText("Problem Set 4").assertIsDisplayed()
        composeRule.onNodeWithText("Problem_Set_4.pdf").assertIsDisplayed()

        composeRule.onNodeWithText("Tue").performClick()
        assertEquals(SaturdayRoutineMode.TUESDAY, selectedSatMode)

        composeRule.onNodeWithText("Completed").performClick()
        assertEquals(true, completedClicked)
    }
}
