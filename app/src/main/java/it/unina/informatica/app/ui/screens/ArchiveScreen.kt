package it.unina.informatica.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.unina.informatica.app.data.local.OfflineFileEntity
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.FullTextMatch
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.components.EmptyStateCard
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.SystemIntents

@Composable
fun ArchiveScreen(
    allFiles: List<CatalogFile>,
    searchResults: List<CatalogFile>,
    fullTextResults: List<FullTextMatch>,
    offlineFiles: List<OfflineFileEntity>,
    favorites: Set<String>,
    onSearch: (query: String, fullTextOffline: Boolean) -> Unit,
    onOpenFile: (CatalogFile, Int?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteOffline: (String) -> Unit,
) {
    val context = LocalContext.current
    var sectionIndex by remember { mutableIntStateOf(0) } // 0=Catalogo, 1=Offline, 2=Preferiti
    var query by remember { mutableStateOf("") }
    var fullTextMode by remember { mutableStateOf(false) }

    LaunchedEffect(query, fullTextMode) {
        onSearch(query, fullTextMode)
    }

    val offlinePathSet = remember(offlineFiles) { offlineFiles.map { it.urlPath }.toSet() }
    val filesByPath = remember(allFiles) { allFiles.associateBy { it.urlPath } }
    val totalOfflineBytes = remember(offlineFiles) { offlineFiles.sumOf { it.sizeBytes } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Archivio & Libreria Offline", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Catalogo (${allFiles.size})", "Offline (${offlineFiles.size})", "Preferiti (${favorites.size})")
                .forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = sectionIndex == idx,
                        onClick = { sectionIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 3),
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
        }

        if (sectionIndex == 0) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text(if (fullTextMode) "Cerca testo dentro PDF/MD scaricati (es. Bellman-Ford)..." else "Cerca file, corsi, docenti (es. reti, apsd, sql)...")
                },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Clear, "Pulisci") }
                    }
                },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = !fullTextMode,
                    onClick = { fullTextMode = false },
                    label = { Text("Nomi file & corsi") },
                )
                FilterChip(
                    selected = fullTextMode,
                    onClick = { fullTextMode = true },
                    label = { Text("Dentro PDF/MD offline (${offlineFiles.size})") },
                )
            }

            if (fullTextMode) {
                if (query.isBlank()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Search,
                        title = "Ricerca Full-Text Offline",
                        subtitle = "Digita un argomento (es. Dijkstra, 3NF, deadlock) per trovare la pagina esatta nei PDF e Markdown salvati sul dispositivo.",
                    )
                } else if (fullTextResults.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Description,
                        title = "Nessuna corrispondenza trovata",
                        subtitle = "Apri o salva offline più PDF per indicizzarne automaticamente il testo in locale.",
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(fullTextResults) { hit ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        filesByPath[hit.urlPath]?.let { onOpenFile(it, (hit.pageNumber - 1).coerceAtLeast(0)) }
                                    },
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(hit.fileName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        InfoBadge(
                                            text = "Pag. ${hit.pageNumber}",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                    Text(hit.course, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(hit.snippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            } else {
                val displayList = if (query.isBlank()) allFiles.take(80) else searchResults
                if (displayList.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Search,
                        title = "Nessun file trovato",
                        subtitle = "Prova con una sigla (es. rpd, apsd, tecweb) o il cognome del docente.",
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(displayList, key = { it.urlPath }) { file ->
                            FileListRow(
                                file = file,
                                isOffline = file.urlPath in offlinePathSet,
                                isFavorite = file.urlPath in favorites,
                                onOpen = { onOpenFile(file, null) },
                                onToggleFavorite = { onToggleFavorite(file.urlPath) },
                                onShare = {
                                    SystemIntents.shareText(
                                        context,
                                        file.name,
                                        "${file.name} (${file.course})\nApri sul portale UNINA Informatica (anche da iOS/PC):\n${file.webPortalShareUrl}"
                                    )
                                },
                            )
                        }
                    }
                }
            }
        } else if (sectionIndex == 1) {
            Text(
                "Spazio occupato: ${ContentHelpers.formatBytes(totalOfflineBytes)} • Download selettivo (rispetta quota Git LFS)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (offlineFiles.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.CloudDone,
                    title = "Nessun file salvato offline",
                    subtitle = "Ogni PDF, codice o ZIP che apri viene salvato qui in cache persistente e indicizzato per la ricerca full-text.",
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(offlineFiles, key = { it.urlPath }) { off ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { filesByPath[off.urlPath]?.let { onOpenFile(it, null) } },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.CloudDone, null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(off.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${off.course} • ${ContentHelpers.formatBytes(off.sizeBytes)}" +
                                            if (off.fullTextIndexed) " • Testo indicizzato" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeleteOffline(off.urlPath) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Rimuovi offline")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val favFiles = remember(favorites, filesByPath) { favorites.mapNotNull { filesByPath[it] } }
            if (favFiles.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.BookmarkBorder,
                    title = "Nessun preferito salvato",
                    subtitle = "Tocca il segnalibro su una slide o traccia d'esame per ritrovarla qui subito.",
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(favFiles, key = { it.urlPath }) { file ->
                        FileListRow(
                            file = file,
                            isOffline = file.urlPath in offlinePathSet,
                            isFavorite = true,
                            onOpen = { onOpenFile(file, null) },
                            onToggleFavorite = { onToggleFavorite(file.urlPath) },
                            onShare = {
                                SystemIntents.shareText(context, file.name, "${file.name}\n${file.webPortalShareUrl}")
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FileListRow(
    file: CatalogFile,
    isOffline: Boolean,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
) {
    val icon = when {
        file.isPdf -> Icons.Rounded.PictureAsPdf
        file.isZip -> Icons.Rounded.FolderZip
        file.isImage -> Icons.Rounded.Image
        file.isCodeOrText -> Icons.Rounded.Code
        else -> Icons.Rounded.Description
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${file.course} • ${file.prof}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    InfoBadge(text = file.cat)
                    InfoBadge(text = ContentHelpers.formatBytes(file.size))
                    if (isOffline) {
                        InfoBadge(
                            text = "Offline",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Preferito",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Condividi")
            }
        }
    }
}
