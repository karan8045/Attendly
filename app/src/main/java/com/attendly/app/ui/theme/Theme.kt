package com.attendly.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.attendly.app.domain.model.ThemeMode

object AttendlyTheme {
    val colors: AttendlyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAttendlyColors.current

    val typography: AttendlyTypeScale
        @Composable
        @ReadOnlyComposable
        get() = LocalAttendlyTypography.current
}

private val AttendlyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AttendlyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colors = if (isDark) DarkAttendlyColors else LightAttendlyColors
    val typeScale = AttendlyTypeScale()

    val materialColorScheme = if (isDark) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primaryContainer,
            onPrimaryContainer = colors.onPrimaryContainer,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.surfaceSecondary,
            onSurfaceVariant = colors.onSurfaceSecondary,
            outline = colors.outline,
            outlineVariant = colors.outlineVariant,
            error = colors.danger,
            errorContainer = colors.dangerContainer,
            onErrorContainer = colors.onDangerContainer
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primaryContainer,
            onPrimaryContainer = colors.onPrimaryContainer,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.surfaceSecondary,
            onSurfaceVariant = colors.onSurfaceSecondary,
            outline = colors.outline,
            outlineVariant = colors.outlineVariant,
            error = colors.danger,
            errorContainer = colors.dangerContainer,
            onErrorContainer = colors.onDangerContainer
        )
    }

    val materialTypography = Typography(
        displayLarge = typeScale.displayLg,
        headlineLarge = typeScale.headlineLg,
        headlineMedium = typeScale.headlineMd,
        titleLarge = typeScale.titleLg,
        titleMedium = typeScale.titleMd,
        bodyLarge = typeScale.bodyLg,
        bodyMedium = typeScale.bodyMd,
        labelLarge = typeScale.labelLg,
        labelMedium = typeScale.labelMd,
        labelSmall = typeScale.labelSm
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAttendlyColors provides colors,
        LocalAttendlyTypography provides typeScale
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = materialTypography,
            shapes = AttendlyShapes,
            content = content
        )
    }
}
