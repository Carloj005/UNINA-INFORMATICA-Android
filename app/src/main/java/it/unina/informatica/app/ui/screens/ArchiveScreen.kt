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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.data.local.OfflineFileEntity
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.FullTextMatch
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.components.PillSegmentedControl
import it.unina.informatica.app.ui.components.UninaActionPill
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFileIconTile
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSearchPill
import it.unina.informatica.app.ui.components.UninaSwitchRow
import it.unina.informatica.app.ui.components.UninaTopBar
import it.unina.informatica.app.ui.components.categoryDisplayIt
import it.unina.informatica.app.ui.components.cleanDisplayFileName
import it.unina.informatica.app.ui.components.fileIconFor
import it.unina.informatica.app.ui.components.pluralIt
import it.unina.informatica.app.ui.components.yearShortIt
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import java.text.NumberFormat
import java.util.Locale

data class ArchiveFilterRequest(
    val cat: String = "Tutti",
    val yearGroup: String = "Tutti",
    val course: String = "",
    val subpath: String = "",
    val query: String = "",
    val prof: String = "",
    val token: Long = System.nanoTime(),
)

private enum class ArchiveSortOrder(val label: String) {
    DEFAULT("Predefinito"),
    RECENT("Più recenti"),
    NAME_AZ("Nome A-Z"),
    SMALLEST("Più piccoli"),
    LARGEST("Più grandi"),
}

private val ARCHIVE_CATS = listOf(
    "Tutti" to "Tutti",
    "slides" to "Slide",
    "appunti" to "Appunti",
    "esami/scritto" to "Tracce scritte",
    "esami/orale" to "Orali",
    "esercizi" to "Esercizi",
    "progetti" to "Progetti",
    "libri" to "Libri",
    "contenuto-non-proprio" to "Contributi",
    "info-generali" to "Guide e info",
)

private val ARCHIVE_YEAR_OPTIONS = listOf(
    "Tutti" to "Tutti",
    "Primo Anno" to "1° anno",
    "Secondo Anno" to "2° anno",
    "Terzo Anno" to "3° anno",
    "Esami a Scelta" to "A scelta",
    "Info Generali" to "Info Generali",
)

@Composable
fun ArchiveScreen(
    allFiles: List<CatalogFile>,
    searchResults: List<CatalogFile>,
    fullTextResults: List<FullTextMatch>,
    offlineFiles: List<OfflineFileEntity>,
    favorites: Set<String>,
    incomingFilter: ArchiveFilterRequest? = null,
    onConsumeIncomingFilter: () -> Unit = {},
    onSearch: (query: String, fullText: Boolean) -> Unit,
    onOpenFile: (CatalogFile, Int?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onDeleteOfflineCourse: (String) -> Unit = {},
    onClearAllOffline: () -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var fullTextMode by rememberSaveable { mutableStateOf(false) }
    var tabIdx by rememberSaveable { mutableIntStateOf(0) } // 0 = Catalogo, 1 = Offline, 2 = Preferiti
    var selectedCat by rememberSaveable { mutableStateOf("Tutti") }
    var selectedYear by rememberSaveable { mutableStateOf("Tutti") }
    var selectedCourse by rememberSaveable { mutableStateOf("") }
    var selectedProf by rememberSaveable { mutableStateOf("") }
    var selectedSubpath by rememberSaveable { mutableStateOf("") }
    var sortOrderName by rememberSaveable { mutableStateOf(ArchiveSortOrder.DEFAULT.name) }
    var groupByFolder by rememberSaveable { mutableStateOf(false) }
    var showFiltersSheet by remember { mutableStateOf(false) }
    var visibleLimit by rememberSaveable { mutableIntStateOf(80) }
    var offlineCourseFilter by rememberSaveable { mutableStateOf("") }
    var showClearOfflineDialog by remember { mutableStateOf(false) }

    val sortOrder = remember(sortOrderName) {
        ArchiveSortOrder.entries.firstOrNull { it.name == sortOrderName } ?: ArchiveSortOrder.DEFAULT
    }

    LaunchedEffect(incomingFilter?.token) {
        val req = incomingFilter ?: return@LaunchedEffect
        tabIdx = 0
        query = req.query
        fullTextMode = false
        selectedCat = req.cat.ifBlank { "Tutti" }
        selectedYear = req.yearGroup.ifBlank { "Tutti" }
        selectedCourse = req.course
        selectedProf = req.prof
        selectedSubpath = req.subpath
        groupByFolder = req.subpath.isNotBlank()
        visibleLimit = 80
        onConsumeIncomingFilter()
    }

    LaunchedEffect(query, fullTextMode) {
        visibleLimit = 80
    }

    LaunchedEffect(query, fullTextMode, allFiles.size) {
        onSearch(query, fullTextMode)
    }

    val filesByPath = remember(allFiles) { allFiles.associateBy { it.urlPath } }
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.ITALIAN) }

    val activeAdvancedCount = remember(selectedYear, selectedCourse, selectedProf, selectedSubpath, sortOrder, groupByFolder) {
        var c = 0
        if (selectedYear != "Tutti") c++
        if (selectedCourse.isNotBlank()) c++
        if (selectedProf.isNotBlank()) c++
        if (selectedSubpath.isNotBlank()) c++
        if (sortOrder != ArchiveSortOrder.DEFAULT) c++
        if (groupByFolder) c++
        c
    }

    fun applyFiltersAndSort(source: List<CatalogFile>): List<CatalogFile> {
        val filtered = source.filter { f ->
            val okCat = selectedCat == "Tutti" || f.cat.equals(selectedCat, ignoreCase = true)
            val okYear = selectedYear == "Tutti" || f.yearGroup.equals(selectedYear, ignoreCase = true)
            val okCourse = selectedCourse.isBlank() || f.course.equals(selectedCourse, ignoreCase = true)
            val okProf = selectedProf.isBlank() || f.prof.equals(selectedProf, ignoreCase = true)
            val okSubpath = selectedSubpath.isBlank() ||
                f.subpath.equals(selectedSubpath, ignoreCase = true) ||
                f.subpath.startsWith("$selectedSubpath/", ignoreCase = true) ||
                f.subpath.endsWith("/$selectedSubpath", ignoreCase = true)
            okCat && okYear && okCourse && okProf && okSubpath
        }
        return when (sortOrder) {
            ArchiveSortOrder.DEFAULT -> filtered
            ArchiveSortOrder.RECENT -> filtered.sortedWith(
                compareByDescending<CatalogFile> { it.dateIso }
                    .thenBy { it.name.lowercase(Locale.ITALIAN) }
            )
            ArchiveSortOrder.NAME_AZ -> filtered.sortedWith { a, b ->
                ContentHelpers.compareNatural(a.name, b.name)
            }
            ArchiveSortOrder.SMALLEST -> filtered.sortedBy { it.size }
            ArchiveSortOrder.LARGEST -> filtered.sortedByDescending { it.size }
        }
    }

    val filteredCatalog = remember(
        allFiles, selectedCat, selectedYear, selectedCourse, selectedProf, selectedSubpath, sortOrder,
    ) {
        applyFiltersAndSort(allFiles)
    }

    val filteredSearch = remember(
        searchResults, selectedCat, selectedYear, selectedCourse, selectedProf, selectedSubpath, sortOrder,
    ) {
        applyFiltersAndSort(searchResults)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Spacer(Modifier.height(8.dp))
        UninaTopBar(title = "Archivio", modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(8.dp))
        UninaSearchPill(
            value = query,
            onValueChange = { query = it },
            placeholder = "Cerca file, corsi, sigle o docenti",
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(14.dp))

        if (query.isNotBlank()) {
            // Modalità ricerca (Nomi e corsi / Dentro i PDF)
            PillSegmentedControl(
                options = listOf("Nomi e corsi", "Dentro i PDF"),
                selectedIndex = if (fullTextMode) 1 else 0,
                onSelect = { fullTextMode = it == 1 },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(12.dp))

            if (fullTextMode) {
                Text(
                    text = "${pluralIt(fullTextResults.size, "risultato", "risultati")} nei file salvati sul telefono",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(6.dp))
                if (fullTextResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        UninaEmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = "Nessuna corrispondenza nei PDF",
                            subtitle = if (offlineFiles.isEmpty()) {
                                "Apri prima almeno un PDF o file Markdown: viene salvato offline e il testo diventa cercabile."
                            } else {
                                "Prova con un termine più breve o diverso."
                            },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                        itemsIndexed(fullTextResults, key = { idx, m -> "${m.urlPath}_${m.pageNumber}_$idx" }) { idx, match ->
                            FullTextResultRow(
                                match = match,
                                query = query,
                                showTopDivider = idx > 0,
                                onClick = {
                                    val target = filesByPath[match.urlPath] ?: CatalogFile(
                                        urlPath = match.urlPath,
                                        name = match.fileName,
                                        ext = "." + match.fileName.substringAfterLast('.', "pdf").lowercase(),
                                        size = 0L,
                                        yearGroup = "",
                                        course = match.course,
                                        prof = "",
                                        cat = "",
                                        subpath = "",
                                        dateIso = "",
                                        dateDisplay = "",
                                    )
                                    onOpenFile(target, ContentHelpers.fullTextPageToZeroBasedIndex(match.pageNumber))
                                },
                            )
                        }
                    }
                }
            } else {
                ArchiveCategoryAndFilterBar(
                    selectedCat = selectedCat,
                    activeAdvancedCount = activeAdvancedCount,
                    onOpenFilters = { showFiltersSheet = true },
                    onSelectCat = {
                        selectedCat = it
                        visibleLimit = 80
                    },
                )
                if (activeAdvancedCount > 0) {
                    ActiveArchiveFilterPills(
                        selectedYear = selectedYear,
                        selectedCourse = selectedCourse,
                        selectedProf = selectedProf,
                        selectedSubpath = selectedSubpath,
                        sortOrder = sortOrder,
                        groupByFolder = groupByFolder,
                        onClearYear = { selectedYear = "Tutti"; selectedCourse = ""; selectedProf = "" },
                        onClearCourse = { selectedCourse = ""; selectedProf = ""; selectedSubpath = "" },
                        onClearProf = { selectedProf = "" },
                        onClearSubpath = { selectedSubpath = "" },
                        onClearSort = { sortOrderName = ArchiveSortOrder.DEFAULT.name },
                        onClearGroup = { groupByFolder = false },
                        onClearAll = {
                            selectedYear = "Tutti"
                            selectedCourse = ""
                            selectedProf = ""
                            selectedSubpath = ""
                            sortOrderName = ArchiveSortOrder.DEFAULT.name
                            groupByFolder = false
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (filteredSearch.size == 1) {
                        "1 documento trovato"
                    } else {
                        "${numFmt.format(filteredSearch.size)} documenti trovati"
                    },
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(4.dp))
                if (filteredSearch.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        UninaEmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = "Nessun documento trovato",
                            subtitle = "Prova a cercare per sigla corso (es. ADE, APSD, BD, POO), argomento o rimuovi un filtro.",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            if (activeAdvancedCount > 0 || selectedCat != "Tutti") {
                                UninaPillButton(
                                    text = "Azzera filtri",
                                    primary = true,
                                    onClick = {
                                        selectedCat = "Tutti"
                                        selectedYear = "Tutti"
                                        selectedCourse = ""
                                        selectedProf = ""
                                        selectedSubpath = ""
                                        sortOrderName = ArchiveSortOrder.DEFAULT.name
                                        groupByFolder = false
                                    },
                                )
                            }
                        }
                    }
                } else {
                    ArchiveFileList(
                        files = filteredSearch,
                        visibleLimit = visibleLimit,
                        groupByFolder = groupByFolder,
                        favorites = favorites,
                        onOpenFile = { onOpenFile(it, null) },
                        onToggleFavorite = onToggleFavorite,
                        onLoadMore = { visibleLimit += 80 },
                    )
                }
            }
        } else {
            // Modalità sfoglia (Catalogo / Offline / Preferiti)
            PillSegmentedControl(
                options = listOf("Catalogo", "Offline", "Preferiti"),
                selectedIndex = tabIdx,
                onSelect = {
                    tabIdx = it
                    visibleLimit = 80
                },
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            when (tabIdx) {
                0 -> {
                    Spacer(Modifier.height(12.dp))
                    ArchiveCategoryAndFilterBar(
                        selectedCat = selectedCat,
                        activeAdvancedCount = activeAdvancedCount,
                        onOpenFilters = { showFiltersSheet = true },
                        onSelectCat = {
                            selectedCat = it
                            visibleLimit = 80
                        },
                    )
                    if (activeAdvancedCount > 0) {
                        ActiveArchiveFilterPills(
                            selectedYear = selectedYear,
                            selectedCourse = selectedCourse,
                            selectedProf = selectedProf,
                            selectedSubpath = selectedSubpath,
                            sortOrder = sortOrder,
                            groupByFolder = groupByFolder,
                            onClearYear = { selectedYear = "Tutti"; selectedCourse = ""; selectedProf = "" },
                            onClearCourse = { selectedCourse = ""; selectedProf = ""; selectedSubpath = "" },
                            onClearProf = { selectedProf = "" },
                            onClearSubpath = { selectedSubpath = "" },
                            onClearSort = { sortOrderName = ArchiveSortOrder.DEFAULT.name },
                            onClearGroup = { groupByFolder = false },
                            onClearAll = {
                                selectedYear = "Tutti"
                                selectedCourse = ""
                                selectedProf = ""
                                selectedSubpath = ""
                                sortOrderName = ArchiveSortOrder.DEFAULT.name
                                groupByFolder = false
                            },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (filteredCatalog.size == 1) {
                            "1 documento"
                        } else {
                            "${numFmt.format(filteredCatalog.size)} documenti"
                        },
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    if (filteredCatalog.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            UninaEmptyState(
                                icon = Icons.Rounded.SearchOff,
                                title = "Nessun documento",
                                subtitle = "Cambia categoria o azzera i filtri attivi.",
                                modifier = Modifier.padding(horizontal = 20.dp),
                            ) {
                                if (activeAdvancedCount > 0 || selectedCat != "Tutti") {
                                    UninaPillButton(
                                        text = "Azzera filtri",
                                        primary = true,
                                        onClick = {
                                            selectedCat = "Tutti"
                                            selectedYear = "Tutti"
                                            selectedCourse = ""
                                            selectedProf = ""
                                            selectedSubpath = ""
                                            sortOrderName = ArchiveSortOrder.DEFAULT.name
                                            groupByFolder = false
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        ArchiveFileList(
                            files = filteredCatalog,
                            visibleLimit = visibleLimit,
                            groupByFolder = groupByFolder,
                            favorites = favorites,
                            onOpenFile = { onOpenFile(it, null) },
                            onToggleFavorite = onToggleFavorite,
                            onLoadMore = { visibleLimit += 80 },
                        )
                    }
                }

                1 -> {
                    Spacer(Modifier.height(14.dp))
                    if (offlineFiles.isEmpty()) {
                        UninaEmptyState(
                            icon = Icons.Rounded.CloudDone,
                            title = "Nessun file salvato",
                            subtitle = "I file che apri restano qui e si leggono anche senza rete. Il testo dei PDF diventa cercabile.",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    } else {
                        val offlineCourseStats = remember(offlineFiles) {
                            offlineFiles
                                .groupBy { it.course.ifBlank { "Altri file" } }
                                .map { (courseName, list) ->
                                    Triple(courseName, list.size, list.sumOf { it.sizeBytes })
                                }
                                .sortedByDescending { it.third }
                        }
                        LaunchedEffect(offlineCourseStats, offlineCourseFilter) {
                            if (offlineCourseFilter.isNotBlank() &&
                                offlineCourseStats.none { it.first == offlineCourseFilter }
                            ) {
                                offlineCourseFilter = ""
                            }
                        }
                        val filteredOffline = remember(offlineFiles, offlineCourseFilter) {
                            if (offlineCourseFilter.isBlank()) {
                                offlineFiles
                            } else {
                                offlineFiles.filter { it.course.ifBlank { "Altri file" } == offlineCourseFilter }
                            }
                        }
                        val totalBytes = offlineFiles.sumOf { it.sizeBytes }
                        val filteredBytes = filteredOffline.sumOf { it.sizeBytes }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${pluralIt(filteredOffline.size, "file salvato", "file salvati")} · ${ContentHelpers.formatBytes(filteredBytes)}",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (offlineCourseFilter.isNotBlank()) {
                                    Text(
                                        text = "Totale offline: ${ContentHelpers.formatBytes(totalBytes)}",
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            UninaActionPill(
                                text = "Libera spazio",
                                icon = Icons.Rounded.DeleteOutline,
                                onClick = { showClearOfflineDialog = true },
                            )
                        }

                        if (offlineCourseStats.size > 1) {
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                item(key = "__off_all__") {
                                    UninaFilterChip(
                                        label = "Tutti (${offlineFiles.size})",
                                        selected = offlineCourseFilter.isBlank(),
                                        onClick = { offlineCourseFilter = "" },
                                    )
                                }
                                items(offlineCourseStats, key = { it.first }) { (courseName, _, bytes) ->
                                    UninaFilterChip(
                                        label = "${CoursePalette.shortName(courseName)} (${ContentHelpers.formatBytes(bytes)})",
                                        selected = offlineCourseFilter == courseName,
                                        onClick = {
                                            offlineCourseFilter = if (offlineCourseFilter == courseName) "" else courseName
                                        },
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                            itemsIndexed(filteredOffline, key = { _, off -> off.urlPath }) { idx, off ->
                                val resolved = filesByPath[off.urlPath] ?: CatalogFile(
                                    urlPath = off.urlPath,
                                    name = off.fileName,
                                    ext = "." + off.fileName.substringAfterLast('.', "").lowercase(),
                                    size = off.sizeBytes,
                                    yearGroup = "",
                                    course = off.course,
                                    prof = "",
                                    cat = "",
                                    subpath = "",
                                    dateIso = "",
                                    dateDisplay = "",
                                )
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (idx > 0) UninaDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenFile(resolved, null) }
                                            .padding(vertical = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        UninaFileIconTile(icon = fileIconFor(resolved.ext))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = cleanDisplayFileName(off.fileName),
                                                fontFamily = ArchivoFonts.body,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.5.sp,
                                                lineHeight = 20.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = listOfNotNull(
                                                    off.course.takeIf { it.isNotBlank() },
                                                    ContentHelpers.formatBytes(off.sizeBytes),
                                                ).joinToString(" · "),
                                                fontFamily = ArchivoFonts.body,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteOffline(off.urlPath) },
                                            modifier = Modifier.size(44.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Rimuovi dal telefono",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = "I file che apri restano qui e si leggono anche senza rete. Il testo dei PDF diventa cercabile.",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (showClearOfflineDialog) {
                            val selectedCourse = offlineCourseFilter
                            val hasCourseFilter = selectedCourse.isNotBlank()
                            val courseDbKey = if (selectedCourse == "Altri file") "" else selectedCourse
                            val courseDisplay = if (selectedCourse == "Altri file") "Altri file" else CoursePalette.shortName(selectedCourse)
                            AlertDialog(
                                onDismissRequest = { showClearOfflineDialog = false },
                                title = {
                                    Text(
                                        text = if (hasCourseFilter) {
                                            "Rimuovere i file di $courseDisplay?"
                                        } else {
                                            "Liberare tutta la memoria offline?"
                                        },
                                        fontFamily = ArchivoFonts.displayWide,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (hasCourseFilter) {
                                            "Verranno rimossi ${pluralIt(filteredOffline.size, "file", "file")} (${ContentHelpers.formatBytes(filteredBytes)}) salvati sul telefono per $selectedCourse. Preferiti e progressi di studio restano intatti."
                                        } else {
                                            "Verranno rimossi tutti i ${pluralIt(offlineFiles.size, "file salvato", "file salvati")} (${ContentHelpers.formatBytes(totalBytes)}) dal telefono. Preferiti e progressi di studio restano intatti."
                                        },
                                        fontFamily = ArchivoFonts.body,
                                    )
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            showClearOfflineDialog = false
                                            if (hasCourseFilter) {
                                                onDeleteOfflineCourse(courseDbKey)
                                                offlineCourseFilter = ""
                                            } else {
                                                onClearAllOffline()
                                            }
                                        },
                                    ) {
                                        Text(
                                            text = if (hasCourseFilter) "Rimuovi gruppo" else "Rimuovi tutto",
                                            color = LocalDesignColors.current.err,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showClearOfflineDialog = false }) {
                                        Text("Annulla")
                                    }
                                },
                            )
                        }
                    }
                }

                else -> {
                    Spacer(Modifier.height(14.dp))
                    val favFiles = remember(allFiles, favorites) {
                        allFiles.filter { it.urlPath in favorites }
                    }
                    if (favFiles.isEmpty()) {
                        UninaEmptyState(
                            icon = Icons.Rounded.BookmarkBorder,
                            title = "Nessun preferito",
                            subtitle = "Tocca il segnalibro su una slide o su una traccia per ritrovarla qui.",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    } else {
                        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                            itemsIndexed(favFiles, key = { _, f -> f.urlPath }) { idx, f ->
                                ArchiveFileRow(
                                    file = f,
                                    isFavorite = true,
                                    showTopDivider = idx > 0,
                                    onOpen = { onOpenFile(f, null) },
                                    onToggleFavorite = { onToggleFavorite(f.urlPath) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFiltersSheet) {
        val baseForCounts = if (query.isNotBlank()) searchResults else allFiles
        val previewCount = if (query.isNotBlank()) filteredSearch.size else filteredCatalog.size
        ArchiveFiltersBottomSheet(
            sourceFiles = baseForCounts,
            selectedCat = selectedCat,
            selectedYear = selectedYear,
            selectedCourse = selectedCourse,
            selectedProf = selectedProf,
            sortOrder = sortOrder,
            groupByFolder = groupByFolder,
            matchingCount = previewCount,
            onSelectYear = { yr ->
                selectedYear = yr
                var effectiveCourse = selectedCourse
                if (effectiveCourse.isNotBlank()) {
                    val stillValid = baseForCounts.any {
                        (yr == "Tutti" || it.yearGroup.equals(yr, true)) && it.course.equals(effectiveCourse, true)
                    }
                    if (!stillValid) {
                        selectedCourse = ""
                        effectiveCourse = ""
                        selectedSubpath = ""
                    }
                }
                if (selectedProf.isNotBlank()) {
                    val profStillValid = baseForCounts.any {
                        (yr == "Tutti" || it.yearGroup.equals(yr, true)) &&
                            (effectiveCourse.isBlank() || it.course.equals(effectiveCourse, true)) &&
                            it.prof.equals(selectedProf, true)
                    }
                    if (!profStillValid) {
                        selectedProf = ""
                    }
                }
                visibleLimit = 80
            },
            onSelectCourse = { cr ->
                selectedCourse = cr
                selectedSubpath = ""
                if (selectedProf.isNotBlank()) {
                    val stillValid = baseForCounts.any {
                        (cr.isBlank() || it.course.equals(cr, true)) && it.prof.equals(selectedProf, true)
                    }
                    if (!stillValid) selectedProf = ""
                }
                visibleLimit = 80
            },
            onSelectProf = { pr ->
                selectedProf = pr
                visibleLimit = 80
            },
            onSelectSort = { sortOrderName = it.name },
            onToggleGroup = { groupByFolder = it },
            onReset = {
                selectedYear = "Tutti"
                selectedCourse = ""
                selectedProf = ""
                selectedSubpath = ""
                sortOrderName = ArchiveSortOrder.DEFAULT.name
                groupByFolder = false
                visibleLimit = 80
            },
            onDismiss = { showFiltersSheet = false },
        )
    }
}

@Composable
private fun ArchiveCategoryAndFilterBar(
    selectedCat: String,
    activeAdvancedCount: Int,
    onOpenFilters: () -> Unit,
    onSelectCat: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "__filters__") {
            UninaFilterChip(
                label = if (activeAdvancedCount > 0) "Filtri ($activeAdvancedCount)" else "Filtri",
                selected = activeAdvancedCount > 0,
                leadingIcon = Icons.Rounded.Tune,
                onClick = onOpenFilters,
            )
        }
        items(ARCHIVE_CATS, key = { it.first }) { (catKey, catLabel) ->
            UninaFilterChip(
                label = catLabel,
                selected = selectedCat == catKey,
                onClick = { onSelectCat(catKey) },
            )
        }
    }
}

@Composable
private fun ActiveArchiveFilterPills(
    selectedYear: String,
    selectedCourse: String,
    selectedProf: String,
    selectedSubpath: String,
    sortOrder: ArchiveSortOrder,
    groupByFolder: Boolean,
    onClearYear: () -> Unit,
    onClearCourse: () -> Unit,
    onClearProf: () -> Unit,
    onClearSubpath: () -> Unit,
    onClearSort: () -> Unit,
    onClearGroup: () -> Unit,
    onClearAll: () -> Unit,
) {
    val pills = buildList<Pair<String, () -> Unit>> {
        if (selectedYear != "Tutti") add(yearShortIt(selectedYear) to onClearYear)
        if (selectedCourse.isNotBlank()) add(CoursePalette.shortName(selectedCourse) to onClearCourse)
        if (selectedProf.isNotBlank()) add(ContentHelpers.cleanProfName(selectedProf) to onClearProf)
        if (selectedSubpath.isNotBlank()) add(selectedSubpath to onClearSubpath)
        if (sortOrder != ArchiveSortOrder.DEFAULT) add(sortOrder.label to onClearSort)
        if (groupByFolder) add("Per cartella" to onClearGroup)
    }
    if (pills.isEmpty()) return

    Spacer(Modifier.height(8.dp))
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(pills, key = { it.first }) { (label, onRemove) ->
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onRemove)
                    .padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = label,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Rimuovi $label",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (pills.size >= 2) {
            item(key = "__clear_all__") {
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(LocalDesignColors.current.tile)
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Azzera",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchiveFileList(
    files: List<CatalogFile>,
    visibleLimit: Int,
    groupByFolder: Boolean,
    favorites: Set<String>,
    onOpenFile: (CatalogFile) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onLoadMore: () -> Unit,
) {
    val shown = remember(files, visibleLimit) { files.take(visibleLimit) }

    if (groupByFolder) {
        val grouped = remember(shown) {
            shown.groupBy { f ->
                listOfNotNull(
                    f.course.takeIf { it.isNotBlank() },
                    ContentHelpers.cleanProfName(f.prof).takeIf { it.isNotBlank() },
                    f.subpath.takeIf { it.isNotBlank() } ?: categoryDisplayIt(f.cat).takeIf { it.isNotBlank() },
                ).joinToString(" › ")
            }.entries.toList()
        }
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            grouped.forEachIndexed { gIdx, (folderTitle, groupFiles) ->
                item(key = "grp_${gIdx}_$folderTitle") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (gIdx == 0) 6.dp else 20.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = folderTitle.ifBlank { "Cartella" },
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${groupFiles.size}",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                itemsIndexed(groupFiles, key = { _, f -> f.urlPath }) { idx, f ->
                    ArchiveFileRow(
                        file = f,
                        isFavorite = f.urlPath in favorites,
                        showTopDivider = idx > 0,
                        onOpen = { onOpenFile(f) },
                        onToggleFavorite = { onToggleFavorite(f.urlPath) },
                    )
                }
            }
            if (files.size > visibleLimit) {
                item(key = "__more_grp__") {
                    Spacer(Modifier.height(12.dp))
                    UninaPillButton(
                        text = "Mostra altri (${(files.size - visibleLimit).coerceAtMost(80)})",
                        onClick = onLoadMore,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    } else {
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            itemsIndexed(shown, key = { _, f -> f.urlPath }) { idx, f ->
                ArchiveFileRow(
                    file = f,
                    isFavorite = f.urlPath in favorites,
                    showTopDivider = idx > 0,
                    onOpen = { onOpenFile(f) },
                    onToggleFavorite = { onToggleFavorite(f.urlPath) },
                )
            }
            if (files.size > visibleLimit) {
                item(key = "__more__") {
                    Spacer(Modifier.height(12.dp))
                    UninaPillButton(
                        text = "Mostra altri (${(files.size - visibleLimit).coerceAtMost(80)})",
                        onClick = onLoadMore,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ArchiveFiltersBottomSheet(
    sourceFiles: List<CatalogFile>,
    selectedCat: String,
    selectedYear: String,
    selectedCourse: String,
    selectedProf: String,
    sortOrder: ArchiveSortOrder,
    groupByFolder: Boolean,
    matchingCount: Int,
    onSelectYear: (String) -> Unit,
    onSelectCourse: (String) -> Unit,
    onSelectProf: (String) -> Unit,
    onSelectSort: (ArchiveSortOrder) -> Unit,
    onToggleGroup: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.ITALIAN) }

    val catScoped = remember(sourceFiles, selectedCat) {
        if (selectedCat == "Tutti") sourceFiles else sourceFiles.filter { it.cat.equals(selectedCat, true) }
    }
    val yearScoped = remember(catScoped, selectedYear) {
        if (selectedYear == "Tutti") catScoped else catScoped.filter { it.yearGroup.equals(selectedYear, true) }
    }
    val courseCounts = remember(yearScoped) {
        yearScoped
            .filter { it.course.isNotBlank() }
            .groupingBy { it.course }
            .eachCount()
            .entries
            .sortedBy { it.key }
    }
    val courseScoped = remember(yearScoped, selectedCourse) {
        if (selectedCourse.isBlank()) yearScoped else yearScoped.filter { it.course.equals(selectedCourse, true) }
    }
    val profCounts = remember(courseScoped) {
        courseScoped
            .filter { it.prof.isNotBlank() }
            .groupingBy { it.prof }
            .eachCount()
            .entries
            .sortedBy { ContentHelpers.cleanProfName(it.key) }
    }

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
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = "Filtra e ordina",
                fontFamily = ArchivoFonts.displayWide,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            // Anno
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Anno",
                fontFamily = ArchivoFonts.body,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ARCHIVE_YEAR_OPTIONS, key = { it.first }) { (yrKey, yrLabel) ->
                    UninaFilterChip(
                        label = yrLabel,
                        selected = selectedYear == yrKey,
                        onClick = { onSelectYear(yrKey) },
                    )
                }
            }

            // Corso (a cascata sull'anno)
            if (courseCounts.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Corso",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "__all_courses__") {
                        UninaFilterChip(
                            label = "Tutti i corsi",
                            selected = selectedCourse.isBlank(),
                            onClick = { onSelectCourse("") },
                        )
                    }
                    items(courseCounts, key = { it.key }) { (courseName, cnt) ->
                        UninaFilterChip(
                            label = "${CoursePalette.shortName(courseName)} ($cnt)",
                            selected = selectedCourse.equals(courseName, true),
                            onClick = { onSelectCourse(courseName) },
                        )
                    }
                }
            }

            // Docente (a cascata su anno/corso)
            if (profCounts.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Docente",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "__all_profs__") {
                        UninaFilterChip(
                            label = "Tutti i docenti",
                            selected = selectedProf.isBlank(),
                            onClick = { onSelectProf("") },
                        )
                    }
                    items(profCounts, key = { it.key }) { (profName, cnt) ->
                        UninaFilterChip(
                            label = "${ContentHelpers.cleanProfName(profName)} ($cnt)",
                            selected = selectedProf.equals(profName, true),
                            onClick = { onSelectProf(profName) },
                        )
                    }
                }
            }

            // Ordinamento
            Spacer(Modifier.height(18.dp))
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Ordinamento",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ArchiveSortOrder.entries.forEach { order ->
                        UninaFilterChip(
                            label = order.label,
                            selected = sortOrder == order,
                            onClick = { onSelectSort(order) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                UninaSwitchRow(
                    title = "Raggruppa per cartella",
                    subtitle = "Mostra intestazioni per corso, docente e sottocartella",
                    checked = groupByFolder,
                    onCheckedChange = onToggleGroup,
                    showTopDivider = false,
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UninaPillButton(
                        text = "Azzera",
                        onClick = onReset,
                        modifier = Modifier.weight(1f),
                    )
                    UninaPillButton(
                        text = "Mostra ${numFmt.format(matchingCount)} file",
                        primary = true,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1.4f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchiveFileRow(
    file: CatalogFile,
    isFavorite: Boolean,
    showTopDivider: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showTopDivider) UninaDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            UninaFileIconTile(icon = fileIconFor(file.ext))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = cleanDisplayFileName(file.name),
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val cleanProf = ContentHelpers.cleanProfName(file.prof)
                val line1 = listOfNotNull(
                    file.course.takeIf { it.isNotBlank() }?.let { CoursePalette.shortName(it) },
                    cleanProf.takeIf { it.isNotBlank() },
                    file.subpath.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                val line2 = listOfNotNull(
                    categoryDisplayIt(file.cat).takeIf { it.isNotBlank() },
                    file.dateDisplay.takeIf { it.isNotBlank() },
                    if (file.size > 0) ContentHelpers.formatBytes(file.size) else null,
                ).joinToString(" · ")
                if (line1.isNotBlank()) {
                    Text(
                        text = line1,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (line2.isNotBlank()) {
                    Text(
                        text = line2,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(44.dp)) {
                Icon(
                    if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Preferito",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FullTextResultRow(
    match: FullTextMatch,
    query: String,
    showTopDivider: Boolean,
    onClick: () -> Unit,
) {
    val ext = LocalDesignColors.current
    val tokens = remember(query) {
        query.trim().split(Regex("\\s+")).filter { it.length >= 2 }
    }
    val highlighted = remember(match.snippet, tokens, ext.highlightBg, ext.onHighlight) {
        buildAnnotatedString {
            val raw = match.snippet.replace("[[", "").replace("]]", "")
            if (tokens.isEmpty()) {
                append(raw)
            } else {
                val pattern = Regex(tokens.joinToString("|") { Regex.escape(it) }, RegexOption.IGNORE_CASE)
                var cursor = 0
                for (m in pattern.findAll(raw)) {
                    if (m.range.first > cursor) append(raw.substring(cursor, m.range.first))
                    withStyle(SpanStyle(background = ext.highlightBg, color = ext.onHighlight, fontWeight = FontWeight.SemiBold)) {
                        append(raw.substring(m.range.first, m.range.last + 1))
                    }
                    cursor = m.range.last + 1
                }
                if (cursor < raw.length) append(raw.substring(cursor))
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showTopDivider) UninaDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = cleanDisplayFileName(match.fileName),
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = ContentHelpers.formatFullTextPageLabel(match.pageNumber),
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Text(
                text = highlighted,
                fontFamily = ArchivoFonts.body,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
