package com.attendly.app.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.attendly.app.domain.model.NotificationPreferences
import com.attendly.app.ui.AttendlyUiState
import com.attendly.app.ui.components.AttendlyCard
import com.attendly.app.ui.components.AttendlyTopHeader
import com.attendly.app.ui.components.StatusPillBadge
import com.attendly.app.ui.theme.AttendlyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    uiState: AttendlyUiState,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onUpdateNotificationPrefs: ((NotificationPreferences) -> NotificationPreferences) -> Unit,
    onSendTestClassAlert: () -> Unit,
    onSendTestWeeklySummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    val context = LocalContext.current
    val prefs = uiState.preferences.notificationPrefs
    var refreshTick by remember { mutableIntStateOf(0) }
    var showTroubleshootingSheet by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        refreshTick++
    }

    val hasPostNotif = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    val hasExactAlarm = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else true
    }

    val isBatteryUnrestricted = remember(refreshTick) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AttendlyTopHeader(
                subtitle = null,
                title = "Notifications",
                alertsOn = prefs.endOfClassReminders,
                themeMode = uiState.preferences.themeMode,
                onToggleTheme = onToggleTheme,
                onBackClick = onBack
            )
        }

        // System Permissions Section
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "System Permissions",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurfaceSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(0.dp)) {
                    PermissionRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconColor = colors.primary,
                        title = "Post Notifications",
                        subtitle = "Android 13+ alert permission",
                        badgeText = if (hasPostNotif) "Allowed" else "Allow",
                        isGood = hasPostNotif,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotif) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    PermissionRow(
                        icon = Icons.Rounded.Alarm,
                        iconColor = colors.primary,
                        title = "Exact Class Alarms",
                        subtitle = "Delivers at class end time",
                        badgeText = if (hasExactAlarm) "Enabled" else "Review",
                        isGood = hasExactAlarm,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    PermissionRow(
                        icon = Icons.Rounded.BatterySaver,
                        iconColor = if (isBatteryUnrestricted) colors.success else colors.warning,
                        title = "Battery Optimization",
                        subtitle = "Unrestricted background wakes",
                        badgeText = if (isBatteryUnrestricted) "Unrestricted" else "Review",
                        isGood = isBatteryUnrestricted,
                        onClick = {
                            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            runCatching { context.startActivity(intent) }
                        }
                    )
                }
            }
        }

        // Notification Channels Section
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Notification Channels",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurfaceSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(0.dp)) {
                    ChannelSwitchRow(
                        title = "End-of-Class Reminders",
                        subtitle = "Asks Present, Absent, or Cancelled",
                        checked = prefs.endOfClassReminders,
                        onCheckedChange = { v ->
                            onUpdateNotificationPrefs { it.copy(endOfClassReminders = v) }
                        }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    ChannelSwitchRow(
                        title = "Sound & Vibration",
                        subtitle = "Gentle chime and haptic alert",
                        checked = prefs.soundAndVibration,
                        onCheckedChange = { v ->
                            onUpdateNotificationPrefs { it.copy(soundAndVibration = v) }
                        }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    ChannelSwitchRow(
                        title = "Weekly Summary",
                        subtitle = "Every Sunday at 9:00 AM",
                        checked = prefs.weeklySummary,
                        onCheckedChange = { v ->
                            onUpdateNotificationPrefs { it.copy(weeklySummary = v) }
                        }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    ChannelSwitchRow(
                        title = "Assignment Check-Ins",
                        subtitle = "9 AM & 5 PM daily; 1 day before & at due time",
                        checked = prefs.assignmentCheckIns,
                        onCheckedChange = { v ->
                            onUpdateNotificationPrefs { it.copy(assignmentCheckIns = v) }
                        }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    ChannelSwitchRow(
                        title = "Attendance Risk Alerts",
                        subtitle = "Warns when subjects drop below 75%",
                        checked = prefs.attendanceRiskAlerts,
                        onCheckedChange = { v ->
                            onUpdateNotificationPrefs { it.copy(attendanceRiskAlerts = v) }
                        }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    ChannelSwitchRow(
                        title = "Backup & System Info",
                        subtitle = "Local daily backup confirmations",
                        checked = prefs.backupAndSystemInfo,
                        onCheckedChange = { v ->
                            onUpdateNotificationPrefs { it.copy(backupAndSystemInfo = v) }
                        }
                    )
                }
            }
        }

        // Lock-Screen Alert Preview Section (matches blueprint)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Lock-Screen Alert Preview",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurfaceSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                AttendlyCard(cornerRadius = 24.dp) {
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
                                    text = "Attendly · Class ended",
                                    style = AttendlyTheme.typography.labelSm,
                                    color = colors.primary
                                )
                                Text(
                                    text = "Real Analysis just ended",
                                    style = AttendlyTheme.typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "9:00 AM – 10:00 AM · Room 207 · Did you attend?",
                                    style = AttendlyTheme.typography.bodyMd,
                                    color = colors.onSurfaceSecondary
                                )
                            }
                            Icon(
                                Icons.Rounded.School,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPillBadge("Present", colors.successContainer, colors.onSuccessContainer)
                            StatusPillBadge("Absent", colors.dangerContainer, colors.onDangerContainer)
                            StatusPillBadge("Cancelled", colors.surfaceSecondary, colors.onSurfaceSecondary)
                        }
                    }
                }

                AttendlyCard(cornerRadius = 24.dp) {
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
                                    text = "Attendly · Weekly Report (Sun 9:00 AM)",
                                    style = AttendlyTheme.typography.labelSm,
                                    color = colors.warning
                                )
                                Text(
                                    text = uiState.weeklyRecoveryAlert?.headline ?: "All subjects above 75%",
                                    style = AttendlyTheme.typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = uiState.weeklyRecoveryAlert?.detail
                                        ?: "Weekly summary runs every Sunday at 9:00 AM.",
                                    style = AttendlyTheme.typography.bodyMd,
                                    color = colors.onSurfaceSecondary
                                )
                            }
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPillBadge("View Recovery Plan", colors.primaryContainer, colors.onPrimaryContainer)
                            StatusPillBadge("Dismiss", colors.surfaceSecondary, colors.onSurfaceSecondary)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSendTestClassAlert,
                        shape = RoundedCornerShape(9999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text("Test Class Alert", style = AttendlyTheme.typography.labelMd)
                    }
                    OutlinedButton(
                        onClick = onSendTestWeeklySummary,
                        shape = RoundedCornerShape(9999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text("Test Sunday Alert", style = AttendlyTheme.typography.labelMd)
                    }
                }
            }
        }

        // Troubleshooting Link
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                AttendlyCard(
                    cornerRadius = 20.dp,
                    onClick = { showTroubleshootingSheet = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Reminder Troubleshooting",
                                    style = AttendlyTheme.typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "Fix delayed alerts on battery-saving phones",
                                    style = AttendlyTheme.typography.bodyMd,
                                    color = colors.onSurfaceSecondary
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.onSurfaceSecondary
                        )
                    }
                }
            }
        }
    }

    if (showTroubleshootingSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTroubleshootingSheet = false },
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
                    text = "Keep Reminders On Time",
                    style = AttendlyTheme.typography.headlineMd,
                    color = colors.onSurface
                )
                Text(
                    text = "1. Allow Post Notifications so class-end and 9 AM / 5 PM assignment alerts appear on your lock screen.\n" +
                        "2. Enable Exact Class Alarms so Attendly wakes right when each class ends.\n" +
                        "3. Set Battery Optimization to Unrestricted so OEM battery savers do not delay AlarmManager or WorkManager.",
                    style = AttendlyTheme.typography.bodyMd,
                    color = colors.onSurfaceSecondary
                )
                Button(
                    onClick = {
                        showTroubleshootingSheet = false
                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        runCatching { context.startActivity(intent) }
                    },
                    shape = RoundedCornerShape(9999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Open Battery Optimization Settings", style = AttendlyTheme.typography.labelLg)
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    badgeText: String,
    isGood: Boolean,
    onClick: () -> Unit
) {
    val colors = AttendlyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(22.dp))
            Column {
                Text(title, style = AttendlyTheme.typography.titleMd, color = colors.onSurface)
                Text(subtitle, style = AttendlyTheme.typography.bodyMd, color = colors.onSurfaceSecondary)
            }
        }
        StatusPillBadge(
            text = badgeText,
            containerColor = if (isGood) colors.successContainer else colors.warningContainer,
            contentColor = if (isGood) colors.onSuccessContainer else colors.onWarningContainer
        )
    }
}

@Composable
private fun ChannelSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = AttendlyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = AttendlyTheme.typography.titleMd, color = colors.onSurface)
            Text(subtitle, style = AttendlyTheme.typography.bodyMd, color = colors.onSurfaceSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.surface,
                checkedTrackColor = colors.successGreen,
                uncheckedThumbColor = colors.surface,
                uncheckedTrackColor = colors.outline,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
