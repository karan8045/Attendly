package com.attendly.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendly.app.data.export.ReportExportManager
import com.attendly.app.data.ocr.MlKitTimetableScanner
import com.attendly.app.data.storage.LocalAttachmentStorage
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.logic.ScheduleResolver
import com.attendly.app.domain.logic.WeeklyRecoveryAlert
import com.attendly.app.domain.model.Assignment
import com.attendly.app.domain.model.AttendanceMetrics
import com.attendly.app.domain.model.AttendanceStatus
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.Holiday
import com.attendly.app.domain.model.NotificationPreferences
import com.attendly.app.domain.model.OcrParsedSlot
import com.attendly.app.domain.model.ResolvedAgendaSlot
import com.attendly.app.domain.model.SaturdayOverride
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.SessionType
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.SubjectAttendanceSummary
import com.attendly.app.domain.model.ThemeMode
import com.attendly.app.domain.model.TimetableSlot
import com.attendly.app.domain.model.UserPreferences
import com.attendly.app.domain.repository.AttendanceRepository
import com.attendly.app.domain.repository.PreferencesRepository
import com.attendly.app.notifications.NotificationHelper
import com.attendly.app.notifications.ReminderScheduler
import com.attendly.app.widget.AttendlyWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

data class AttendlyUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val subjects: List<Subject> = emptyList(),
    val timetableSlots: List<TimetableSlot> = emptyList(),
    val sessions: List<ClassSession> = emptyList(),
    val assignments: List<Assignment> = emptyList(),
    val holidays: List<Holiday> = emptyList(),
    val saturdayOverrides: List<SaturdayOverride> = emptyList(),
    val overallMetrics: AttendanceMetrics = AttendanceMetrics(0, 0, 0, 0),
    val subjectSummaries: List<SubjectAttendanceSummary> = emptyList(),
    val weeklyRecoveryAlert: WeeklyRecoveryAlert? = null,
    val upcomingSaturday: LocalDate = ScheduleResolver.upcomingSaturday(),
    val upcomingSaturdayMode: SaturdayRoutineMode = SaturdayRoutineMode.OFF,
    val upcomingSaturdaySlotCount: Int = 0,
    val todayAgenda: List<ResolvedAgendaSlot> = emptyList(),
    val pendingSessions: List<Pair<ClassSession, Subject>> = emptyList(),
    val ocrIsScanning: Boolean = false,
    val ocrRawText: String = "",
    val ocrParsedSlots: List<OcrParsedSlot> = emptyList(),
    val ocrError: String? = null
)

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class ShareFile(val file: File, val mimeType: String, val title: String) : UiEvent
    data class OpenLocalFile(val file: File, val mimeType: String) : UiEvent
}

@HiltViewModel
class AttendlyViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val attendanceRepository: AttendanceRepository,
    private val preferencesRepository: PreferencesRepository,
    private val attachmentStorage: LocalAttachmentStorage,
    private val exportManager: ReportExportManager,
    private val ocrScanner: MlKitTimetableScanner,
    private val reminderScheduler: ReminderScheduler,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private val ocrState = MutableStateFlow(OcrTransientState())
    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    private data class OcrTransientState(
        val isScanning: Boolean = false,
        val rawText: String = "",
        val parsedSlots: List<OcrParsedSlot> = emptyList(),
        val error: String? = null
    )

    private data class RepoBundle(
        val subjects: List<Subject>,
        val slots: List<TimetableSlot>,
        val sessions: List<ClassSession>,
        val assignments: List<Assignment>,
        val holidays: List<Holiday>,
        val overrides: List<SaturdayOverride>
    )

    private val repoFlow = combine(
        attendanceRepository.observeSubjects(),
        attendanceRepository.observeTimetableSlots(),
        attendanceRepository.observeSessions(),
        attendanceRepository.observeAssignments(),
        attendanceRepository.observeHolidays(),
        attendanceRepository.observeSaturdayOverrides()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        RepoBundle(
            subjects = values[0] as List<Subject>,
            slots = values[1] as List<TimetableSlot>,
            sessions = values[2] as List<ClassSession>,
            assignments = values[3] as List<Assignment>,
            holidays = values[4] as List<Holiday>,
            overrides = values[5] as List<SaturdayOverride>
        )
    }

    val uiState: StateFlow<AttendlyUiState> = combine(
        preferencesRepository.userPreferences,
        repoFlow,
        ocrState
    ) { prefs, bundle, ocr ->
        val today = LocalDate.now()
        val upcomingSat = ScheduleResolver.upcomingSaturday(today)
        val satOverride = bundle.overrides.firstOrNull { it.saturdayDate == upcomingSat }
        val satMode = satOverride?.routineMode ?: SaturdayRoutineMode.OFF
        val satCount = ScheduleResolver.saturdaySlotCount(satMode, bundle.slots)

        val overall = AttendanceCalculator.calculateMetrics(bundle.sessions)
        val summaries = AttendanceCalculator.calculateSubjectSummaries(bundle.subjects, bundle.sessions)
        val weeklyAlert = AttendanceCalculator.buildWeeklyRecoveryBanner(summaries)

        val todayAgenda = ScheduleResolver.resolveDayAgenda(
            date = today,
            subjects = bundle.subjects,
            timetableSlots = bundle.slots,
            sessions = bundle.sessions,
            holidays = bundle.holidays,
            saturdayOverrides = bundle.overrides
        )

        val subjectMap = bundle.subjects.associateBy { it.id }
        val pending = bundle.sessions
            .filter { it.status == AttendanceStatus.UNMARKED }
            .mapNotNull { session ->
                subjectMap[session.subjectId]?.let { subj -> session to subj }
            }

        AttendlyUiState(
            isLoading = false,
            preferences = prefs,
            subjects = bundle.subjects,
            timetableSlots = bundle.slots,
            sessions = bundle.sessions,
            assignments = bundle.assignments,
            holidays = bundle.holidays,
            saturdayOverrides = bundle.overrides,
            overallMetrics = overall,
            subjectSummaries = summaries,
            weeklyRecoveryAlert = weeklyAlert,
            upcomingSaturday = upcomingSat,
            upcomingSaturdayMode = satMode,
            upcomingSaturdaySlotCount = satCount,
            todayAgenda = todayAgenda,
            pendingSessions = pending,
            ocrIsScanning = ocr.isScanning,
            ocrRawText = ocr.rawText,
            ocrParsedSlots = ocr.parsedSlots,
            ocrError = ocr.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AttendlyUiState()
    )

    fun cycleThemeMode() {
        viewModelScope.launch {
            val next = uiState.value.preferences.themeMode.next()
            preferencesRepository.setThemeMode(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun updateStudentProfile(name: String, semester: String) {
        viewModelScope.launch {
            preferencesRepository.setStudentName(name)
            preferencesRepository.setSemesterLabel(semester)
            _events.emit(UiEvent.ShowMessage("Profile updated"))
        }
    }

    fun setSaturdayRoutine(saturdayDate: LocalDate, mode: SaturdayRoutineMode) {
        viewModelScope.launch {
            val daysAhead = java.time.temporal.ChronoUnit.DAYS
                .between(LocalDate.now(), saturdayDate)
                .toInt()
                .coerceAtLeast(0)
            attendanceRepository.setSaturdayOverride(saturdayDate, mode, daysAhead)
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    fun markAgendaAttendance(slot: ResolvedAgendaSlot, status: AttendanceStatus) {
        viewModelScope.launch {
            attendanceRepository.markSessionAttendance(
                subjectId = slot.subject.id,
                timetableSlotId = slot.slotId,
                date = slot.date,
                startTime = slot.startTime,
                endTime = slot.endTime,
                room = slot.room,
                instructor = slot.instructor,
                sessionType = slot.sessionType,
                status = status,
                existingSessionId = slot.sessionId
            )
            checkRiskAlert(slot.subject.id, status)
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    fun markPendingSession(session: ClassSession, status: AttendanceStatus) {
        viewModelScope.launch {
            attendanceRepository.markSessionStatusById(session.id, status)
            checkRiskAlert(session.subjectId, status)
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    private suspend fun checkRiskAlert(subjectId: Long, status: AttendanceStatus) {
        if (status != AttendanceStatus.ABSENT) return
        val notifPrefs = preferencesRepository.getPreferencesSnapshot().notificationPrefs
        if (!notifPrefs.attendanceRiskAlerts) return
        val subjects = attendanceRepository.getSubjectsSnapshot()
        val sessions = attendanceRepository.getSessionsSnapshot()
        val summary = AttendanceCalculator.calculateSubjectSummaries(subjects, sessions)
            .firstOrNull { it.subject.id == subjectId }
        if (summary != null && summary.metrics.conducted > 0 && !summary.metrics.meetsRequirement) {
            notificationHelper.ensureChannels(notifPrefs)
            notificationHelper.showRiskAlertNotification(summary)
        }
    }

    fun addOrUpdateSubject(
        id: Long = 0,
        name: String,
        code: String,
        colorHex: Long,
        instructor: String
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            attendanceRepository.upsertSubject(
                Subject(
                    id = id,
                    name = name.trim(),
                    code = code.trim().uppercase().ifBlank { name.trim().take(4).uppercase() },
                    colorHex = colorHex,
                    instructor = instructor.trim()
                )
            )
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    fun deleteSubject(subjectId: Long) {
        viewModelScope.launch {
            attendanceRepository.deleteSubject(subjectId)
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    fun addOrUpdateTimetableSlot(
        id: Long = 0,
        subjectId: Long,
        dayOfWeek: DayOfWeek,
        startTime: LocalTime,
        endTime: LocalTime,
        room: String,
        instructor: String,
        sessionType: SessionType
    ) {
        viewModelScope.launch {
            attendanceRepository.upsertTimetableSlot(
                TimetableSlot(
                    id = id,
                    subjectId = subjectId,
                    dayOfWeek = dayOfWeek,
                    startTime = startTime,
                    endTime = endTime,
                    room = room.trim(),
                    instructor = instructor.trim(),
                    sessionType = sessionType
                )
            )
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    fun deleteTimetableSlot(slotId: Long) {
        viewModelScope.launch {
            attendanceRepository.deleteTimetableSlot(slotId)
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    fun addAssignment(subjectId: Long, title: String, dueDateTime: LocalDateTime) {
        if (title.isBlank()) return
        viewModelScope.launch {
            attendanceRepository.upsertAssignment(
                Assignment(
                    subjectId = subjectId,
                    title = title.trim(),
                    dueDateTime = dueDateTime
                )
            )
            reminderScheduler.rescheduleAll()
            _events.emit(UiEvent.ShowMessage("Assignment added · 9 AM & 5 PM alerts set"))
        }
    }

    fun setAssignmentCompleted(assignmentId: Long, completed: Boolean) {
        viewModelScope.launch {
            attendanceRepository.setAssignmentCompleted(assignmentId, completed)
            reminderScheduler.rescheduleAll()
            if (completed) {
                _events.emit(
                    UiEvent.ShowMessage("Marked completed · Attachment auto-deleted & due alerts set")
                )
            }
        }
    }

    fun attachFileToAssignment(assignmentId: Long, uri: Uri) {
        viewModelScope.launch {
            val stored = attachmentStorage.copyFromUri(uri)
            if (stored == null) {
                _events.emit(UiEvent.ShowMessage("Could not read selected file"))
                return@launch
            }
            attendanceRepository.attachAssignmentFile(
                assignmentId = assignmentId,
                path = stored.absolutePath,
                name = stored.displayName,
                mimeType = stored.mimeType
            )
            _events.emit(UiEvent.ShowMessage("Attached ${stored.displayName}"))
        }
    }

    fun openAssignmentAttachment(assignment: Assignment) {
        val path = assignment.attachmentPath ?: return
        val file = File(path)
        if (!file.exists()) {
            viewModelScope.launch {
                attendanceRepository.deleteAssignmentAttachment(assignment.id)
                _events.emit(UiEvent.ShowMessage("Attachment file no longer exists"))
            }
            return
        }
        viewModelScope.launch {
            _events.emit(
                UiEvent.OpenLocalFile(
                    file = file,
                    mimeType = assignment.attachmentMimeType ?: "*/*"
                )
            )
        }
    }

    fun deleteAssignmentAttachment(assignmentId: Long) {
        viewModelScope.launch {
            attendanceRepository.deleteAssignmentAttachment(assignmentId)
            _events.emit(UiEvent.ShowMessage("Attachment deleted"))
        }
    }

    fun deleteAssignment(assignmentId: Long) {
        viewModelScope.launch {
            attendanceRepository.deleteAssignment(assignmentId)
            reminderScheduler.rescheduleAll()
        }
    }

    fun addHoliday(date: LocalDate, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            attendanceRepository.upsertHoliday(Holiday(date = date, title = title.trim()))
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    fun deleteHoliday(holidayId: Long) {
        viewModelScope.launch {
            attendanceRepository.deleteHoliday(holidayId)
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
        }
    }

    fun scanTimetableImage(uri: Uri) {
        viewModelScope.launch {
            ocrState.value = OcrTransientState(isScanning = true)
            runCatching {
                ocrScanner.scanImageUri(uri)
            }.onSuccess { result ->
                ocrState.value = OcrTransientState(
                    isScanning = false,
                    rawText = result.rawText,
                    parsedSlots = result.parsedSlots,
                    error = if (result.parsedSlots.isEmpty()) {
                        "No timetable time slots matched automatically. Try a clearer image or add slots manually."
                    } else null
                )
            }.onFailure { err ->
                ocrState.value = OcrTransientState(
                    isScanning = false,
                    error = err.localizedMessage ?: "Offline OCR failed"
                )
            }
        }
    }

    fun toggleOcrSlotSelection(tempId: String) {
        val current = ocrState.value
        ocrState.value = current.copy(
            parsedSlots = current.parsedSlots.map {
                if (it.tempId == tempId) it.copy(selected = !it.selected) else it
            }
        )
    }

    fun updateOcrSlot(updated: OcrParsedSlot) {
        val current = ocrState.value
        ocrState.value = current.copy(
            parsedSlots = current.parsedSlots.map {
                if (it.tempId == updated.tempId) updated else it
            }
        )
    }

    fun importScannedSlots() {
        viewModelScope.launch {
            val count = attendanceRepository.importOcrSlots(ocrState.value.parsedSlots)
            ocrState.value = OcrTransientState()
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
            _events.emit(UiEvent.ShowMessage("Imported $count timetable slots offline"))
        }
    }

    fun clearOcrState() {
        ocrState.value = OcrTransientState()
    }

    fun exportPdf() {
        viewModelScope.launch {
            val state = uiState.value
            val file = exportManager.exportAttendancePdf(
                studentName = state.preferences.studentName,
                semesterLabel = state.preferences.semesterLabel,
                overall = state.overallMetrics,
                subjectSummaries = state.subjectSummaries,
                sessions = state.sessions,
                subjects = state.subjects
            )
            _events.emit(UiEvent.ShareFile(file, "application/pdf", "Share Attendance PDF"))
        }
    }

    fun exportXlsx() {
        viewModelScope.launch {
            val state = uiState.value
            val file = exportManager.exportAttendanceXlsx(
                studentName = state.preferences.studentName,
                semesterLabel = state.preferences.semesterLabel,
                overall = state.overallMetrics,
                subjectSummaries = state.subjectSummaries,
                sessions = state.sessions,
                subjects = state.subjects
            )
            _events.emit(
                UiEvent.ShareFile(
                    file,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "Share Attendance Excel (.xlsx)"
                )
            )
        }
    }

    fun updateNotificationPrefs(transform: (NotificationPreferences) -> NotificationPreferences) {
        viewModelScope.launch {
            preferencesRepository.updateNotificationPreferences(transform)
            val updated = preferencesRepository.getPreferencesSnapshot().notificationPrefs
            notificationHelper.ensureChannels(updated)
            reminderScheduler.rescheduleAll()
        }
    }

    fun sendTestClassNotification() {
        viewModelScope.launch {
            val prefs = uiState.value.preferences.notificationPrefs
            notificationHelper.ensureChannels(prefs)
            val firstSubject = uiState.value.subjects.firstOrNull()
            if (firstSubject == null) {
                _events.emit(UiEvent.ShowMessage("Add at least one subject first"))
                return@launch
            }
            val now = LocalTime.now()
            notificationHelper.showClassEndNotification(
                notificationId = 777_001,
                subjectId = firstSubject.id,
                subjectName = firstSubject.name,
                timetableSlotId = null,
                date = LocalDate.now(),
                startTime = now.minusHours(1),
                endTime = now,
                room = "Room 207",
                instructor = firstSubject.instructor,
                sessionTypeName = SessionType.LECTURE.name,
                silent = !prefs.soundAndVibration
            )
            _events.emit(UiEvent.ShowMessage("Test end-of-class alert sent"))
        }
    }

    fun sendTestWeeklySummaryNotification() {
        viewModelScope.launch {
            val state = uiState.value
            notificationHelper.ensureChannels(state.preferences.notificationPrefs)
            notificationHelper.showWeeklyRecoveryNotification(
                alert = state.weeklyRecoveryAlert,
                allSummaries = state.subjectSummaries
            )
            _events.emit(UiEvent.ShowMessage("Weekly 75% recovery summary alert sent"))
        }
    }

    fun resetSampleData() {
        viewModelScope.launch {
            attendanceRepository.resetWithSampleData()
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
            _events.emit(UiEvent.ShowMessage("Sample academic data restored"))
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            attendanceRepository.clearAllData()
            reminderScheduler.rescheduleAll()
            AttendlyWidgetUpdater.updateAll(context)
            _events.emit(UiEvent.ShowMessage("All local data cleared"))
        }
    }

    fun resolveAgendaForDate(date: LocalDate): List<ResolvedAgendaSlot> {
        val state = uiState.value
        return ScheduleResolver.resolveDayAgenda(
            date = date,
            subjects = state.subjects,
            timetableSlots = state.timetableSlots,
            sessions = state.sessions,
            holidays = state.holidays,
            saturdayOverrides = state.saturdayOverrides
        )
    }
}
