package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.StudyToolDto
import it.unina.informatica.app.data.repository.CareerCalculator
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.ExamRegolamentoFilter
import it.unina.informatica.app.ui.components.CourseCfuBadge
import it.unina.informatica.app.ui.components.HeroTranslucentButton
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.SelectiveGitCloneSheet
import it.unina.informatica.app.ui.components.StatusBarLightIconsEffect
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.UninaActionPill
import it.unina.informatica.app.ui.components.UninaCheckbox
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSearchPill
import it.unina.informatica.app.ui.components.UninaSectionHeader
import it.unina.informatica.app.ui.components.UninaTopBar
import it.unina.informatica.app.ui.components.categoryDisplayIt
import it.unina.informatica.app.ui.components.cleanDisplayFileName
import it.unina.informatica.app.ui.components.formatIsoDayMonthShort
import it.unina.informatica.app.ui.components.semesterLabelIt
import it.unina.informatica.app.ui.components.yearShortIt
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

private val COURSE_YEAR_FILTERS = listOf(
    "Tutti" to "Tutti",
    "Fissati" to "Fissati",
    "Primo Anno" to "1° anno",
    "Secondo Anno" to "2° anno",
    "Terzo Anno" to "3° anno",
    "Esami a Scelta" to "A scelta",
)

private val YEAR_ORDER = mapOf(
    "Primo Anno" to 1,
    "Secondo Anno" to 2,
    "Terzo Anno" to 3,
    "Esami a Scelta" to 4,
)

@Composable
fun CoursesScreen(
    courses: List<CourseDto>,
    pinnedCourses: Set<String>,
    onTogglePin: (String) -> Unit,
    onOpenCourse: (CourseDto) -> Unit,
) {
    var selectedYear by rememberSaveable { mutableStateOf("Tutti") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filtered = remember(courses, selectedYear, pinnedCourses, searchQuery) {
        val byYear = when (selectedYear) {
            "Tutti" -> courses
            "Fissati" -> courses.filter { it.name in pinnedCourses }
            else -> courses.filter { it.yearGroup == selectedYear }
        }
        val normTokens = ContentHelpers.normalizeForSearch(searchQuery)
            .split(' ')
            .filter { it.isNotBlank() }
        val byQuery = if (normTokens.isEmpty()) {
            byYear
        } else {
            byYear.filter { c ->
                val blob = ContentHelpers.normalizeForSearch(
                    buildString {
                        append(c.name).append(' ')
                        append(c.aliases).append(' ')
                        append(c.titleEn).append(' ')
                        append(c.ssd).append(' ')
                        c.profs.forEach { p ->
                            append(p.display).append(' ')
                            append(p.teamsCode).append(' ')
                        }
                    }
                )
                normTokens.all { tok -> blob.contains(tok) }
            }
        }
        byQuery.sortedWith(
            compareByDescending<CourseDto> { it.name in pinnedCourses }
                .thenBy { YEAR_ORDER[it.yearGroup] ?: 9 }
                .thenBy { it.name }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Spacer(Modifier.height(8.dp))
        UninaTopBar(title = "Corsi", modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(8.dp))
        UninaSearchPill(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = "Cerca corso, sigla, docente o Teams",
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(COURSE_YEAR_FILTERS) { (key, label) ->
                UninaFilterChip(
                    label = label,
                    selected = selectedYear == key,
                    onClick = { selectedYear = key },
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            UninaEmptyState(
                icon = Icons.Rounded.School,
                title = when {
                    searchQuery.isNotBlank() -> "Nessun corso trovato"
                    selectedYear == "Fissati" -> "Nessun corso fissato"
                    else -> "Nessun corso"
                },
                subtitle = when {
                    searchQuery.isNotBlank() -> "Prova con un altro nome, sigla, docente o codice Teams."
                    selectedYear == "Fissati" -> "Tocca la puntina accanto a un corso per tenerlo in cima."
                    else -> "Sincronizza il catalogo dalla schermata Oggi."
                },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                itemsIndexed(filtered, key = { _, c -> c.name }) { idx, course ->
                    val isPinned = course.name in pinnedCourses
                    val cfu = CareerCalculator.parseCfu(course.cfu)
                    val tone = CoursePalette.toneFor(course.name)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (idx > 0) UninaDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCourse(course) }
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            CourseCfuBadge(cfu = cfu, tone = tone)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = course.name,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.5.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val filesText = if (course.fileCount > 0) "${course.fileCount} file" else "nessun file"
                                Text(
                                    text = "$cfu CFU, ${yearShortIt(course.yearGroup)}, $filesText",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onTogglePin(course.name) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = "Fissa ${course.name}",
                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseDetailScreen(
    course: CourseDto,
    files: List<CatalogFile>,
    calendar: CalendarPayload,
    courseTools: List<StudyToolDto> = emptyList(),
    passedCourseNames: Set<String>,
    isPinned: Boolean,
    completedChecklist: Set<String>,
    offlinePaths: Set<String>,
    favorites: Set<String>,
    onBack: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenFile: (CatalogFile) -> Unit,
    onOpenFlashcards: (CatalogFile) -> Unit,
    onStartPomodoroForCourse: (String) -> Unit,
    onOpenReportIssue: (title: String, body: String) -> Unit,
    onOpenReportTeams: (profName: String) -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    val isDark = LocalIsDarkTheme.current
    val tone = CoursePalette.toneFor(course.name)
    val listState = rememberLazyListState()
    val statusBarHeightPx = WindowInsets.statusBars.getTop(LocalDensity.current)
    val overColoredHeader by remember(statusBarHeightPx) {
        derivedStateOf {
            val visible = listState.layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) {
                listState.firstVisibleItemIndex == 0
            } else {
                val header = visible.firstOrNull { it.index == 0 }
                header != null && (header.offset + header.size) > (statusBarHeightPx / 2).coerceAtLeast(1)
            }
        }
    }
    StatusBarLightIconsEffect(lightIcons = if (overColoredHeader) !tone.isLightFill else isDark)
    val cfu = CareerCalculator.parseCfu(course.cfu)
    var selectedCat by rememberSaveable(course.name) { mutableStateOf("Tutti") }
    var selectedProf by rememberSaveable(course.name) { mutableStateOf("Tutti") }
    var includeOldRegExams by rememberSaveable(course.name) { mutableStateOf(false) }
    var showGitCloneSheet by remember(course.name) { mutableStateOf(false) }

    val categoriesWithCount = remember(files) {
        val counts = files.groupingBy { it.cat }.eachCount()
        listOf("Tutti" to files.size) + counts.entries.sortedBy { it.key }.map { it.key to it.value }
    }
    val distinctProfsWithCount = remember(files) {
        files.filter { it.prof.isNotBlank() }
            .groupingBy { it.prof }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }
    val hasMultiProfFiles = distinctProfsWithCount.size > 1
    val filteredFiles = remember(files, selectedCat, selectedProf) {
        files.filter { f ->
            (selectedCat == "Tutti" || f.cat == selectedCat) &&
                (selectedProf == "Tutti" || f.prof == selectedProf)
        }
    }
    val oralMdFiles = remember(files) {
        files.filter { it.isMarkdown && it.cat.contains("orale", ignoreCase = true) }
    }
    val studyableFiles = remember(files) { files.filter { it.cat in setOf("slides", "appunti", "esercizi") } }
    val studiedCount = remember(studyableFiles, completedChecklist) {
        studyableFiles.count { it.urlPath in completedChecklist }
    }
    val progressRatio = if (studyableFiles.isNotEmpty()) studiedCount.toFloat() / studyableFiles.size else 0f

    val courseExams = remember(calendar, course.name) {
        calendar.entries.filter {
            ContentHelpers.isRealExamEntry(it) && (
                it.repoCourse.equals(course.name, ignoreCase = true) ||
                    it.course.equals(course.name, ignoreCase = true)
                )
        }
    }
    val profEmailEntries = remember(courseExams) {
        courseExams.filter { it.email.isNotBlank() }.map {
            ContentHelpers.normalizeForSearch(it.prof) to it.email
        }
    }

    val normalizedPassed = remember(passedCourseNames) {
        passedCourseNames.map { ContentHelpers.normalizeForSearch(it) }.toSet()
    }
    val formattedPrereqs = remember(course.propedeuticita, normalizedPassed) {
        val raw = course.propedeuticita.trim()
        if (raw.isBlank() || raw.equals("Nessuna", true)) "Nessuna"
        else raw.split(",").map { part ->
            val p = part.trim()
            if (ContentHelpers.normalizeForSearch(p) in normalizedPassed) "$p (superato)" else p
        }.joinToString(", ")
    }

    if (showGitCloneSheet) {
        SelectiveGitCloneSheet(
            courses = listOf(course),
            initialRelPath = course.relPath,
            initialCourseName = course.name,
            onDismiss = { showGitCloneSheet = false },
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        // Header full-bleed colorato con il colore identitario del corso
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(tone.fill)
                    .statusBarsPadding()
                    .padding(bottom = 26.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro", tint = tone.onFill)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Fissa corso",
                            tint = tone.onFill,
                        )
                    }
                    IconButton(onClick = { onOpenReportIssue("", "") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Flag, "Invia o segnala materiale", tint = tone.onFill)
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = course.name,
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        lineHeight = 33.sp,
                        color = tone.onFill,
                    )
                    Spacer(Modifier.height(10.dp))
                    val semFormatted = semesterLabelIt(course.semester)
                    val semText = semFormatted.takeIf { it.isNotBlank() }?.let { ", $it" }.orEmpty()
                    val ssdText = course.ssd.trim().takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                    Text(
                        text = "$cfu CFU, ${yearShortIt(course.yearGroup)}$semText$ssdText",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.5.sp,
                        color = tone.onFill.copy(alpha = 0.9f),
                    )

                    if (studyableFiles.isNotEmpty()) {
                        Spacer(Modifier.height(24.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "$studiedCount di ${studyableFiles.size} file studiati",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = tone.onFill,
                            )
                            Text(
                                text = "${(progressRatio * 100f).roundToInt()}%",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = tone.onFill,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(tone.onFill.copy(alpha = 0.28f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressRatio.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(tone.onFill),
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    val hasOralQuiz = oralMdFiles.isNotEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HeroTranslucentButton(
                            text = "Studia",
                            icon = Icons.Rounded.Timer,
                            onFill = tone.onFill,
                            onClick = { onStartPomodoroForCourse(course.name) },
                            modifier = Modifier.weight(if (hasOralQuiz) 0.78f else 1f),
                        )
                        if (hasOralQuiz) {
                            HeroTranslucentButton(
                                text = "Quiz orale · Beta",
                                icon = Icons.Rounded.Quiz,
                                onFill = tone.onFill,
                                onClick = { onOpenFlashcards(oralMdFiles.first()) },
                                modifier = Modifier.weight(1.22f),
                            )
                        } else {
                            HeroTranslucentButton(
                                text = "Invia file",
                                icon = Icons.Rounded.Upload,
                                onFill = tone.onFill,
                                onClick = { onOpenReportIssue("", "") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Metadati completi + Azioni corso (GitHub / Clone Git)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (course.titleEn.isNotBlank() && !course.titleEn.equals(course.name, ignoreCase = true)) {
                    MetadataRow(label = "Titolo EN", value = course.titleEn.trim())
                }
                MetadataRow(label = "Propedeuticità", value = formattedPrereqs)
                if (course.modalita.isNotBlank()) {
                    val fullMode = course.modalita
                        .replace(Regex("""^L['’]esame si articola in prov[ae]:?\s*""", RegexOption.IGNORE_CASE), "")
                        .trim()
                        .replaceFirstChar { it.uppercase() }
                    ExpandableMetadataRow(
                        label = "Esame",
                        value = fullMode,
                        expandLabel = "Mostra tutto",
                    )
                }
                if (course.obiettivi.isNotBlank()) {
                    ExpandableMetadataRow(
                        label = "Obiettivi",
                        value = course.obiettivi.trim(),
                        expandLabel = "Leggi tutto",
                    )
                }
                if (course.name.isNotBlank() || course.urlPath.isNotBlank() || course.relPath.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (course.urlPath.isNotBlank()) {
                            UninaActionPill(
                                text = "Apri su GitHub",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                onClick = {
                                    SystemIntents.openCustomTab(
                                        context,
                                        "${BuildConfig.REPO_BASE_URL}/tree/master/${course.urlPath}",
                                    )
                                },
                            )
                        }
                        if (course.relPath.isNotBlank()) {
                            UninaActionPill(
                                text = "Clone Git (PC)",
                                icon = Icons.Rounded.Code,
                                onClick = { showGitCloneSheet = true },
                            )
                        }
                        if (course.name.isNotBlank()) {
                            UninaActionPill(
                                text = "Condividi",
                                icon = Icons.Rounded.Share,
                                onClick = {
                                    SystemIntents.shareText(
                                        context = context,
                                        title = course.name,
                                        text = ContentHelpers.buildCourseShareText(course),
                                    )
                                },
                            )
                        }
                    }
                }
                courseTools.filter { ContentHelpers.isSafeHttpsUrl(it.webUrl) }.forEach { tool ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(ext.tile)
                            .clickable { SystemIntents.openCustomTab(context, tool.webUrl) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tone.fill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.School,
                                contentDescription = null,
                                tint = tone.onFill,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "SUITE INTERATTIVA · WEB APP",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.6.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tool.title.ifBlank { "Apri Suite Interattiva" },
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (tool.subtitle.isNotBlank()) {
                                Text(
                                    text = tool.subtitle,
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Apri suite interattiva",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Docenti
        if (course.profs.isNotEmpty()) {
            item {
                UninaSectionHeader(
                    title = "Docenti",
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            itemsIndexed(course.profs, key = { _, p -> p.folder.ifBlank { p.display } }) { idx, prof ->
                val cleanProf = ContentHelpers.cleanProfName(prof.display)
                val normProf = ContentHelpers.normalizeForSearch(cleanProf)
                val tokens = normProf.split(" ").filter { it.length > 2 }
                val email = profEmailEntries.firstOrNull { (calProf, _) ->
                    calProf == normProf || (tokens.isNotEmpty() && tokens.all { calProf.contains(it) })
                }?.second ?: profEmailEntries.firstOrNull { (calProf, _) ->
                    val last = tokens.lastOrNull().orEmpty()
                    last.length > 2 && calProf.contains(last)
                }?.second

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    if (idx > 0) UninaDivider()
                    Column(modifier = Modifier.padding(vertical = 18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = cleanProf,
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (prof.fileCount > 0) "${prof.fileCount} file" else "nessun file",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when {
                                prof.teamsCode.isNotBlank() -> UninaActionPill(
                                    text = "Teams ${prof.teamsCode}",
                                    icon = Icons.Rounded.ContentCopy,
                                    onClick = {
                                        SystemIntents.copyToClipboard(
                                            context,
                                            "Codice Teams",
                                            prof.teamsCode,
                                            "Codice Teams copiato: ${prof.teamsCode}",
                                        )
                                    },
                                )
                                prof.teamsUrl.startsWith("https://") -> UninaActionPill(
                                    text = "Apri Teams",
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    onClick = { SystemIntents.openCustomTab(context, prof.teamsUrl) },
                                )
                                else -> UninaActionPill(
                                    text = "Segnala Teams",
                                    icon = Icons.Rounded.Add,
                                    onClick = { onOpenReportTeams(cleanProf) },
                                )
                            }
                            if (!email.isNullOrBlank()) {
                                UninaActionPill(
                                    text = "Email",
                                    icon = Icons.Rounded.Email,
                                    onClick = { SystemIntents.openEmail(context, email, course.name, cleanProf) },
                                )
                            }
                            if (prof.urlPath.isNotBlank()) {
                                UninaActionPill(
                                    text = "Cartella GitHub",
                                    icon = Icons.Rounded.Folder,
                                    onClick = {
                                        SystemIntents.openCustomTab(
                                            context,
                                            "${BuildConfig.REPO_BASE_URL}/tree/master/${prof.urlPath}",
                                        )
                                    },
                                )
                            }
                            UninaActionPill(
                                text = "Pagina docente",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                onClick = { SystemIntents.openDocentiUnina(context, cleanProf) },
                            )
                        }
                    }
                }
            }
        }

        // Appelli DIETI (include voci note-only e separa Vecchio Regolamento)
        val allDisplayExams = courseExams
            .filter { it.dates.isNotEmpty() || it.note.isNotBlank() }
            .distinctBy { "${it.regolamento}|${it.prof}|${it.channel}|${it.dates.map { d -> d.iso }}|${it.note}" }
        val currentRegExams = allDisplayExams.filter {
            ContentHelpers.matchesExamRegolamento(it.regolamento, ExamRegolamentoFilter.ATTUALI)
        }
        val oldRegExams = allDisplayExams.filter {
            !ContentHelpers.matchesExamRegolamento(it.regolamento, ExamRegolamentoFilter.ATTUALI)
        }
        val displayedExams = when {
            currentRegExams.isEmpty() -> oldRegExams
            includeOldRegExams -> currentRegExams + oldRegExams
            else -> currentRegExams
        }
        if (allDisplayExams.isNotEmpty()) {
            item {
                Spacer(Modifier.height(14.dp))
                UninaSectionHeader(
                    title = "Appelli",
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                if (oldRegExams.isNotEmpty() && currentRegExams.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UninaFilterChip(
                            label = "Vecchio Reg. (${oldRegExams.size})",
                            selected = includeOldRegExams,
                            onClick = { includeOldRegExams = !includeOldRegExams },
                        )
                    }
                }
            }
            itemsIndexed(displayedExams, key = { idx, e -> "${e.id}_${e.regolamento}_$idx" }) { idx, entry ->
                val isOldReg = !ContentHelpers.matchesExamRegolamento(entry.regolamento, ExamRegolamentoFilter.ATTUALI)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    if (idx > 0) UninaDivider()
                    Column(modifier = Modifier.padding(vertical = 18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = entry.prof.ifBlank { entry.course.ifBlank { course.name } },
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            if (isOldReg) {
                                InfoBadge(
                                    text = "Vecchio Reg.",
                                    containerColor = ext.tile,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (entry.channel.isNotBlank()) {
                                Text(
                                    text = entry.channel,
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (entry.note.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = entry.note,
                                fontFamily = ArchivoFonts.body,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.tile)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                        if (entry.dates.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                entry.dates.forEach { d ->
                                    val lbl = if (d.isTentative) "${formatIsoDayMonthShort(d.iso)} ⚠" else formatIsoDayMonthShort(d.iso)
                                    UninaActionPill(
                                        text = lbl,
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

        // Materiali
        item {
            Spacer(Modifier.height(14.dp))
            UninaSectionHeader(
                title = "Materiali",
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        if (files.isEmpty()) {
            item {
                UninaEmptyState(
                    icon = Icons.Rounded.Folder,
                    title = "Ancora nessun materiale",
                    subtitle = "Hai appunti o tracce di questo corso? Inviali e li troveranno tutti.",
                    actions = {
                        UninaPillButton(
                            text = "Invia un file",
                            icon = Icons.Rounded.Upload,
                            primary = true,
                            onClick = { onOpenReportIssue("", "") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
            }
        } else {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categoriesWithCount) { (cat, count) ->
                        val lbl = if (cat == "Tutti") "Tutti ($count)" else "${categoryDisplayIt(cat)} $count"
                        UninaFilterChip(
                            label = lbl,
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                        )
                    }
                }
            }
            if (hasMultiProfFiles) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            UninaFilterChip(
                                label = "Tutti i docenti",
                                selected = selectedProf == "Tutti",
                                onClick = { selectedProf = "Tutti" },
                            )
                        }
                        items(distinctProfsWithCount, key = { it.first }) { (profName, count) ->
                            val shortProf = ContentHelpers.cleanProfName(profName)
                            UninaFilterChip(
                                label = "$shortProf $count",
                                selected = selectedProf == profName,
                                onClick = { selectedProf = if (selectedProf == profName) "Tutti" else profName },
                            )
                        }
                    }
                }
            }
            if (filteredFiles.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ext.tile)
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = "Nessun file con questi filtri",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "La combinazione di categoria e docente selezionata non ha materiali disponibili.",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        UninaPillButton(
                            text = "Mostra tutti i file",
                            primary = true,
                            onClick = {
                                selectedCat = "Tutti"
                                selectedProf = "Tutti"
                            },
                        )
                    }
                }
            } else {
                itemsIndexed(filteredFiles, key = { _, f -> f.urlPath }) { idx, f ->
                    val done = f.urlPath in completedChecklist
                    val isOffline = f.urlPath in offlinePaths
                    val isFav = f.urlPath in favorites
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        if (idx > 0) UninaDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenFile(f) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UninaCheckbox(
                                checked = done,
                                onToggle = { onToggleChecklist(f.urlPath) },
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = cleanDisplayFileName(f.name),
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.5.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val line1 = listOfNotNull(
                                    categoryDisplayIt(f.cat),
                                    if (hasMultiProfFiles && f.prof.isNotBlank()) ContentHelpers.cleanProfName(f.prof) else null,
                                    f.subpath.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                val line2 = listOfNotNull(
                                    f.dateDisplay.takeIf { it.isNotBlank() },
                                    if (f.size > 0) ContentHelpers.formatBytes(f.size) else null,
                                    if (isOffline) "offline" else null,
                                ).joinToString(" · ")
                                Text(
                                    text = if (line2.isNotBlank()) "$line1\n$line2" else line1,
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onToggleFavorite(f.urlPath) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isFav) "Rimuovi dai preferiti" else "Salva nei preferiti",
                                    tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(116.dp),
        )
        Text(
            text = value,
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ExpandableMetadataRow(
    label: String,
    value: String,
    expandLabel: String = "Mostra tutto",
) {
    var expanded by remember(value) { mutableStateOf(false) }
    var hasOverflow by remember(value) { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(116.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (!expanded) hasOverflow = result.hasVisualOverflow
                },
            )
            if (hasOverflow || expanded) {
                Text(
                    text = if (expanded) "Riduci" else expandLabel,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 2.dp),
                )
            }
        }
    }
}
