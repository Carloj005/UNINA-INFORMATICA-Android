package it.unina.informatica.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import it.unina.informatica.app.MainActivity
import it.unina.informatica.app.UninaApp
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.theme.CoursePalette
import kotlinx.coroutines.flow.first

class TodayScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayScheduleGlanceWidget()
}

class TodayScheduleGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? UninaApp
        val repo = app?.container?.repository
        val todayNum = ContentHelpers.todayDayNumber()
        val dayName = ContentHelpers.dayOfWeekItalian(todayNum)
        var headerSub = "Orario di oggi"
        var dietiBadge = "DIETI"
        var dietiBadgeColor = Color(0xFFCBD5E1)
        var lines = listOf("Apri l'app per sincronizzare l'orario")

        if (repo != null) {
            val profile = runCatching { repo.prefs.getProfile() }.getOrNull()
            val sched = runCatching { repo.schedulePayloadFlow.first() }.getOrNull()
            val status = runCatching { repo.dietiStatusFlow.first() }.getOrNull()
            if (status != null) {
                dietiBadge = "DIETI: ${status.label}"
                dietiBadgeColor = when (status.status.lowercase()) {
                    "online" -> Color(0xFF86EFAC)
                    "degraded" -> Color(0xFFFCD34D)
                    "maintenance" -> Color(0xFFC4B5FD)
                    "down" -> Color(0xFFFCA5A5)
                    else -> Color(0xFFCBD5E1)
                }
            }
            if (profile != null && sched != null) {
                headerSub = "$dayName • ${profile.year}° Anno ${profile.channel}"
                val userSched = sched.entries.filter {
                    it.year == profile.year && it.channel.equals(profile.channel, true)
                }
                val today = userSched
                    .filter { it.dayOfWeek == todayNum }
                    .sortedBy { ContentHelpers.parseClockMinutes(it.startTime) }
                fun formatLessonLine(startTime: String, course: String, roomId: String): String {
                    val roomSuffix = roomId.trim().takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    return "$startTime ${CoursePalette.shortName(course)}$roomSuffix"
                }
                lines = if (today.isNotEmpty()) {
                    today.take(3).map { formatLessonLine(it.startTime, it.course, it.roomId) }
                } else {
                    var nextDayInfo: Pair<String, List<String>>? = null
                    for (offset in 1..7) {
                        val candDay = ((todayNum - 1 + offset) % 7) + 1
                        val candLessons = userSched
                            .filter { it.dayOfWeek == candDay }
                            .sortedBy { ContentHelpers.parseClockMinutes(it.startTime) }
                        if (candLessons.isNotEmpty()) {
                            val label = if (offset == 1) "Domani" else ContentHelpers.dayOfWeekItalian(candDay)
                            val firstLines = candLessons.take(2).map {
                                formatLessonLine(it.startTime, it.course, it.roomId)
                            }
                            nextDayInfo = label to firstLines
                            break
                        }
                    }
                    if (nextDayInfo != null) {
                        listOf("Nessuna lezione oggi — prossima (${nextDayInfo.first}):") + nextDayInfo.second
                    } else {
                        listOf("Nessuna lezione oggi — buono studio!")
                    }
                }
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = UninaApp.ACTION_SHORTCUT
            putExtra(UninaApp.EXTRA_DESTINATION, "schedule")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp)
                        .background(ColorProvider(Color(0xFF111B2E)))
                        .clickable(actionStartActivity(openIntent))
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = headerSub,
                            style = TextStyle(color = ColorProvider(Color(0xFF60A5FA)), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.defaultWeight())
                        Text(
                            text = dietiBadge,
                            style = TextStyle(color = ColorProvider(dietiBadgeColor), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    lines.forEach { line ->
                        Text(
                            text = "• $line",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(2.dp))
                    }
                }
            }
        }
    }
}
