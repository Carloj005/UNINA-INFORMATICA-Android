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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.TextStyle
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
import it.unina.informatica.app.ui.components.StatusBarLightIconsEffect
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.UninaActionPill
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFileIconTile
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSubBar
import it.unina.informatica.app.ui.components.cleanDisplayFileName
import it.unina.informatica.app.ui.components.fileIconFor
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.DarkCanvasBg
import it.unina.informatica.app.ui.theme.DarkCanvasTile
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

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
    var downloadedBytes by remember(file.urlPath) { mutableStateOf(0L) }
    var totalBytes by remember(file.urlPath) { mutableStateOf(file.size) }
    var errorMsg by remember(file.urlPath) { mutableStateOf<String?>(null) }
    var retryKey by remember(file.urlPath) { mutableIntStateOf(0) }
    var counterpart by remember(file.urlPath) { mutableStateOf<CatalogFile?>(null) }
    var codeTextToCopy by remember(file.urlPath) { mutableStateOf<String?>(null) }

    LaunchedEffect(file.urlPath, retryKey) {
        errorMsg = null
        localFile = null
        downloadProgress = 0f
        downloadedBytes = 0L
        runCatching {
            val siblings = repo.getCourseFilesSync(file.course)
            counterpart = ContentHelpers.findLanguageCounterpart(file, siblings)
            repo.ensureFileOffline(file) { done, total ->
                downloadedBytes = done
                if (total > 0) {
                    totalBytes = total
                    downloadProgress = (done.toFloat() / total).coerceIn(0f, 1f)
                }
            }
        }.onSuccess { downloaded ->
            localFile = downloaded
        }.onFailure { err ->
            errorMsg = err.message ?: "Errore download file"
        }
    }

    val useDarkCanvas = localFile != null && (file.isImage || (file.isPdf && pdfDarkMode))
    if (useDarkCanvas) {
        StatusBarLightIconsEffect(lightIcons = true)
    }
    val screenBg = if (useDarkCanvas) DarkCanvasBg else MaterialTheme.colorScheme.background
    val barTitleColor = if (useDarkCanvas) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onBackground
    val barSubColor = if (useDarkCanvas) Color(0xFFA3B3C9) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .statusBarsPadding(),
    ) {
        UninaSubBar(
            title = cleanDisplayFileName(file.name),
            subtitle = file.course.takeIf { it.isNotBlank() },
            onBack = onBack,
            contentColor = barTitleColor,
            subtitleColor = barSubColor,
            actions = {
                counterpart?.let { other ->
                    val isTargetIt = other.urlPath.contains("/italiano/", true)
                    IconButton(onClick = { onSwitchFile(other) }, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = if (isTargetIt) "Versione Italiana" else "Versione Inglese",
                            tint = barSubColor,
                        )
                    }
                }
                if (file.isPdf && localFile != null) {
                    IconButton(onClick = { onTogglePdfDarkMode(!pdfDarkMode) }, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Rounded.DarkMode,
                            contentDescription = "Pagina scura",
                            tint = if (pdfDarkMode) Color(0xFF60A5FA) else barSubColor,
                        )
                    }
                }
                if (file.isCodeOrText && !codeTextToCopy.isNullOrBlank()) {
                    IconButton(
                        onClick = {
                            SystemIntents.copyToClipboard(context, file.name, codeTextToCopy.orEmpty(), "Testo copiato")
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, "Copia il testo", tint = barSubColor)
                    }
                }
                IconButton(
                    onClick = {
                        SystemIntents.shareText(
                            context,
                            file.name,
                            "${file.name} (${file.course})\n${file.webPortalShareUrl}"
                        )
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(Icons.Rounded.Share, "Condividi", tint = barSubColor)
                }
            },
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                errorMsg != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        UninaEmptyState(
                            icon = Icons.Rounded.CloudOff,
                            title = "Non riesco ad aprire il file",
                            subtitle = "Controlla la connessione e riprova. Se non basta, aprilo nel browser.",
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                UninaPillButton(
                                    text = "Riprova",
                                    icon = Icons.Rounded.Refresh,
                                    primary = true,
                                    onClick = { retryKey++ },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                UninaPillButton(
                                    text = "Apri nel browser",
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    onClick = { SystemIntents.openCustomTab(context, file.rawDownloadUrl) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                localFile == null -> {
                    // Stato download pulito (Michela `scarica`)
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = "Sto scaricando il file",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(10.dp))
                            val sizeLine = if (totalBytes > 0L && downloadedBytes > 0L) {
                                "${ContentHelpers.formatBytes(downloadedBytes)} di ${ContentHelpers.formatBytes(totalBytes)}"
                            } else if (totalBytes > 0L) {
                                ContentHelpers.formatBytes(totalBytes)
                            } else {
                                "Preparazione..."
                            }
                            Text(
                                text = sizeLine,
                                fontFamily = ArchivoFonts.body,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            Spacer(Modifier.height(24.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (downloadProgress > 0f) downloadProgress.coerceIn(0.06f, 1f) else 0.25f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                            Spacer(Modifier.height(24.dp))
                            Text(
                                text = "Poi resta sul telefono, anche senza rete.",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
                    CodeAndMarkdownViewer(
                        textFile = localFile!!,
                        ext = file.ext,
                        onLoadedText = { codeTextToCopy = it },
                    )
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        UninaEmptyState(
                            icon = fileIconFor(file.ext),
                            title = "File salvato offline",
                            subtitle = "Dimensione: ${ContentHelpers.formatBytes(localFile!!.length())}. Aprilo nel browser o su GitHub.",
                        ) {
                            UninaPillButton(
                                text = "Apri su GitHub",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                primary = true,
                                onClick = { SystemIntents.openCustomTab(context, file.githubBlobUrl) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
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
    val ext = LocalDesignColors.current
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
            CoroutineScope(Dispatchers.IO).launch {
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

    val canvasBg = if (darkInvert) DarkCanvasTile else ext.tile
    val barBg = if (darkInvert) DarkCanvasBg else MaterialTheme.colorScheme.background
    val barFg = if (darkInvert) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onBackground
    val barAccent = if (darkInvert) Color(0xFF60A5FA) else MaterialTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxSize()) {
        counterpart?.let { other ->
            val isTargetIt = other.urlPath.contains("/italiano/", true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(barBg)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isTargetIt) "Disponibile versione italiana" else "Disponibile versione inglese",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = if (darkInvert) Color(0xFFA3B3C9) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                UninaActionPill(
                    text = if (isTargetIt) "Passa a IT" else "Passa a EN",
                    icon = Icons.Rounded.Translate,
                    onClick = { onSwitchFile(other) },
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(canvasBg)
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
                    UninaEmptyState(
                        icon = Icons.Rounded.CloudOff,
                        title = "Non riesco a renderizzare il PDF",
                        subtitle = renderError.orEmpty(),
                    ) {
                        UninaPillButton(
                            text = "Apri nel browser",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            primary = true,
                            onClick = { SystemIntents.openCustomTab(context, file.rawDownloadUrl) },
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
                            .padding(12.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                }
                else -> {
                    CircularProgressIndicator(color = barAccent)
                }
            }
        }

        // Controlli pagina & zoom puliti (.ctl)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(barBg)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            if (pageCount > 1) {
                Slider(
                    value = currentPage.toFloat(),
                    onValueChange = { currentPage = it.roundToInt().coerceIn(0, pageCount - 1) },
                    valueRange = 0f..(pageCount - 1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = barAccent,
                        activeTrackColor = barAccent,
                    ),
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
                        Icon(
                            Icons.AutoMirrored.Rounded.NavigateBefore,
                            "Pagina precedente",
                            tint = barFg.copy(alpha = if (currentPage > 0) 1f else 0.35f),
                        )
                    }
                    Text(
                        text = "${currentPage + 1} di ${pageCount.coerceAtLeast(1)}",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = barFg,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    IconButton(onClick = { if (currentPage < pageCount - 1) currentPage++ }, enabled = currentPage < pageCount - 1) {
                        Icon(
                            Icons.AutoMirrored.Rounded.NavigateNext,
                            "Pagina successiva",
                            tint = barFg.copy(alpha = if (currentPage < pageCount - 1) 1f else 0.35f),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scale = (scale - 0.5f).coerceAtLeast(1f); if (scale == 1f) offset = Offset.Zero }) {
                        Icon(Icons.Rounded.ZoomOut, "Riduci", tint = barFg)
                    }
                    Text(
                        text = "${(scale * 100).toInt()}%",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = barFg,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(4f) }) {
                        Icon(Icons.Rounded.ZoomIn, "Ingrandisci", tint = barFg)
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeAndMarkdownViewer(
    textFile: File,
    ext: String,
    onLoadedText: (String) -> Unit,
) {
    var rawText by remember(textFile.absolutePath) { mutableStateOf("") }
    LaunchedEffect(textFile.absolutePath) {
        val loaded = withContext(Dispatchers.IO) {
            val bytes = textFile.readBytes()
            val max = 300 * 1024
            String(if (bytes.size > max) bytes.copyOf(max) else bytes, Charsets.UTF_8)
        }
        rawText = loaded
        onLoadedText(loaded)
    }

    val isDark = LocalIsDarkTheme.current
    val highlighted = remember(rawText, ext, isDark) {
        highlightSourceCode(rawText, ext, isDark)
    }
    val langLabel = when (ext.lowercase()) {
        ".java" -> "Java"
        ".c", ".h" -> "C"
        ".cpp", ".hpp" -> "C++"
        ".py" -> "Python"
        ".js" -> "JavaScript"
        ".ts" -> "TypeScript"
        ".md" -> "Markdown"
        ".sql" -> "SQL"
        else -> ext.uppercase().trimStart('.').ifBlank { "Testo" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = "$langLabel, ${rawText.lines().size} righe, ${ContentHelpers.formatBytes(textFile.length())}",
            fontFamily = ArchivoFonts.body,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .then(if (ext == ".md") Modifier else Modifier.horizontalScroll(rememberScrollState()))
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = highlighted,
                fontFamily = if (ext == ".md") ArchivoFonts.body else FontFamily.Monospace,
                fontSize = if (ext == ".md") 15.sp else 13.sp,
                lineHeight = if (ext == ".md") 23.sp else 21.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

private fun highlightSourceCode(code: String, ext: String, dark: Boolean): AnnotatedString {
    val keywordColor = if (dark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
    val stringColor = if (dark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val commentColor = if (dark) Color(0xFFA3B3C9) else Color(0xFF475569)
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
            """\b(int|void|char|float|double|long|boolean|String|struct|typedef|return|if|else|for|while|switch|case|break|continue|class|public|private|protected|static|final|new|null|true|false|import|package|function|const|let|var|async|await|SELECT|FROM|WHERE|JOIN|CREATE|TABLE|defun|lambda|include|define)\b"""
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

private val BINARY_ZIP_EXTS = setOf(
    ".pdf", ".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp", ".ico",
    ".zip", ".jar", ".war", ".gz", ".tar", ".7z", ".rar",
    ".class", ".dex", ".apk", ".so", ".dll", ".exe", ".o", ".a", ".obj", ".bin",
    ".docx", ".doc", ".xlsx", ".xls", ".pptx", ".ppt", ".odt", ".ods", ".odp",
    ".mp3", ".mp4", ".mov", ".avi", ".mkv", ".wav", ".ogg",
    ".ttf", ".otf", ".woff", ".woff2",
)

@Composable
private fun InAppZipExplorer(zipFile: File) {
    var entries by remember(zipFile.absolutePath) { mutableStateOf<List<ZipEntryPreview>>(emptyList()) }
    var selectedEntry by remember(zipFile.absolutePath) { mutableStateOf<ZipEntryPreview?>(null) }
    var entryText by remember { mutableStateOf("") }
    var entryIsBinary by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current

    LaunchedEffect(zipFile.absolutePath) {
        entries = withContext(Dispatchers.IO) { ContentHelpers.listZipEntries(zipFile) }
    }

    LaunchedEffect(selectedEntry) {
        val target = selectedEntry ?: return@LaunchedEffect
        val ext = target.path.substringAfterLast('.', "").let { if (it.isNotEmpty()) ".${it.lowercase()}" else "" }
        if (ext in BINARY_ZIP_EXTS) {
            entryIsBinary = true
            entryText = ""
        } else {
            val loaded = withContext(Dispatchers.IO) { ContentHelpers.readZipEntryText(zipFile, target.path) }
            val hasBinaryNulls = loaded.take(4096).any { it == '\u0000' }
            entryIsBinary = hasBinaryNulls
            entryText = if (hasBinaryNulls) "" else loaded
        }
    }

    if (selectedEntry != null) {
        val cur = selectedEntry!!
        val ext = cur.path.substringAfterLast('.', "").let { if (it.isNotEmpty()) ".${it.lowercase()}" else ".txt" }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UninaActionPill(
                    text = "Torna allo ZIP",
                    icon = Icons.AutoMirrored.Rounded.NavigateBefore,
                    onClick = { selectedEntry = null },
                )
                Text(
                    text = cur.path.substringAfterLast('/'),
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            if (entryIsBinary) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    UninaEmptyState(
                        icon = fileIconFor(ext),
                        title = "Anteprima testuale non disponibile",
                        subtitle = "Anteprima testuale non disponibile per questo formato binario (${ext.uppercase().trimStart('.')}).",
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 32.dp),
                ) {
                    Text(
                        text = highlightSourceCode(entryText, ext, isDark),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 21.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
        ) {
            item {
                Text(
                    text = "Lo sfogli senza estrarlo • ${entries.size} elementi",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            itemsIndexed(entries, key = { _, item -> item.path }) { idx, item ->
                val name = item.path.trimEnd('/').substringAfterLast('/')
                val folder = item.path.trimEnd('/').substringBeforeLast('/', "")
                val ext = name.substringAfterLast('.', "").let { if (it.isNotEmpty()) ".$it" else "" }
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (idx > 0) UninaDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !item.isDirectory) { selectedEntry = item }
                            .padding(vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        UninaFileIconTile(
                            icon = if (item.isDirectory) Icons.Rounded.Folder else fileIconFor(ext),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = name,
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = listOfNotNull(
                                folder.takeIf { it.isNotBlank() }?.split('/')?.takeLast(2)?.joinToString("/"),
                                if (!item.isDirectory) ContentHelpers.formatBytes(item.size) else null,
                            ).joinToString(", ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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
private fun ZoomableLocalImage(localFile: File) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { zoomChange, panChange, _ ->
        val next = (scale * zoomChange).coerceIn(1f, 4f)
        scale = next
        offset = if (next > 1.05f) {
            val maxPan = (next - 1f) * 520f
            Offset(
                (offset.x + panChange.x).coerceIn(-maxPan, maxPan),
                (offset.y + panChange.y).coerceIn(-maxPan, maxPan),
            )
        } else {
            Offset.Zero
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(DarkCanvasBg)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .transformable(state)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.4f
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = localFile,
                contentDescription = localFile.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkCanvasBg)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Pizzica per ingrandire",
                fontFamily = ArchivoFonts.body,
                fontSize = 14.5.sp,
                color = Color(0xFFA3B3C9),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        scale = (scale - 0.5f).coerceAtLeast(1f)
                        if (scale == 1f) offset = Offset.Zero
                    },
                ) {
                    Icon(Icons.Rounded.ZoomOut, "Riduci", tint = Color(0xFFF1F5F9))
                }
                Text(
                    text = "${(scale * 100).toInt()}%",
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = Color(0xFFF1F5F9),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(4f) }) {
                    Icon(Icons.Rounded.ZoomIn, "Ingrandisci", tint = Color(0xFFF1F5F9))
                }
            }
        }
    }
}
