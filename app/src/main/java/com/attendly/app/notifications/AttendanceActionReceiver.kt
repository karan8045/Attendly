package com.attendly.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.SessionType
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import com.attendly.app.widget.AttendlyWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/**
 * Handles Present / Absent / Cancelled actions directly from notifications without opening the app,
 * as well as Assignment Completed / Not Yet check-in actions.
 */
@AndroidEntryPoint
class AttendanceActionReceiver : BroadcastReceiver() {

    @Inject lateinit var attendanceRepository: AttendanceRepository
    @Inject lateinit var preferencesRepository: PreferencesRepository
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
                when (intent.action) {
                    ACTION_MARK_ATTENDANCE -> {
                        val subjectId = intent.getLongExtra(EXTRA_SUBJECT_ID, -1L)
                        val slotId = intent.getLongExtra(EXTRA_SLOT_ID, -1L).takeIf { it > 0 }
                        val dateEpoch = intent.getLongExtra(EXTRA_DATE_EPOCH, LocalDate.now().toEpochDay())
                        val startMin = intent.getIntExtra(EXTRA_START_MIN, 9 * 60)
                        val endMin = intent.getIntExtra(EXTRA_END_MIN, 10 * 60)
                        val room = intent.getStringExtra(EXTRA_ROOM).orEmpty()
                        val instructor = intent.getStringExtra(EXTRA_INSTRUCTOR).orEmpty()
                        val sessionType = runCatching {
                            SessionType.valueOf(intent.getStringExtra(EXTRA_SESSION_TYPE) ?: "LECTURE")
                        }.getOrDefault(SessionType.LECTURE)
                        val status = runCatching {
                            AttendanceStatus.valueOf(intent.getStringExtra(EXTRA_STATUS) ?: "PRESENT")
                        }.getOrDefault(AttendanceStatus.PRESENT)

                        if (subjectId > 0) {
                            attendanceRepository.markSessionAttendance(
                                subjectId = subjectId,
                                timetableSlotId = slotId,
                                date = LocalDate.ofEpochDay(dateEpoch),
                                startTime = LocalTime.of(startMin / 60, startMin % 60),
                                endTime = LocalTime.of(endMin / 60, endMin % 60),
                                room = room,
                                instructor = instructor,
                                sessionType = sessionType,
                                status = status
                            )

                            if (status == AttendanceStatus.ABSENT) {
                                val prefs = preferencesRepository.getPreferencesSnapshot().notificationPrefs
                                if (prefs.attendanceRiskAlerts) {
                                    val subjects = attendanceRepository.getSubjectsSnapshot()
                                    val sessions = attendanceRepository.getSessionsSnapshot()
                                    val summary = AttendanceCalculator
                                        .calculateSubjectSummaries(subjects, sessions)
                                        .firstOrNull { it.subject.id == subjectId }
                                    if (summary != null && summary.metrics.conducted > 0 && !summary.metrics.meetsRequirement) {
                                        notificationHelper.ensureChannels(prefs)
                                        notificationHelper.showRiskAlertNotification(summary)
                                    }
                                }
                            }
                        }

                        if (notificationId > 0) notificationHelper.cancel(notificationId)
                        AttendlyWidgetUpdater.updateAll(context)
                    }

                    ACTION_ASSIGNMENT_CHECK_IN -> {
                        val assignmentId = intent.getLongExtra(EXTRA_ASSIGNMENT_ID, -1L)
                        val completed = intent.getBooleanExtra(EXTRA_ASSIGNMENT_COMPLETED, false)
                        if (assignmentId > 0) {
                            attendanceRepository.setAssignmentCompleted(assignmentId, completed)
                            reminderScheduler.rescheduleAll()
                        }
                        if (notificationId > 0) notificationHelper.cancel(notificationId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_ATTENDANCE = "com.attendly.app.ACTION_MARK_ATTENDANCE"
        const val ACTION_ASSIGNMENT_CHECK_IN = "com.attendly.app.ACTION_ASSIGNMENT_CHECK_IN"

        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_SUBJECT_ID = "extra_subject_id"
        const val EXTRA_SLOT_ID = "extra_slot_id"
        const val EXTRA_DATE_EPOCH = "extra_date_epoch"
        const val EXTRA_START_MIN = "extra_start_min"
        const val EXTRA_END_MIN = "extra_end_min"
        const val EXTRA_ROOM = "extra_room"
        const val EXTRA_INSTRUCTOR = "extra_instructor"
        const val EXTRA_SESSION_TYPE = "extra_session_type"
        const val EXTRA_STATUS = "extra_status"

        const val EXTRA_ASSIGNMENT_ID = "extra_assignment_id"
        const val EXTRA_ASSIGNMENT_COMPLETED = "extra_assignment_completed"
    }
}
