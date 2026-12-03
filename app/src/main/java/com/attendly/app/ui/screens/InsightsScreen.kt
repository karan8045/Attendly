package com.attendly.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.model.RiskTier
import com.attendly.app.ui.AttendlyUiState
import com.attendly.app.ui.components.AttendlyCard
import com.attendly.app.ui.components.AttendlyTopHeader
import com.attendly.app.ui.components.StatusPillBadge
import com.attendly.app.ui.theme.AttendlyTheme

@Composable
fun InsightsScreen(
    uiState: AttendlyUiState,
    onToggleTheme: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onExportPdf: () -> Unit,
    onExportXlsx: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    var simAttend by remember { mutableIntStateOf(3) }
    var simMiss by remember { mutableIntStateOf(0) }
    val simulated = remember(uiState.overallMetrics, simAttend, simMiss) {
        AttendanceCalculator.simulateFuture(uiState.overallMetrics, simAttend, simMiss)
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
                subtitle = "75% Target Analytics",
                title = "Insights",
                alertsOn = uiState.preferences.notificationPrefs.endOfClassReminders,
                themeMode = uiState.preferences.themeMode,
                onToggleTheme = onToggleTheme,
                onAlertsClick = onOpenNotificationSettings
            )
        }

        // Weekly 75% Recovery Plan
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                val alert = uiState.weeklyRecoveryAlert
                if (alert != null) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.warningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = colors.onWarningContainer
                                )
                                Text(
                                    text = alert.headline,
                                    style = AttendlyTheme.typography.titleMd,
                                    color = colors.onWarningContainer
                                )
                            }
                            Text(
                                text = alert.detail,
                                style = AttendlyTheme.typography.bodyMd,
                                color = colors.onWarningContainer
                            )
                        }
                    }
                } else {
                    AttendlyCard(cornerRadius = 24.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatusPillBadge(
                                text = "On Track",
                                containerColor = colors.successContainer,
                                contentColor = colors.onSuccessContainer
                            )
                            Text(
                                text = "All active subjects meet the 75% requirement.",
                                style = AttendlyTheme.typography.bodyMd,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }

        // What-If 75% Simulator
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "75% Threshold Simulator",
                            style = AttendlyTheme.typography.titleLg,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Simulate attending or missing upcoming classes without changing your saved records.",
                            style = AttendlyTheme.typography.bodyMd,
                            color = colors.onSurfaceSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SimulatorStepper(
                                label = "Attend Next",
                                value = simAttend,
                                onDecrement = { if (simAttend > 0) simAttend-- },
                                onIncrement = { simAttend++ },
                                modifier = Modifier.weight(1f)
                            )
                            SimulatorStepper(
                                label = "Miss Next",
                                value = simMiss,
                                onDecrement = { if (simMiss > 0) simMiss-- },
                                onIncrement = { simMiss++ },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceSecondary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Projected Overall",
                                        style = AttendlyTheme.typography.labelMd,
                                        color = colors.onSurfaceSecondary
                                    )
                                    Text(
                                        text = "${simulated.present} / ${simulated.conducted} conducted",
                                        style = AttendlyTheme.typography.bodyMd,
                                        color = colors.onSurfaceSecondary
                                    )
                                }
                                Text(
                                    text = AttendanceCalculator.formatPercentage(simulated),
                                    style = AttendlyTheme.typography.headlineLg,
                                    color = if (simulated.meetsRequirement) colors.success else colors.danger
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subject Risk Breakdown
        item {
            Text(
                text = "Subject Recovery Breakdown",
                style = AttendlyTheme.typography.titleLg,
                color = colors.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        items(uiState.subjectSummaries, key = { "insight_${it.subject.id}" }) { summary ->
            val m = summary.metrics
            val statusColor = when (m.riskTier) {
                RiskTier.SAFE -> colors.success
                RiskTier.WARNING -> colors.warning
                RiskTier.CRITICAL -> colors.danger
                RiskTier.NO_DATA -> colors.onSurfaceSecondary
            }
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                AttendlyCard(cornerRadius = 20.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(summary.subject.colorHex))
                            )
                            Column {
                                Text(
                                    text = summary.subject.name,
                                    style = AttendlyTheme.typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = AttendanceCalculator.subjectShortGuidance(m),
                                    style = AttendlyTheme.typography.bodyMd,
                                    color = if (m.meetsRequirement) colors.onSurfaceSecondary else statusColor
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = AttendanceCalculator.formatPercentage(m),
                                style = AttendlyTheme.typography.titleMd,
                                color = statusColor
                            )
                            Text(
                                text = "${m.present}/${m.conducted}",
                                style = AttendlyTheme.typography.labelSm,
                                color = colors.onSurfaceSecondary
                            )
                        }
                    }
                }
            }
        }

        // Offline Export Card
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                AttendlyCard(cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FileDownload,
                                contentDescription = null,
                                tint = colors.primary
                            )
                            Text(
                                text = "Offline Attendance Export",
                                style = AttendlyTheme.typography.titleLg,
                                color = colors.onSurface
                            )
                        }
                        Text(
                            text = "Generate complete attendance summaries and class logs directly on your phone—works offline.",
                            style = AttendlyTheme.typography.bodyMd,
                            color = colors.onSurfaceSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onExportPdf,
                                shape = RoundedCornerShape(9999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF", style = AttendlyTheme.typography.labelLg)
                            }
                            OutlinedButton(
                                onClick = onExportXlsx,
                                shape = RoundedCornerShape(9999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Excel .xlsx", style = AttendlyTheme.typography.labelLg)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimulatorStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceSecondary
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = AttendlyTheme.typography.labelSm,
                color = colors.onSurfaceSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDecrement,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("-")
                }
                Text(
                    text = value.toString(),
                    style = AttendlyTheme.typography.titleMd,
                    color = colors.onSurface
                )
                OutlinedButton(
                    onClick = onIncrement,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("+")
                }
            }
        }
    }
}
