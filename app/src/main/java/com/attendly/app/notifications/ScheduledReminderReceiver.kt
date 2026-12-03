package com.attendly.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.logic.PlannedAssignmentAlert
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
class ScheduledReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var attendanceRepository: AttendanceRepository
    @Inject lateinit var preferencesRepository: PreferencesRepository
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = preferencesRepository.getPreferencesSnapshot().notificationPrefs
                notificationHelper.ensureChannels(prefs)

                when (intent.action) {
                    ACTION_ASSIGNMENT_REMINDER -> {
                        if (!prefs.assignmentCheckIns) return@launch
                        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 600_001)
                        val assignmentId = intent.getLongExtra(EXTRA_ASSIGNMENT_ID, -1L)
                        val subjectName = intent.getStringExtra(EXTRA_SUBJECT_NAME) ?: "Assignment"
                        val title = intent.getStringExtra(EXTRA_ASSIGNMENT_TITLE) ?: "Task"
                        val dueIso = intent.getStringExtra(EXTRA_DUE_ISO)
                        val alertType = runCatching {
                            PlannedAssignmentAlert.AlertType.valueOf(
                                intent.getStringExtra(EXTRA_ALERT_TYPE) ?: ""
                            )
                        }.getOrNull()

                        val assignment = attendanceRepository.getAssignmentsSnapshot()
                            .firstOrNull { it.id == assignmentId } ?: return@launch

                        val dueFmt = dueIso?.let {
                            runCatching {
                                LocalDateTime.parse(it)
                                    .format(DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a"))
                            }.getOrNull()
                        } ?: "soon"

                        when (alertType) {
                            PlannedAssignmentAlert.AlertType.CHECK_IN_9AM,
                            PlannedAssignmentAlert.AlertType.CHECK_IN_5PM -> {
                                if (!assignment.isCompleted) {
                                    notificationHelper.showAssignmentCheckInNotification(
                                        notificationId = notificationId,
                                        assignmentId = assignmentId,
                                        subjectName = subjectName,
                                        title = title,
                                        dueFormatted = dueFmt
                                    )
                                }
                            }
                            PlannedAssignmentAlert.AlertType.ONE_DAY_BEFORE,
                            PlannedAssignmentAlert.AlertType.DUE_TIME -> {
                                if (assignment.isCompleted) {
                                    notificationHelper.showAssignmentSubmissionNotification(
                                        notificationId = notificationId,
                                        subjectName = subjectName,
                                        title = title,
                                        isOneDayBefore = alertType == PlannedAssignmentAlert.AlertType.ONE_DAY_BEFORE,
                                        dueFormatted = dueFmt
                                    )
                                }
                            }
                            null -> Unit
                        }
                        reminderScheduler.rescheduleAll()
                    }

                    ACTION_WEEKLY_SUMMARY -> {
                        if (!prefs.weeklySummary) return@launch
                        val subjects = attendanceRepository.getSubjectsSnapshot()
                        val sessions = attendanceRepository.getSessionsSnapshot()
                        val summaries = AttendanceCalculator.calculateSubjectSummaries(subjects, sessions)
                        val alert = AttendanceCalculator.buildWeeklyRecoveryBanner(summaries)
                        notificationHelper.showWeeklyRecoveryNotification(alert, summaries)
                        reminderScheduler.rescheduleAll()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_ASSIGNMENT_REMINDER = "com.attendly.app.ACTION_ASSIGNMENT_REMINDER"
        const val ACTION_WEEKLY_SUMMARY = "com.attendly.app.ACTION_WEEKLY_SUMMARY"

        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_ASSIGNMENT_ID = "extra_assignment_id"
        const val EXTRA_SUBJECT_NAME = "extra_subject_name"
        const val EXTRA_ASSIGNMENT_TITLE = "extra_assignment_title"
        const val EXTRA_DUE_ISO = "extra_due_iso"
        const val EXTRA_ALERT_TYPE = "extra_alert_type"
    }
}
