package com.attendly.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AttendlyColors(
    val isDark: Boolean,
    val accentBlue: Color = Color(0xFF007AFF),
    val successGreen: Color = Color(0xFF34C759),
    val warningOrange: Color = Color(0xFFFF9500),
    val dangerRed: Color = Color(0xFFFF3B30),
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceSecondary: Color,
    val onSurfaceSecondary: Color,
    val outline: Color,
    val outlineVariant: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color
)

val LightAttendlyColors = AttendlyColors(
    isDark = false,
    primary = Color(0xFF0058BC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF003B82),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceSecondary = Color(0xFFF2F2F7),
    onSurfaceSecondary = Color(0xFF636366),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE5E5EA),
    success = Color(0xFF147A32),
    successContainer = Color(0xFFEAF9EE),
    onSuccessContainer = Color(0xFF146C2E),
    warning = Color(0xFFB25E00),
    warningContainer = Color(0xFFFFF4E5),
    onWarningContainer = Color(0xFF8A4700),
    danger = Color(0xFFD70015),
    dangerContainer = Color(0xFFFFEBEA),
    onDangerContainer = Color(0xFFA50011)
)

val DarkAttendlyColors = AttendlyColors(
    isDark = true,
    primary = Color(0xFF0A84FF),
    onPrimary = Color(0xFF001A41),
    primaryContainer = Color(0xFF003B82),
    onPrimaryContainer = Color(0xFFD8E2FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFF2C2C2E),
    onSurfaceSecondary = Color(0xFFAEAEB2),
    outline = Color(0xFF38383A),
    outlineVariant = Color(0xFF2C2C2E),
    success = Color(0xFF30D158),
    successContainer = Color(0xFF0F381B),
    onSuccessContainer = Color(0xFF7EEB99),
    warning = Color(0xFFFF9F0A),
    warningContainer = Color(0xFF3D2600),
    onWarningContainer = Color(0xFFFFC766),
    danger = Color(0xFFFF453A),
    dangerContainer = Color(0xFF420E0B),
    onDangerContainer = Color(0xFFFF9B95)
)

val LocalAttendlyColors = staticCompositionLocalOf { LightAttendlyColors }
