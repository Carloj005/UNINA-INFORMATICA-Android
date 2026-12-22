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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.SchedulePayload
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.components.EmptyStateCard
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.TimeSlotBadge
import it.unina.informatica.app.ui.components.cardBorderStroke

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgendaScreen(
    profile: UserProfile,
    calendar: CalendarPayload,
    schedule: SchedulePayload,
    onToggleSaveExam: (String) -> Unit,
    onOpenRoomOnMap: (String) -> Unit,
    onOpenCourse: (String) -> Unit,
) {
    val context = LocalContext.current
    var tabIdx by rememberSaveable { mutableIntStateOf(0) } // 0 = Esami DIETI, 1 = Orario Lezioni

    // Stato Esami
    var examQuery by rememberSaveable { mutableStateOf("") }
    var onlyMyChannel by rememberSaveable { mutableStateOf(false) }
    var onlySaved by rememberSaveable { mutableStateOf(false) }
    var selectedExamYear by rememberSaveable { mutableStateOf("Tutti") }

    // Stato Orario
    var schedYear by remember(profile.year) { mutableIntStateOf(profile.year) }
    var schedChannel by remember(profile.channel) { mutableStateOf(profile.channel) }
    var selectedDay by rememberSaveable {
        mutableIntStateOf(ContentHelpers.todayDayNumber().coerceIn(1, 5))
    }

    val examYearOptions = listOf("Tutti", "Primo Anno", "Secondo Anno", "Terzo Anno", "Esami a Scelta")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Agenda Didattica",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val pdfUrl = if (tabIdx == 0) calendar.pdfUrl else schedule.pdfUrl
            if (pdfUrl.isNotBlank()) {
                AssistChip(
                    onClick = { SystemIntents.openCustomTab(context, pdfUrl) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp)) },
                    label = { Text("PDF") },
                )
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Esami (${calendar.totalDates})", "Orario Lezioni").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = tabIdx == idx,
                    onClick = { tabIdx = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, 2),
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        if (tabIdx == 0) {
            OutlinedTextField(
                value = examQuery,
                onValueChange = { examQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (examQuery.isNotBlank()) {
                        IconButton(onClick = { examQuery = "" }) { Icon(Icons.Rounded.Clear, "Pulisci") }
                    }
                },
                placeholder = { Text("Cerca esame, docente o sigla...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = onlyMyChannel,
                        onClick = { onlyMyChannel = !onlyMyChannel },
                        label = { Text("Solo ${profile.channel}") },
                    )
                }
                item {
                    FilterChip(
                        selected = onlySaved,
                        onClick = { onlySaved = !onlySaved },
                        label = { Text("Salvati (${profile.savedExamIds.size})") },
                    )
                }
                items(examYearOptions) { yr ->
                    FilterChip(
                        selected = selectedExamYear == yr,
                        onClick = { selectedExamYear = yr },
                        label = {
                            Text(
                                when (yr) {
                                    "Primo Anno" -> "1° Anno"
                                    "Secondo Anno" -> "2° Anno"
                                    "Terzo Anno" -> "3° Anno"
                                    "Esami a Scelta" -> "A scelta"
                                    else -> "Tutti gli anni"
                                }
                            )
                        },
                    )
                }
            }

            val filtered = remember(calendar, examQuery, onlyMyChannel, onlySaved, selectedExamYear, profile) {
                val q = examQuery.trim().lowercase()
                calendar.entries.filter { e ->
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
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Nessun appello trovato",
                    subtitle = "Modifica i filtri o sincronizza dalla Home.",
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(filtered, key = { it.id }) { entry ->
                        val isSaved = entry.id in profile.savedExamIds
                        val chanMeta = if (entry.channel.isNotBlank()) " • ${entry.channel}" else ""
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = cardBorderStroke(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = entry.repoCourse.isNotBlank()) {
                                                onOpenCourse(entry.repoCourse)
                                            },
                                    ) {
                                        Text(entry.course, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${entry.prof}$chanMeta • ${entry.yearGroup}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row {
                                        if (entry.email.isNotBlank()) {
                                            IconButton(onClick = { SystemIntents.openEmail(context, entry.email, entry.course, entry.prof) }) {
                                                Icon(Icons.Rounded.Email, "Email", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        IconButton(onClick = { onToggleSaveExam(entry.id) }) {
                                            Icon(
                                                if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = "Salva per promemoria",
                                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    entry.dates.forEach { d ->
                                        val days = ContentHelpers.daysUntilIsoDate(d.iso)
                                        val isPast = (days ?: 1L) < 0L
                                        val label = buildString {
                                            append(d.display)
                                            if (d.isTentative) append(" ⚠")
                                            if (days != null && days in 0L..14L) {
                                                append(if (days == 0L) " (oggi)" else " (${days}g)")
                                            }
                                        }
                                        AssistChip(
                                            onClick = { SystemIntents.exportExamToCalendar(context, entry, d) },
                                            leadingIcon = { Icon(Icons.Rounded.EventAvailable, null, Modifier.size(16.dp)) },
                                            label = {
                                                Text(
                                                    label,
                                                    color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                )
                                            },
                                        )
                                    }
                                }

                                if (entry.note.isNotBlank()) {
                                    Text(
                                        entry.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Orario Lezioni Settimanale
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(1, 2, 3)) { y ->
                    FilterChip(
                        selected = schedYear == y,
                        onClick = {
                            schedYear = y
                            if (y > 1 && schedChannel == "FG3") schedChannel = "FG1"
                        },
                        label = { Text("${y}° Anno") },
                    )
                }
            }
            val channels = if (schedYear == 1) listOf("FG1", "FG2", "FG3") else listOf("FG1", "FG2")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(channels) { ch ->
                    FilterChip(
                        selected = schedChannel == ch,
                        onClick = { schedChannel = ch },
                        label = { Text("Canale $ch") },
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items((1..5).toList()) { dayNum ->
                    FilterChip(
                        selected = selectedDay == dayNum,
                        onClick = { selectedDay = dayNum },
                        label = { Text(ContentHelpers.dayOfWeekItalian(dayNum).take(3)) },
                    )
                }
            }

            val dayLessons = remember(schedule, schedYear, schedChannel, selectedDay) {
                schedule.entries
                    .filter { it.year == schedYear && it.channel.equals(schedChannel, true) && it.dayOfWeek == selectedDay }
                    .sortedBy { it.startTime }
            }

            if (dayLessons.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Schedule,
                    title = "Giornata libera (${ContentHelpers.dayOfWeekItalian(selectedDay)})",
                    subtitle = "Nessuna lezione prevista per ${schedYear}° Anno • $schedChannel.",
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(dayLessons) { lesson ->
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
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TimeSlotBadge(startTime = lesson.startTime, endTime = lesson.endTime)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lesson.course, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(lesson.professor, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    AssistChip(
                                        onClick = { onOpenRoomOnMap(lesson.roomId) },
                                        leadingIcon = { Icon(Icons.Rounded.Place, null, Modifier.size(16.dp)) },
                                        label = { Text("Aula ${lesson.roomId} • ${lesson.campus}") },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
