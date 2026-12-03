package com.attendly.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import com.attendly.app.notifications.NotificationHelper
import com.attendly.app.notifications.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class AttendlyApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var attendanceRepository: AttendanceRepository
    @Inject lateinit var preferencesRepository: PreferencesRepository
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var reminderScheduler: ReminderScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            val prefs = preferencesRepository.getPreferencesSnapshot().notificationPrefs
            notificationHelper.ensureChannels(prefs)
            attendanceRepository.seedSampleDataIfNeeded()
            reminderScheduler.rescheduleAll()
        }
    }
}
