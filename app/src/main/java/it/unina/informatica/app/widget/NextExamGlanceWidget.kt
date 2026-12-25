package it.unina.informatica.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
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

class NextExamWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextExamGlanceWidget()
}

class NextExamGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? UninaApp
        val repo = app?.container?.repository
        var nextTitle = "Nessun appello salvato"
        var nextSubtitle = "Apri Agenda per selezionare i tuoi esami"
        var countdownBadge = "DIETI"
        var pinnedLine = ""

        if (repo != null) {
            val profile = runCatching { repo.prefs.getProfile() }.getOrNull()
            val calendar = runCatching { repo.calendarPayloadFlow.first() }.getOrNull()
            if (profile != null) {
                pinnedLine = profile.pinnedCourses
                    .take(3)
                    .joinToString(" • ") { CoursePalette.shortName(it) }
                val upcoming = calendar?.entries?.let { entries ->
                    ContentHelpers.selectUpcomingExamsForStudent(
                        entries = entries,
                        year = profile.year,
                        channel = profile.channel,
                        pinnedCourses = profile.pinnedCourses,
                        savedExamIds = profile.savedExamIds,
                        includeYearFallbackWhenPinnedEmpty = false,
                    ).firstOrNull()
                }

                if (upcoming != null) {
                    nextTitle = upcoming.first.course
                    nextSubtitle = listOfNotNull(
                        upcoming.second.display.takeIf { it.isNotBlank() },
                        upcoming.first.prof.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")
                    countdownBadge = when (upcoming.third) {
                        0L -> "OGGI"
                        1L -> "DOMANI"
                        else -> "-${upcoming.third}g"
                    }
                    if (pinnedLine.isBlank()) {
                        pinnedLine = "${profile.year}° Anno ${profile.channel} • Tocca per aprire"
                    }
                }
            }
        }

        val openAgendaIntent = Intent(context, MainActivity::class.java).apply {
            action = UninaApp.ACTION_SHORTCUT
            putExtra(UninaApp.EXTRA_DESTINATION, "agenda")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            GlanceTheme {
                WidgetCardContent(
                    badge = countdownBadge,
                    title = nextTitle,
                    subtitle = nextSubtitle,
                    footer = pinnedLine.ifBlank { "UNINA Informatica • Tocca per aprire" },
                    onClickIntent = openAgendaIntent,
                )
            }
        }
    }
}

@Composable
private fun WidgetCardContent(
    badge: String,
    title: String,
    subtitle: String,
    footer: String,
    onClickIntent: Intent,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(ColorProvider(Color(0xFF0F2C59)))
            .clickable(actionStartActivity(onClickIntent))
            .padding(14.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PROSSIMO ESAME",
                style = TextStyle(color = ColorProvider(Color(0xFF93C5FD)), fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = badge,
                style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = title,
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 16.sp, fontWeight = FontWeight.Bold),
            maxLines = 2,
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = subtitle,
            style = TextStyle(color = ColorProvider(Color(0xFFCBD5E1)), fontSize = 12.sp),
            maxLines = 1,
        )
        Spacer(GlanceModifier.defaultWeight())
        Text(
            text = footer,
            style = TextStyle(color = ColorProvider(Color(0xFF93C5FD)), fontSize = 11.sp),
            maxLines = 1,
        )
    }
}
