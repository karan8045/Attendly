package com.attendly.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.attendly.app.data.local.dao.AssignmentDao
import com.attendly.app.data.local.dao.ClassSessionDao
import com.attendly.app.data.local.dao.HolidayDao
import com.attendly.app.data.local.dao.SaturdayOverrideDao
import com.attendly.app.data.local.dao.SubjectDao
import com.attendly.app.data.local.dao.TimetableSlotDao
import com.attendly.app.data.local.entity.AssignmentEntity
import com.attendly.app.data.local.entity.ClassSessionEntity
import com.attendly.app.data.local.entity.HolidayEntity
import com.attendly.app.data.local.entity.SaturdayOverrideEntity
import com.attendly.app.data.local.entity.SubjectEntity
import com.attendly.app.data.local.entity.TimetableSlotEntity

@Database(
    entities = [
        SubjectEntity::class,
        TimetableSlotEntity::class,
        ClassSessionEntity::class,
        AssignmentEntity::class,
        HolidayEntity::class,
        SaturdayOverrideEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AttendlyDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun timetableSlotDao(): TimetableSlotDao
    abstract fun classSessionDao(): ClassSessionDao
    abstract fun assignmentDao(): AssignmentDao
    abstract fun holidayDao(): HolidayDao
    abstract fun saturdayOverrideDao(): SaturdayOverrideDao
}
