package com.attendly.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.attendly.app.domain.logic.AssignmentReminderCalculator
import com.attendly.app.domain.logic.PlannedAssignmentAlert
import com.attendly.app.domain.logic.ScheduleResolver
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import com.attendly.app.workers.WeeklySummaryWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val attendanceRepository: AttendanceRepository,
    private val preferencesRepository: PreferencesRepository
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun rescheduleAll() {
        val prefs = preferencesRepository.getPreferencesSnapshot().notificationPrefs
        val subjects = attendanceRepository.getSubjectsSnapshot()
        val slots = attendanceRepository.getTimetableSlotsSnapshot()
        val sessions = attendanceRepository.getSessionsSnapshot()
        val holidays = attendanceRepository.getHolidaysSnapshot()
        val overrides = attendanceRepository.getSaturdayOverridesSnapshot()
        val assignments = attendanceRepository.getAssignmentsSnapshot()

        val now = LocalDateTime.now()
        val today = now.toLocalDate()

        // 1. Schedule End-of-Class alarms for today + next 6 days (including Saturday overrides!)
        if (prefs.endOfClassReminders) {
            for (dayOffset in 0L..6L) {
                val date = today.plusDays(dayOffset)
                val agenda = ScheduleResolver.resolveDayAgenda(
                    date = date,
                    subjects = subjects,
                    timetableSlots = slots,
                    sessions = sessions,
                    holidays = holidays,
                    saturdayOverrides = overrides
                )
                for (item in agenda) {
                    val triggerTime = LocalDateTime.of(date, item.endTime)
                    if (!triggerTime.isAfter(now)) continue
                    if (item.status != AttendanceStatus.UNMARKED) continue

                    val requestCode = classAlarmRequestCode(date, item.subject.id, item.startTime)
                    val intent = Intent(context, ClassEndAlarmReceiver::class.java).apply {
                        putExtra(ClassEndAlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
                        putExtra(ClassEndAlarmReceiver.EXTRA_SUBJECT_ID, item.subject.id)
                        putExtra(ClassEndAlarmReceiver.EXTRA_SUBJECT_NAME, item.subject.name)
                        putExtra(ClassEndAlarmReceiver.EXTRA_SLOT_ID, item.slotId ?: -1L)
                        putExtra(ClassEndAlarmReceiver.EXTRA_DATE_EPOCH, date.toEpochDay())
                        putExtra(
                            ClassEndAlarmReceiver.EXTRA_START_MIN,
                            item.startTime.hour * 60 + item.startTime.minute
                        )
                        putExtra(
                            ClassEndAlarmReceiver.EXTRA_END_MIN,
                            item.endTime.hour * 60 + item.endTime.minute
                        )
                        putExtra(ClassEndAlarmReceiver.EXTRA_ROOM, item.room)
                        putExtra(ClassEndAlarmReceiver.EXTRA_INSTRUCTOR, item.instructor)
                        putExtra(ClassEndAlarmReceiver.EXTRA_SESSION_TYPE, item.sessionType.name)
                    }
                    scheduleExactOrInexact(requestCode, intent, triggerTime)
                }
            }
        }

        // 2. Schedule Assignment check-ins (9 AM & 5 PM) or Completed submission reminders
        val subjectMap = subjects.associateBy { it.id }
        for (assignment in assignments) {
            cancelAssignmentAlarms(assignment.id)
            if (!prefs.assignmentCheckIns) continue

            val upcoming = AssignmentReminderCalculator.computeUpcomingAlerts(assignment, now)
            val subjectName = subjectMap[assignment.subjectId]?.name ?: "Assignment"
            for (alert in upcoming) {
                val reqCode = assignmentAlarmRequestCode(assignment.id, alert.type)
                val intent = Intent(context, ScheduledReminderReceiver::class.java).apply {
                    action = ScheduledReminderReceiver.ACTION_ASSIGNMENT_REMINDER
                    putExtra(ScheduledReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
                    putExtra(ScheduledReminderReceiver.EXTRA_ASSIGNMENT_ID, assignment.id)
                    putExtra(ScheduledReminderReceiver.EXTRA_SUBJECT_NAME, subjectName)
                    putExtra(ScheduledReminderReceiver.EXTRA_ASSIGNMENT_TITLE, assignment.title)
                    putExtra(ScheduledReminderReceiver.EXTRA_DUE_ISO, assignment.dueDateTime.toString())
                    putExtra(ScheduledReminderReceiver.EXTRA_ALERT_TYPE, alert.type.name)
                }
                scheduleExactOrInexact(reqCode, intent, alert.triggerAt)
            }
        }

        // 3. Schedule Weekly 75% Recovery Alert (every Sunday at 9:00 AM)
        if (prefs.weeklySummary) {
            val nextSunday9Am = nextSundayNineAm(now)
            val weeklyIntent = Intent(context, ScheduledReminderReceiver::class.java).apply {
                action = ScheduledReminderReceiver.ACTION_WEEKLY_SUMMARY
            }
            scheduleExactOrInexact(WEEKLY_SUMMARY_REQUEST_CODE, weeklyIntent, nextSunday9Am)

            val weeklyWork = PeriodicWorkRequestBuilder<WeeklySummaryWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(
                    java.time.Duration.between(now, nextSunday9Am).toMillis().coerceAtLeast(60_000L),
                    TimeUnit.MILLISECONDS
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WeeklySummaryWorker.UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                weeklyWork
            )
        } else {
            val weeklyIntent = Intent(context, ScheduledReminderReceiver::class.java).apply {
                action = ScheduledReminderReceiver.ACTION_WEEKLY_SUMMARY
            }
            val pi = PendingIntent.getBroadcast(
                context,
                WEEKLY_SUMMARY_REQUEST_CODE,
                weeklyIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) alarmManager.cancel(pi)
            WorkManager.getInstance(context).cancelUniqueWork(WeeklySummaryWorker.UNIQUE_WORK_NAME)
        }
    }

    private fun cancelAssignmentAlarms(assignmentId: Long) {
        for (type in PlannedAssignmentAlert.AlertType.entries) {
            val reqCode = assignmentAlarmRequestCode(assignmentId, type)
            val intent = Intent(context, ScheduledReminderReceiver::class.java).apply {
                action = ScheduledReminderReceiver.ACTION_ASSIGNMENT_REMINDER
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) alarmManager.cancel(pi)
        }
    }

    private fun scheduleExactOrInexact(
        requestCode: Int,
        intent: Intent,
        triggerTime: LocalDateTime
    ) {
        val triggerMillis = triggerTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
                return
            } catch (_: SecurityException) {
                // Fall back to inexact alarm if revoked
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
    }

    private fun nextSundayNineAm(now: LocalDateTime): LocalDateTime {
        val thisSunday = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val candidate = LocalDateTime.of(thisSunday, LocalTime.of(9, 0))
        return if (candidate.isAfter(now)) candidate else candidate.plusWeeks(1)
    }

    private fun classAlarmRequestCode(date: LocalDate, subjectId: Long, startTime: LocalTime): Int {
        val raw = (date.toEpochDay() * 100_000L) + (subjectId * 1_500L) + (startTime.hour * 60 + startTime.minute)
        return 100_000 + (raw.hashCode() and 0x0FFFFFFF) % 400_000
    }

    private fun assignmentAlarmRequestCode(
        assignmentId: Long,
        type: PlannedAssignmentAlert.AlertType
    ): Int {
        return 600_000 + (assignmentId.toInt() * 10) + type.ordinal
    }

    companion object {
        private const val WEEKLY_SUMMARY_REQUEST_CODE = 900_001
    }
}
