package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.SchedulePayload
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.components.ExamDateColumn
import it.unina.informatica.app.ui.components.PillSegmentedControl
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.TimelineBreakRow
import it.unina.informatica.app.ui.components.TimelineLessonRow
import it.unina.informatica.app.ui.components.UninaActionPill
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaSearchPill
import it.unina.informatica.app.ui.components.UninaTextLink
import it.unina.informatica.app.ui.components.UninaTopBar
import it.unina.informatica.app.ui.components.formatIsoDayMonthShort
import it.unina.informatica.app.ui.components.parseClockMinutes
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.LocalDesignColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgendaScreen(
    profile: UserProfile,
    calendar: CalendarPayload,
    schedule: SchedulePayload,
    initialTab: Int = 0,
    onToggleSaveExam: (String) -> Unit,
    onOpenRoomOnMap: (String) -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    var tabIdx by rememberSaveable { mutableIntStateOf(initialTab) }

    LaunchedEffect(initialTab) {
        tabIdx = initialTab
    }

    val userYearGroup = when (profile.year) {
        1 -> "Primo Anno"
        2 -> "Secondo Anno"
        else -> "Terzo Anno"
    }

    // Stato Esami
    var examQuery by rememberSaveable { mutableStateOf("") }
    var onlyMyChannel by rememberSaveable { mutableStateOf(true) }
    var onlySaved by rememberSaveable { mutableStateOf(false) }
    var selectedExamYear by rememberSaveable { mutableStateOf("Tutti") }

    // Stato Orario
    var selectedDay by rememberSaveable {
        mutableIntStateOf(ContentHelpers.todayDayNumber().coerceIn(1, 5))
    }

    val examYearOptions = listOf(
        "Tutti" to "Tutti gli anni",
        userYearGroup to "${profile.year}° anno",
        "Primo Anno" to "1° anno",
        "Secondo Anno" to "2° anno",
        "Terzo Anno" to "3° anno",
        "Esami a Scelta" to "A scelta",
    ).distinctBy { it.first }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Spacer(Modifier.height(8.dp))
        UninaTopBar(
            title = "Agenda",
            modifier = Modifier.padding(horizontal = 20.dp),
            actions = {
                val pdfLink = if (tabIdx == 0) calendar.pdfUrl.ifBlank { calendar.sourcePageUrl } else schedule.pdfUrl
                if (pdfLink.isNotBlank()) {
                    IconButton(
                        onClick = { SystemIntents.openCustomTab(context, pdfLink) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.PictureAsPdf,
                            contentDescription = "Apri il PDF ufficiale",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
        Spacer(Modifier.height(8.dp))

        PillSegmentedControl(
            options = listOf("Esami", "Orario"),
            selectedIndex = tabIdx,
            onSelect = { tabIdx = it },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(14.dp))

        if (tabIdx == 0) {
            UninaSearchPill(
                value = examQuery,
                onValueChange = { examQuery = it },
                placeholder = "Cerca esame o docente",
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    UninaFilterChip(
                        label = "Solo ${profile.channel}",
                        selected = onlyMyChannel,
                        leadingIcon = if (onlyMyChannel) Icons.Rounded.Check else null,
                        onClick = { onlyMyChannel = !onlyMyChannel },
                    )
                }
                item {
                    UninaFilterChip(
                        label = if (profile.savedExamIds.isNotEmpty()) "Salvati (${profile.savedExamIds.size})" else "Salvati",
                        selected = onlySaved,
                        leadingIcon = if (onlySaved) Icons.Rounded.Check else null,
                        onClick = { onlySaved = !onlySaved },
                    )
                }
                items(examYearOptions) { (yrKey, yrLbl) ->
                    val sel = selectedExamYear == yrKey
                    UninaFilterChip(
                        label = yrLbl,
                        selected = sel,
                        leadingIcon = if (sel && yrKey != "Tutti") Icons.Rounded.Check else null,
                        onClick = { selectedExamYear = yrKey },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            val filtered = remember(calendar, examQuery, onlyMyChannel, onlySaved, selectedExamYear, profile) {
                val q = examQuery.trim().lowercase()
                calendar.entries
                    .filter { e ->
                        if (!ContentHelpers.isRealExamEntry(e)) return@filter false
                        val okSaved = !onlySaved || e.id in profile.savedExamIds
                        val okYear = selectedExamYear == "Tutti" || e.yearGroup == selectedExamYear
                        val okChan = !onlyMyChannel || ContentHelpers.matchesChannel(e.channel, profile.channel)
                        val okQuery = q.isBlank() ||
                            e.course.lowercase().contains(q) ||
                            e.aliases.lowercase().contains(q) ||
                            e.prof.lowercase().contains(q) ||
                            e.channel.lowercase().contains(q)
                        okSaved && okYear && okChan && okQuery
                    }
                    .sortedBy { e ->
                        e.dates.mapNotNull { d ->
                            val days = ContentHelpers.daysUntilIsoDate(d.iso)
                            if (days != null && days >= 0) d.iso else null
                        }.minOrNull() ?: "9999-12-31"
                    }
            }

            if (filtered.isEmpty()) {
                UninaEmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Nessun appello trovato",
                    subtitle = "Prova a togliere un filtro o sincronizza dalla schermata Oggi.",
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                    itemsIndexed(filtered, key = { idx, e -> "${e.id}_$idx" }) { idx, entry ->
                        val isSaved = entry.id in profile.savedExamIds
                        val nextDate = entry.dates.firstOrNull { (ContentHelpers.daysUntilIsoDate(it.iso) ?: -1L) >= 0L }
                            ?: entry.dates.firstOrNull()
                        val daysToNext = nextDate?.let { ContentHelpers.daysUntilIsoDate(it.iso) }
                        val targetCourse = entry.repoCourse.ifBlank { entry.course }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (idx > 0) UninaDivider()
                            Column(modifier = Modifier.padding(vertical = 18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    ExamDateColumn(isoDate = nextDate?.iso.orEmpty())
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { if (targetCourse.isNotBlank()) onOpenCourse(targetCourse) },
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = entry.course,
                                            fontFamily = ArchivoFonts.body,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            lineHeight = 20.sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val countdownText = when {
                                            daysToNext == null -> null
                                            daysToNext == 0L -> "oggi"
                                            daysToNext == 1L -> "domani"
                                            daysToNext > 1L -> "tra $daysToNext giorni"
                                            else -> null
                                        }
                                        val subLine = listOfNotNull(
                                            entry.prof.takeIf { it.isNotBlank() },
                                            if (!onlyMyChannel && entry.channel.isNotBlank()) entry.channel else null,
                                            countdownText,
                                        ).joinToString(", ")
                                        if (subLine.isNotBlank()) {
                                            Text(
                                                text = subLine,
                                                fontFamily = ArchivoFonts.body,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleSaveExam(entry.id) },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = "Salva per il promemoria",
                                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                val displayDates = entry.dates
                                    .filter { (ContentHelpers.daysUntilIsoDate(it.iso) ?: -1L) >= 0L }
                                    .ifEmpty { entry.dates }
                                if (displayDates.isNotEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    FlowRow(
                                        modifier = Modifier.padding(start = 60.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        displayDates.forEach { d ->
                                            UninaActionPill(
                                                text = formatIsoDayMonthShort(d.iso),
                                                icon = Icons.Rounded.EventAvailable,
                                                onClick = { SystemIntents.exportExamToCalendar(context, entry, d) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Orario Lezioni (stile Michela: profilo + "Cambia", 5 card giorno 68dp, timeline colorata)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${profile.year}° anno, canale ${profile.channel}",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                UninaTextLink(
                    text = "Cambia",
                    trailingIcon = null,
                    onClick = onOpenSettings,
                )
            }

            val weekEntries = remember(schedule, profile.year, profile.channel) {
                schedule.entries.filter {
                    it.year == profile.year && it.channel.equals(profile.channel, ignoreCase = true)
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(1 to "Lun", 2 to "Mar", 3 to "Mer", 4 to "Gio", 5 to "Ven").forEach { (d, shortLbl) ->
                    val count = weekEntries.count { it.dayOfWeek == d }
                    val selected = selectedDay == d
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else ext.tile)
                            .clickable { selectedDay = d },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = shortLbl,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (count > 0) "$count lez." else "libero",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            val dayLessons = remember(weekEntries, selectedDay) {
                weekEntries
                    .filter { it.dayOfWeek == selectedDay }
                    .sortedBy { parseClockMinutes(it.startTime) }
            }

            if (dayLessons.isEmpty()) {
                UninaEmptyState(
                    icon = Icons.Rounded.EventAvailable,
                    title = "${ContentHelpers.dayOfWeekItalian(selectedDay)} libero",
                    subtitle = "Nessuna lezione per il ${profile.year}° anno, canale ${profile.channel}.",
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                    itemsIndexed(dayLessons, key = { idx, l -> "${l.course}_${l.startTime}_$idx" }) { idx, lesson ->
                        val endMin = parseClockMinutes(lesson.endTime)
                        val next = dayLessons.getOrNull(idx + 1)
                        val gap = if (next != null) parseClockMinutes(next.startTime) - endMin else 0
                        TimelineLessonRow(
                            startTime = lesson.startTime,
                            courseName = lesson.course,
                            subtitle = "${lesson.professor}, fino alle ${lesson.endTime}",
                            roomCode = lesson.roomId,
                            isFinished = false,
                            showTopRail = idx > 0,
                            showBottomRail = idx < dayLessons.lastIndex,
                            onClick = { onOpenCourse(lesson.course) },
                        )
                        if (gap >= 45) {
                            TimelineBreakRow(gapMinutes = gap)
                        }
                    }
                    val firstRoom = dayLessons.first().roomId.replace("Aula ", "", ignoreCase = true).trim()
                    val firstRoomId = dayLessons.first().roomId.ifBlank { firstRoom }
                    if (firstRoom.isNotBlank()) {
                        item {
                            Spacer(Modifier.height(8.dp))
                            UninaTextLink(
                                text = "Trova l'aula $firstRoom",
                                onClick = { onOpenRoomOnMap(firstRoomId) },
                            )
                        }
                    }
                }
            }
        }
    }
}
