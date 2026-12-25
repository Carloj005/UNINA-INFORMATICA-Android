package it.unina.informatica.app.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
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
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FileViewerScreen(
    file: CatalogFile,
    initialPage: Int?,
    pdfDarkMode: Boolean,
    isFavorite: Boolean,
    repo: UninaRepository,
    onTogglePdfDarkMode: (Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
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
    var siblingImages by remember(file.urlPath) { mutableStateOf<List<CatalogFile>>(emptyList()) }
    var codeTextToCopy by remember(file.urlPath) { mutableStateOf<String?>(null) }

    LaunchedEffect(file.urlPath, retryKey) {
        errorMsg = null
        localFile = null
        downloadProgress = 0f
        downloadedBytes = 0L
        runCatching {
            val siblings = repo.getCourseFilesSync(file.course)
            counterpart = ContentHelpers.findLanguageCounterpart(file, siblings)
            siblingImages = if (file.isImage) {
                siblings
                    .filter {
                        it.isImage &&
                            it.prof == file.prof &&
                            it.cat == file.cat &&
                            it.subpath == file.subpath
                    }
                    .sortedWith { a, b -> ContentHelpers.compareNatural(a.name, b.name) }
            } else {
                emptyList()
            }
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
        StatusBarLightIconsEffect(lightIcons = true, applyNavBar = true)
    }
    val screenBg = if (useDarkCanvas) DarkCanvasBg else MaterialTheme.colorScheme.background
    val barTitleColor = if (useDarkCanvas) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onBackground
    val barSubColor = if (useDarkCanvas) Color(0xFFA3B3C9) else MaterialTheme.colorScheme.onSurfaceVariant
    val activeAccent = if (useDarkCanvas) Color(0xFF60A5FA) else MaterialTheme.colorScheme.primary
    val menuContainerColor = if (useDarkCanvas) DarkCanvasTile else MaterialTheme.colorScheme.surface
    var overflowExpanded by remember { mutableStateOf(false) }
    var textSearchOpen by rememberSaveable(file.urlPath) { mutableStateOf(false) }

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
                if (file.isPdf && localFile != null) {
                    IconButton(onClick = { onTogglePdfDarkMode(!pdfDarkMode) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.DarkMode,
                            contentDescription = "Pagina scura",
                            tint = if (pdfDarkMode) Color(0xFF60A5FA) else barSubColor,
                        )
                    }
                } else if (file.isCodeOrText && localFile != null) {
                    IconButton(
                        onClick = { textSearchOpen = !textSearchOpen },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Trova nel testo",
                            tint = if (textSearchOpen) activeAccent else barSubColor,
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isFavorite) "Rimuovi dai preferiti" else "Salva nei preferiti",
                        tint = if (isFavorite) activeAccent else barSubColor,
                    )
                }
                Box {
                    IconButton(onClick = { overflowExpanded = true }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Altre opzioni",
                            tint = barSubColor,
                        )
                    }
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                        containerColor = menuContainerColor,
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        if (file.isCodeOrText && !codeTextToCopy.isNullOrBlank()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Copia il testo",
                                        fontFamily = ArchivoFonts.body,
                                        color = barTitleColor,
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.ContentCopy, null, tint = barSubColor)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    SystemIntents.copyToClipboard(context, file.name, codeTextToCopy.orEmpty(), "Testo copiato")
                                },
                            )
                        }
                        localFile?.let { readyFile ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Apri con un'altra app",
                                        fontFamily = ArchivoFonts.body,
                                        color = barTitleColor,
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = activeAccent)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    SystemIntents.openLocalFileExternal(context, readyFile, file.name)
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Condividi file",
                                        fontFamily = ArchivoFonts.body,
                                        color = barTitleColor,
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Share, null, tint = barSubColor)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    SystemIntents.shareLocalFile(context, readyFile, file.name)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Condividi link",
                                    fontFamily = ArchivoFonts.body,
                                    color = barTitleColor,
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Link, null, tint = barSubColor)
                            },
                            onClick = {
                                overflowExpanded = false
                                SystemIntents.shareText(
                                    context,
                                    file.name,
                                    "${file.name} (${file.course})\n${file.webPortalShareUrl}",
                                )
                            },
                        )
                        counterpart?.let { other ->
                            val isTargetIt = other.urlPath.contains("/italiano/", true)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isTargetIt) "Versione Italiana" else "Versione Inglese",
                                        fontFamily = ArchivoFonts.body,
                                        color = barTitleColor,
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Translate, null, tint = barSubColor)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onSwitchFile(other)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Apri su GitHub",
                                    fontFamily = ArchivoFonts.body,
                                    color = barTitleColor,
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Code, null, tint = barSubColor)
                            },
                            onClick = {
                                overflowExpanded = false
                                SystemIntents.openCustomTab(context, file.githubBlobUrl)
                            },
                        )
                    }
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
                    InAppZipExplorer(
                        zipFile = localFile!!,
                        displayFileName = file.name,
                    )
                }

                file.isImage -> {
                    ZoomableLocalImage(
                        localFile = localFile!!,
                        siblingImages = siblingImages,
                        currentFile = file,
                        onSwitchFile = onSwitchFile,
                    )
                }

                file.isCodeOrText -> {
                    CodeAndMarkdownViewer(
                        textFile = localFile!!,
                        displayFileName = file.name,
                        ext = file.ext,
                        searchOpen = textSearchOpen,
                        onCloseSearch = { textSearchOpen = false },
                        onLoadedText = { codeTextToCopy = it },
                    )
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentAlignment = Alignment.Center,
                    ) {
                        UninaEmptyState(
                            icon = fileIconFor(file.ext),
                            title = "File salvato offline",
                            subtitle = "Dimensione: ${ContentHelpers.formatBytes(localFile!!.length())}. Aprilo con un'app del telefono o su GitHub.",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                UninaPillButton(
                                    text = "Apri con un'altra app",
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    primary = true,
                                    onClick = { SystemIntents.openLocalFileExternal(context, localFile!!, file.name) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                UninaPillButton(
                                    text = "Apri su GitHub",
                                    icon = Icons.Rounded.Code,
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
    var currentPage by rememberSaveable(pdfFile.absolutePath) { mutableIntStateOf((initialPage ?: 0).coerceAtLeast(0)) }
    var draggingPage by remember(pdfFile.absolutePath) { mutableStateOf<Float?>(null) }
    var showGoToPageDialog by remember(pdfFile.absolutePath) { mutableStateOf(false) }
    var goToPageInput by remember(pdfFile.absolutePath) { mutableStateOf("") }
    var goToPageError by remember(pdfFile.absolutePath) { mutableStateOf<String?>(null) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderError by remember(pdfFile.absolutePath) { mutableStateOf<String?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val pdfMutex = remember(pdfFile.absolutePath) { Mutex() }
    val pageCache = remember(pdfFile.absolutePath) { mutableMapOf<Int, Bitmap>() }
    val context = LocalContext.current

    suspend fun renderOrGetCachedPage(r: PdfRenderer, targetPage: Int, anchorPage: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            pdfMutex.withLock {
                if (renderer !== r) return@withLock null
                pageCache[targetPage]?.let { return@withLock it }
                val bmp = runCatching {
                    r.openPage(targetPage).use { page ->
                        val targetWidth = 1440
                        val ratio = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                        val targetHeight = (page.height * ratio).toInt().coerceIn(400, 3200)
                        val b = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        b.eraseColor(android.graphics.Color.WHITE)
                        page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        b
                    }
                }.getOrNull() ?: return@withLock null

                pageCache[targetPage] = bmp
                while (pageCache.size > 3) {
                    val victim = pageCache.keys
                        .filter { it != targetPage && it != anchorPage }
                        .maxByOrNull { abs(it - anchorPage) }
                        ?: break
                    pageCache.remove(victim)
                }
                bmp
            }
        }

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
                    pageCache.clear()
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
        val rendered = renderOrGetCachedPage(r, safePage, anchorPage = safePage)
        if (rendered != null) {
            pageBitmap = rendered
            scale = 1f
            offset = Offset.Zero
            onPageChanged(safePage, r.pageCount)
            // Prefetch asincrono della pagina successiva (se in range e non già in cache)
            val nextPage = safePage + 1
            if (nextPage < r.pageCount) {
                launch {
                    renderOrGetCachedPage(r, nextPage, anchorPage = safePage)
                }
            }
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

        val swipeEnabled by rememberUpdatedState(scale <= 1.05f && pageCount > 1)
        val curPageState by rememberUpdatedState(currentPage)
        val pageCountState by rememberUpdatedState(pageCount)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(canvasBg)
                .transformable(transformState)
                .pointerInput(pdfFile.absolutePath) {
                    val thresholdPx = 80.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!swipeEnabled) return@awaitEachGesture
                        var totalDx = 0f
                        var totalDy = 0f
                        var multiTouch = false
                        var prevPos = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.size > 1) {
                                multiTouch = true
                                break
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            totalDx += change.position.x - prevPos.x
                            totalDy += change.position.y - prevPos.y
                            prevPos = change.position
                        }
                        if (!multiTouch && swipeEnabled && abs(totalDx) > thresholdPx && abs(totalDx) > abs(totalDy) * 1.4f) {
                            if (totalDx < 0f && curPageState < pageCountState - 1) {
                                draggingPage = null
                                currentPage = curPageState + 1
                            } else if (totalDx > 0f && curPageState > 0) {
                                draggingPage = null
                                currentPage = curPageState - 1
                            }
                        }
                    }
                }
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

        // Controlli pagina & zoom puliti (.ctl) con scrubbing fluido (commit su onValueChangeFinished)
        val displayedPage = draggingPage?.roundToInt()?.coerceIn(0, (pageCount - 1).coerceAtLeast(0)) ?: currentPage
        val pagePillBg = if (darkInvert) Color.White.copy(alpha = 0.11f) else ext.tile
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(barBg)
                .navigationBarsPadding()
                .padding(top = 8.dp, bottom = 10.dp),
        ) {
            if (pageCount > 1) {
                Slider(
                    value = draggingPage ?: currentPage.toFloat(),
                    onValueChange = { draggingPage = it },
                    onValueChangeFinished = {
                        draggingPage?.roundToInt()?.coerceIn(0, (pageCount - 1).coerceAtLeast(0))?.let { target ->
                            currentPage = target
                        }
                        draggingPage = null
                    },
                    valueRange = 0f..(pageCount - 1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = barAccent,
                        activeTrackColor = barAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            draggingPage = null
                            if (currentPage > 0) currentPage--
                        },
                        enabled = currentPage > 0,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.NavigateBefore,
                            "Pagina precedente",
                            tint = barFg.copy(alpha = if (currentPage > 0) 1f else 0.35f),
                        )
                    }
                    if (pageCount > 1) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(pagePillBg)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Vai a pagina",
                                ) {
                                    goToPageInput = ""
                                    goToPageError = null
                                    showGoToPageDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${displayedPage + 1} di $pageCount",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = barFg,
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    } else {
                        Text(
                            text = "${displayedPage + 1} di ${pageCount.coerceAtLeast(1)}",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = barFg,
                            maxLines = 1,
                            softWrap = false,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    IconButton(
                        onClick = {
                            draggingPage = null
                            if (currentPage < pageCount - 1) currentPage++
                        },
                        enabled = currentPage < pageCount - 1,
                    ) {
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
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(4f) }) {
                        Icon(Icons.Rounded.ZoomIn, "Ingrandisci", tint = barFg)
                    }
                }
            }
        }
    }

    if (showGoToPageDialog && pageCount > 1) {
        fun submitGoToPage() {
            val target = goToPageInput.trim().toIntOrNull()
            if (target == null || target !in 1..pageCount) {
                goToPageError = "Inserisci un numero tra 1 e $pageCount"
                return
            }
            draggingPage = null
            currentPage = target - 1
            showGoToPageDialog = false
        }

        AlertDialog(
            onDismissRequest = { showGoToPageDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Vai a pagina",
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goToPageInput,
                        onValueChange = { raw ->
                            goToPageInput = raw.filter { it.isDigit() }.take(5)
                            goToPageError = null
                        },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "1 – $pageCount",
                                fontFamily = ArchivoFonts.body,
                            )
                        },
                        isError = goToPageError != null,
                        supportingText = {
                            Text(
                                text = goToPageError ?: "Pagina attuale: ${currentPage + 1} di $pageCount",
                                fontFamily = ArchivoFonts.body,
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = { submitGoToPage() },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { submitGoToPage() }) {
                    Text(
                        text = "Vai",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoToPageDialog = false }) {
                    Text(
                        text = "Annulla",
                        fontFamily = ArchivoFonts.body,
                    )
                }
            },
        )
    }
}

@Composable
private fun CodeAndMarkdownViewer(
    textFile: File,
    displayFileName: String = textFile.name,
    ext: String,
    searchOpen: Boolean = false,
    onCloseSearch: () -> Unit = {},
    onLoadedText: (String) -> Unit,
) {
    val context = LocalContext.current
    val designExt = LocalDesignColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    var rawText by remember(textFile.absolutePath) { mutableStateOf("") }
    var isTruncated by remember(textFile.absolutePath) { mutableStateOf(false) }
    var loadError by remember(textFile.absolutePath) { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable(textFile.absolutePath) { mutableStateOf("") }
    var activeMatchIdx by rememberSaveable(textFile.absolutePath) { mutableIntStateOf(0) }
    var textLayout by remember(textFile.absolutePath) { mutableStateOf<TextLayoutResult?>(null) }
    val scrollState = rememberScrollState()

    BackHandler(enabled = searchOpen) {
        onCloseSearch()
    }

    LaunchedEffect(textFile.absolutePath) {
        loadError = null
        val res = withContext(Dispatchers.IO) {
            runCatching {
                textFile.inputStream().buffered().use {
                    ContentHelpers.readBoundedText(it, 300 * 1024)
                }
            }
        }
        res.onSuccess { bounded ->
            rawText = bounded.text
            isTruncated = bounded.truncated
            onLoadedText(bounded.text)
        }.onFailure { err ->
            loadError = err.message ?: "Impossibile leggere il file di testo."
            rawText = ""
            isTruncated = false
            onLoadedText("")
        }
    }

    val isDark = LocalIsDarkTheme.current
    val isMd = ext.equals(".md", ignoreCase = true)
    val highlighted = remember(rawText, ext, isDark, primaryColor, designExt.tile) {
        if (isMd) {
            renderRichMarkdown(
                markdown = rawText,
                dark = isDark,
                linkColor = primaryColor,
                codeBg = designExt.tile,
                quoteColor = mutedColor,
                onOpenUrl = { url -> SystemIntents.openCustomTab(context, url) },
            )
        } else {
            highlightSourceCode(rawText, ext, isDark)
        }
    }

    val effectiveQuery = if (searchOpen) searchQuery else ""
    val matches = remember(highlighted.text, effectiveQuery) {
        ContentHelpers.findTextMatchRanges(highlighted.text, effectiveQuery)
    }
    val safeMatchIdx = if (matches.isEmpty()) 0 else activeMatchIdx.coerceIn(0, matches.lastIndex)

    val displayedText = remember(highlighted, matches, safeMatchIdx, isDark, primaryColor, onPrimaryColor) {
        if (matches.isEmpty()) {
            highlighted
        } else {
            val inactiveBg = if (isDark) Color(0xFF713F12) else Color(0xFFFEF08A)
            val inactiveFg = if (isDark) Color(0xFFFEF9C3) else Color(0xFF0F172A)
            buildAnnotatedString {
                append(highlighted)
                matches.forEachIndexed { idx, range ->
                    val isActive = idx == safeMatchIdx
                    addStyle(
                        style = SpanStyle(
                            background = if (isActive) primaryColor else inactiveBg,
                            color = if (isActive) onPrimaryColor else inactiveFg,
                            fontWeight = if (isActive) FontWeight.Bold else null,
                        ),
                        start = range.first,
                        end = (range.last + 1).coerceAtMost(highlighted.length),
                    )
                }
            }
        }
    }

    LaunchedEffect(safeMatchIdx, matches, textLayout) {
        val layout = textLayout ?: return@LaunchedEffect
        val target = matches.getOrNull(safeMatchIdx) ?: return@LaunchedEffect
        val len = layout.layoutInput.text.length
        if (target.first in 0 until len) {
            val topPx = layout.getBoundingBox(target.first).top
            scrollState.animateScrollTo((topPx - 120f).toInt().coerceAtLeast(0))
        }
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
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        if (searchOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(designExt.tile)
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Trova nel testo",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                activeMatchIdx = 0
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = ArchivoFonts.body,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                            ),
                            cursorBrush = SolidColor(primaryColor),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (searchQuery.isNotEmpty()) {
                                searchQuery = ""
                                activeMatchIdx = 0
                            } else {
                                onCloseSearch()
                            }
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = if (searchQuery.isNotEmpty()) "Pulisci ricerca" else "Chiudi ricerca",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (searchQuery.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (matches.isEmpty()) "Nessun risultato" else "${safeMatchIdx + 1} di ${matches.size}",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = if (matches.isEmpty()) designExt.err else primaryColor,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (matches.isNotEmpty()) {
                                        activeMatchIdx = if (safeMatchIdx == 0) matches.lastIndex else safeMatchIdx - 1
                                    }
                                },
                                enabled = matches.size > 1,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Risultato precedente",
                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = if (matches.size > 1) 1f else 0.35f),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (matches.isNotEmpty()) {
                                        activeMatchIdx = (safeMatchIdx + 1) % matches.size
                                    }
                                },
                                enabled = matches.size > 1,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Risultato successivo",
                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = if (matches.size > 1) 1f else 0.35f),
                                )
                            }
                            IconButton(
                                onClick = onCloseSearch,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Chiudi ricerca",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = "$langLabel, ${rawText.lines().size} righe, ${ContentHelpers.formatBytes(textFile.length())}",
                fontFamily = ArchivoFonts.body,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        if (loadError != null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                UninaEmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Impossibile leggere il file",
                    subtitle = loadError.orEmpty(),
                ) {
                    UninaPillButton(
                        text = "Apri con un'altra app",
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        primary = true,
                        onClick = { SystemIntents.openLocalFileExternal(context, textFile, displayFileName) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            if (isTruncated) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(designExt.tile)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Anteprima troncata ai primi 300 KB per prestazioni.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    UninaPillButton(
                        text = "Apri con un'altra app",
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        primary = true,
                        onClick = { SystemIntents.openLocalFileExternal(context, textFile, displayFileName) },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .then(if (isMd) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                    .padding(bottom = 32.dp),
            ) {
                Text(
                    text = displayedText,
                    fontFamily = if (isMd) ArchivoFonts.body else FontFamily.Monospace,
                    fontSize = if (isMd) 15.5.sp else 13.sp,
                    lineHeight = if (isMd) 24.sp else 21.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    onTextLayout = { textLayout = it },
                )
            }
        }
    }
}

private val MD_INLINE_TOKEN_REGEX = Regex(
    """\[([^\]\n]+)\]\((https?://[^)\s]+)\)|`([^`\n]+)`|\*\*([^*\n]+)\*\*|\*([^*\n]+)\*"""
)

private val MD_TABLE_SEP_REGEX = Regex("""^\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)+\|?$""")

private fun renderRichMarkdown(
    markdown: String,
    dark: Boolean,
    linkColor: Color,
    codeBg: Color,
    quoteColor: Color,
    onOpenUrl: (String) -> Unit,
): AnnotatedString {
    val headingColor = if (dark) Color(0xFF93C5FD) else Color(0xFF0F2C59)
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = linkColor,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.Underline,
        )
    )
    val inlineCodeStyle = SpanStyle(
        fontFamily = FontFamily.Monospace,
        background = codeBg,
        fontSize = 13.5.sp,
    )
    val lines = markdown.replace("\r\n", "\n").split('\n')

    return buildAnnotatedString {
        var inCodeBlock = false
        lines.forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock
                if (idx < lines.lastIndex) append('\n')
                return@forEachIndexed
            }

            if (inCodeBlock) {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBg,
                        fontSize = 13.sp,
                    )
                ) {
                    append(rawLine)
                }
                if (idx < lines.lastIndex) append('\n')
                return@forEachIndexed
            }

            // Salta righe separatore tabella Markdown (`| :--- | :--- |`)
            if (MD_TABLE_SEP_REGEX.matches(trimmed)) {
                return@forEachIndexed
            }

            // Tabelle Markdown: salta intestazione se seguita da separatore, rendi righe dati come elenco leggibile mobile
            if (trimmed.startsWith("|") && trimmed.endsWith("|") && trimmed.count { it == '|' } >= 2) {
                val nextTrimmed = lines.getOrNull(idx + 1)?.trim().orEmpty()
                if (MD_TABLE_SEP_REGEX.matches(nextTrimmed)) {
                    return@forEachIndexed
                }
                val cells = trimmed
                    .removePrefix("|")
                    .removeSuffix("|")
                    .split('|')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (cells.isNotEmpty()) {
                    append("• ")
                    appendMarkdownInline(cells[0], linkStyles, inlineCodeStyle, onOpenUrl)
                    if (cells.size >= 2) {
                        append(" — ")
                        appendMarkdownInline(cells[1], linkStyles, inlineCodeStyle, onOpenUrl)
                    }
                    if (cells.size >= 3) {
                        append("\n   ")
                        withStyle(SpanStyle(color = quoteColor, fontSize = 14.sp)) {
                            appendMarkdownInline(cells.drop(2).joinToString(" · "), linkStyles, inlineCodeStyle, onOpenUrl)
                        }
                    }
                    if (idx < lines.lastIndex) append('\n')
                }
                return@forEachIndexed
            }

            val headingMatch = Regex("""^(#{1,4})\s+(.+)$""").matchEntire(trimmed)
            when {
                headingMatch != null -> {
                    val level = headingMatch.groupValues[1].length
                    val text = headingMatch.groupValues[2].trim()
                    val size = when (level) {
                        1 -> 22.sp
                        2 -> 19.sp
                        3 -> 17.sp
                        else -> 16.sp
                    }
                    withStyle(
                        SpanStyle(
                            color = headingColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = size,
                        )
                    ) {
                        appendMarkdownInline(text, linkStyles, inlineCodeStyle, onOpenUrl)
                    }
                }
                trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                    withStyle(SpanStyle(color = quoteColor)) {
                        append("──────────")
                    }
                }
                trimmed.startsWith("> ") -> {
                    withStyle(SpanStyle(color = quoteColor, fontStyle = FontStyle.Italic)) {
                        append("│ ")
                        appendMarkdownInline(trimmed.removePrefix("> ").trim(), linkStyles, inlineCodeStyle, onOpenUrl)
                    }
                }
                Regex("""^[-*+]\s+""").containsMatchIn(trimmed) -> {
                    val indent = rawLine.takeWhile { it == ' ' }.length
                    val prefix = if (indent >= 2) "   ◦ " else "• "
                    val body = trimmed.replaceFirst(Regex("""^[-*+]\s+"""), "")
                    append(prefix)
                    appendMarkdownInline(body, linkStyles, inlineCodeStyle, onOpenUrl)
                }
                else -> {
                    appendMarkdownInline(rawLine, linkStyles, inlineCodeStyle, onOpenUrl)
                }
            }
            if (idx < lines.lastIndex) append('\n')
        }
    }
}

private fun AnnotatedString.Builder.appendMarkdownInline(
    text: String,
    linkStyles: TextLinkStyles,
    inlineCodeStyle: SpanStyle,
    onOpenUrl: (String) -> Unit,
) {
    var cursor = 0
    for (m in MD_INLINE_TOKEN_REGEX.findAll(text)) {
        if (m.range.first > cursor) {
            append(text.substring(cursor, m.range.first))
        }
        when {
            m.groups[1] != null && m.groups[2] != null -> {
                val label = m.groups[1]!!.value
                val url = m.groups[2]!!.value
                val link = LinkAnnotation.Url(
                    url = url,
                    styles = linkStyles,
                    linkInteractionListener = { onOpenUrl(url) },
                )
                withLink(link) {
                    append(label)
                }
            }
            m.groups[3] != null -> {
                withStyle(inlineCodeStyle) {
                    append(" ${m.groups[3]!!.value} ")
                }
            }
            m.groups[4] != null -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendMarkdownInline(m.groups[4]!!.value, linkStyles, inlineCodeStyle, onOpenUrl)
                }
            }
            m.groups[5] != null -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendMarkdownInline(m.groups[5]!!.value, linkStyles, inlineCodeStyle, onOpenUrl)
                }
            }
        }
        cursor = m.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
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
private fun InAppZipExplorer(
    zipFile: File,
    displayFileName: String = zipFile.name,
) {
    val context = LocalContext.current
    val designExt = LocalDesignColors.current
    val scope = rememberCoroutineScope()
    var entries by remember(zipFile.absolutePath) { mutableStateOf<List<ZipEntryPreview>>(emptyList()) }
    var zipError by remember(zipFile.absolutePath) { mutableStateOf<String?>(null) }
    var selectedEntryPath by rememberSaveable(zipFile.absolutePath) { mutableStateOf<String?>(null) }
    val selectedEntry = remember(entries, selectedEntryPath) {
        selectedEntryPath?.let { path -> entries.firstOrNull { it.path == path } }
    }
    var entryText by remember { mutableStateOf("") }
    var entryTruncated by remember { mutableStateOf(false) }
    var entryIsBinary by remember { mutableStateOf(false) }
    var entryReadError by remember { mutableStateOf<String?>(null) }
    var extractingEntry by remember { mutableStateOf(false) }
    var extractError by remember { mutableStateOf<String?>(null) }
    val isDark = LocalIsDarkTheme.current

    BackHandler(enabled = selectedEntry != null) {
        selectedEntryPath = null
    }

    LaunchedEffect(zipFile.absolutePath) {
        zipError = null
        val res = withContext(Dispatchers.IO) {
            runCatching { ContentHelpers.listZipEntries(zipFile) }
        }
        res.onSuccess { list ->
            entries = list
        }.onFailure { err ->
            entries = emptyList()
            zipError = err.message ?: "Archivio ZIP corrotto o non valido."
        }
    }

    LaunchedEffect(selectedEntry) {
        extractError = null
        extractingEntry = false
        entryReadError = null
        entryTruncated = false
        val target = selectedEntry ?: return@LaunchedEffect
        val ext = target.path.substringAfterLast('.', "").let { if (it.isNotEmpty()) ".${it.lowercase()}" else "" }
        if (ext in BINARY_ZIP_EXTS) {
            entryIsBinary = true
            entryText = ""
        } else {
            val res = withContext(Dispatchers.IO) {
                runCatching { ContentHelpers.readZipEntryTextBounded(zipFile, target.path) }
            }
            res.onSuccess { bounded ->
                val hasBinaryNulls = bounded.text.take(4096).any { it == '\u0000' }
                entryIsBinary = hasBinaryNulls
                entryText = if (hasBinaryNulls) "" else bounded.text
                entryTruncated = !hasBinaryNulls && bounded.truncated
            }.onFailure { err ->
                entryIsBinary = false
                entryText = ""
                entryReadError = err.message ?: "Impossibile leggere questo file dall'archivio ZIP."
            }
        }
    }

    if (zipError != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            UninaEmptyState(
                icon = Icons.Rounded.CloudOff,
                title = "Impossibile aprire lo ZIP",
                subtitle = zipError.orEmpty(),
            ) {
                UninaPillButton(
                    text = "Apri con un'altra app",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    primary = true,
                    onClick = { SystemIntents.openLocalFileExternal(context, zipFile, displayFileName) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else if (selectedEntry != null) {
        val cur = selectedEntry!!
        val leafName = cur.path.substringAfterLast('/')
        val ext = cur.path.substringAfterLast('.', "").let { if (it.isNotEmpty()) ".${it.lowercase()}" else ".txt" }
        val openExtractedEntry: () -> Unit = {
            if (!extractingEntry) {
                extractingEntry = true
                extractError = null
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            ContentHelpers.extractSingleZipEntry(
                                zipFile = zipFile,
                                targetPath = cur.path,
                                destDir = File(context.cacheDir, "exports"),
                            )
                        }
                    }
                    extractingEntry = false
                    result.onSuccess { extracted ->
                        SystemIntents.openLocalFileExternal(context, extracted, leafName)
                    }.onFailure { err ->
                        extractError = err.message ?: "Impossibile estrarre il file dallo ZIP."
                    }
                }
            }
        }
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
                    onClick = { selectedEntryPath = null },
                )
                Text(
                    text = leafName,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            when {
                entryReadError != null -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        UninaEmptyState(
                            icon = Icons.Rounded.CloudOff,
                            title = "File non leggibile",
                            subtitle = entryReadError.orEmpty(),
                        ) {
                            UninaPillButton(
                                text = "Apri con un'altra app",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                primary = true,
                                onClick = { SystemIntents.openLocalFileExternal(context, zipFile, displayFileName) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                entryIsBinary -> {
                    val sizePart = if (cur.size > 0L) " (${ContentHelpers.formatBytes(cur.size)})" else ""
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        UninaEmptyState(
                            icon = fileIconFor(ext),
                            title = "Anteprima testuale non disponibile",
                            subtitle = extractError
                                ?: "Formato ${ext.uppercase().trimStart('.')}$sizePart. Puoi estrarre questo singolo file e aprirlo con un'altra app.",
                        ) {
                            UninaPillButton(
                                text = if (extractingEntry) "Estrazione in corso..." else "Apri con un'altra app",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                primary = true,
                                enabled = !extractingEntry,
                                onClick = openExtractedEntry,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                else -> {
                    if (entryTruncated) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(designExt.tile)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = extractError ?: "Anteprima troncata ai primi 256 KB per prestazioni.",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                                color = if (extractError != null) designExt.err else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            UninaPillButton(
                                text = if (extractingEntry) "Estrazione in corso..." else "Apri con un'altra app",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                primary = true,
                                enabled = !extractingEntry,
                                onClick = openExtractedEntry,
                            )
                        }
                    }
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
                            .clickable(enabled = !item.isDirectory) { selectedEntryPath = item.path }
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
                                if (!item.isDirectory && item.size > 0L) ContentHelpers.formatBytes(item.size) else null,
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
private fun ZoomableLocalImage(
    localFile: File,
    siblingImages: List<CatalogFile> = emptyList(),
    currentFile: CatalogFile? = null,
    onSwitchFile: ((CatalogFile) -> Unit)? = null,
) {
    var scale by remember(localFile.absolutePath) { mutableFloatStateOf(1f) }
    var offset by remember(localFile.absolutePath) { mutableStateOf(Offset.Zero) }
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

    val currentIdx = remember(siblingImages, currentFile?.urlPath) {
        siblingImages.indexOfFirst { it.urlPath == currentFile?.urlPath }
    }
    val hasGallery = siblingImages.size > 1 && currentIdx >= 0 && onSwitchFile != null
    val gallerySwipeEnabled by rememberUpdatedState(scale <= 1.05f && hasGallery)
    val curGalleryIdx by rememberUpdatedState(currentIdx)
    val curSiblings by rememberUpdatedState(siblingImages)
    val curSwitchFile by rememberUpdatedState(onSwitchFile)

    Column(modifier = Modifier.fillMaxSize().background(DarkCanvasBg)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .transformable(state)
                .pointerInput(localFile.absolutePath) {
                    val thresholdPx = 80.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!gallerySwipeEnabled) return@awaitEachGesture
                        var totalDx = 0f
                        var totalDy = 0f
                        var multiTouch = false
                        var prevPos = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.size > 1) {
                                multiTouch = true
                                break
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            totalDx += change.position.x - prevPos.x
                            totalDy += change.position.y - prevPos.y
                            prevPos = change.position
                        }
                        if (!multiTouch && gallerySwipeEnabled && abs(totalDx) > thresholdPx && abs(totalDx) > abs(totalDy) * 1.4f) {
                            val idx = curGalleryIdx
                            val list = curSiblings
                            val cb = curSwitchFile
                            if (cb != null && idx >= 0) {
                                if (totalDx < 0f && idx < list.lastIndex) {
                                    cb(list[idx + 1])
                                } else if (totalDx > 0f && idx > 0) {
                                    cb(list[idx - 1])
                                }
                            }
                        }
                    }
                }
                .pointerInput(localFile.absolutePath) {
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkCanvasBg)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (hasGallery) {
                val hasPrev = currentIdx > 0
                val hasNext = currentIdx < siblingImages.lastIndex
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(DarkCanvasTile.copy(alpha = if (hasPrev) 1f else 0.45f))
                            .clickable(enabled = hasPrev) { onSwitchFile!!(siblingImages[currentIdx - 1]) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.NavigateBefore,
                            contentDescription = "Immagine precedente",
                            tint = Color(0xFFF1F5F9).copy(alpha = if (hasPrev) 1f else 0.35f),
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Precedente",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color(0xFFF1F5F9).copy(alpha = if (hasPrev) 1f else 0.35f),
                        )
                    }
                    Text(
                        text = "${currentIdx + 1} di ${siblingImages.size}",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = Color(0xFFF1F5F9),
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(DarkCanvasTile.copy(alpha = if (hasNext) 1f else 0.45f))
                            .clickable(enabled = hasNext) { onSwitchFile!!(siblingImages[currentIdx + 1]) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Successivo",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color(0xFFF1F5F9).copy(alpha = if (hasNext) 1f else 0.35f),
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = "Immagine successiva",
                            tint = Color(0xFFF1F5F9).copy(alpha = if (hasNext) 1f else 0.35f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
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
}
