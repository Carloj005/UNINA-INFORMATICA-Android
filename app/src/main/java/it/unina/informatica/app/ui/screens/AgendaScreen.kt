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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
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
import it.unina.informatica.app.data.model.ExamCalendarEntryDto
import it.unina.informatica.app.data.model.ExamDateDto
import it.unina.informatica.app.data.model.SchedulePayload
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.ExamRegolamentoFilter
import it.unina.informatica.app.ui.components.ExamDateColumn
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.PillSegmentedControl
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.TimelineBreakRow
import it.unina.informatica.app.ui.components.TimelineLessonRow
import it.unina.informatica.app.ui.components.UninaActionPill
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSearchPill
import it.unina.informatica.app.ui.components.UninaSectionHeader
import it.unina.informatica.app.ui.components.UninaSwitchRow
import it.unina.informatica.app.ui.components.UninaTextLink
import it.unina.informatica.app.ui.components.UninaTopBar
import it.unina.informatica.app.ui.components.formatIsoDayMonthShort
import it.unina.informatica.app.ui.components.monthFullIt
import it.unina.informatica.app.ui.components.monthShortIt
import it.unina.informatica.app.ui.components.parseClockMinutes
import it.unina.informatica.app.ui.components.pluralIt
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.LocalDesignColors

private data class TimelineExamItem(
    val entry: ExamCalendarEntryDto,
    val date: ExamDateDto,
    val monthKey: String,
    val daysUntil: Long?,
)

private val EXAM_YEAR_OPTIONS = listOf(
    "Tutti" to "Tutti gli anni",
    "Primo Anno" to "1° anno",
    "Secondo Anno" to "2° anno",
    "Terzo Anno" to "3° anno",
    "Esami a Scelta" to "A scelta",
)

private fun monthKeyOf(date: ExamDateDto): String =
    date.monthKey.ifBlank { date.iso.take(7) }

private fun formatMonthShortYear(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0]
    val month = parts[1].toIntOrNull() ?: return monthKey
    val short = monthShortIt(month).replaceFirstChar { it.uppercase() }
    return "$short $year"
}

private fun formatMonthFullYear(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0]
    val month = parts[1].toIntOrNull() ?: return monthKey
    val full = monthFullIt(month).replaceFirstChar { it.uppercase() }
    return "$full $year"
}

private fun formatExamCountdown(days: Long?): String? = when {
    days == null -> null
    days == 0L -> "oggi"
    days == 1L -> "domani"
    days > 1L -> "tra $days giorni"
    days == -1L -> "ieri"
    else -> "passato"
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(
    profile: UserProfile,
    calendar: CalendarPayload,
    schedule: SchedulePayload,
    isSyncing: Boolean = false,
    onRefresh: () -> Unit = {},
    initialTab: Int = 0,
    tabRequestNonce: Int = 0,
    onToggleSaveExam: (String) -> Unit,
    onOpenRoomOnMap: (String) -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onReportCalendarError: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    var tabIdx by rememberSaveable(initialTab, tabRequestNonce) {
        mutableIntStateOf(initialTab.coerceIn(0, 1))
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
    var regolamentoName by rememberSaveable { mutableStateOf(ExamRegolamentoFilter.ATTUALI.name) }
    var selectedMonth by rememberSaveable { mutableStateOf("") }
    var includePast by rememberSaveable { mutableStateOf(false) }
    var chronologicalView by rememberSaveable { mutableStateOf(false) }
    var showExamFiltersSheet by remember { mutableStateOf(false) }

    val regolamentoFilter = remember(regolamentoName) {
        ExamRegolamentoFilter.entries.firstOrNull { it.name == regolamentoName }
            ?: ExamRegolamentoFilter.ATTUALI
    }

    // Stato Orario
    var selectedDay by rememberSaveable {
        mutableIntStateOf(ContentHelpers.defaultScheduleDay())
    }

    val realEntries = remember(calendar) {
        calendar.entries.filter { ContentHelpers.isRealExamEntry(it) }
    }

    val baseEntries = remember(realEntries, examQuery, onlyMyChannel, onlySaved, selectedExamYear, regolamentoFilter, profile) {
        val q = examQuery.trim().lowercase()
        realEntries.filter { e ->
            val okSaved = !onlySaved || e.id in profile.savedExamIds
            val okYear = selectedExamYear == "Tutti" || e.yearGroup == selectedExamYear
            val okChan = !onlyMyChannel || ContentHelpers.matchesChannel(e.channel, profile.channel)
            val okReg = ContentHelpers.matchesExamRegolamento(e.regolamento, regolamentoFilter)
            val okQuery = q.isBlank() ||
                e.course.lowercase().contains(q) ||
                e.aliases.lowercase().contains(q) ||
                e.prof.lowercase().contains(q) ||
                e.channel.lowercase().contains(q)
            okSaved && okYear && okChan && okReg && okQuery
        }
    }

    // Conteggio dinamico per mese (rispettando il toggle passati e tutti gli altri filtri)
    val availableMonths = remember(baseEntries, includePast) {
        val counts = linkedMapOf<String, Int>()
        baseEntries.forEach { e ->
            e.dates.forEach { d ->
                val days = ContentHelpers.daysUntilIsoDate(d.iso)
                val okTime = includePast || (days != null && days >= 0L)
                if (okTime) {
                    val mk = monthKeyOf(d)
                    if (mk.length == 7) {
                        counts[mk] = (counts[mk] ?: 0) + 1
                    }
                }
            }
        }
        counts.entries.sortedBy { it.key }.map { it.key to it.value }
    }

    // Pulisce eventuale mese selezionato se non più disponibile
    LaunchedEffect(availableMonths, selectedMonth) {
        if (selectedMonth.isNotBlank() && availableMonths.none { it.first == selectedMonth }) {
            selectedMonth = ""
        }
    }

    val filteredByCourse = remember(baseEntries, includePast, selectedMonth) {
        baseEntries.mapNotNull { entry ->
            val matchingDates = entry.dates.filter { d ->
                val days = ContentHelpers.daysUntilIsoDate(d.iso)
                val okTime = includePast || (days != null && days >= 0L)
                val okMonth = selectedMonth.isBlank() || monthKeyOf(d) == selectedMonth
                okTime && okMonth
            }
            when {
                matchingDates.isNotEmpty() -> entry to matchingDates
                selectedMonth.isBlank() && entry.dates.isEmpty() && entry.note.isNotBlank() -> entry to emptyList()
                else -> null
            }
        }.sortedBy { (_, dates) ->
            dates.mapNotNull { d ->
                val days = ContentHelpers.daysUntilIsoDate(d.iso)
                if (days != null && days >= 0L) d.iso else null
            }.minOrNull() ?: dates.minOfOrNull { it.iso } ?: "9999-12-31"
        }
    }

    val timelineItems = remember(filteredByCourse) {
        filteredByCourse.flatMap { (entry, dates) ->
            dates.map { d ->
                TimelineExamItem(
                    entry = entry,
                    date = d,
                    monthKey = monthKeyOf(d),
                    daysUntil = ContentHelpers.daysUntilIsoDate(d.iso),
                )
            }
        }.sortedWith(compareBy<TimelineExamItem> { it.date.iso }.thenBy { it.entry.course })
    }

    val timelineByMonth = remember(timelineItems) {
        timelineItems.groupBy { it.monthKey }
    }

    val hasPastFallback = remember(baseEntries, filteredByCourse, includePast) {
        !includePast && filteredByCourse.isEmpty() && baseEntries.any { it.dates.isNotEmpty() }
    }

    val activeAdvancedFilters = (if (selectedExamYear != "Tutti") 1 else 0) +
        (if (regolamentoFilter != ExamRegolamentoFilter.ATTUALI) 1 else 0) +
        (if (selectedMonth.isNotBlank()) 1 else 0) +
        (if (includePast) 1 else 0)

    val sessionContextLine = remember(calendar.sessionTitle, calendar.pdfModifiedAt) {
        val cleanSession = calendar.sessionTitle
            .replace(Regex("""^Calendario Esami(?:\s+Laurea\s+Triennale)?\s*[-–—:]\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
        listOfNotNull(
            cleanSession.takeIf { it.isNotBlank() },
            calendar.pdfModifiedAt.takeIf { it.isNotBlank() }?.let { "Agg. $it" },
        ).joinToString(" · ")
    }

    val savedExamsIcs = remember(calendar.entries, profile.savedExamIds) {
        ContentHelpers.buildSavedExamsIcs(
            entries = calendar.entries,
            savedExamIds = profile.savedExamIds,
        )
    }
    val hasExportableSavedExams = savedExamsIcs.isNotBlank()
    val exportSavedExams: () -> Unit = {
        SystemIntents.exportIcsFile(
            context = context,
            icsContent = savedExamsIcs,
            fileName = "appelli-unina-informatica.ics",
            chooserTitle = "Esporta appelli salvati (.ics)",
            subject = "Appelli salvati UNINA Informatica",
        )
    }

    if (showExamFiltersSheet) {
        ExamFiltersBottomSheet(
            selectedYear = selectedExamYear,
            regolamento = regolamentoFilter,
            selectedMonth = selectedMonth,
            availableMonths = availableMonths,
            includePast = includePast,
            resultCount = if (chronologicalView) timelineItems.size else filteredByCourse.size,
            resultIsTimeline = chronologicalView,
            sourcePageUrl = calendar.sourcePageUrl,
            hasExportableSavedExams = hasExportableSavedExams,
            onExportSavedExams = {
                showExamFiltersSheet = false
                exportSavedExams()
            },
            onSelectYear = { selectedExamYear = it },
            onSelectRegolamento = { regolamentoName = it.name },
            onSelectMonth = { selectedMonth = it },
            onToggleIncludePast = { includePast = it },
            onReset = {
                selectedExamYear = "Tutti"
                regolamentoName = ExamRegolamentoFilter.ATTUALI.name
                selectedMonth = ""
                includePast = false
            },
            onReportCalendarError = {
                showExamFiltersSheet = false
                onReportCalendarError()
            },
            onDismiss = { showExamFiltersSheet = false },
        )
    }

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
                if (tabIdx == 0) {
                    IconButton(
                        onClick = onReportCalendarError,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Flag,
                            contentDescription = "Segnala errore calendario",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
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
        Spacer(Modifier.height(12.dp))

        if (tabIdx == 0) {
            if (sessionContextLine.isNotBlank()) {
                Text(
                    text = sessionContextLine,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(10.dp))
            }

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
                        label = if (activeAdvancedFilters > 0) "Filtri ($activeAdvancedFilters)" else "Filtri",
                        selected = activeAdvancedFilters > 0,
                        leadingIcon = Icons.Rounded.Tune,
                        onClick = { showExamFiltersSheet = true },
                    )
                }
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
                item {
                    UninaFilterChip(
                        label = "Cronologico",
                        selected = chronologicalView,
                        leadingIcon = if (chronologicalView) Icons.Rounded.Check else Icons.Rounded.Schedule,
                        onClick = { chronologicalView = !chronologicalView },
                    )
                }
                item {
                    val isMyYear = selectedExamYear == userYearGroup
                    UninaFilterChip(
                        label = "${profile.year}° anno",
                        selected = isMyYear,
                        leadingIcon = if (isMyYear) Icons.Rounded.Check else null,
                        onClick = {
                            selectedExamYear = if (isMyYear) "Tutti" else userYearGroup
                        },
                    )
                }
                if (selectedExamYear != "Tutti" && selectedExamYear != userYearGroup) {
                    item {
                        val yrLabel = EXAM_YEAR_OPTIONS.firstOrNull { it.first == selectedExamYear }?.second ?: selectedExamYear
                        UninaFilterChip(
                            label = yrLabel,
                            selected = true,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = { selectedExamYear = "Tutti" },
                        )
                    }
                }
                if (regolamentoFilter != ExamRegolamentoFilter.ATTUALI) {
                    item {
                        UninaFilterChip(
                            label = regolamentoFilter.label,
                            selected = true,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = { regolamentoName = ExamRegolamentoFilter.ATTUALI.name },
                        )
                    }
                }
                if (selectedMonth.isNotBlank()) {
                    item {
                        UninaFilterChip(
                            label = formatMonthShortYear(selectedMonth),
                            selected = true,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = { selectedMonth = "" },
                        )
                    }
                }
                if (includePast) {
                    item {
                        UninaFilterChip(
                            label = "Passati inclusi",
                            selected = true,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = { includePast = false },
                        )
                    }
                }
            }
            if (onlySaved && hasExportableSavedExams) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start,
                ) {
                    UninaActionPill(
                        text = "Esporta appelli salvati (.ics)",
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = exportSavedExams,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            PullToRefreshBox(
                isRefreshing = isSyncing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (filteredByCourse.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        UninaEmptyState(
                            icon = Icons.Rounded.CalendarMonth,
                            title = if (hasPastFallback) "Nessun appello futuro trovato" else "Nessun appello trovato",
                            subtitle = if (hasPastFallback) {
                                "Esistono appelli già trascorsi per questi filtri."
                            } else {
                                "Prova a togliere un filtro o trascina verso il basso per sincronizzare."
                            },
                            modifier = Modifier.padding(horizontal = 20.dp),
                            actions = if (hasPastFallback) {
                                {
                                    UninaPillButton(
                                        text = "Mostra anche appelli passati",
                                        primary = true,
                                        onClick = { includePast = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                } else if (chronologicalView) {
                    // Vista Cronologica (Timeline raggruppata per mese)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                    ) {
                    timelineByMonth.forEach { (monthKey, itemsInMonth) ->
                        item(key = "header_$monthKey") {
                            Spacer(Modifier.height(10.dp))
                            UninaSectionHeader(
                                title = formatMonthFullYear(monthKey),
                                trailing = {
                                    Text(
                                        text = pluralIt(itemsInMonth.size, "appello", "appelli"),
                                        fontFamily = ArchivoFonts.body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                            )
                        }
                        itemsIndexed(
                            itemsInMonth,
                            key = { idx, item -> "tl_${monthKey}_${item.entry.id}_${item.date.iso}_$idx" },
                        ) { idx, item ->
                            val entry = item.entry
                            val d = item.date
                            val targetCourse = entry.repoCourse.ifBlank { entry.course }
                            val isVecchio = entry.regolamento.equals("Vecchio Regolamento", ignoreCase = true)

                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (idx > 0) UninaDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { if (targetCourse.isNotBlank()) onOpenCourse(targetCourse) }
                                        .padding(vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    ExamDateColumn(isoDate = d.iso)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = entry.course,
                                            fontFamily = ArchivoFonts.body,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.5.sp,
                                            lineHeight = 20.sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val subLine = listOfNotNull(
                                            entry.prof.takeIf { it.isNotBlank() },
                                            entry.channel.takeIf { it.isNotBlank() && !onlyMyChannel },
                                            formatExamCountdown(item.daysUntil),
                                        ).joinToString(" · ")
                                        if (subLine.isNotBlank()) {
                                            Text(
                                                text = subLine,
                                                fontFamily = ArchivoFonts.body,
                                                fontSize = 13.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (isVecchio || d.isTentative) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (isVecchio) {
                                                    InfoBadge(text = "Vecchio Reg.")
                                                }
                                                if (d.isTentative) {
                                                    InfoBadge(
                                                        text = "Verificare PDF",
                                                        containerColor = ext.warn.copy(alpha = 0.16f),
                                                        contentColor = ext.warn,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { SystemIntents.exportExamToCalendar(context, entry, d) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.EventAvailable,
                                            contentDescription = "Aggiungi al calendario",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                } else {
                    // Vista Per Corso
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                    ) {
                    itemsIndexed(filteredByCourse, key = { idx, (e, _) -> "${e.id}_$idx" }) { idx, (entry, displayDates) ->
                        val isSaved = entry.id in profile.savedExamIds
                        val nextDate = displayDates.firstOrNull { (ContentHelpers.daysUntilIsoDate(it.iso) ?: -1L) >= 0L }
                            ?: displayDates.firstOrNull()
                        val daysToNext = nextDate?.let { ContentHelpers.daysUntilIsoDate(it.iso) }
                        val targetCourse = entry.repoCourse.ifBlank { entry.course }
                        val isVecchio = entry.regolamento.equals("Vecchio Regolamento", ignoreCase = true)
                        val tentativeDate = displayDates.firstOrNull { it.isTentative }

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
                                        val subLine = listOfNotNull(
                                            entry.prof.takeIf { it.isNotBlank() },
                                            if (!onlyMyChannel && entry.channel.isNotBlank()) entry.channel else null,
                                            formatExamCountdown(daysToNext),
                                        ).joinToString(" · ")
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
                                        if (isVecchio) {
                                            Spacer(Modifier.height(2.dp))
                                            InfoBadge(text = "Vecchio Reg.")
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleSaveExam(entry.id) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = "Salva per il promemoria",
                                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                if (entry.note.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = entry.note,
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 60.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(ext.tile)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }

                                if (displayDates.isNotEmpty() || entry.email.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    FlowRow(
                                        modifier = Modifier.padding(start = 60.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        displayDates.forEach { d ->
                                            val lbl = if (d.isTentative) {
                                                "${formatIsoDayMonthShort(d.iso)} ⚠"
                                            } else {
                                                formatIsoDayMonthShort(d.iso)
                                            }
                                            UninaActionPill(
                                                text = lbl,
                                                icon = Icons.Rounded.EventAvailable,
                                                onClick = { SystemIntents.exportExamToCalendar(context, entry, d) },
                                            )
                                        }
                                        if (entry.email.isNotBlank()) {
                                            UninaActionPill(
                                                text = "Email",
                                                icon = Icons.Rounded.Email,
                                                onClick = {
                                                    SystemIntents.openEmail(context, entry.email, entry.course, entry.prof)
                                                },
                                            )
                                        }
                                    }
                                }

                                if (tentativeDate != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = tentativeDate.warning.ifBlank {
                                            "Data da verificare sul PDF ufficiale DIETI"
                                        },
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        color = ext.warn,
                                        modifier = Modifier.padding(start = 60.dp),
                                    )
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

            val exportSchedule: () -> Unit = {
                val ics = ContentHelpers.buildWeeklyScheduleIcs(
                    entries = schedule.entries,
                    year = profile.year,
                    channel = profile.channel,
                    academicYear = schedule.academicYear,
                )
                SystemIntents.exportWeeklyScheduleIcs(
                    context = context,
                    icsContent = ics,
                    fileName = "orario-unina-${profile.year}anno-${profile.channel.lowercase()}.ics",
                )
            }

            PullToRefreshBox(
                isRefreshing = isSyncing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (dayLessons.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        UninaEmptyState(
                            icon = Icons.Rounded.EventAvailable,
                            title = "${ContentHelpers.dayOfWeekItalian(selectedDay)} libero",
                            subtitle = "Nessuna lezione per il ${profile.year}° anno, canale ${profile.channel}.",
                            modifier = Modifier.padding(horizontal = 20.dp),
                            actions = {
                                if (weekEntries.isNotEmpty()) {
                                    UninaPillButton(
                                        text = "Esporta orario (.ics)",
                                        icon = Icons.Rounded.CalendarMonth,
                                        onClick = exportSchedule,
                                    )
                                }
                            },
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                    ) {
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
                                onRoomClick = if (lesson.roomId.isNotBlank()) {
                                    { onOpenRoomOnMap(lesson.roomId) }
                                } else {
                                    null
                                },
                            )
                            if (gap >= 45) {
                                TimelineBreakRow(gapMinutes = gap)
                            }
                        }
                        item {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Tocca il badge di un'aula per vederla sulla mappa del campus.",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            UninaActionPill(
                                text = "Esporta orario (.ics)",
                                icon = Icons.Rounded.CalendarMonth,
                                onClick = exportSchedule,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ExamFiltersBottomSheet(
    selectedYear: String,
    regolamento: ExamRegolamentoFilter,
    selectedMonth: String,
    availableMonths: List<Pair<String, Int>>,
    includePast: Boolean,
    resultCount: Int,
    resultIsTimeline: Boolean,
    sourcePageUrl: String,
    hasExportableSavedExams: Boolean = false,
    onExportSavedExams: () -> Unit = {},
    onSelectYear: (String) -> Unit,
    onSelectRegolamento: (ExamRegolamentoFilter) -> Unit,
    onSelectMonth: (String) -> Unit,
    onToggleIncludePast: (Boolean) -> Unit,
    onReset: () -> Unit,
    onReportCalendarError: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = "Filtri esami",
                fontFamily = ArchivoFonts.displayWide,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )

            // Anno
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Anno",
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EXAM_YEAR_OPTIONS.forEach { (key, lbl) ->
                        UninaFilterChip(
                            label = lbl,
                            selected = selectedYear == key,
                            onClick = { onSelectYear(key) },
                        )
                    }
                }
            }

            // Regolamento
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Regolamento",
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExamRegolamentoFilter.entries.forEach { opt ->
                        UninaFilterChip(
                            label = opt.label,
                            selected = regolamento == opt,
                            onClick = { onSelectRegolamento(opt) },
                        )
                    }
                }
            }

            // Mese
            if (availableMonths.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mese",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UninaFilterChip(
                            label = "Tutti i mesi",
                            selected = selectedMonth.isBlank(),
                            onClick = { onSelectMonth("") },
                        )
                        availableMonths.forEach { (mk, count) ->
                            UninaFilterChip(
                                label = "${formatMonthShortYear(mk)} ($count)",
                                selected = selectedMonth == mk,
                                onClick = { onSelectMonth(if (selectedMonth == mk) "" else mk) },
                            )
                        }
                    }
                }
            }

            // Passati
            UninaSwitchRow(
                title = "Includi appelli passati",
                subtitle = "Mostra anche le date già trascorse",
                checked = includePast,
                onCheckedChange = onToggleIncludePast,
                showTopDivider = true,
            )

            // Azioni DIETI & export
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasExportableSavedExams) {
                    UninaActionPill(
                        text = "Esporta appelli salvati (.ics)",
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = onExportSavedExams,
                    )
                }
                if (sourcePageUrl.isNotBlank()) {
                    UninaActionPill(
                        text = "Pagina DIETI",
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = { SystemIntents.openCustomTab(context, sourcePageUrl) },
                    )
                }
                UninaActionPill(
                    text = "Segnala errore calendario",
                    icon = Icons.Rounded.Flag,
                    onClick = onReportCalendarError,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UninaPillButton(
                    text = "Azzera",
                    onClick = onReset,
                    modifier = Modifier.weight(1f),
                )
                val ctaLabel = if (resultIsTimeline) {
                    "Mostra ${pluralIt(resultCount, "appello", "appelli")}"
                } else {
                    "Mostra ${pluralIt(resultCount, "corso", "corsi")}"
                }
                UninaPillButton(
                    text = ctaLabel,
                    primary = true,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }
}
