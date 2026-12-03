package com.attendly.app.ui

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.attendly.app.ui.components.AttendlyBottomBar
import com.attendly.app.ui.components.AttendlyTab
import com.attendly.app.ui.screens.CalendarScreen
import com.attendly.app.ui.screens.HomeScreen
import com.attendly.app.ui.screens.InsightsScreen
import com.attendly.app.ui.screens.NotificationSettingsScreen
import com.attendly.app.ui.screens.SettingsScreen
import com.attendly.app.ui.screens.TimetableScreen
import com.attendly.app.ui.theme.AttendlyTheme

private const val ROUTE_NOTIFICATION_SETTINGS = "notification_settings"

@Composable
fun AttendlyApp(
    initialTab: String? = null,
    viewModel: AttendlyViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.ShareFile -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        event.file
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = event.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, event.title))
                    }
                }
                is UiEvent.OpenLocalFile -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        event.file
                    )
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, event.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, "Open Attachment"))
                    }.onFailure {
                        snackbarHostState.showSnackbar("No viewer installed for ${event.file.name}")
                    }
                }
            }
        }
    }

    AttendlyTheme(themeMode = uiState.preferences.themeMode) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: AttendlyTab.HOME.route

        LaunchedEffect(initialTab) {
            if (!initialTab.isNullOrBlank()) {
                val target = AttendlyTab.entries.firstOrNull { it.route == initialTab }?.route
                if (target != null) {
                    navController.navigate(target) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }

        val currentTab = AttendlyTab.entries.firstOrNull { it.route == currentRoute }
            ?: AttendlyTab.SETTINGS

        val colors = AttendlyTheme.colors

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            containerColor = colors.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                AttendlyBottomBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = AttendlyTab.HOME.route
                ) {
                    composable(AttendlyTab.HOME.route) {
                        HomeScreen(
                            uiState = uiState,
                            onToggleTheme = viewModel::cycleThemeMode,
                            onOpenNotificationSettings = {
                                navController.navigate(ROUTE_NOTIFICATION_SETTINGS)
                            },
                            onSelectSaturdayRoutine = viewModel::setSaturdayRoutine,
                            onMarkPendingSession = viewModel::markPendingSession,
                            onMarkTodaySlot = viewModel::markAgendaAttendance,
                            onSetAssignmentCompleted = viewModel::setAssignmentCompleted,
                            onAttachAssignmentFile = viewModel::attachFileToAssignment,
                            onOpenAssignmentAttachment = viewModel::openAssignmentAttachment,
                            onDeleteAssignmentAttachment = viewModel::deleteAssignmentAttachment,
                            onAddAssignment = viewModel::addAssignment,
                            onAddSubject = viewModel::addOrUpdateSubject,
                            onDeleteSubject = viewModel::deleteSubject,
                            onUpdateSessionStatus = viewModel::markPendingSession
                        )
                    }
                    composable(AttendlyTab.TIMETABLE.route) {
                        TimetableScreen(
                            uiState = uiState,
                            onToggleTheme = viewModel::cycleThemeMode,
                            onOpenNotificationSettings = {
                                navController.navigate(ROUTE_NOTIFICATION_SETTINGS)
                            },
                            onSelectSaturdayRoutine = viewModel::setSaturdayRoutine,
                            onMarkAgendaSlot = viewModel::markAgendaAttendance,
                            onAddTimetableSlot = { subjectId, day, start, end, room, inst, type ->
                                viewModel.addOrUpdateTimetableSlot(
                                    subjectId = subjectId,
                                    dayOfWeek = day,
                                    startTime = start,
                                    endTime = end,
                                    room = room,
                                    instructor = inst,
                                    sessionType = type
                                )
                            },
                            onDeleteTimetableSlot = viewModel::deleteTimetableSlot,
                            onAddSubject = viewModel::addOrUpdateSubject,
                            onScanTimetableImage = viewModel::scanTimetableImage,
                            onToggleOcrSlot = viewModel::toggleOcrSlotSelection,
                            onImportOcrSlots = viewModel::importScannedSlots,
                            onClearOcrState = viewModel::clearOcrState,
                            onExportPdf = viewModel::exportPdf,
                            onExportXlsx = viewModel::exportXlsx
                        )
                    }
                    composable(AttendlyTab.CALENDAR.route) {
                        CalendarScreen(
                            uiState = uiState,
                            onToggleTheme = viewModel::cycleThemeMode,
                            onOpenNotificationSettings = {
                                navController.navigate(ROUTE_NOTIFICATION_SETTINGS)
                            },
                            onMarkAgendaSlot = viewModel::markAgendaAttendance,
                            onSelectSaturdayRoutine = viewModel::setSaturdayRoutine,
                            onAddHoliday = viewModel::addHoliday,
                            onDeleteHoliday = viewModel::deleteHoliday
                        )
                    }
                    composable(AttendlyTab.INSIGHTS.route) {
                        InsightsScreen(
                            uiState = uiState,
                            onToggleTheme = viewModel::cycleThemeMode,
                            onOpenNotificationSettings = {
                                navController.navigate(ROUTE_NOTIFICATION_SETTINGS)
                            },
                            onExportPdf = viewModel::exportPdf,
                            onExportXlsx = viewModel::exportXlsx
                        )
                    }
                    composable(AttendlyTab.SETTINGS.route) {
                        SettingsScreen(
                            uiState = uiState,
                            onToggleTheme = viewModel::cycleThemeMode,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onUpdateProfile = viewModel::updateStudentProfile,
                            onOpenNotificationSettings = {
                                navController.navigate(ROUTE_NOTIFICATION_SETTINGS)
                            },
                            onExportPdf = viewModel::exportPdf,
                            onExportXlsx = viewModel::exportXlsx,
                            onResetSampleData = viewModel::resetSampleData,
                            onClearAllData = viewModel::clearAllData
                        )
                    }
                    composable(ROUTE_NOTIFICATION_SETTINGS) {
                        NotificationSettingsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleTheme = viewModel::cycleThemeMode,
                            onUpdateNotificationPrefs = viewModel::updateNotificationPrefs,
                            onSendTestClassAlert = viewModel::sendTestClassNotification,
                            onSendTestWeeklySummary = viewModel::sendTestWeeklySummaryNotification
                        )
                    }
                }
            }
        }
    }
}
