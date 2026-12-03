package com.attendly.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.attendly.app.domain.logic.ScheduleResolver
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ResolvedAgendaSlot
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.SessionType
import com.attendly.app.ui.AttendlyUiState
import com.attendly.app.ui.components.ActionPillButton
import com.attendly.app.ui.components.AddSubjectSheet
import com.attendly.app.ui.components.AddTimetableSlotSheet
import com.attendly.app.ui.components.AttendlyCard
import com.attendly.app.ui.components.AttendlyTopHeader
import com.attendly.app.ui.components.OcrTimetableImportSheet
import com.attendly.app.ui.components.SaturdayRoutineSelectorRow
import com.attendly.app.ui.components.StatusPillBadge
import com.attendly.app.ui.theme.AttendlyTheme
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    uiState: AttendlyUiState,
    onToggleTheme: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSelectSaturdayRoutine: (LocalDate, SaturdayRoutineMode) -> Unit,
    onMarkAgendaSlot: (ResolvedAgendaSlot, AttendanceStatus) -> Unit,
    onAddTimetableSlot: (Long, DayOfWeek, LocalTime, LocalTime, String, String, SessionType) -> Unit,
    onDeleteTimetableSlot: (Long) -> Unit,
    onAddSubject: (Long, String, String, Long, String) -> Unit,
    onScanTimetableImage: (Uri) -> Unit,
    onToggleOcrSlot: (String) -> Unit,
    onImportOcrSlots: () -> Unit,
    onClearOcrState: () -> Unit,
    onExportPdf: () -> Unit,
    onExportXlsx: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    val context = LocalContext.current
    var isGridView by remember { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val weekStart = remember(today) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekDays = remember(weekStart) { (0L..5L).map { weekStart.plusDays(it) } }
    var selectedDateIndex by remember(today) {
        mutableIntStateOf((today.dayOfWeek.value - 1).coerceIn(0, 5))
    }
    val selectedDate = weekDays[selectedDateIndex]

    var showAddSlotSheet by remember { mutableStateOf(false) }
    var showAddSubjectSheet by remember { mutableStateOf(false) }
    var showOcrSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onScanTimetableImage(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = cameraTempUri
        if (success && uri != null) onScanTimetableImage(uri)
    }

    val weekNumber = remember(today) {
        today.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())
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

    val upcomingHoliday = remember(uiState.holidays, today) {
        uiState.holidays.firstOrNull { !it.date.isBefore(today) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                AttendlyTopHeader(
                    subtitle = "${uiState.preferences.semesterLabel} · Week $weekNumber",
                    title = "Timetable",
                    alertsOn = uiState.preferences.notificationPrefs.endOfClassReminders,
                    themeMode = uiState.preferences.themeMode,
                    onToggleTheme = onToggleTheme,
                    onAlertsClick = onOpenNotificationSettings
                )
            }

            // View Switcher + OCR & Share Controls
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.outlineVariant)
                            .padding(4.dp)
                    ) {
                        listOf(false to "Agenda", true to "Weekly Grid").forEach { (grid, label) ->
                            val selected = isGridView == grid
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { isGridView = grid },
                                color = if (selected) colors.surface else Color.Transparent,
                                shadowElevation = if (selected && !colors.isDark) 1.dp else 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = AttendlyTheme.typography.labelMd,
                                        color = if (selected) colors.onSurface else colors.onSurfaceSecondary
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { showOcrSheet = true },
                            shape = CircleShape,
                            color = colors.surface,
                            shadowElevation = if (colors.isDark) 0.dp else 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DocumentScanner,
                                    contentDescription = "Scan timetable with offline OCR",
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { showExportSheet = true },
                            shape = CircleShape,
                            color = colors.surface,
                            shadowElevation = if (colors.isDark) 0.dp else 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.IosShare,
                                    contentDescription = "Export or share timetable",
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!isGridView) {
                // 6-Day Selector Strip (Mon–Sat)
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                weekDays.forEachIndexed { idx, date ->
                                    val selected = idx == selectedDateIndex
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) colors.primary else Color.Transparent)
                                            .clickable { selectedDateIndex = idx }
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                            style = AttendlyTheme.typography.labelSm,
                                            color = if (selected) colors.onPrimary else colors.onSurfaceSecondary
                                        )
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            style = AttendlyTheme.typography.labelLg,
                                            color = if (selected) colors.onPrimary else colors.onSurfaceSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Saturday Routine Override Banner
                item {
                    val satFmt = uiState.upcomingSaturday.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EventRepeat,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (uiState.upcomingSaturdayMode == SaturdayRoutineMode.OFF) {
                                                "$satFmt · No classes scheduled"
                                            } else {
                                                "$satFmt · Following ${uiState.upcomingSaturdayMode.shortLabel} routine"
                                            },
                                            style = AttendlyTheme.typography.labelMd,
                                            color = colors.onSurface
                                        )
                                    }
                                    Text(
                                        text = "Announced",
                                        style = AttendlyTheme.typography.labelSm,
                                        color = colors.onSurfaceSecondary
                                    )
                                }

                                SaturdayRoutineSelectorRow(
                                    selectedMode = uiState.upcomingSaturdayMode,
                                    onSelectMode = { mode ->
                                        onSelectSaturdayRoutine(uiState.upcomingSaturday, mode)
                                    },
                                    compact = true
                                )
                            }
                        }
                    }
                }

                // Selected Day Header
                item {
                    val holidayOnSelected = uiState.holidays.firstOrNull { it.date == selectedDate }
                    val dayTitle = buildString {
                        append(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")))
                        if (holidayOnSelected != null) append(" — Holiday")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayTitle,
                            style = AttendlyTheme.typography.titleLg,
                            color = colors.onBackground
                        )
                        Text(
                            text = "${selectedAgenda.size} slots",
                            style = AttendlyTheme.typography.labelMd,
                            color = colors.onSurfaceSecondary
                        )
                    }
                }

                if (selectedAgenda.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            AttendlyCard(cornerRadius = 20.dp) {
                                Text(
                                    text = "No classes scheduled for this day. Tap + Add Class to schedule one.",
                                    style = AttendlyTheme.typography.bodyMd,
                                    color = colors.onSurfaceSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(
                        selectedAgenda,
                        key = { "tt_${it.date}_${it.subject.id}_${it.startTime}" }
                    ) { slot ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            AgendaSlotCard(
                                slot = slot,
                                onMark = { status -> onMarkAgendaSlot(slot, status) },
                                onDeleteSlot = slot.slotId?.let { id ->
                                    { onDeleteTimetableSlot(id) }
                                }
                            )
                        }
                    }
                }

                if (upcomingHoliday != null) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.surface,
                                modifier = Modifier.fillMaxWidth(),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EventBusy,
                                            contentDescription = null,
                                            tint = colors.onSurfaceSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "${upcomingHoliday.date.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))} · ${upcomingHoliday.title}",
                                            style = AttendlyTheme.typography.bodyMd,
                                            color = colors.onSurfaceSecondary
                                        )
                                    }
                                    StatusPillBadge(
                                        text = "Holiday",
                                        containerColor = colors.surfaceSecondary,
                                        contentColor = colors.onSurfaceSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Weekly Grid View
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WeeklyGridCard(uiState = uiState, today = today)
                    }
                }
            }
        }

        // Floating Add Class Pill Button
        Button(
            onClick = { showAddSlotSheet = true },
            shape = RoundedCornerShape(9999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Add Class", style = AttendlyTheme.typography.labelLg)
        }
    }

    if (showAddSlotSheet) {
        AddTimetableSlotSheet(
            subjects = uiState.subjects,
            initialDay = selectedDate.dayOfWeek,
            onDismiss = { showAddSlotSheet = false },
            onSave = onAddTimetableSlot,
            onQuickAddSubject = { showAddSubjectSheet = true }
        )
    }

    if (showAddSubjectSheet) {
        AddSubjectSheet(
            onDismiss = { showAddSubjectSheet = false },
            onSave = onAddSubject
        )
    }

    if (showOcrSheet) {
        OcrTimetableImportSheet(
            isScanning = uiState.ocrIsScanning,
            parsedSlots = uiState.ocrParsedSlots,
            error = uiState.ocrError,
            onPickGalleryImage = { galleryLauncher.launch("image/*") },
            onTakeCameraPhoto = {
                val ocrDir = File(context.cacheDir, "ocr_captures").apply { mkdirs() }
                val photoFile = File(ocrDir, "capture_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    photoFile
                )
                cameraTempUri = uri
                cameraLauncher.launch(uri)
            },
            onToggleSlot = onToggleOcrSlot,
            onImportSelected = onImportOcrSlots,
            onDismiss = {
                onClearOcrState()
                showOcrSheet = false
            }
        )
    }

    if (showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Export & Share Offline",
                    style = AttendlyTheme.typography.headlineMd,
                    color = colors.onSurface
                )
                Text(
                    text = "Generate your attendance report and class log directly on-device as PDF or Excel (.xlsx).",
                    style = AttendlyTheme.typography.bodyMd,
                    color = colors.onSurfaceSecondary
                )
                Button(
                    onClick = {
                        showExportSheet = false
                        onExportPdf()
                    },
                    shape = RoundedCornerShape(9999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Export Attendance PDF", style = AttendlyTheme.typography.labelLg)
                }
                OutlinedButton(
                    onClick = {
                        showExportSheet = false
                        onExportXlsx()
                    },
                    shape = RoundedCornerShape(9999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Export Excel (.xlsx)", style = AttendlyTheme.typography.labelLg)
                }
            }
        }
    }
}

@Composable
private fun AgendaSlotCard(
    slot: ResolvedAgendaSlot,
    onMark: (AttendanceStatus) -> Unit,
    onDeleteSlot: (() -> Unit)?
) {
    val colors = AttendlyTheme.colors
    val monoFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val isCancelled = slot.status == AttendanceStatus.CANCELLED
    val barColor = if (isCancelled) colors.outline else Color(slot.subject.colorHex)

    val (statusText, statusBg, statusFg) = when (slot.status) {
        AttendanceStatus.PRESENT -> Triple("Present", colors.successContainer, colors.onSuccessContainer)
        AttendanceStatus.ABSENT -> Triple("Absent", colors.dangerContainer, colors.onDangerContainer)
        AttendanceStatus.CANCELLED -> Triple("Cancelled", colors.surfaceSecondary, colors.onSurfaceSecondary)
        AttendanceStatus.UNMARKED -> Triple("Upcoming", colors.primaryContainer, colors.onPrimaryContainer)
    }

    AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.width(54.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = slot.startTime.format(monoFmt),
                        style = AttendlyTheme.typography.monoSm,
                        color = if (isCancelled) colors.onSurfaceSecondary else colors.onSurface
                    )
                    Text(
                        text = slot.endTime.format(monoFmt),
                        style = AttendlyTheme.typography.monoSm,
                        color = colors.onSurfaceSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9999.dp))
                        .background(barColor)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = slot.subject.name,
                            style = AttendlyTheme.typography.titleMd.copy(
                                textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (isCancelled) colors.onSurfaceSecondary else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        StatusPillBadge(
                            text = statusText,
                            containerColor = statusBg,
                            contentColor = statusFg
                        )
                    }

                    val details = buildList {
                        if (slot.room.isNotBlank()) add(slot.room)
                        if (slot.instructor.isNotBlank()) add(slot.instructor)
                        add(slot.sessionType.label)
                        if (isCancelled) add("Excluded from %")
                    }.joinToString(" · ")

                    Text(
                        text = details,
                        style = AttendlyTheme.typography.bodyMd,
                        color = colors.onSurfaceSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionPillButton(
                    text = "Present",
                    containerColor = if (slot.status == AttendanceStatus.PRESENT) colors.successGreen else colors.successContainer,
                    contentColor = if (slot.status == AttendanceStatus.PRESENT) Color.White else colors.onSuccessContainer,
                    onClick = { onMark(AttendanceStatus.PRESENT) },
                    minHeight = 36.dp,
                    modifier = Modifier.weight(1f)
                )
                ActionPillButton(
                    text = "Absent",
                    containerColor = if (slot.status == AttendanceStatus.ABSENT) colors.dangerRed else colors.dangerContainer,
                    contentColor = if (slot.status == AttendanceStatus.ABSENT) Color.White else colors.onDangerContainer,
                    onClick = { onMark(AttendanceStatus.ABSENT) },
                    minHeight = 36.dp,
                    modifier = Modifier.weight(1f)
                )
                ActionPillButton(
                    text = "Cancelled",
                    containerColor = colors.surfaceSecondary,
                    contentColor = colors.onSurfaceSecondary,
                    onClick = { onMark(AttendanceStatus.CANCELLED) },
                    minHeight = 36.dp
                )
                if (onDeleteSlot != null) {
                    IconButton(
                        onClick = onDeleteSlot,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Remove slot",
                            tint = colors.onSurfaceSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyGridCard(uiState: AttendlyUiState, today: LocalDate) {
    val colors = AttendlyTheme.colors
    val subjectMap = remember(uiState.subjects) { uiState.subjects.associateBy { it.id } }
    val timeRows = remember(uiState.timetableSlots) {
        uiState.timetableSlots.map { it.startTime }.distinct().sorted()
    }
    val monoFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val days = listOf(
        DayOfWeek.MONDAY to "Mon",
        DayOfWeek.TUESDAY to "Tue",
        DayOfWeek.WEDNESDAY to "Wed",
        DayOfWeek.THURSDAY to "Thu",
        DayOfWeek.FRIDAY to "Fri"
    )

    AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Time",
                    style = AttendlyTheme.typography.labelSm,
                    color = colors.onSurfaceSecondary,
                    modifier = Modifier.weight(1f)
                )
                days.forEach { (dow, label) ->
                    Text(
                        text = label,
                        style = AttendlyTheme.typography.labelSm,
                        color = if (today.dayOfWeek == dow) colors.primary else colors.onSurfaceSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            if (timeRows.isEmpty()) {
                Text(
                    text = "No timetable slots yet.",
                    style = AttendlyTheme.typography.bodyMd,
                    color = colors.onSurfaceSecondary
                )
            } else {
                for (rowTime in timeRows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rowTime.format(monoFmt),
                            style = AttendlyTheme.typography.monoSm,
                            color = colors.onSurfaceSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        for ((dow, _) in days) {
                            val slot = uiState.timetableSlots.firstOrNull {
                                it.dayOfWeek == dow && it.startTime == rowTime
                            }
                            val subject = slot?.let { subjectMap[it.subjectId] }
                            if (subject != null) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(subject.colorHex).copy(alpha = 0.16f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = subject.code,
                                            style = AttendlyTheme.typography.labelSm,
                                            color = colors.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
