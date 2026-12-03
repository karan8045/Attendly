package com.attendly.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.attendly.app.MainActivity
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.logic.ScheduleResolver
import com.attendly.app.domain.model.AttendanceMetrics
import com.attendly.app.domain.model.RiskTier
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import com.attendly.app.domain.repository.AttendanceRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class AttendlyWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun attendanceRepository(): AttendanceRepository
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val repo = entryPoint.attendanceRepository()
        val subjects = repo.getSubjectsSnapshot()
        val slots = repo.getTimetableSlotsSnapshot()
        val sessions = repo.getSessionsSnapshot()
        val holidays = repo.getHolidaysSnapshot()
        val overrides = repo.getSaturdayOverridesSnapshot()

        val overall = AttendanceCalculator.calculateMetrics(sessions)
        val today = LocalDate.now()
        val todayAgenda = ScheduleResolver.resolveDayAgenda(
            date = today,
            subjects = subjects,
            timetableSlots = slots,
            sessions = sessions,
            holidays = holidays,
            saturdayOverrides = overrides
        )
        val nextClass = todayAgenda.firstOrNull()

        provideContent {
            GlanceTheme {
                WidgetContent(
                    overall = overall,
                    todayCount = todayAgenda.size,
                    nextClassText = if (nextClass != null) {
                        val fmt = DateTimeFormatter.ofPattern("h:mm a")
                        "${nextClass.subject.name} · ${nextClass.startTime.format(fmt)}"
                    } else {
                        "No classes scheduled today"
                    }
                )
            }
        }
    }

    @Composable
    private fun WidgetContent(
        overall: AttendanceMetrics,
        todayCount: Int,
        nextClassText: String
    ) {
        val bg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1C1E))
        val textPrimary = ColorProvider(day = Color(0xFF1C1C1E), night = Color(0xFFFFFFFF))
        val textSecondary = ColorProvider(day = Color(0xFF636366), night = Color(0xFFAEAEB2))
        val accent = when (overall.riskTier) {
            RiskTier.SAFE -> ColorProvider(day = Color(0xFF147A32), night = Color(0xFF30D158))
            RiskTier.WARNING -> ColorProvider(day = Color(0xFFB25E00), night = Color(0xFFFF9F0A))
            RiskTier.CRITICAL -> ColorProvider(day = Color(0xFFD70015), night = Color(0xFFFF453A))
            RiskTier.NO_DATA -> ColorProvider(day = Color(0xFF0058BC), night = Color(0xFF0A84FF))
        }
        val pillBg = ColorProvider(day = Color(0xFFE5F1FF), night = Color(0xFF003B82))
        val pillText = ColorProvider(day = Color(0xFF003B82), night = Color(0xFFD8E2FF))

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bg)
                .cornerRadius(20.dp)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Attendly",
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "$todayCount today",
                    modifier = GlanceModifier
                        .background(pillBg)
                        .cornerRadius(12.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    style = TextStyle(
                        color = pillText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = AttendanceCalculator.formatPercentage(overall),
                    style = TextStyle(
                        color = accent,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "${overall.present}/${overall.conducted} conducted",
                    style = TextStyle(color = textSecondary, fontSize = 11.sp)
                )
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            Text(
                text = AttendanceCalculator.subjectShortGuidance(overall),
                style = TextStyle(color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(2.dp))

            Text(
                text = nextClassText,
                style = TextStyle(color = textSecondary, fontSize = 11.sp),
                maxLines = 1
            )
        }
    }
}

class AttendlyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AttendlyWidget()
}

object AttendlyWidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(AttendlyWidget::class.java)
            val widget = AttendlyWidget()
            ids.forEach { widget.update(context, it) }
        }
    }
}
