package com.attendly.app.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.attendly.app.domain.model.ThemeMode
import com.attendly.app.ui.AttendlyUiState
import com.attendly.app.ui.components.AttendlyCard
import com.attendly.app.ui.components.AttendlyTopHeader
import com.attendly.app.ui.theme.AttendlyTheme

@Composable
fun SettingsScreen(
    uiState: AttendlyUiState,
    onToggleTheme: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onExportPdf: () -> Unit,
    onExportXlsx: () -> Unit,
    onResetSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    var nameInput by remember(uiState.preferences.studentName) {
        mutableStateOf(uiState.preferences.studentName)
    }
    var semesterInput by remember(uiState.preferences.semesterLabel) {
        mutableStateOf(uiState.preferences.semesterLabel)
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
                subtitle = "Every class counts.",
                title = "Settings",
                alertsOn = uiState.preferences.notificationPrefs.endOfClassReminders,
                themeMode = uiState.preferences.themeMode,
                onToggleTheme = onToggleTheme,
                onAlertsClick = onOpenNotificationSettings
            )
        }

        // Notifications Entry Card
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                AttendlyCard(
                    cornerRadius = 20.dp,
                    onClick = onOpenNotificationSettings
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
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Notifications & Alerts",
                                    style = AttendlyTheme.typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "End-of-class actions, 9 AM / 5 PM assignments, Sunday summary",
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

        // Theme Mode Card
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Appearance",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurfaceSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                AttendlyCard(cornerRadius = 24.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceSecondary)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (mode in ThemeMode.entries) {
                            val selected = mode == uiState.preferences.themeMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.primary else Color.Transparent)
                                    .clickable { onSelectThemeMode(mode) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = AttendlyTheme.typography.labelMd,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Student Profile Card
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Student Profile",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurfaceSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                AttendlyCard(cornerRadius = 24.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = null,
                                tint = colors.primary
                            )
                            Text(
                                text = "Local Display Info",
                                style = AttendlyTheme.typography.titleMd,
                                color = colors.onSurface
                            )
                        }
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("First Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = semesterInput,
                            onValueChange = { semesterInput = it },
                            label = { Text("Term / Semester") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onUpdateProfile(nameInput, semesterInput) },
                            shape = RoundedCornerShape(9999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Save Profile", style = AttendlyTheme.typography.labelLg)
                        }
                    }
                }
            }
        }

        // Offline Data & Exports
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Local Data & Exports",
                    style = AttendlyTheme.typography.labelMd,
                    color = colors.onSurfaceSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(0.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.PictureAsPdf,
                        iconTint = colors.primary,
                        title = "Export Attendance PDF",
                        subtitle = "Offline summary & class logs",
                        onClick = onExportPdf
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingsRow(
                        icon = Icons.Rounded.TableChart,
                        iconTint = colors.success,
                        title = "Export Excel Workbook (.xlsx)",
                        subtitle = "Offline multi-sheet report",
                        onClick = onExportXlsx
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingsRow(
                        icon = Icons.Rounded.RestartAlt,
                        iconTint = colors.warning,
                        title = "Load Sample Semester Data",
                        subtitle = "Populates demo subjects, classes & assignments",
                        onClick = onResetSampleData
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingsRow(
                        icon = Icons.Rounded.DeleteSweep,
                        iconTint = colors.danger,
                        title = "Clear All Local Data",
                        subtitle = "Deletes all subjects, sessions, files & holidays",
                        onClick = onClearAllData
                    )
                }
            }
        }

        // Offline Privacy Card
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "100% Offline & Private",
                                style = AttendlyTheme.typography.titleMd,
                                color = colors.onPrimaryContainer
                            )
                            Text(
                                text = "Zero accounts, zero cloud sync, zero analytics, and no INTERNET permission.",
                                style = AttendlyTheme.typography.bodyMd,
                                color = colors.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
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
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Column {
                Text(title, style = AttendlyTheme.typography.titleMd, color = colors.onSurface)
                Text(subtitle, style = AttendlyTheme.typography.bodyMd, color = colors.onSurfaceSecondary)
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurfaceSecondary
        )
    }
}
