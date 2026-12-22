package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.local.ReadingProgressEntity
import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CatalogPayload
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.SchedulePayload
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.ApkDownloadState
import it.unina.informatica.app.ui.components.BetaBadge
import it.unina.informatica.app.ui.components.EmptyStateCard
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.SectionHeader
import it.unina.informatica.app.ui.components.StatusPill
import it.unina.informatica.app.ui.components.TimeSlotBadge
import it.unina.informatica.app.ui.components.cardBorderStroke

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    catalog: CatalogPayload,
    allFiles: List<CatalogFile>,
    calendar: CalendarPayload,
    schedule: SchedulePayload,
    dietiStatus: DietiStatusPayload,
    readingProgress: List<ReadingProgressEntity>,
    appRelease: AppReleasePayload,
    apkDownload: ApkDownloadState,
    isSyncing: Boolean,
    onRefresh: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenFile: (CatalogFile, Int?) -> Unit,
    onOpenAgenda: () -> Unit,
    onOpenStatus: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenBetaFeedback: () -> Unit,
    onDismissBetaBanner: () -> Unit,
) {
    val todayNum = remember { ContentHelpers.todayDayNumber() }
    val todayLessons = remember(schedule, profile.year, profile.channel, todayNum) {
        schedule.entries
            .filter { it.year == profile.year && it.channel.equals(profile.channel, ignoreCase = true) && it.dayOfWeek == todayNum }
            .sortedBy { it.startTime }
    }

    val nextExams = remember(calendar, profile.year, profile.channel, profile.pinnedCourses, profile.savedExamIds) {
        val yearGroup = when (profile.year) {
            1 -> "Primo Anno"
            2 -> "Secondo Anno"
            else -> "Terzo Anno"
        }
        calendar.entries
            .filter { entry ->
                ContentHelpers.isRealExamEntry(entry) && (
                    entry.id in profile.savedExamIds ||
                        (entry.repoCourse in profile.pinnedCourses && ContentHelpers.matchesChannel(entry.channel, profile.channel)) ||
                        (profile.pinnedCourses.isEmpty() && entry.yearGroup == yearGroup && ContentHelpers.matchesChannel(entry.channel, profile.channel))
                    )
            }
            .flatMap { entry ->
                entry.dates.mapNotNull { d ->
                    val days = ContentHelpers.daysUntilIsoDate(d.iso) ?: return@mapNotNull null
                    if (days < 0) null else Triple(entry, d, days)
                }
            }
            .sortedBy { it.third }
            .distinctBy { (entry, d, _) -> "${entry.repoCourse.ifBlank { entry.course }.lowercase()}|${d.iso}" }
            .take(5)
    }

    val filesByPath = remember(allFiles) { allFiles.associateBy { it.urlPath } }
    val continueReading = remember(readingProgress, filesByPath) {
        readingProgress.mapNotNull { rp -> filesByPath[rp.urlPath]?.let { rp to it } }.take(4)
    }

    val hasUpdate = ContentHelpers.hasNewerRelease(appRelease, BuildConfig.VERSION_CODE)
    val fileCountDisplay = allFiles.size.takeIf { it > 0 }
        ?: catalog.filesCompact.rows.size.takeIf { it > 0 }
        ?: catalog.stats.totalFiles

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header pulito a 2 righe: mai troncato su schermi 360dp
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "UNINA Informatica",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (BuildConfig.IS_BETA) BetaBadge()
                    }
                    IconButton(onClick = onRefresh, enabled = !isSyncing) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Aggiorna")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${profile.year}° Anno • ${profile.channel} • $fileCountDisplay file",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        status = dietiStatus.status,
                        label = "DIETI: ${dietiStatus.label}",
                        onClick = onOpenStatus,
                    )
                }
            }
        }

        // Banner programma Beta tester (chiudibile)
        if (BuildConfig.IS_BETA && !profile.betaBannerDismissed) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                "Versione Beta (v${BuildConfig.VERSION_NAME})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            "Stai provando l'anteprima per studenti tester. Se noti errori grafici, crash o hai idee, inviaci una segnalazione!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(onClick = onOpenBetaFeedback) {
                                Text("Segnala bug / Feedback")
                            }
                            TextButton(onClick = onDismissBetaBanner) {
                                Text("Nascondi")
                            }
                        }
                    }
                }
            }
        }

        // Banner aggiornamento APK in-app
        if (hasUpdate) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Nuova versione ${appRelease.versionName} disponibile!",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        if (apkDownload.downloading) {
                            LinearProgressIndicator(
                                progress = { apkDownload.progressPct / 100f },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("Download APK: ${apkDownload.progressPct}%", style = MaterialTheme.typography.labelSmall)
                        } else {
                            apkDownload.error?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Button(onClick = onInstallUpdate) {
                                Text("Scarica e aggiorna (${ContentHelpers.formatBytes(appRelease.apkSize)})")
                            }
                        }
                    }
                }
            }
        }

        // Lezioni di oggi
        item {
            SectionHeader(
                title = "Lezioni di oggi (${ContentHelpers.dayOfWeekItalian(todayNum)})",
                subtitle = "${profile.year}° Anno • Canale ${profile.channel}",
                trailing = { TextButton(onClick = onOpenAgenda) { Text("Orario") } },
            )
            Spacer(Modifier.height(8.dp))
            if (todayLessons.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Schedule,
                    title = "Nessuna lezione in programma oggi",
                    subtitle = "Ottimo momento per ripassare slide offline o aprire il timer Pomodoro.",
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todayLessons.forEach { lesson ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCourse(lesson.course) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = cardBorderStroke(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TimeSlotBadge(startTime = lesson.startTime, endTime = lesson.endTime)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lesson.course, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${lesson.professor} • Aula ${lesson.roomId} (${lesson.campus})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Continua a leggere
        if (continueReading.isNotEmpty()) {
            item {
                SectionHeader(title = "Continua a leggere", subtitle = "Riprendi esattamente dall'ultima pagina")
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(continueReading, key = { it.first.urlPath }) { (rp, file) ->
                        Card(
                            modifier = Modifier
                                .width(230.dp)
                                .clickable { onOpenFile(file, rp.lastPage) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = cardBorderStroke(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoStories, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        rp.course,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(rp.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val pct = if (rp.totalPages > 0) (rp.lastPage + 1).toFloat() / rp.totalPages else 0f
                                LinearProgressIndicator(progress = { pct.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                Text(
                                    "Pag. ${rp.lastPage + 1} di ${rp.totalPages.coerceAtLeast(1)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Prossimi appelli d'esame
        item {
            SectionHeader(
                title = "Prossimi appelli",
                subtitle = if (profile.savedExamIds.isNotEmpty()) "Appelli salvati & tuoi corsi" else "Filtrati per il tuo canale",
                trailing = { TextButton(onClick = onOpenAgenda) { Text("Tutti") } },
            )
            Spacer(Modifier.height(8.dp))
            if (nextExams.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Nessun appello imminente",
                    subtitle = "Salva i tuoi appelli nella scheda Agenda per ricevere promemoria automatici.",
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    nextExams.forEach { (entry, date, days) ->
                        val countdown = when (days) {
                            0L -> "OGGI"
                            1L -> "Domani"
                            else -> "Tra $days giorni"
                        }
                        val chanSuffix = if (entry.channel.isNotBlank()) " (${entry.channel})" else ""
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAgenda() },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = cardBorderStroke(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.course, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${date.display} • ${entry.prof}$chanSuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                InfoBadge(
                                    text = countdown,
                                    containerColor = if (days <= 7) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = if (days <= 7) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Ultimi materiali aggiunti
        if (catalog.recentUpdates.isNotEmpty()) {
            item {
                SectionHeader(title = "Ultimi materiali caricati", subtitle = "Aggiornati dal repository UNINA-INFORMATICA")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    catalog.recentUpdates.take(6).forEach { u ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCourse(u.course) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = cardBorderStroke(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.NewReleases, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${u.course} • ${u.prof} • ${u.date}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                InfoBadge(text = u.cat)
                            }
                        }
                    }
                }
            }
        }
    }
}
