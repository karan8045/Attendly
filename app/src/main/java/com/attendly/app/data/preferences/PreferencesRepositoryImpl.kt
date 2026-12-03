package com.attendly.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.attendly.app.domain.model.NotificationPreferences
import com.attendly.app.domain.model.ThemeMode
import com.attendly.app.domain.model.UserPreferences
import com.attendly.app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.attendlyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "attendly_preferences"
)

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : PreferencesRepository {

    private object Keys {
        val STUDENT_NAME = stringPreferencesKey("student_name")
        val SEMESTER_LABEL = stringPreferencesKey("semester_label")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val END_OF_CLASS_REMINDERS = booleanPreferencesKey("end_of_class_reminders")
        val SOUND_AND_VIBRATION = booleanPreferencesKey("sound_and_vibration")
        val WEEKLY_SUMMARY = booleanPreferencesKey("weekly_summary")
        val ASSIGNMENT_CHECK_INS = booleanPreferencesKey("assignment_check_ins")
        val ATTENDANCE_RISK_ALERTS = booleanPreferencesKey("attendance_risk_alerts")
        val BACKUP_SYSTEM_INFO = booleanPreferencesKey("backup_system_info")
        val SEEDED_INITIAL_DATA = booleanPreferencesKey("seeded_initial_data")
    }

    override val userPreferences: Flow<UserPreferences> =
        context.attendlyDataStore.data.map { prefs -> prefs.toUserPreferences() }

    override suspend fun getPreferencesSnapshot(): UserPreferences {
        return context.attendlyDataStore.data.first().toUserPreferences()
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.attendlyDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setStudentName(name: String) {
        context.attendlyDataStore.edit { it[Keys.STUDENT_NAME] = name.trim().ifBlank { "Student" } }
    }

    override suspend fun setSemesterLabel(label: String) {
        context.attendlyDataStore.edit { it[Keys.SEMESTER_LABEL] = label.trim().ifBlank { "Fall 2026" } }
    }

    override suspend fun updateNotificationPreferences(
        transform: (NotificationPreferences) -> NotificationPreferences
    ) {
        context.attendlyDataStore.edit { prefs ->
            val current = prefs.toUserPreferences().notificationPrefs
            val updated = transform(current)
            prefs[Keys.END_OF_CLASS_REMINDERS] = updated.endOfClassReminders
            prefs[Keys.SOUND_AND_VIBRATION] = updated.soundAndVibration
            prefs[Keys.WEEKLY_SUMMARY] = updated.weeklySummary
            prefs[Keys.ASSIGNMENT_CHECK_INS] = updated.assignmentCheckIns
            prefs[Keys.ATTENDANCE_RISK_ALERTS] = updated.attendanceRiskAlerts
            prefs[Keys.BACKUP_SYSTEM_INFO] = updated.backupAndSystemInfo
        }
    }

    override suspend fun markInitialDataSeeded() {
        context.attendlyDataStore.edit { it[Keys.SEEDED_INITIAL_DATA] = true }
    }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val theme = runCatching {
            ThemeMode.valueOf(this[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        return UserPreferences(
            studentName = this[Keys.STUDENT_NAME] ?: "Aarav",
            semesterLabel = this[Keys.SEMESTER_LABEL] ?: "Fall 2026",
            themeMode = theme,
            notificationPrefs = NotificationPreferences(
                endOfClassReminders = this[Keys.END_OF_CLASS_REMINDERS] ?: true,
                soundAndVibration = this[Keys.SOUND_AND_VIBRATION] ?: true,
                weeklySummary = this[Keys.WEEKLY_SUMMARY] ?: true,
                assignmentCheckIns = this[Keys.ASSIGNMENT_CHECK_INS] ?: true,
                attendanceRiskAlerts = this[Keys.ATTENDANCE_RISK_ALERTS] ?: true,
                backupAndSystemInfo = this[Keys.BACKUP_SYSTEM_INFO] ?: false
            ),
            seededInitialData = this[Keys.SEEDED_INITIAL_DATA] ?: false
        )
    }
}
