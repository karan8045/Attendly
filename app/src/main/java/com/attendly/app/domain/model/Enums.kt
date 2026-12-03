package com.attendly.app.domain.model

enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    CANCELLED,
    UNMARKED;

    val isConfirmedConducted: Boolean
        get() = this == PRESENT || this == ABSENT
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    fun next(): ThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }
}

enum class SaturdayRoutineMode(val shortLabel: String, val dayName: String) {
    OFF("Off", "Off"),
    MONDAY("Mon", "Monday"),
    TUESDAY("Tue", "Tuesday"),
    WEDNESDAY("Wed", "Wednesday"),
    THURSDAY("Thu", "Thursday"),
    FRIDAY("Fri", "Friday");

    fun toDayOfWeekValue(): Int? = when (this) {
        OFF -> null
        MONDAY -> 1
        TUESDAY -> 2
        WEDNESDAY -> 3
        THURSDAY -> 4
        FRIDAY -> 5
    }

    companion object {
        fun fromDayOfWeekValue(value: Int?): SaturdayRoutineMode = when (value) {
            1 -> MONDAY
            2 -> TUESDAY
            3 -> WEDNESDAY
            4 -> THURSDAY
            5 -> FRIDAY
            else -> OFF
        }
    }
}

enum class SessionType(val label: String) {
    LECTURE("Lecture"),
    LAB("Lab"),
    TUTORIAL("Tutorial")
}

enum class RiskTier {
    NO_DATA,
    SAFE,
    WARNING,
    CRITICAL
}
