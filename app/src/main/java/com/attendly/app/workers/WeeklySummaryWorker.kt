package com.attendly.app.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import com.attendly.app.notifications.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class WeeklySummaryWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val attendanceRepository: AttendanceRepository,
    private val preferencesRepository: PreferencesRepository,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = preferencesRepository.getPreferencesSnapshot().notificationPrefs
        if (!prefs.weeklySummary) return Result.success()

        notificationHelper.ensureChannels(prefs)
        val subjects = attendanceRepository.getSubjectsSnapshot()
        val sessions = attendanceRepository.getSessionsSnapshot()
        val summaries = AttendanceCalculator.calculateSubjectSummaries(subjects, sessions)
        val alert = AttendanceCalculator.buildWeeklyRecoveryBanner(summaries)
        notificationHelper.showWeeklyRecoveryNotification(alert, summaries)
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "attendly_weekly_recovery_summary"
    }
}
