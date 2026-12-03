package com.attendly.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.attendly.app.MainActivity
import com.attendly.app.R
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.logic.WeeklyRecoveryAlert
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.NotificationPreferences
import com.attendly.app.domain.model.SubjectAttendanceSummary
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_CLASS_END = "attendly_class_end"
        const val CHANNEL_ASSIGNMENTS = "attendly_assignments"
        const val CHANNEL_WEEKLY_SUMMARY = "attendly_weekly_summary"
        const val CHANNEL_RISK_ALERTS = "attendly_risk_alerts"
        const val CHANNEL_SYSTEM_INFO = "attendly_system_info"

        const val EXTRA_NAV_DESTINATION = "nav_destination"
    }

    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a")

    fun ensureChannels(prefs: NotificationPreferences = NotificationPreferences()) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val classChannel = NotificationChannel(
            CHANNEL_CLASS_END,
            "End-of-Class Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Reminds you at class end time with Present, Absent, and Cancelled actions."
            enableVibration(prefs.soundAndVibration)
            if (!prefs.soundAndVibration) setSound(null, null)
        }

        val assignChannel = NotificationChannel(
            CHANNEL_ASSIGNMENTS,
            "Assignment Check-Ins & Deadlines",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "9:00 AM & 5:00 PM check-ins and submission reminders."
            enableVibration(prefs.soundAndVibration)
        }

        val weeklyChannel = NotificationChannel(
            CHANNEL_WEEKLY_SUMMARY,
            "Weekly 75% Summary",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Sunday 9:00 AM summary listing subjects below 75% and recovery steps."
            enableVibration(prefs.soundAndVibration)
        }

        val riskChannel = NotificationChannel(
            CHANNEL_RISK_ALERTS,
            "Attendance Risk Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a subject drops below the 75% minimum requirement."
            enableVibration(prefs.soundAndVibration)
        }

        val systemChannel = NotificationChannel(
            CHANNEL_SYSTEM_INFO,
            "Backup & System Info",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Local export and backup confirmations."
        }

        manager.createNotificationChannels(
            listOf(classChannel, assignChannel, weeklyChannel, riskChannel, systemChannel)
        )
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showClassEndNotification(
        notificationId: Int,
        subjectId: Long,
        subjectName: String,
        timetableSlotId: Long?,
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        room: String,
        instructor: String,
        sessionTypeName: String,
        silent: Boolean = false
    ) {
        if (!hasNotificationPermission()) return

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_NAV_DESTINATION, "home")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun actionIntent(status: AttendanceStatus, offset: Int): PendingIntent {
            val intent = Intent(context, AttendanceActionReceiver::class.java).apply {
                action = AttendanceActionReceiver.ACTION_MARK_ATTENDANCE
                putExtra(AttendanceActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(AttendanceActionReceiver.EXTRA_SUBJECT_ID, subjectId)
                putExtra(AttendanceActionReceiver.EXTRA_SLOT_ID, timetableSlotId ?: -1L)
                putExtra(AttendanceActionReceiver.EXTRA_DATE_EPOCH, date.toEpochDay())
                putExtra(AttendanceActionReceiver.EXTRA_START_MIN, startTime.hour * 60 + startTime.minute)
                putExtra(AttendanceActionReceiver.EXTRA_END_MIN, endTime.hour * 60 + endTime.minute)
                putExtra(AttendanceActionReceiver.EXTRA_ROOM, room)
                putExtra(AttendanceActionReceiver.EXTRA_INSTRUCTOR, instructor)
                putExtra(AttendanceActionReceiver.EXTRA_SESSION_TYPE, sessionTypeName)
                putExtra(AttendanceActionReceiver.EXTRA_STATUS, status.name)
            }
            return PendingIntent.getBroadcast(
                context,
                notificationId * 10 + offset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val timeSpan = "${startTime.format(timeFmt)} – ${endTime.format(timeFmt)}"
        val roomPart = if (room.isNotBlank()) " · $room" else ""
        val body = "$timeSpan$roomPart · Did you attend?"

        val builder = NotificationCompat.Builder(context, CHANNEL_CLASS_END)
            .setSmallIcon(R.drawable.ic_notification_school)
            .setContentTitle("$subjectName just ended")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSubText("Class ended")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setSilent(silent)
            .addAction(0, "Present", actionIntent(AttendanceStatus.PRESENT, 1))
            .addAction(0, "Absent", actionIntent(AttendanceStatus.ABSENT, 2))
            .addAction(0, "Cancelled", actionIntent(AttendanceStatus.CANCELLED, 3))

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    fun showAssignmentCheckInNotification(
        notificationId: Int,
        assignmentId: Long,
        subjectName: String,
        title: String,
        dueFormatted: String
    ) {
        if (!hasNotificationPermission()) return

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_NAV_DESTINATION, "home")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun assignAction(completed: Boolean, offset: Int): PendingIntent {
            val intent = Intent(context, AttendanceActionReceiver::class.java).apply {
                action = AttendanceActionReceiver.ACTION_ASSIGNMENT_CHECK_IN
                putExtra(AttendanceActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(AttendanceActionReceiver.EXTRA_ASSIGNMENT_ID, assignmentId)
                putExtra(AttendanceActionReceiver.EXTRA_ASSIGNMENT_COMPLETED, completed)
            }
            return PendingIntent.getBroadcast(
                context,
                notificationId * 10 + offset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val body = "$subjectName · Due $dueFormatted. Have you finished?"
        val builder = NotificationCompat.Builder(context, CHANNEL_ASSIGNMENTS)
            .setSmallIcon(R.drawable.ic_notification_school)
            .setContentTitle("Assignment check-in: $title")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .addAction(0, "Completed", assignAction(true, 1))
            .addAction(0, "Not Yet", assignAction(false, 2))

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    fun showAssignmentSubmissionNotification(
        notificationId: Int,
        subjectName: String,
        title: String,
        isOneDayBefore: Boolean,
        dueFormatted: String
    ) {
        if (!hasNotificationPermission()) return

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val heading = if (isOneDayBefore) {
            "Submission tomorrow: $title"
        } else {
            "Submit now: $title"
        }
        val body = if (isOneDayBefore) {
            "$subjectName · Marked completed! Don't forget to bring/submit it ($dueFormatted)."
        } else {
            "$subjectName · Submission time is now ($dueFormatted)."
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ASSIGNMENTS)
            .setSmallIcon(R.drawable.ic_notification_school)
            .setContentTitle(heading)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    fun showWeeklyRecoveryNotification(
        alert: WeeklyRecoveryAlert?,
        allSummaries: List<SubjectAttendanceSummary>
    ) {
        if (!hasNotificationPermission()) return
        val notificationId = 900_001

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_NAV_DESTINATION, "insights")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title: String
        val body: String
        if (alert != null) {
            title = alert.headline
            body = alert.subjects.joinToString(" · ") { summary ->
                val pct = AttendanceCalculator.formatPercentage(summary.metrics)
                val needed = summary.metrics.classesNeededFor75
                "${summary.subject.name} ($pct): Attend next $needed ${if (needed == 1) "class" else "classes"}"
            }
        } else {
            val conductedCount = allSummaries.count { it.metrics.conducted > 0 }
            title = "Weekly 75% Check: On Track"
            body = if (conductedCount == 0) {
                "No classes recorded yet this week. Every class counts!"
            } else {
                "All $conductedCount active subjects are at or above 75%."
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_WEEKLY_SUMMARY)
            .setSmallIcon(R.drawable.ic_notification_school)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSubText("Weekly Report · Sun 9:00 AM")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    fun showRiskAlertNotification(summary: SubjectAttendanceSummary) {
        if (!hasNotificationPermission()) return
        val notificationId = 800_000 + summary.subject.id.toInt()
        val pct = AttendanceCalculator.formatPercentage(summary.metrics)
        val needed = summary.metrics.classesNeededFor75
        val body = "${summary.subject.name} dropped to $pct. Attend the next $needed consecutive ${if (needed == 1) "class" else "classes"} to recover to 75%."

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_RISK_ALERTS)
            .setSmallIcon(R.drawable.ic_notification_school)
            .setContentTitle("Below 75%: ${summary.subject.name}")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    fun cancel(notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
