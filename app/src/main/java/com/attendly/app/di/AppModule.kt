package com.attendly.app.di

import android.content.Context
import androidx.room.Room
import com.attendly.app.data.local.AttendlyDatabase
import com.attendly.app.data.preferences.PreferencesRepositoryImpl
import com.attendly.app.data.repository.AttendanceRepositoryImpl
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAttendlyDatabase(@ApplicationContext context: Context): AttendlyDatabase {
        return Room.databaseBuilder(
            context,
            AttendlyDatabase::class.java,
            "attendly_offline.db"
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAttendanceRepository(impl: AttendanceRepositoryImpl): AttendanceRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository
}
