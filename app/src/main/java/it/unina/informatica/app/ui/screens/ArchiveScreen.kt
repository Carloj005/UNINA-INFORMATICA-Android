package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.SearchOff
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
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFileIconTile
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSearchPill
import it.unina.informatica.app.ui.components.UninaTopBar
import it.unina.informatica.app.ui.components.categoryDisplayIt
import it.unina.informatica.app.ui.components.cleanDisplayFileName
import it.unina.informatica.app.ui.components.fileIconFor
import it.unina.informatica.app.ui.components.pluralIt
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.LocalDesignColors
import java.text.NumberFormat
import java.util.Locale

private val ARCHIVE_CATS = listOf(
    "Tutti" to "Tutti",
    "slides" to "Slide",
    "appunti" to "Appunti",
    "esami/scritto" to "Tracce scritte",
    "esami/orale" to "Orali",
    "esercizi" to "Esercizi",
    "progetti" to "Progetti",
    "libri" to "Libri",
)

@Composable
fun ArchiveScreen(
    allFiles: List<CatalogFile>,
    searchResults: List<CatalogFile>,
    fullTextResults: List<FullTextMatch>,
    offlineFiles: List<OfflineFileEntity>,
    favorites: Set<String>,
    onSearch: (query: String, fullText: Boolean) -> Unit,
    onOpenFile: (CatalogFile, Int?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteOffline: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var fullTextMode by rememberSaveable { mutableStateOf(false) }
    var tabIdx by rememberSaveable { mutableIntStateOf(0) } // 0 = Catalogo, 1 = Offline, 2 = Preferiti
    var selectedCat by rememberSaveable { mutableStateOf("Tutti") }
    var visibleLimit by rememberSaveable { mutableIntStateOf(80) }

    LaunchedEffect(query, fullTextMode) {
        visibleLimit = 80
        onSearch(query, fullTextMode)
    }

    val filesByPath = remember(allFiles) { allFiles.associateBy { it.urlPath } }
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.ITALIAN) }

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
            placeholder = "Cerca file, corsi, docenti",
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
            Spacer(Modifier.height(14.dp))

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
                                    onOpenFile(target, match.pageNumber)
                                },
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "${numFmt.format(searchResults.size)} documenti trovati",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(4.dp))
                if (searchResults.isEmpty()) {
                    UninaEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "Nessun documento trovato",
                        subtitle = "Prova a cercare per sigla corso, argomento o cognome del docente.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                        itemsIndexed(searchResults.take(visibleLimit), key = { _, f -> f.urlPath }) { idx, f ->
                            ArchiveFileRow(
                                file = f,
                                isFavorite = f.urlPath in favorites,
                                showTopDivider = idx > 0,
                                onOpen = { onOpenFile(f, null) },
                                onToggleFavorite = { onToggleFavorite(f.urlPath) },
                            )
                        }
                    }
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
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(ARCHIVE_CATS) { (catKey, catLabel) ->
                            UninaFilterChip(
                                label = catLabel,
                                selected = selectedCat == catKey,
                                onClick = {
                                    selectedCat = catKey
                                    visibleLimit = 80
                                },
                            )
                        }
                    }
                    val list = remember(allFiles, selectedCat) {
                        if (selectedCat == "Tutti") allFiles
                        else allFiles.filter { it.cat.equals(selectedCat, ignoreCase = true) }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "${numFmt.format(list.size)} documenti",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    if (list.isEmpty()) {
                        UninaEmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = "Nessun documento",
                            subtitle = "Sincronizza dalla schermata Oggi o cambia categoria.",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    } else {
                        val shown = list.take(visibleLimit)
                        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                            itemsIndexed(shown, key = { _, f -> f.urlPath }) { idx, f ->
                                ArchiveFileRow(
                                    file = f,
                                    isFavorite = f.urlPath in favorites,
                                    showTopDivider = idx > 0,
                                    onOpen = { onOpenFile(f, null) },
                                    onToggleFavorite = { onToggleFavorite(f.urlPath) },
                                )
                            }
                            if (list.size > visibleLimit) {
                                item {
                                    Spacer(Modifier.height(12.dp))
                                    UninaPillButton(
                                        text = "Mostra altri (${(list.size - visibleLimit).coerceAtMost(80)})",
                                        onClick = { visibleLimit += 80 },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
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
                        val totalBytes = offlineFiles.sumOf { it.sizeBytes }
                        Text(
                            text = "${pluralIt(offlineFiles.size, "file salvato", "file salvati")}, ${ContentHelpers.formatBytes(totalBytes)} occupati",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                            itemsIndexed(offlineFiles, key = { _, off -> off.urlPath }) { idx, off ->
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
                                                ).joinToString(", "),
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
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            UninaFileIconTile(icon = fileIconFor(file.ext))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                val meta = listOfNotNull(
                    file.course.takeIf { it.isNotBlank() } ?: categoryDisplayIt(file.cat).takeIf { it.isNotBlank() },
                    if (file.size > 0) ContentHelpers.formatBytes(file.size) else null,
                ).joinToString(", ")
                Text(
                    text = meta,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
                    text = "pag. ${match.pageNumber + 1}",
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
