package com.attendly.app.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.OcrParsedSlot
import com.attendly.app.domain.model.SessionType
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.SubjectAttendanceSummary
import com.attendly.app.ui.theme.AttendlyTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val SubjectColorChoices = listOf(
    0xFF007AFFL,
    0xFF34C759L,
    0xFFFF9500L,
    0xFFFF3B30L,
    0xFF5856D6L,
    0xFFAF52DEL
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSubjectSheet(
    initialSubject: Subject? = null,
    onDismiss: () -> Unit,
    onSave: (id: Long, name: String, code: String, colorHex: Long, instructor: String) -> Unit
) {
    val colors = AttendlyTheme.colors
    var name by remember { mutableStateOf(initialSubject?.name.orEmpty()) }
    var code by remember { mutableStateOf(initialSubject?.code.orEmpty()) }
    var instructor by remember { mutableStateOf(initialSubject?.instructor.orEmpty()) }
    var selectedColor by remember {
        mutableLongStateOf(initialSubject?.colorHex ?: SubjectColorChoices.first())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialSubject == null) "Add Subject" else "Edit Subject",
                style = AttendlyTheme.typography.headlineMd,
                color = colors.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Subject Name") },
                placeholder = { Text("e.g., Operating Systems") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("Short Code") },
                placeholder = { Text("e.g., OS") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = instructor,
                onValueChange = { instructor = it },
                label = { Text("Instructor (Optional)") },
                placeholder = { Text("e.g., Dr. A. Verma") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Subject Color",
                style = AttendlyTheme.typography.labelMd,
                color = colors.onSurfaceSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (hex in SubjectColorChoices) {
                    val isSelected = hex == selectedColor
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .clickable { selectedColor = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(initialSubject?.id ?: 0L, name, code, selectedColor, instructor)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(9999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Save Subject", style = AttendlyTheme.typography.labelLg)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTimetableSlotSheet(
    subjects: List<Subject>,
    initialDay: DayOfWeek = DayOfWeek.MONDAY,
    onDismiss: () -> Unit,
    onSave: (
        subjectId: Long,
        dayOfWeek: DayOfWeek,
        startTime: LocalTime,
        endTime: LocalTime,
        room: String,
        instructor: String,
        sessionType: SessionType
    ) -> Unit,
    onQuickAddSubject: () -> Unit
) {
    val colors = AttendlyTheme.colors
    var selectedSubjectId by remember(subjects) {
        mutableLongStateOf(subjects.firstOrNull()?.id ?: 0L)
    }
    var selectedDay by remember {
        mutableStateOf(if (initialDay.value in 1..5) initialDay else DayOfWeek.MONDAY)
    }
    var startHour by remember { mutableIntStateOf(9) }
    var startMinute by remember { mutableIntStateOf(0) }
    var durationMinutes by remember { mutableIntStateOf(60) }
    var room by remember { mutableStateOf("") }
    var instructor by remember {
        mutableStateOf(subjects.firstOrNull()?.instructor.orEmpty())
    }
    var sessionType by remember { mutableStateOf(SessionType.LECTURE) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add Class to Timetable",
                    style = AttendlyTheme.typography.headlineMd,
                    color = colors.onSurface
                )
                TextButton(onClick = onQuickAddSubject) {
                    Text("+ Subject")
                }
            }

            if (subjects.isEmpty()) {
                Text(
                    text = "Create a subject first to schedule classes.",
                    style = AttendlyTheme.typography.bodyMd,
                    color = colors.onSurfaceSecondary
                )
                Button(
                    onClick = onQuickAddSubject,
                    shape = RoundedCornerShape(9999.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Create Subject")
                }
                return@Column
            }

            Text("Subject", style = AttendlyTheme.typography.labelMd, color = colors.onSurfaceSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (subject in subjects) {
                    FilterChip(
                        selected = subject.id == selectedSubjectId,
                        onClick = {
                            selectedSubjectId = subject.id
                            if (instructor.isBlank()) instructor = subject.instructor
                        },
                        label = { Text(subject.name) }
                    )
                }
            }

            Text("Day (Mon–Fri)", style = AttendlyTheme.typography.labelMd, color = colors.onSurfaceSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (day in listOf(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY
                )) {
                    val active = day == selectedDay
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedDay = day },
                        color = if (active) colors.primary else colors.surfaceSecondary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                style = AttendlyTheme.typography.labelSm,
                                color = if (active) colors.onPrimary else colors.onSurfaceSecondary
                            )
                        }
                    }
                }
            }

            Text("Start Time & Duration", style = AttendlyTheme.typography.labelMd, color = colors.onSurfaceSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { startHour = ((startHour - 7 + 1) % 12) + 7 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", startHour, startMinute),
                        style = AttendlyTheme.typography.monoSm
                    )
                }
                OutlinedButton(
                    onClick = { startMinute = (startMinute + 15) % 60 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+15 min", style = AttendlyTheme.typography.labelSm)
                }
                OutlinedButton(
                    onClick = { durationMinutes = if (durationMinutes == 60) 90 else if (durationMinutes == 90) 120 else 60 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("${durationMinutes}m", style = AttendlyTheme.typography.labelSm)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (type in SessionType.entries) {
                    FilterChip(
                        selected = sessionType == type,
                        onClick = { sessionType = type },
                        label = { Text(type.label) }
                    )
                }
            }

            OutlinedTextField(
                value = room,
                onValueChange = { room = it },
                label = { Text("Room / Lab") },
                placeholder = { Text("e.g., Room 207") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = instructor,
                onValueChange = { instructor = it },
                label = { Text("Instructor") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val start = LocalTime.of(startHour, startMinute)
            val end = start.plusMinutes(durationMinutes.toLong())
            Button(
                onClick = {
                    if (selectedSubjectId > 0) {
                        onSave(selectedSubjectId, selectedDay, start, end, room, instructor, sessionType)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(9999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "Save Slot (${start.format(DateTimeFormatter.ofPattern("HH:mm"))}–${end.format(DateTimeFormatter.ofPattern("HH:mm"))})",
                    style = AttendlyTheme.typography.labelLg
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddAssignmentSheet(
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (subjectId: Long, title: String, dueDateTime: LocalDateTime) -> Unit
) {
    val colors = AttendlyTheme.colors
    var selectedSubjectId by remember(subjects) {
        mutableLongStateOf(subjects.firstOrNull()?.id ?: 0L)
    }
    var title by remember { mutableStateOf("") }
    var daysAhead by remember { mutableIntStateOf(2) }
    var dueHour by remember { mutableIntStateOf(10) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                text = "New Assignment",
                style = AttendlyTheme.typography.headlineMd,
                color = colors.onSurface
            )

            Text(
                text = "Reminds at 9:00 AM & 5:00 PM daily until completed, then 1 day before & at due time.",
                style = AttendlyTheme.typography.bodyMd,
                color = colors.onSurfaceSecondary
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (subject in subjects) {
                    FilterChip(
                        selected = subject.id == selectedSubjectId,
                        onClick = { selectedSubjectId = subject.id },
                        label = { Text(subject.name) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Assignment Title") },
                placeholder = { Text("e.g., Problem Set 5") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Due Date & Class Time", style = AttendlyTheme.typography.labelMd, color = colors.onSurfaceSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (d in listOf(1, 2, 3, 5, 7)) {
                    val selected = daysAhead == d
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { daysAhead = d },
                        color = if (selected) colors.primary else colors.surfaceSecondary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+${d}d",
                                style = AttendlyTheme.typography.labelSm,
                                color = if (selected) colors.onPrimary else colors.onSurfaceSecondary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dueDate = LocalDate.now().plusDays(daysAhead.toLong())
                Text(
                    text = "${dueDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))} at ${LocalTime.of(dueHour, 0).format(DateTimeFormatter.ofPattern("h:mm a"))}",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { dueHour = if (dueHour >= 17) 9 else dueHour + 1 },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Change Time")
                }
            }

            Button(
                onClick = {
                    if (title.isNotBlank() && selectedSubjectId > 0) {
                        val due = LocalDateTime.of(
                            LocalDate.now().plusDays(daysAhead.toLong()),
                            LocalTime.of(dueHour, 0)
                        )
                        onSave(selectedSubjectId, title, due)
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank() && selectedSubjectId > 0,
                shape = RoundedCornerShape(9999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Save Assignment", style = AttendlyTheme.typography.labelLg)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHolidaySheet(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (LocalDate, String) -> Unit
) {
    val colors = AttendlyTheme.colors
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(initialDate) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
            Text("Mark Holiday", style = AttendlyTheme.typography.headlineMd, color = colors.onSurface)
            Text(
                text = "Scheduled classes & end-of-class alerts are skipped on holidays.",
                style = AttendlyTheme.typography.bodyMd,
                color = colors.onSurfaceSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")),
                    style = AttendlyTheme.typography.titleMd,
                    color = colors.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { date = date.minusDays(1) }) { Text("-1d") }
                    OutlinedButton(onClick = { date = date.plusDays(1) }) { Text("+1d") }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Holiday Name") },
                placeholder = { Text("e.g., Founder's Day") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(date, title)
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(9999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Save Holiday", style = AttendlyTheme.typography.labelLg)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailSheet(
    summary: SubjectAttendanceSummary,
    sessions: List<ClassSession>,
    onDismiss: () -> Unit,
    onUpdateSessionStatus: (ClassSession, AttendanceStatus) -> Unit,
    onDeleteSubject: (Long) -> Unit
) {
    val colors = AttendlyTheme.colors
    val subjectSessions = remember(sessions, summary.subject.id) {
        sessions.filter { it.subjectId == summary.subject.id }.take(25)
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d") }
    val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm a") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = summary.subject.code,
                        style = AttendlyTheme.typography.monoSm,
                        color = colors.primary
                    )
                    Text(
                        text = summary.subject.name,
                        style = AttendlyTheme.typography.headlineMd,
                        color = colors.onSurface
                    )
                }
                IconButton(onClick = {
                    onDeleteSubject(summary.subject.id)
                    onDismiss()
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete subject",
                        tint = colors.danger
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceSecondary
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = AttendanceCalculator.formatPercentage(summary.metrics),
                            style = AttendlyTheme.typography.headlineLg,
                            color = colors.onSurface
                        )
                        Text(
                            text = "${summary.metrics.present} present of ${summary.metrics.conducted} conducted",
                            style = AttendlyTheme.typography.bodyMd,
                            color = colors.onSurfaceSecondary
                        )
                    }
                    Text(
                        text = AttendanceCalculator.subjectShortGuidance(summary.metrics),
                        style = AttendlyTheme.typography.labelMd,
                        color = if (summary.metrics.meetsRequirement) colors.success else colors.danger
                    )
                }
            }

            Text(
                text = "Recent Sessions (${subjectSessions.size})",
                style = AttendlyTheme.typography.labelMd,
                color = colors.onSurfaceSecondary
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(subjectSessions, key = { it.id }) { session ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceSecondary)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${session.date.format(dateFmt)} · ${session.startTime.format(timeFmt)}",
                                style = AttendlyTheme.typography.labelMd,
                                color = colors.onSurface
                            )
                            Text(
                                text = session.room.ifBlank { session.sessionType.label },
                                style = AttendlyTheme.typography.labelSm,
                                color = colors.onSurfaceSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (st in listOf(
                                AttendanceStatus.PRESENT to "P",
                                AttendanceStatus.ABSENT to "A",
                                AttendanceStatus.CANCELLED to "C"
                            )) {
                                val selected = session.status == st.first
                                Surface(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable { onUpdateSessionStatus(session, st.first) },
                                    color = when {
                                        selected && st.first == AttendanceStatus.PRESENT -> colors.successGreen
                                        selected && st.first == AttendanceStatus.ABSENT -> colors.dangerRed
                                        selected -> colors.outline
                                        else -> colors.surface
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = st.second,
                                            style = AttendlyTheme.typography.labelSm,
                                            color = if (selected) Color.White else colors.onSurfaceSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrTimetableImportSheet(
    isScanning: Boolean,
    parsedSlots: List<OcrParsedSlot>,
    error: String?,
    onPickGalleryImage: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onToggleSlot: (String) -> Unit,
    onImportSelected: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AttendlyTheme.colors
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                text = "Offline Timetable Scanner",
                style = AttendlyTheme.typography.headlineMd,
                color = colors.onSurface
            )
            Text(
                text = "Uses bundled ML Kit Text Recognition on-device. No internet or cloud upload.",
                style = AttendlyTheme.typography.bodyMd,
                color = colors.onSurfaceSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickGalleryImage,
                    shape = RoundedCornerShape(9999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Gallery")
                }
                OutlinedButton(
                    onClick = onTakeCameraPhoto,
                    shape = RoundedCornerShape(9999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Camera")
                }
            }

            if (isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Scanning timetable offline...",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.primary
                )
            }

            if (!error.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.warningContainer
                ) {
                    Text(
                        text = error,
                        style = AttendlyTheme.typography.bodyMd,
                        color = colors.onWarningContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (parsedSlots.isNotEmpty()) {
                HorizontalDivider(color = colors.outlineVariant)
                Text(
                    text = "Detected Slots (${parsedSlots.count { it.selected }} selected)",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurfaceSecondary
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(parsedSlots, key = { it.tempId }) { slot ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceSecondary)
                                .clickable { onToggleSlot(slot.tempId) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = slot.selected,
                                onCheckedChange = { onToggleSlot(slot.tempId) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${slot.subjectName} (${slot.subjectCode})",
                                    style = AttendlyTheme.typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "${slot.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} · ${slot.startTime.format(timeFmt)}–${slot.endTime.format(timeFmt)} ${if (slot.room.isNotBlank()) "· ${slot.room}" else ""}",
                                    style = AttendlyTheme.typography.bodyMd,
                                    color = colors.onSurfaceSecondary
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        onImportSelected()
                        onDismiss()
                    },
                    enabled = parsedSlots.any { it.selected },
                    shape = RoundedCornerShape(9999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Import Selected Slots", style = AttendlyTheme.typography.labelLg)
                }
            }
        }
    }
}
