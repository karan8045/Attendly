package com.attendly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.attendly.app.domain.logic.ScheduleResolver
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ResolvedAgendaSlot
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.ui.AttendlyUiState
import com.attendly.app.ui.components.ActionPillButton
import com.attendly.app.ui.components.AddHolidaySheet
import com.attendly.app.ui.components.AttendlyCard
import com.attendly.app.ui.components.AttendlyTopHeader
import com.attendly.app.ui.components.SaturdayRoutineSelectorRow
import com.attendly.app.ui.components.StatusPillBadge
import com.attendly.app.ui.theme.AttendlyTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    uiState: AttendlyUiState,
    onToggleTheme: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onMarkAgendaSlot: (ResolvedAgendaSlot, AttendanceStatus) -> Unit,
    onSelectSaturdayRoutine: (LocalDate, SaturdayRoutineMode) -> Unit,
    onAddHoliday: (LocalDate, String) -> Unit,
    onDeleteHoliday: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    var displayedMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAddHoliday by remember { mutableStateOf(false) }

    val holidayByDate = remember(uiState.holidays) { uiState.holidays.associateBy { it.date } }
    val sessionsByDate = remember(uiState.sessions) { uiState.sessions.groupBy { it.date } }
    val overridesByDate = remember(uiState.saturdayOverrides) {
        uiState.saturdayOverrides.associateBy { it.saturdayDate }
    }

    val selectedAgenda = remember(
        selectedDate,
        uiState.subjects,
        uiState.timetableSlots,
        uiState.sessions,
        uiState.holidays,
        uiState.saturdayOverrides
    ) {
        ScheduleResolver.resolveDayAgenda(
            date = selectedDate,
            subjects = uiState.subjects,
            timetableSlots = uiState.timetableSlots,
            sessions = uiState.sessions,
            holidays = uiState.holidays,
            saturdayOverrides = uiState.saturdayOverrides
        )
    }

    val firstDayOfMonth = displayedMonth.atDay(1)
    val startOffset = (firstDayOfMonth.dayOfWeek.value - 1) // Mon = 0
    val daysInMonth = displayedMonth.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AttendlyTopHeader(
                subtitle = uiState.preferences.semesterLabel,
                title = "Calendar",
                alertsOn = uiState.preferences.notificationPrefs.endOfClassReminders,
                themeMode = uiState.preferences.themeMode,
                onToggleTheme = onToggleTheme,
                onAlertsClick = onOpenNotificationSettings
            )
        }

        // Monthly Calendar Card
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { displayedMonth = displayedMonth.minusMonths(1) }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    tint = colors.onSurface
                                )
                            }
                            Text(
                                text = displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                                style = AttendlyTheme.typography.titleLg,
                                color = colors.onSurface
                            )
                            IconButton(onClick = { displayedMonth = displayedMonth.plusMonths(1) }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    tint = colors.onSurface
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day,
                                        style = AttendlyTheme.typography.labelSm,
                                        color = colors.onSurfaceSecondary
                                    )
                                }
                            }
                        }

                        for (row in 0 until (totalCells / 7)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cellIndex = row * 7 + col
                                    val dayNum = cellIndex - startOffset + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val date = displayedMonth.atDay(dayNum)
                                        val isSelected = date == selectedDate
                                        val isToday = date == LocalDate.now()
                                        val daySessions = sessionsByDate[date].orEmpty()
                                        val isHoliday = holidayByDate.containsKey(date)

                                        val dotColor = when {
                                            isHoliday -> colors.outline
                                            daySessions.any { it.status == AttendanceStatus.ABSENT } -> colors.dangerRed
                                            daySessions.any { it.status == AttendanceStatus.UNMARKED } -> colors.warningOrange
                                            daySessions.any { it.status == AttendanceStatus.PRESENT } -> colors.successGreen
                                            else -> null
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    when {
                                                        isSelected -> colors.primary
                                                        isToday -> colors.primaryContainer
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable { selectedDate = date },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = AttendlyTheme.typography.labelMd,
                                                color = when {
                                                    isSelected -> colors.onPrimary
                                                    isToday -> colors.onPrimaryContainer
                                                    else -> colors.onSurface
                                                }
                                            )
                                            if (dotColor != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) colors.onPrimary else dotColor)
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Date Header + Holiday toggle
        item {
            val holiday = holidayByDate[selectedDate]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                    style = AttendlyTheme.typography.titleLg,
                    color = colors.onBackground
                )
                if (holiday != null) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .clickable { onDeleteHoliday(holiday.id) },
                        color = colors.dangerContainer,
                        shape = RoundedCornerShape(9999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Remove holiday",
                                tint = colors.onDangerContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Remove Holiday",
                                style = AttendlyTheme.typography.labelSm,
                                color = colors.onDangerContainer
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .clickable { showAddHoliday = true },
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(9999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Mark holiday",
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Mark Holiday",
                                style = AttendlyTheme.typography.labelSm,
                                color = colors.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // If selectedDate is Saturday, allow overriding that specific Saturday directly!
        if (selectedDate.dayOfWeek == DayOfWeek.SATURDAY) {
            item {
                val mode = overridesByDate[selectedDate]?.routineMode ?: SaturdayRoutineMode.OFF
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AttendlyCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Saturday Override for ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d"))}",
                                style = AttendlyTheme.typography.labelMd,
                                color = colors.primary
                            )
                            SaturdayRoutineSelectorRow(
                                selectedMode = mode,
                                onSelectMode = { onSelectSaturdayRoutine(selectedDate, it) },
                                compact = true
                            )
                        }
                    }
                }
            }
        }

        holidayByDate[selectedDate]?.let { holiday ->
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AttendlyCard(cornerRadius = 20.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.EventBusy,
                                contentDescription = null,
                                tint = colors.onSurfaceSecondary
                            )
                            Text(
                                text = "Holiday: ${holiday.title} — classes & alerts skipped",
                                style = AttendlyTheme.typography.bodyMd,
                                color = colors.onSurfaceSecondary
                            )
                        }
                    }
                }
            }
        }

        if (selectedAgenda.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AttendlyCard(cornerRadius = 20.dp) {
                        Text(
                            text = "No classes scheduled on this date.",
                            style = AttendlyTheme.typography.bodyMd,
                            color = colors.onSurfaceSecondary
                        )
                    }
                }
            }
        } else {
            items(
                selectedAgenda,
                key = { "cal_${it.date}_${it.subject.id}_${it.startTime}" }
            ) { slot ->
                val timeFmt = DateTimeFormatter.ofPattern("h:mm a")
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AttendlyCard(cornerRadius = 20.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = slot.subject.name,
                                        style = AttendlyTheme.typography.titleMd,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = "${slot.startTime.format(timeFmt)} – ${slot.endTime.format(timeFmt)}",
                                        style = AttendlyTheme.typography.bodyMd,
                                        color = colors.onSurfaceSecondary
                                    )
                                }
                                StatusPillBadge(
                                    text = slot.status.name.lowercase()
                                        .replaceFirstChar { it.uppercase() },
                                    containerColor = when (slot.status) {
                                        AttendanceStatus.PRESENT -> colors.successContainer
                                        AttendanceStatus.ABSENT -> colors.dangerContainer
                                        AttendanceStatus.CANCELLED -> colors.surfaceSecondary
                                        AttendanceStatus.UNMARKED -> colors.primaryContainer
                                    },
                                    contentColor = when (slot.status) {
                                        AttendanceStatus.PRESENT -> colors.onSuccessContainer
                                        AttendanceStatus.ABSENT -> colors.onDangerContainer
                                        AttendanceStatus.CANCELLED -> colors.onSurfaceSecondary
                                        AttendanceStatus.UNMARKED -> colors.onPrimaryContainer
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ActionPillButton(
                                    text = "Present",
                                    containerColor = colors.successContainer,
                                    contentColor = colors.onSuccessContainer,
                                    onClick = { onMarkAgendaSlot(slot, AttendanceStatus.PRESENT) },
                                    minHeight = 36.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                ActionPillButton(
                                    text = "Absent",
                                    containerColor = colors.dangerContainer,
                                    contentColor = colors.onDangerContainer,
                                    onClick = { onMarkAgendaSlot(slot, AttendanceStatus.ABSENT) },
                                    minHeight = 36.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                ActionPillButton(
                                    text = "No Class",
                                    containerColor = colors.surfaceSecondary,
                                    contentColor = colors.onSurfaceSecondary,
                                    onClick = { onMarkAgendaSlot(slot, AttendanceStatus.CANCELLED) },
                                    minHeight = 36.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHoliday) {
        AddHolidaySheet(
            initialDate = selectedDate,
            onDismiss = { showAddHoliday = false },
            onSave = onAddHoliday
        )
    }
}
