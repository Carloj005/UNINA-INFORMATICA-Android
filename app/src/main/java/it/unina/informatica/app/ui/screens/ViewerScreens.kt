package it.unina.informatica.app.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.ZipEntryPreview
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.UninaRepository
import it.unina.informatica.app.ui.components.SystemIntents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileViewerScreen(
    file: CatalogFile,
    initialPage: Int?,
    pdfDarkMode: Boolean,
    repo: UninaRepository,
    onTogglePdfDarkMode: (Boolean) -> Unit,
    onSwitchFile: (CatalogFile) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var localFile by remember(file.urlPath) { mutableStateOf<File?>(null) }
    var downloadProgress by remember(file.urlPath) { mutableFloatStateOf(0f) }
    var errorMsg by remember(file.urlPath) { mutableStateOf<String?>(null) }
    var counterpart by remember(file.urlPath) { mutableStateOf<CatalogFile?>(null) }

    LaunchedEffect(file.urlPath) {
        errorMsg = null
        localFile = null
        runCatching {
            val siblings = repo.getCourseFilesSync(file.course)
            counterpart = ContentHelpers.findLanguageCounterpart(file, siblings)
            repo.ensureFileOffline(file) { done, total ->
                if (total > 0) downloadProgress = (done.toFloat() / total).coerceIn(0f, 1f)
            }
        }.onSuccess { downloaded ->
            localFile = downloaded
        }.onFailure { err ->
            errorMsg = err.message ?: "Errore download file"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                        Text(file.course, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
                actions = {
                    counterpart?.let { other ->
                        val isTargetIt = other.urlPath.contains("/italiano/", true)
                        IconButton(onClick = { onSwitchFile(other) }) {
                            Icon(Icons.Rounded.Translate, if (isTargetIt) "Versione Italiana" else "Versione Inglese")
                        }
                    }
                    if (file.isPdf) {
                        IconButton(onClick = { onTogglePdfDarkMode(!pdfDarkMode) }) {
                            Icon(
                                Icons.Rounded.Brightness4,
                                contentDescription = "Dark mode PDF",
                                tint = if (pdfDarkMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            SystemIntents.shareText(
                                context,
                                file.name,
                                "${file.name} (${file.course})\n${file.webPortalShareUrl}"
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Share, "Condividi")
                    }
                    IconButton(onClick = { SystemIntents.openCustomTab(context, file.githubBlobUrl) }) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Apri su GitHub")
                    }
                },
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                errorMsg != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Impossibile aprire il file", style = MaterialTheme.typography.titleMedium)
                        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        AssistChip(
                            onClick = { SystemIntents.openCustomTab(context, file.rawDownloadUrl) },
                            label = { Text("Apri nel browser") },
                        )
                    }
                }
                localFile == null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text("Download sicuro in cache offline...", style = MaterialTheme.typography.bodyMedium)
                        if (downloadProgress > 0f) {
                            LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth(0.7f))
                        }
                    }
                }
                file.isPdf -> {
                    NativePdfViewer(
                        file = file,
                        pdfFile = localFile!!,
                        initialPage = initialPage,
                        darkInvert = pdfDarkMode,
                        counterpart = counterpart,
                        onSwitchFile = onSwitchFile,
                        onPageChanged = { p, total ->
                            repo.saveReadingProgress(file, p, total)
                        },
                    )
                }
                file.isZip -> {
                    InAppZipExplorer(zipFile = localFile!!)
                }
                file.isImage -> {
                    ZoomableLocalImage(localFile = localFile!!)
                }
                file.isCodeOrText -> {
                    CodeAndMarkdownViewer(textFile = localFile!!, ext = file.ext)
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("File salvato offline (${ContentHelpers.formatBytes(localFile!!.length())})")
                        AssistChip(
                            onClick = { SystemIntents.openCustomTab(context, file.githubBlobUrl) },
                            label = { Text("Apri su GitHub") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NativePdfViewer(
    file: CatalogFile,
    pdfFile: File,
    initialPage: Int?,
    darkInvert: Boolean,
    counterpart: CatalogFile?,
    onSwitchFile: (CatalogFile) -> Unit,
    onPageChanged: suspend (page: Int, total: Int) -> Unit,
) {
    var renderer by remember(pdfFile.absolutePath) { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember(pdfFile.absolutePath) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember(pdfFile.absolutePath) { mutableIntStateOf(0) }
    var currentPage by remember(pdfFile.absolutePath) { mutableIntStateOf((initialPage ?: 0).coerceAtLeast(0)) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderError by remember(pdfFile.absolutePath) { mutableStateOf<String?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val pdfMutex = remember(pdfFile.absolutePath) { Mutex() }
    val context = LocalContext.current

    DisposableEffect(pdfFile.absolutePath) {
        val opened = runCatching {
            val descriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val r = PdfRenderer(descriptor)
            pfd = descriptor
            renderer = r
            pageCount = r.pageCount
            currentPage = currentPage.coerceIn(0, (r.pageCount - 1).coerceAtLeast(0))
            renderError = null
        }
        opened.onFailure { err ->
            renderError = err.message ?: "File PDF non leggibile o danneggiato"
        }
        onDispose {
            val r = renderer
            val d = pfd
            renderer = null
            pfd = null
            // Chiude in sicurezza senza conflitto con eventuali render attivi
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                pdfMutex.withLock {
                    runCatching { r?.close() }
                    runCatching { d?.close() }
                }
            }
        }
    }

    LaunchedEffect(renderer, currentPage) {
        val r = renderer ?: return@LaunchedEffect
        if (r.pageCount <= 0) return@LaunchedEffect
        val safePage = currentPage.coerceIn(0, r.pageCount - 1)
        val rendered = withContext(Dispatchers.IO) {
            pdfMutex.withLock {
                if (renderer !== r) return@withLock null
                runCatching {
                    r.openPage(safePage).use { page ->
                        val targetWidth = 1440
                        val ratio = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                        val targetHeight = (page.height * ratio).toInt().coerceIn(400, 3200)
                        val b = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        b.eraseColor(android.graphics.Color.WHITE)
                        page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        b
                    }
                }.getOrNull()
            }
        }
        if (rendered != null) {
            pageBitmap = rendered
            scale = 1f
            offset = Offset.Zero
            onPageChanged(safePage, r.pageCount)
        }
    }

    // Inversione morbida ad alto contrasto per studiare slide bianche di sera
    val smartDarkFilter = remember(darkInvert) {
        if (!darkInvert) null
        else ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.88f, 0f, 0f, 0f, 232f,
                    0f, -0.88f, 0f, 0f, 232f,
                    0f, 0f, -0.84f, 0f, 224f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale > 1.05f) {
            val maxPan = (nextScale - 1f) * 520f
            Offset(
                (offset.x + panChange.x).coerceIn(-maxPan, maxPan),
                (offset.y + panChange.y).coerceIn(-maxPan, maxPan),
            )
        } else {
            Offset.Zero
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        counterpart?.let { other ->
            val isTargetIt = other.urlPath.contains("/italiano/", true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (isTargetIt) "Disponibile traduzione italiana Marp" else "Disponibile versione originale inglese",
                    style = MaterialTheme.typography.labelMedium,
                )
                AssistChip(
                    onClick = { onSwitchFile(other) },
                    label = { Text(if (isTargetIt) "Passa a IT" else "Passa a EN") },
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(if (darkInvert) Color(0xFF12151C) else MaterialTheme.colorScheme.surfaceVariant)
                .transformable(transformState)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.2f
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val bmp = pageBitmap
            when {
                renderError != null -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Impossibile renderizzare il PDF", style = MaterialTheme.typography.titleMedium)
                        Text(renderError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        AssistChip(
                            onClick = { SystemIntents.openCustomTab(context, file.rawDownloadUrl) },
                            label = { Text("Apri nel browser") },
                        )
                    }
                }
                bmp != null -> {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Pagina ${currentPage + 1}",
                        contentScale = ContentScale.Fit,
                        colorFilter = smartDarkFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                }
                else -> {
                    CircularProgressIndicator()
                }
            }
        }

        // Controlli pagina & zoom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            if (pageCount > 1) {
                Slider(
                    value = currentPage.toFloat(),
                    onValueChange = { currentPage = it.roundToInt().coerceIn(0, pageCount - 1) },
                    valueRange = 0f..(pageCount - 1).toFloat(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (currentPage > 0) currentPage-- }, enabled = currentPage > 0) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateBefore, "Pagina precedente")
                    }
                    Text(
                        "${currentPage + 1} / ${pageCount.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    IconButton(onClick = { if (currentPage < pageCount - 1) currentPage++ }, enabled = currentPage < pageCount - 1) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateNext, "Pagina successiva")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scale = (scale - 0.5f).coerceAtLeast(1f); if (scale == 1f) offset = Offset.Zero }) {
                        Icon(Icons.Rounded.ZoomOut, "Riduci zoom")
                    }
                    Text("${(scale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(4f) }) {
                        Icon(Icons.Rounded.ZoomIn, "Aumenta zoom")
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeAndMarkdownViewer(textFile: File, ext: String) {
    val context = LocalContext.current
    var rawText by remember(textFile.absolutePath) { mutableStateOf("") }
    LaunchedEffect(textFile.absolutePath) {
        rawText = withContext(Dispatchers.IO) {
            val bytes = textFile.readBytes()
            val max = 300 * 1024
            String(if (bytes.size > max) bytes.copyOf(max) else bytes, Charsets.UTF_8)
        }
    }

    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val highlighted = remember(rawText, ext, isDark) {
        highlightSourceCode(rawText, ext, isDark)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${ext.uppercase().trimStart('.')} • ${rawText.lines().size} righe", style = MaterialTheme.typography.labelMedium)
            AssistChip(
                onClick = { SystemIntents.copyToClipboard(context, textFile.name, rawText, "Codice copiato") },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp)) },
                label = { Text("Copia testo") },
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(14.dp),
        ) {
            Text(
                text = highlighted,
                fontFamily = if (ext == ".md") FontFamily.Default else FontFamily.Monospace,
                fontSize = if (ext == ".md") 14.sp else 12.5.sp,
                lineHeight = if (ext == ".md") 21.sp else 18.sp,
            )
        }
    }
}

private fun highlightSourceCode(code: String, ext: String, dark: Boolean): AnnotatedString {
    val keywordColor = if (dark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
    val stringColor = if (dark) Color(0xFF86EFAC) else Color(0xFF15803D)
    val commentColor = if (dark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val headingColor = if (dark) Color(0xFF60A5FA) else Color(0xFF0F2C59)

    return buildAnnotatedString {
        append(code)
        if (ext == ".md") {
            Regex("""(?m)^#{1,4}\s+.+$""").findAll(code).forEach { m ->
                addStyle(SpanStyle(color = headingColor, fontWeight = FontWeight.Bold), m.range.first, m.range.last + 1)
            }
            return@buildAnnotatedString
        }
        val keywords = Regex(
            """\b(int|void|char|float|double|long|struct|typedef|return|if|else|for|while|switch|case|break|continue|class|public|private|protected|static|final|import|package|function|const|let|var|async|await|SELECT|FROM|WHERE|JOIN|CREATE|TABLE|defun|lambda|include|define)\b"""
        )
        keywords.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
        }
        Regex("""("([^"\\]|\\.)*"|'([^'\\]|\\.)*')""").findAll(code).forEach { m ->
            addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
        }
        Regex("""(?m)(//.*$|#.*$|/\*[\s\S]*?\*/)""").findAll(code).forEach { m ->
            addStyle(SpanStyle(color = commentColor), m.range.first, m.range.last + 1)
        }
    }
}

@Composable
private fun InAppZipExplorer(zipFile: File) {
    var entries by remember(zipFile.absolutePath) { mutableStateOf<List<ZipEntryPreview>>(emptyList()) }
    var selectedEntry by remember(zipFile.absolutePath) { mutableStateOf<ZipEntryPreview?>(null) }
    var entryText by remember { mutableStateOf("") }

    LaunchedEffect(zipFile.absolutePath) {
        entries = withContext(Dispatchers.IO) { ContentHelpers.listZipEntries(zipFile) }
    }

    LaunchedEffect(selectedEntry) {
        val target = selectedEntry ?: return@LaunchedEffect
        entryText = withContext(Dispatchers.IO) { ContentHelpers.readZipEntryText(zipFile, target.path) }
    }

    if (selectedEntry != null) {
        val cur = selectedEntry!!
        val ext = cur.path.substringAfterLast('.', "").let { if (it.isNotEmpty()) ".$it" else ".txt" }
        val isDark = MaterialTheme.colorScheme.background.red < 0.3f
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(
                    onClick = { selectedEntry = null },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(16.dp)) },
                    label = { Text("Torna allo ZIP") },
                )
                Spacer(Modifier.width(10.dp))
                Text(cur.path, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState()),
            ) {
                Text(
                    text = highlightSourceCode(entryText, ext, isDark),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "Contenuto archivio (${entries.size} elementi) • Sfogliabile senza estrarre",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(entries, key = { it.path }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !item.isDirectory) { selectedEntry = item },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Code,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.path, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (!item.isDirectory) {
                                Text(ContentHelpers.formatBytes(item.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableLocalImage(localFile: File) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 4f)
        offset = if (scale > 1.05f) offset + panChange else Offset.Zero
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .transformable(state),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = localFile,
            contentDescription = localFile.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
    }
}
