package com.attendly.app.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.attendly.app.domain.model.RiskTier
import com.attendly.app.domain.model.SaturdayRoutineMode
import com.attendly.app.domain.model.ThemeMode
import com.attendly.app.ui.theme.AttendlyTheme

enum class AttendlyTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TIMETABLE("timetable", "Timetable", Icons.Rounded.CalendarViewWeek, Icons.Outlined.CalendarViewWeek),
    CALENDAR("calendar", "Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    INSIGHTS("insights", "Insights", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun AttendlyCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = AttendlyTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = colors.surface,
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        border = if (colors.isDark) BorderStroke(1.dp, colors.outlineVariant) else null
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun StatusPillBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(9999.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = AttendlyTheme.typography.labelSm,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ActionPillButton(
    text: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 44.dp
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .clip(RoundedCornerShape(9999.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(9999.dp),
        color = containerColor
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = AttendlyTheme.typography.labelMd,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AttendlyTopHeader(
    subtitle: String?,
    title: String,
    alertsOn: Boolean,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onAlertsClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBackClick != null) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onBackClick),
                    shape = CircleShape,
                    color = colors.surface,
                    shadowElevation = if (colors.isDark) 0.dp else 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = AttendlyTheme.typography.labelMd,
                        color = colors.onSurfaceSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = title,
                    style = AttendlyTheme.typography.headlineMd,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBackClick == null) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9999.dp))
                        .then(if (onAlertsClick != null) Modifier.clickable(onClick = onAlertsClick) else Modifier),
                    shape = RoundedCornerShape(9999.dp),
                    color = colors.surface,
                    shadowElevation = if (colors.isDark) 0.dp else 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (alertsOn) colors.successGreen else colors.warningOrange)
                        )
                        Text(
                            text = if (alertsOn) "Alerts On" else "Alerts Off",
                            style = AttendlyTheme.typography.labelSm,
                            color = colors.onSurface
                        )
                    }
                }
            }

            ThemeTogglePill(
                themeMode = themeMode,
                onClick = onToggleTheme
            )
        }
    }
}

@Composable
fun ThemeTogglePill(
    themeMode: ThemeMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    val icon = when (themeMode) {
        ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
    }
    Surface(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(9999.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Theme mode: ${themeMode.label}. Tap to switch."
            },
        shape = RoundedCornerShape(9999.dp),
        color = colors.surface,
        shadowElevation = if (colors.isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = themeMode.label,
                style = AttendlyTheme.typography.labelSm,
                color = colors.onSurface
            )
        }
    }
}

@Composable
fun AnimatedAttendanceRing(
    percentage: Double?,
    riskTier: RiskTier,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp
) {
    val colors = AttendlyTheme.colors
    val targetFraction = ((percentage ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(
            durationMillis = 350,
            easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
        ),
        label = "ring_progress"
    )

    val ringColor = when (riskTier) {
        RiskTier.SAFE -> colors.successGreen
        RiskTier.WARNING -> colors.warningOrange
        RiskTier.CRITICAL -> colors.dangerRed
        RiskTier.NO_DATA -> colors.accentBlue
    }
    val iconColor = when (riskTier) {
        RiskTier.SAFE -> colors.success
        RiskTier.WARNING -> colors.warning
        RiskTier.CRITICAL -> colors.danger
        RiskTier.NO_DATA -> colors.primary
    }
    val trackColor = colors.outlineVariant

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = 8.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedFraction > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.School,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun SaturdayRoutineSelectorRow(
    selectedMode: SaturdayRoutineMode,
    onSelectMode: (SaturdayRoutineMode) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = AttendlyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceSecondary)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (mode in SaturdayRoutineMode.entries) {
            val selected = mode == selectedMode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = if (compact) 32.dp else 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.primary else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelectMode(mode) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.shortLabel,
                    style = AttendlyTheme.typography.labelSm,
                    color = if (selected) colors.onPrimary else colors.onSurfaceSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AttendlyBottomBar(
    currentTab: AttendlyTab,
    onSelectTab: (AttendlyTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AttendlyTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (tab in AttendlyTab.entries) {
                val selected = tab == currentTab
                val tint = if (selected) colors.primary else colors.onSurfaceSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { onSelectTab(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = tab.label,
                        style = AttendlyTheme.typography.labelSm,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
