package com.attendly.app.domain.logic

import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.Holiday
import com.attendly.app.domain.model.ResolvedAgendaSlot
import com.attendly.app.domain.model.SaturdayOverride
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.TimetableSlot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object ScheduleResolver {

    fun upcomingSaturday(fromDate: LocalDate = LocalDate.now()): LocalDate {
        return if (fromDate.dayOfWeek == DayOfWeek.SATURDAY) {
            fromDate
        } else {
            fromDate.with(TemporalAdjusters.next(DayOfWeek.SATURDAY))
        }
    }

    fun effectiveDayOfWeek(
        date: LocalDate,
        holidays: List<Holiday>,
        saturdayOverrides: List<SaturdayOverride>
    ): DayOfWeek? {
        if (holidays.any { it.date == date }) return null
        return when (date.dayOfWeek) {
            DayOfWeek.SUNDAY -> null
            DayOfWeek.SATURDAY -> {
                val override = saturdayOverrides.firstOrNull { it.saturdayDate == date }
                    ?: return null
                val mapped = override.routineMode.toDayOfWeekValue() ?: return null
                DayOfWeek.of(mapped)
            }
            else -> date.dayOfWeek
        }
    }

    fun resolveDayAgenda(
        date: LocalDate,
        subjects: List<Subject>,
        timetableSlots: List<TimetableSlot>,
        sessions: List<ClassSession>,
        holidays: List<Holiday>,
        saturdayOverrides: List<SaturdayOverride>
    ): List<ResolvedAgendaSlot> {
        val subjectMap = subjects.associateBy { it.id }
        val daySessions = sessions.filter { it.date == date }
        val holiday = holidays.firstOrNull { it.date == date }
        if (holiday != null && daySessions.isEmpty()) {
            return emptyList()
        }

        val effectiveDay = effectiveDayOfWeek(date, holidays, saturdayOverrides)
        val isSatOverride = date.dayOfWeek == DayOfWeek.SATURDAY && effectiveDay != null
        val matchingSlots = if (effectiveDay != null) {
            timetableSlots.filter { it.dayOfWeek == effectiveDay }
        } else {
            emptyList()
        }

        val matchedSessionIds = mutableSetOf<Long>()
        val result = mutableListOf<ResolvedAgendaSlot>()

        for (slot in matchingSlots) {
            val subject = subjectMap[slot.subjectId] ?: continue
            val existingSession = daySessions.firstOrNull {
                it.timetableSlotId == slot.id ||
                    (it.subjectId == slot.subjectId && it.startTime == slot.startTime)
            }
            if (existingSession != null) {
                matchedSessionIds.add(existingSession.id)
            }
            result += ResolvedAgendaSlot(
                slotId = slot.id,
                sessionId = existingSession?.id,
                subject = subject,
                date = date,
                startTime = existingSession?.startTime ?: slot.startTime,
                endTime = existingSession?.endTime ?: slot.endTime,
                room = existingSession?.room?.ifBlank { slot.room } ?: slot.room,
                instructor = existingSession?.instructor?.ifBlank { slot.instructor }
                    ?: slot.instructor,
                sessionType = existingSession?.sessionType ?: slot.sessionType,
                status = existingSession?.status ?: AttendanceStatus.UNMARKED,
                isFromSaturdayOverride = isSatOverride
            )
        }

        // Include any ad-hoc / historical sessions on that date not linked to an active slot
        for (session in daySessions) {
            if (session.id in matchedSessionIds) continue
            val subject = subjectMap[session.subjectId] ?: continue
            result += ResolvedAgendaSlot(
                slotId = session.timetableSlotId,
                sessionId = session.id,
                subject = subject,
                date = date,
                startTime = session.startTime,
                endTime = session.endTime,
                room = session.room,
                instructor = session.instructor,
                sessionType = session.sessionType,
                status = session.status,
                isFromSaturdayOverride = false
            )
        }

        return result.sortedBy { it.startTime }
    }

    fun saturdaySlotCount(
        mode: SaturdayRoutineMode,
        timetableSlots: List<TimetableSlot>
    ): Int {
        val dayNum = mode.toDayOfWeekValue() ?: return 0
        val day = DayOfWeek.of(dayNum)
        return timetableSlots.count { it.dayOfWeek == day }
    }
}
