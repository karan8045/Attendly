package com.attendly.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.model.Assignment
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.ResolvedAgendaSlot
import com.attendly.app.domain.model.RiskTier
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.SubjectAttendanceSummary
import com.attendly.app.ui.AttendlyUiState
import com.attendly.app.ui.components.ActionPillButton
import com.attendly.app.ui.components.AddAssignmentSheet
import com.attendly.app.ui.components.AddSubjectSheet
import com.attendly.app.ui.components.AnimatedAttendanceRing
import com.attendly.app.ui.components.AttendlyCard
import com.attendly.app.ui.components.AttendlyTopHeader
import com.attendly.app.ui.components.SaturdayRoutineSelectorRow
import com.attendly.app.ui.components.StatusPillBadge
import com.attendly.app.ui.components.SubjectDetailSheet
import com.attendly.app.ui.theme.AttendlyTheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    uiState: AttendlyUiState,
    onToggleTheme: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSelectSaturdayRoutine: (LocalDate, SaturdayRoutineMode) -> Unit,
    onMarkPendingSession: (ClassSession, AttendanceStatus) -> Unit,
    onMarkTodaySlot: (ResolvedAgendaSlot, AttendanceStatus) -> Unit,
    onSetAssignmentCompleted: (Long, Boolean) -> Unit,
    onAttachAssignmentFile: (Long, Uri) -> Unit,
    onOpenAssignmentAttachment: (Assignment) -> Unit,
    onDeleteAssignmentAttachment: (Long) -> Unit,
    onAddAssignment: (Long, String, LocalDateTime) -> Unit,
    onAddSubject: (Long, String, String, Long, String) -> Unit,
    onDeleteSubject: (Long) -> Unit,
    onUpdateSessionStatus: (ClassSession, AttendanceStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    var showAddAssignment by remember { mutableStateOf(false) }
    var showAddSubject by remember { mutableStateOf(false) }
    var selectedSubjectForDetail by remember { mutableStateOf<SubjectAttendanceSummary?>(null) }
    var pendingAttachAssignmentId by remember { mutableLongStateOf(-1L) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && pendingAttachAssignmentId > 0) {
            onAttachAssignmentFile(pendingAttachAssignmentId, uri)
        }
    }

    val today = remember { LocalDate.now() }
    val headerDate = remember(today, uiState.preferences.semesterLabel) {
        val dateStr = today.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        "$dateStr · ${uiState.preferences.semesterLabel}"
    }
    val greeting = remember(uiState.preferences.studentName) {
        val hour = LocalTime.now().hour
        val prefix = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        "$prefix, ${uiState.preferences.studentName}"
    }
    val subjectMap = remember(uiState.subjects) { uiState.subjects.associateBy { it.id } }
    val summaryBySubject = remember(uiState.subjectSummaries) {
        uiState.subjectSummaries.associateBy { it.subject.id }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AttendlyTopHeader(
                subtitle = headerDate,
                title = greeting,
                alertsOn = uiState.preferences.notificationPrefs.endOfClassReminders,
                themeMode = uiState.preferences.themeMode,
                onToggleTheme = onToggleTheme,
                onAlertsClick = onOpenNotificationSettings
            )
        }

        // Overall Attendance Card
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                OverallAttendanceCard(uiState = uiState)
            }
        }

        // Saturday Routine Override Section
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val satFormatted = uiState.upcomingSaturday.format(
                    DateTimeFormatter.ofPattern("EEE, MMM d")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saturday Routine",
                        style = AttendlyTheme.typography.titleLg,
                        color = colors.onBackground
                    )
                    Text(
                        text = "$satFormatted · ${uiState.upcomingSaturdayMode.shortLabel}",
                        style = AttendlyTheme.typography.labelMd,
                        color = colors.primary
                    )
                }

                AttendlyCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (uiState.upcomingSaturdayMode == SaturdayRoutineMode.OFF) {
                                        "No Classes Scheduled"
                                    } else {
                                        "Follows ${uiState.upcomingSaturdayMode.dayName}'s Schedule"
                                    },
                                    style = AttendlyTheme.typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = if (uiState.upcomingSaturdayMode == SaturdayRoutineMode.OFF) {
                                        "Saturday is off · Reminders paused for Sat"
                                    } else {
                                        "${uiState.upcomingSaturdaySlotCount} classes scheduled · Reminders active for Sat"
                                    },
                                    style = AttendlyTheme.typography.bodyMd,
                                    color = colors.onSurfaceSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.EventRepeat,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SaturdayRoutineSelectorRow(
                            selectedMode = uiState.upcomingSaturdayMode,
                            onSelectMode = { mode ->
                                onSelectSaturdayRoutine(uiState.upcomingSaturday, mode)
                            }
                        )
                    }
                }
            }
        }

        // Assignments Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Assignments",
                    style = AttendlyTheme.typography.titleLg,
                    color = colors.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "9 AM & 5 PM alerts",
                        style = AttendlyTheme.typography.labelMd,
                        color = colors.primary
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .clickable(enabled = uiState.subjects.isNotEmpty()) {
                                showAddAssignment = true
                            },
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(9999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add assignment",
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Add",
                                style = AttendlyTheme.typography.labelSm,
                                color = colors.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        if (uiState.assignments.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AttendlyCard(cornerRadius = 20.dp) {
                        Text(
                            text = "No assignments tracked yet. Tap Add to schedule 9 AM & 5 PM check-ins.",
                            style = AttendlyTheme.typography.bodyMd,
                            color = colors.onSurfaceSecondary
                        )
                    }
                }
            }
        } else {
            items(uiState.assignments, key = { "assign_${it.id}" }) { assignment ->
                val subject = subjectMap[assignment.subjectId]
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AssignmentCard(
                        assignment = assignment,
                        subject = subject,
                        onUploadClick = {
                            pendingAttachAssignmentId = assignment.id
                            filePicker.launch(arrayOf("application/pdf", "image/*"))
                        },
                        onOpenAttachment = { onOpenAssignmentAttachment(assignment) },
                        onDeleteAttachment = { onDeleteAssignmentAttachment(assignment.id) },
                        onMarkCompleted = { completed ->
                            onSetAssignmentCompleted(assignment.id, completed)
                        }
                    )
                }
            }
        }

        // Pending Attendance Section
        if (uiState.pendingSessions.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Pending Attendance",
                            style = AttendlyTheme.typography.titleLg,
                            color = colors.onBackground
                        )
                        StatusPillBadge(
                            text = uiState.pendingSessions.size.toString(),
                            containerColor = colors.warningContainer,
                            contentColor = colors.onWarningContainer
                        )
                    }
                    Text(
                        text = "Excluded from %",
                        style = AttendlyTheme.typography.labelMd,
                        color = colors.onSurfaceSecondary
                    )
                }
            }

            items(uiState.pendingSessions, key = { "pending_${it.first.id}" }) { (session, subject) ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    PendingSessionCard(
                        session = session,
                        subject = subject,
                        onMark = { status -> onMarkPendingSession(session, status) }
                    )
                }
            }
        }

        // Today's Classes Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Classes",
                    style = AttendlyTheme.typography.titleLg,
                    color = colors.onBackground
                )
                Text(
                    text = "${uiState.todayAgenda.size} scheduled",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurfaceSecondary
                )
            }
        }

        if (uiState.todayAgenda.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AttendlyCard(cornerRadius = 20.dp) {
                        Text(
                            text = "No classes scheduled today.",
                            style = AttendlyTheme.typography.bodyMd,
                            color = colors.onSurfaceSecondary
                        )
                    }
                }
            }
        } else {
            items(
                uiState.todayAgenda,
                key = { "today_${it.subject.id}_${it.startTime}_${it.sessionId ?: 0}" }
            ) { slot ->
                val summary = summaryBySubject[slot.subject.id]
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodayClassCard(
                        slot = slot,
                        subjectSummary = summary,
                        onMark = { status -> onMarkTodaySlot(slot, status) }
                    )
                }
            }
        }

        // Subjects Section + Weekly 75% Recovery Guidance Banner
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Subjects",
                    style = AttendlyTheme.typography.titleLg,
                    color = colors.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${uiState.subjectSummaries.size} active",
                        style = AttendlyTheme.typography.labelMd,
                        color = colors.primary
                    )
                    TextButton(
                        onClick = { showAddSubject = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("+ Subject", style = AttendlyTheme.typography.labelMd)
                    }
                }
            }
        }

        uiState.weeklyRecoveryAlert?.let { alert ->
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.warningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = colors.onWarningContainer,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = alert.headline,
                                    style = AttendlyTheme.typography.labelLg,
                                    color = colors.onWarningContainer
                                )
                                Text(
                                    text = alert.detail,
                                    style = AttendlyTheme.typography.bodyMd,
                                    color = colors.onWarningContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        items(uiState.subjectSummaries, key = { "subj_${it.subject.id}" }) { summary ->
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SubjectAttendanceCard(
                    summary = summary,
                    onClick = { selectedSubjectForDetail = summary }
                )
            }
        }
    }

    if (showAddAssignment && uiState.subjects.isNotEmpty()) {
        AddAssignmentSheet(
            subjects = uiState.subjects,
            onDismiss = { showAddAssignment = false },
            onSave = onAddAssignment
        )
    }

    if (showAddSubject) {
        AddSubjectSheet(
            onDismiss = { showAddSubject = false },
            onSave = onAddSubject
        )
    }

    selectedSubjectForDetail?.let { current ->
        val freshSummary = uiState.subjectSummaries.firstOrNull { it.subject.id == current.subject.id }
            ?: current
        SubjectDetailSheet(
            summary = freshSummary,
            sessions = uiState.sessions,
            onDismiss = { selectedSubjectForDetail = null },
            onUpdateSessionStatus = onUpdateSessionStatus,
            onDeleteSubject = onDeleteSubject
        )
    }
}

@Composable
private fun OverallAttendanceCard(uiState: AttendlyUiState) {
    val colors = AttendlyTheme.colors
    val metrics = uiState.overallMetrics
    val badgeText = when (metrics.riskTier) {
        RiskTier.SAFE -> "Meets Requirement"
        RiskTier.WARNING -> "Approaching Risk"
        RiskTier.CRITICAL -> "Below 75% Target"
        RiskTier.NO_DATA -> "Not Enough Data"
    }
    val badgeBg = when (metrics.riskTier) {
        RiskTier.SAFE -> colors.successContainer
        RiskTier.WARNING -> colors.warningContainer
        RiskTier.CRITICAL -> colors.dangerContainer
        RiskTier.NO_DATA -> colors.primaryContainer
    }
    val badgeFg = when (metrics.riskTier) {
        RiskTier.SAFE -> colors.onSuccessContainer
        RiskTier.WARNING -> colors.onWarningContainer
        RiskTier.CRITICAL -> colors.onDangerContainer
        RiskTier.NO_DATA -> colors.onPrimaryContainer
    }
    val badgeIcon = when (metrics.riskTier) {
        RiskTier.SAFE -> Icons.Rounded.CheckCircle
        RiskTier.WARNING, RiskTier.CRITICAL -> Icons.Rounded.Warning
        RiskTier.NO_DATA -> Icons.Rounded.TipsAndUpdates
    }

    AttendlyCard(contentPadding = PaddingValues(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPillBadge(
                        text = badgeText,
                        containerColor = badgeBg,
                        contentColor = badgeFg,
                        icon = badgeIcon
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (metrics.conducted == 0) "--" else AttendanceCalculator.formatPercentage(metrics),
                            style = AttendlyTheme.typography.displayLgMobile,
                            color = colors.onSurface
                        )
                        Text(
                            text = "/ 75% min",
                            style = AttendlyTheme.typography.labelMd,
                            color = colors.onSurfaceSecondary,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    Text(
                        text = if (metrics.conducted == 0) {
                            "Not enough data"
                        } else {
                            "${metrics.present} present of ${metrics.conducted} conducted"
                        },
                        style = AttendlyTheme.typography.bodyMd,
                        color = colors.onSurfaceSecondary
                    )
                }

                AnimatedAttendanceRing(
                    percentage = metrics.percentage,
                    riskTier = metrics.riskTier
                )
            }

            // Smart Recommendation Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = AttendanceCalculator.smartGuidance(metrics),
                        style = AttendlyTheme.typography.bodyMd,
                        color = colors.onPrimaryContainer
                    )
                }
            }

            // Quick Statistics 4-column Grid
            HorizontalDivider(color = colors.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatCell(
                    value = metrics.present.toString(),
                    label = "Present",
                    valueColor = colors.success,
                    modifier = Modifier.weight(1f)
                )
                StatCell(
                    value = metrics.absent.toString(),
                    label = "Absent",
                    valueColor = colors.danger,
                    modifier = Modifier.weight(1f)
                )
                StatCell(
                    value = metrics.unmarked.toString(),
                    label = "Unmarked",
                    valueColor = colors.warning,
                    modifier = Modifier.weight(1f)
                )
                StatCell(
                    value = metrics.cancelled.toString(),
                    label = "Cancelled",
                    valueColor = colors.onSurfaceSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatCell(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = AttendlyTheme.typography.titleMd,
            color = valueColor
        )
        Text(
            text = label,
            style = AttendlyTheme.typography.labelSm,
            color = AttendlyTheme.colors.onSurfaceSecondary
        )
    }
}

@Composable
private fun AssignmentCard(
    assignment: Assignment,
    subject: Subject?,
    onUploadClick: () -> Unit,
    onOpenAttachment: () -> Unit,
    onDeleteAttachment: () -> Unit,
    onMarkCompleted: (Boolean) -> Unit
) {
    val colors = AttendlyTheme.colors
    val dueFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a") }
    val hasAttachment = !assignment.attachmentPath.isNullOrBlank()

    AttendlyCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = subject?.name ?: "Coursework",
                        style = AttendlyTheme.typography.labelSm,
                        color = colors.primary
                    )
                    Text(
                        text = assignment.title,
                        style = AttendlyTheme.typography.titleMd,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Due ${assignment.dueDateTime.format(dueFmt)}",
                        style = AttendlyTheme.typography.bodyMd,
                        color = colors.onSurfaceSecondary
                    )
                }

                StatusPillBadge(
                    text = if (assignment.isCompleted) "Completed" else "Pending",
                    containerColor = if (assignment.isCompleted) colors.successContainer else colors.warningContainer,
                    contentColor = if (assignment.isCompleted) colors.onSuccessContainer else colors.onWarningContainer
                )
            }

            Text(
                text = if (assignment.isCompleted) {
                    "Submit alert set: 1 day before class & at due time"
                } else {
                    "Asking daily at 9:00 AM & 5:00 PM until completed"
                },
                style = AttendlyTheme.typography.bodyMd,
                color = colors.onSurfaceSecondary
            )

            // Local Attachment (PDF / Image) Box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceSecondary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (hasAttachment) Modifier.clickable(onClick = onOpenAttachment) else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val icon = when {
                            !hasAttachment -> Icons.Rounded.AutoDelete
                            assignment.attachmentMimeType?.contains("pdf", true) == true ||
                                assignment.attachmentName?.endsWith(".pdf", true) == true -> Icons.Rounded.PictureAsPdf
                            else -> Icons.Rounded.Image
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (hasAttachment) colors.primary else colors.onSurfaceSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                hasAttachment -> assignment.attachmentName ?: "Attached file"
                                assignment.isCompleted -> "Auto-deleted on completion"
                                else -> "No file attached"
                            },
                            style = AttendlyTheme.typography.labelMd,
                            color = if (hasAttachment) colors.onSurface else colors.onSurfaceSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .clickable(role = Role.Button, onClick = onUploadClick),
                            shape = RoundedCornerShape(9999.dp),
                            color = colors.surface
                        ) {
                            Text(
                                text = if (hasAttachment) "Replace" else "Upload PDF / Image",
                                style = AttendlyTheme.typography.labelSm,
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        if (hasAttachment) {
                            IconButton(
                                onClick = onDeleteAttachment,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(colors.dangerContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete uploaded assignment file",
                                    tint = colors.onDangerContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionPillButton(
                    text = "Completed",
                    containerColor = if (assignment.isCompleted) colors.successGreen else colors.successContainer,
                    contentColor = if (assignment.isCompleted) Color.White else colors.onSuccessContainer,
                    onClick = { onMarkCompleted(true) },
                    modifier = Modifier.weight(1f)
                )
                ActionPillButton(
                    text = "Not Yet",
                    containerColor = if (!assignment.isCompleted) colors.warningContainer else colors.surfaceSecondary,
                    contentColor = if (!assignment.isCompleted) colors.onWarningContainer else colors.onSurfaceSecondary,
                    onClick = { onMarkCompleted(false) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PendingSessionCard(
    session: ClassSession,
    subject: Subject,
    onMark: (AttendanceStatus) -> Unit
) {
    val colors = AttendlyTheme.colors
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
    val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm a") }
    val dayLabel = when (session.date) {
        LocalDate.now() -> "Today"
        LocalDate.now().minusDays(1) -> "Yesterday"
        else -> session.date.format(dateFmt)
    }

    AttendlyCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = subject.name,
                        style = AttendlyTheme.typography.titleMd,
                        color = colors.onSurface
                    )
                    Text(
                        text = "$dayLabel · ${session.startTime.format(timeFmt)} – ${session.endTime.format(timeFmt)}${if (session.room.isNotBlank()) " · ${session.room}" else ""}",
                        style = AttendlyTheme.typography.bodyMd,
                        color = colors.onSurfaceSecondary
                    )
                }
                Text(
                    text = "Unmarked",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.warning
                )
            }

            HorizontalDivider(color = colors.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionPillButton(
                    text = "Present",
                    containerColor = colors.successContainer,
                    contentColor = colors.onSuccessContainer,
                    onClick = { onMark(AttendanceStatus.PRESENT) },
                    modifier = Modifier.weight(1f)
                )
                ActionPillButton(
                    text = "Absent",
                    containerColor = colors.dangerContainer,
                    contentColor = colors.onDangerContainer,
                    onClick = { onMark(AttendanceStatus.ABSENT) },
                    modifier = Modifier.weight(1f)
                )
                ActionPillButton(
                    text = "No Class",
                    containerColor = colors.surfaceSecondary,
                    contentColor = colors.onSurfaceSecondary,
                    onClick = { onMark(AttendanceStatus.CANCELLED) }
                )
            }
        }
    }
}

@Composable
private fun TodayClassCard(
    slot: ResolvedAgendaSlot,
    subjectSummary: SubjectAttendanceSummary?,
    onMark: (AttendanceStatus) -> Unit
) {
    val colors = AttendlyTheme.colors
    val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm a") }
    val pctText = subjectSummary?.let { AttendanceCalculator.formatPercentage(it.metrics) } ?: "--"
    val pctColor = when (subjectSummary?.metrics?.riskTier) {
        RiskTier.SAFE -> colors.success
        RiskTier.WARNING -> colors.warning
        RiskTier.CRITICAL -> colors.danger
        else -> colors.onSurfaceSecondary
    }

    val (badgeLabel, badgeBg, badgeFg) = when (slot.status) {
        AttendanceStatus.PRESENT -> Triple("Present", colors.successContainer, colors.onSuccessContainer)
        AttendanceStatus.ABSENT -> Triple("Absent", colors.dangerContainer, colors.onDangerContainer)
        AttendanceStatus.CANCELLED -> Triple("Cancelled", colors.surfaceSecondary, colors.onSurfaceSecondary)
        AttendanceStatus.UNMARKED -> Triple("Upcoming", colors.primaryContainer, colors.onPrimaryContainer)
    }

    AttendlyCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = slot.subject.name,
                        style = AttendlyTheme.typography.titleMd,
                        color = colors.onSurface
                    )
                    Text(
                        text = "${slot.startTime.format(timeFmt)} – ${slot.endTime.format(timeFmt)}${if (slot.room.isNotBlank()) " · ${slot.room}" else ""}",
                        style = AttendlyTheme.typography.bodyMd,
                        color = colors.onSurfaceSecondary
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = pctText,
                        style = AttendlyTheme.typography.labelMd,
                        color = pctColor
                    )
                    StatusPillBadge(
                        text = badgeLabel,
                        containerColor = badgeBg,
                        contentColor = badgeFg
                    )
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionPillButton(
                    text = "Present",
                    containerColor = if (slot.status == AttendanceStatus.PRESENT) colors.successGreen else colors.successContainer,
                    contentColor = if (slot.status == AttendanceStatus.PRESENT) Color.White else colors.onSuccessContainer,
                    onClick = { onMark(AttendanceStatus.PRESENT) },
                    modifier = Modifier.weight(1f)
                )
                ActionPillButton(
                    text = "Absent",
                    containerColor = if (slot.status == AttendanceStatus.ABSENT) colors.dangerRed else colors.dangerContainer,
                    contentColor = if (slot.status == AttendanceStatus.ABSENT) Color.White else colors.onDangerContainer,
                    onClick = { onMark(AttendanceStatus.ABSENT) },
                    modifier = Modifier.weight(1f)
                )
                ActionPillButton(
                    text = "No Class",
                    containerColor = if (slot.status == AttendanceStatus.CANCELLED) colors.outline else colors.surfaceSecondary,
                    contentColor = colors.onSurfaceSecondary,
                    onClick = { onMark(AttendanceStatus.CANCELLED) }
                )
            }
        }
    }
}

@Composable
private fun SubjectAttendanceCard(
    summary: SubjectAttendanceSummary,
    onClick: () -> Unit
) {
    val colors = AttendlyTheme.colors
    val metrics = summary.metrics
    val pctText = AttendanceCalculator.formatPercentage(metrics)
    val accentColor = when (metrics.riskTier) {
        RiskTier.SAFE -> colors.success
        RiskTier.WARNING -> colors.warning
        RiskTier.CRITICAL -> colors.danger
        RiskTier.NO_DATA -> colors.primary
    }
    val barColor = when (metrics.riskTier) {
        RiskTier.SAFE -> colors.successGreen
        RiskTier.WARNING -> colors.warningOrange
        RiskTier.CRITICAL -> colors.dangerRed
        RiskTier.NO_DATA -> colors.accentBlue
    }
    val fraction = ((metrics.percentage ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)

    AttendlyCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(summary.subject.colorHex))
                    )
                    Text(
                        text = summary.subject.name,
                        style = AttendlyTheme.typography.titleMd,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = pctText,
                    style = AttendlyTheme.typography.labelLg,
                    color = accentColor
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(9999.dp))
                    .background(colors.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(8.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .background(barColor)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AttendanceCalculator.subjectShortGuidance(metrics),
                    style = AttendlyTheme.typography.bodyMd,
                    color = if (metrics.meetsRequirement) colors.onSurfaceSecondary else accentColor,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${metrics.present} / ${metrics.conducted}",
                    style = AttendlyTheme.typography.labelSm,
                    color = colors.onSurfaceSecondary
                )
            }
        }
    }
}
