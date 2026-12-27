package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.local.ReadingProgressEntity
import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CatalogPayload
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.ScheduleEntryDto
import it.unina.informatica.app.data.model.SchedulePayload
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.RecentUpdateTarget
import it.unina.informatica.app.ui.ApkDownloadState
import it.unina.informatica.app.ui.components.ExamUpcomingRow
import it.unina.informatica.app.ui.components.HeroLessonBlock
import it.unina.informatica.app.ui.components.TimelineBreakRow
import it.unina.informatica.app.ui.components.TimelineLessonRow
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSectionHeader
import it.unina.informatica.app.ui.components.UninaTextLink
import it.unina.informatica.app.ui.components.UninaTopBar
import it.unina.informatica.app.ui.components.categoryDisplayIt
import it.unina.informatica.app.ui.components.cleanDisplayFileName
import it.unina.informatica.app.ui.components.formatDurationItalian
import it.unina.informatica.app.ui.components.monthFullIt
import it.unina.informatica.app.ui.components.monthShortIt
import it.unina.informatica.app.ui.components.parseClockMinutes
import it.unina.informatica.app.ui.components.statusColorFor
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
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
    onRemoveReadingProgress: (String) -> Unit = {},
    onClearReadingProgress: () -> Unit = {},
    onOpenAgendaExams: () -> Unit,
    onOpenAgendaSchedule: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenArchiveFiltered: (ArchiveFilterRequest) -> Unit,
    onOpenRoomOnMap: (String) -> Unit,
    onOpenStatus: () -> Unit,
    onInstallUpdate: () -> Unit,
    onPreviewUpdateChangelog: () -> Unit,
    onOpenBetaFeedback: () -> Unit,
) {
    val isCompactWidth = LocalConfiguration.current.screenWidthDp < 380
    var todayDate by remember { mutableStateOf(LocalDate.now()) }
    val todayNum = remember(todayDate) { ContentHelpers.todayDayNumber(todayDate) }
    val todayHeadline = remember(todayDate, todayNum, isCompactWidth) {
        val monthLabel = if (isCompactWidth) monthShortIt(todayDate.monthValue) else monthFullIt(todayDate.monthValue)
        "${ContentHelpers.dayOfWeekItalian(todayNum)} ${todayDate.dayOfMonth} $monthLabel"
    }

    // Orologio reattivo ogni 30 secondi per progress bar, countdown lezione e cambio data a mezzanotte
    var nowMinutes by remember {
        mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute })
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            val currentDay = LocalDate.now()
            if (currentDay != todayDate) {
                todayDate = currentDay
            }
            val t = LocalTime.now()
            nowMinutes = t.hour * 60 + t.minute
        }
    }

    val userSchedule = remember(schedule, profile.year, profile.channel) {
        schedule.entries.filter {
            it.year == profile.year && it.channel.equals(profile.channel, ignoreCase = true)
        }
    }
    val todayLessons = remember(userSchedule, todayNum) {
        userSchedule
            .filter { it.dayOfWeek == todayNum }
            .sortedBy { parseClockMinutes(it.startTime) }
    }

    // Indice della lezione corrente o prossima di oggi (-1 se oggi non c'è più nulla)
    val activeIdx = remember(todayLessons, nowMinutes) {
        todayLessons.indexOfFirst { nowMinutes < parseClockMinutes(it.endTime) }
    }

    // Prossima lezione del primo giorno feriale utile se oggi è libero o già terminato
    val nextDayFallback: Pair<String, ScheduleEntryDto>? = remember(userSchedule, todayNum) {
        for (offset in 1..7) {
            val candDay = ((todayNum - 1 + offset) % 7) + 1
            val first = userSchedule
                .filter { it.dayOfWeek == candDay }
                .minByOrNull { parseClockMinutes(it.startTime) }
            if (first != null) {
                val label = if (offset == 1) "Domani, la prima lezione" else "${ContentHelpers.dayOfWeekItalian(candDay)}, la prima lezione"
                return@remember label to first
            }
        }
        null
    }

    val nextExams = remember(calendar, profile.year, profile.channel, profile.pinnedCourses, profile.savedExamIds, todayDate) {
        ContentHelpers.selectUpcomingExamsForStudent(
            entries = calendar.entries,
            year = profile.year,
            channel = profile.channel,
            pinnedCourses = profile.pinnedCourses,
            savedExamIds = profile.savedExamIds,
            today = todayDate,
            includeYearFallbackWhenPinnedEmpty = true,
        ).take(4)
    }

    val filesByPath = remember(allFiles) { allFiles.associateBy { it.urlPath } }
    val continueReading = remember(readingProgress, filesByPath) {
        readingProgress.mapNotNull { rp -> filesByPath[rp.urlPath]?.let { rp to it } }.take(3)
    }

    val hasUpdate = BuildConfig.ENABLE_SELF_UPDATE && ContentHelpers.hasNewerRelease(appRelease, BuildConfig.VERSION_CODE)
    val dietiDotColor = statusColorFor(dietiStatus.status)
    val dietiShortLabel = when (dietiStatus.status.lowercase()) {
        "online" -> "DIETI online"
        "degraded" -> "DIETI lento"
        "maintenance" -> "DIETI manutenzione"
        "down" -> "DIETI offline"
        else -> "Stato DIETI"
    }

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
        ) {
        // Barra superiore con data odierna + icona Segnala bug + Aggiorna
        item {
            UninaTopBar(
                title = todayHeadline,
                actions = {
                    IconButton(onClick = onOpenBetaFeedback, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.BugReport,
                            contentDescription = "Segnala un bug",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !isSyncing, modifier = Modifier.size(48.dp)) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Aggiorna",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${profile.year}° anno, ${profile.channel}",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenStatus)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dietiDotColor),
                    )
                    Text(
                        text = dietiShortLabel,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Banner aggiornamento APK (solo quando disponibile una versione più recente)
        if (hasUpdate) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(LocalDesignColors.current.tile)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Nuova versione ${appRelease.tagName}",
                            fontFamily = ArchivoFonts.displayWide,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        )
                    }
                    if (apkDownload.downloading) {
                        LinearProgressIndicator(
                            progress = { apkDownload.progressPct / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Scaricamento ${apkDownload.progressPct}%...",
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        UninaTextLink(
                            text = "Cosa c'è di nuovo",
                            onClick = onPreviewUpdateChangelog,
                        )
                        UninaPillButton(
                            text = "Aggiorna ora",
                            primary = true,
                            onClick = onInstallUpdate,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    apkDownload.error?.let {
                        Text(it, color = LocalDesignColors.current.err, fontSize = 13.5.sp)
                    }
                }
            }
        }

        // Timeline live lezioni di oggi
        if (todayLessons.isNotEmpty() && activeIdx >= 0) {
            itemsIndexed(todayLessons, key = { idx, l -> "tl_${idx}_${l.course}_${l.startTime}" }) { idx, lesson ->
                val startMin = parseClockMinutes(lesson.startTime)
                val endMin = parseClockMinutes(lesson.endTime)
                val isFinished = nowMinutes >= endMin
                val isActiveHero = idx == activeIdx
                val nextLesson = todayLessons.getOrNull(idx + 1)
                val gapToNext = if (nextLesson != null) parseClockMinutes(nextLesson.startTime) - endMin else 0
                val showBreak = gapToNext >= 45 && !isFinished

                if (isActiveHero) {
                    val inProgress = nowMinutes in startMin until endMin
                    val statusLabel = if (inProgress) {
                        "Adesso, ancora ${formatDurationItalian(endMin - nowMinutes)}"
                    } else {
                        "Comincia tra ${formatDurationItalian(startMin - nowMinutes)}"
                    }
                    val progress = if (inProgress && endMin > startMin) {
                        (nowMinutes - startMin).toFloat() / (endMin - startMin).toFloat()
                    } else null

                    HeroLessonBlock(
                        courseName = lesson.course,
                        prof = lesson.professor,
                        roomCode = lesson.roomId,
                        campus = lesson.campus,
                        statusLabel = statusLabel,
                        timeRange = "${lesson.startTime}–${lesson.endTime}",
                        progressFraction = progress,
                        onOpenCourse = { onOpenCourse(lesson.course) },
                        onOpenMap = { onOpenRoomOnMap(lesson.roomId) },
                        modifier = Modifier.padding(top = if (idx == 0) 0.dp else 10.dp, bottom = 14.dp),
                    )
                } else {
                    val prevIsHero = idx - 1 == activeIdx
                    val prevGap = if (idx > 0) startMin - parseClockMinutes(todayLessons[idx - 1].endTime) else 0
                    val nextIsHero = idx + 1 == activeIdx
                    TimelineLessonRow(
                        startTime = lesson.startTime,
                        courseName = lesson.course,
                        subtitle = lesson.professor,
                        roomCode = lesson.roomId,
                        isFinished = isFinished,
                        showTopRail = idx > 0 && !(prevIsHero && prevGap < 45),
                        showBottomRail = idx < todayLessons.lastIndex && !nextIsHero && !isFinished,
                        onClick = { onOpenCourse(lesson.course) },
                        onRoomClick = if (lesson.roomId.isNotBlank()) {
                            { onOpenRoomOnMap(lesson.roomId) }
                        } else {
                            null
                        },
                    )
                }

                if (showBreak) {
                    TimelineBreakRow(gapMinutes = gapToNext)
                }
            }
        } else {
            // Mostra eventuali lezioni già terminate oggi (se erano tutte nel passato) + prossima lezione utile
            if (todayLessons.isNotEmpty()) {
                itemsIndexed(todayLessons, key = { idx, l -> "fin_${idx}_${l.course}_${l.startTime}" }) { idx, lesson ->
                    TimelineLessonRow(
                        startTime = lesson.startTime,
                        courseName = lesson.course,
                        subtitle = lesson.professor,
                        roomCode = lesson.roomId,
                        isFinished = true,
                        showTopRail = idx > 0,
                        showBottomRail = idx < todayLessons.lastIndex,
                        onClick = { onOpenCourse(lesson.course) },
                        onRoomClick = if (lesson.roomId.isNotBlank()) {
                            { onOpenRoomOnMap(lesson.roomId) }
                        } else {
                            null
                        },
                    )
                }
            }
            nextDayFallback?.let { (label, nextLesson) ->
                item {
                    HeroLessonBlock(
                        courseName = nextLesson.course,
                        prof = nextLesson.professor,
                        roomCode = nextLesson.roomId,
                        campus = nextLesson.campus,
                        statusLabel = label,
                        timeRange = "${nextLesson.startTime}–${nextLesson.endTime}",
                        progressFraction = null,
                        onOpenCourse = { onOpenCourse(nextLesson.course) },
                        onOpenMap = { onOpenRoomOnMap(nextLesson.roomId) },
                        modifier = Modifier.padding(top = if (todayLessons.isNotEmpty()) 12.dp else 0.dp, bottom = 10.dp),
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            UninaTextLink(
                text = "Orario della settimana",
                onClick = onOpenAgendaSchedule,
            )
        }

        // Prossimi appelli
        item {
            Spacer(Modifier.height(22.dp))
            UninaSectionHeader(
                title = "Prossimi appelli",
                trailing = {
                    UninaTextLink(
                        text = "Tutti",
                        trailingIcon = null,
                        onClick = onOpenAgendaExams,
                    )
                },
            )
        }

        if (nextExams.isEmpty()) {
            item {
                Text(
                    text = "Nessun appello imminente per il canale ${profile.channel}. Tocca Tutti per vedere il calendario completo.",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        } else {
            itemsIndexed(nextExams, key = { idx, (e, d, _) -> "${e.id}_${d.iso}_$idx" }) { idx, (entry, date, days) ->
                ExamUpcomingRow(
                    isoDate = date.iso,
                    courseName = entry.course,
                    prof = entry.prof,
                    daysUntil = days,
                    showTopDivider = idx > 0,
                    onClick = {
                        val target = entry.repoCourse.ifBlank { entry.course }
                        if (target.isNotBlank()) onOpenCourse(target) else onOpenAgendaExams()
                    },
                )
            }
        }

        // Materiali recenti (da catalog.recentUpdates)
        val recentItems = catalog.recentUpdates.take(5)
        if (recentItems.isNotEmpty()) {
            item {
                Spacer(Modifier.height(26.dp))
                UninaSectionHeader(
                    title = "Materiali recenti",
                    trailing = {
                        UninaTextLink(
                            text = "Archivio",
                            trailingIcon = null,
                            onClick = onOpenArchive,
                        )
                    },
                )
            }
            itemsIndexed(recentItems, key = { idx, u -> "rec_${idx}_${u.course}_${u.label}_${u.date}" }) { idx, u ->
                val isNew = u.action.equals("Nuovo", ignoreCase = true)
                val ext = LocalDesignColors.current
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (idx > 0) UninaDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (val target = ContentHelpers.resolveRecentUpdateMatch(u, allFiles)) {
                                    is RecentUpdateTarget.SingleFile -> onOpenFile(target.file, null)
                                    is RecentUpdateTarget.FolderFilter -> onOpenArchiveFiltered(
                                        ArchiveFilterRequest(
                                            cat = target.cat.ifBlank { "Tutti" },
                                            course = target.course,
                                            subpath = target.subpath,
                                        )
                                    )
                                    is RecentUpdateTarget.CourseFallback -> onOpenCourse(target.course)
                                }
                            }
                            .padding(vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = cleanDisplayFileName(u.label),
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subLine = listOfNotNull(
                                u.course.takeIf { it.isNotBlank() }?.let { CoursePalette.shortName(it) },
                                ContentHelpers.cleanProfName(u.prof).takeIf { it.isNotBlank() },
                                u.date.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            if (subLine.isNotBlank()) {
                                Text(
                                    text = subLine,
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (u.action.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (isNew) MaterialTheme.colorScheme.primaryContainer else ext.tile)
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = u.action,
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isNew) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (u.cat.isNotBlank()) {
                                Text(
                                    text = categoryDisplayIt(u.cat),
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Continua a leggere
        if (continueReading.isNotEmpty()) {
            item {
                Spacer(Modifier.height(26.dp))
                UninaSectionHeader(
                    title = "Continua a leggere",
                    trailing = if (continueReading.size > 1) {
                        {
                            UninaTextLink(
                                text = "Pulisci",
                                trailingIcon = null,
                                onClick = onClearReadingProgress,
                            )
                        }
                    } else null,
                )
            }
            itemsIndexed(continueReading, key = { _, (rp, _) -> rp.urlPath }) { idx, (rp, file) ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (idx > 0) UninaDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFile(file, rp.lastPage) }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = file.course.ifBlank { cleanDisplayFileName(file.name) },
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${cleanDisplayFileName(file.name)}, pagina ${rp.lastPage + 1}",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onRemoveReadingProgress(rp.urlPath) },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Rimuovi da Continua a leggere",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    }
}
