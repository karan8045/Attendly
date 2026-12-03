package com.attendly.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@AndroidEntryPoint
class ClassEndAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var attendanceRepository: AttendanceRepository
    @Inject lateinit var preferencesRepository: PreferencesRepository

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = preferencesRepository.getPreferencesSnapshot().notificationPrefs
                if (!prefs.endOfClassReminders) return@launch

                val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)
                val subjectId = intent.getLongExtra(EXTRA_SUBJECT_ID, -1L)
                val subjectName = intent.getStringExtra(EXTRA_SUBJECT_NAME) ?: "Class"
                val slotId = intent.getLongExtra(EXTRA_SLOT_ID, -1L).takeIf { it > 0 }
                val dateEpoch = intent.getLongExtra(EXTRA_DATE_EPOCH, LocalDate.now().toEpochDay())
                val startMin = intent.getIntExtra(EXTRA_START_MIN, 9 * 60)
                val endMin = intent.getIntExtra(EXTRA_END_MIN, 10 * 60)
                val room = intent.getStringExtra(EXTRA_ROOM).orEmpty()
                val instructor = intent.getStringExtra(EXTRA_INSTRUCTOR).orEmpty()
                val sessionType = intent.getStringExtra(EXTRA_SESSION_TYPE) ?: "LECTURE"

                val date = LocalDate.ofEpochDay(dateEpoch)
                val startTime = LocalTime.of(startMin / 60, startMin % 60)
                val endTime = LocalTime.of(endMin / 60, endMin % 60)

                if (subjectId > 0) {
                    val existing = attendanceRepository.getSessionsSnapshot().firstOrNull {
                        it.subjectId == subjectId && it.date == date && it.startTime == startTime
                    }
                    if (existing != null && existing.status != AttendanceStatus.UNMARKED) {
                        return@launch
                    }
                }

                notificationHelper.ensureChannels(prefs)
                notificationHelper.showClassEndNotification(
                    notificationId = notificationId,
                    subjectId = subjectId,
                    subjectName = subjectName,
                    timetableSlotId = slotId,
                    date = date,
                    startTime = startTime,
                    endTime = endTime,
                    room = room,
                    instructor = instructor,
                    sessionTypeName = sessionType,
                    silent = !prefs.soundAndVibration
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_SUBJECT_ID = "extra_subject_id"
        const val EXTRA_SUBJECT_NAME = "extra_subject_name"
        const val EXTRA_SLOT_ID = "extra_slot_id"
        const val EXTRA_DATE_EPOCH = "extra_date_epoch"
        const val EXTRA_START_MIN = "extra_start_min"
        const val EXTRA_END_MIN = "extra_end_min"
        const val EXTRA_ROOM = "extra_room"
        const val EXTRA_INSTRUCTOR = "extra_instructor"
        const val EXTRA_SESSION_TYPE = "extra_session_type"
    }
}
