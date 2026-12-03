package com.attendly.app.domain.repository

import com.attendly.app.domain.model.NotificationPreferences
import com.attendly.app.domain.model.ThemeMode
import com.attendly.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val userPreferences: Flow<UserPreferences>
    suspend fun getPreferencesSnapshot(): UserPreferences
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setStudentName(name: String)
    suspend fun setSemesterLabel(label: String)
    suspend fun updateNotificationPreferences(transform: (NotificationPreferences) -> NotificationPreferences)
    suspend fun markInitialDataSeeded()
}
