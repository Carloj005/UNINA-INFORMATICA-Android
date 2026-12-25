package it.unina.informatica.app.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.view.Window
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.R
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.ExamCalendarEntryDto
import it.unina.informatica.app.data.model.ExamDateDto
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.GitCloneOs
import it.unina.informatica.app.data.repository.ReleaseChangelog
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.CourseTone
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme
import it.unina.informatica.app.ui.theme.StatusDegradedAmber
import it.unina.informatica.app.ui.theme.StatusDegradedAmberDark
import it.unina.informatica.app.ui.theme.StatusDownRed
import it.unina.informatica.app.ui.theme.StatusDownRedDark
import it.unina.informatica.app.ui.theme.StatusMaintenancePurple
import it.unina.informatica.app.ui.theme.StatusMaintenancePurpleDark
import it.unina.informatica.app.ui.theme.StatusOnlineGreen
import it.unina.informatica.app.ui.theme.StatusOnlineGreenDark
import java.io.File
import java.net.URLEncoder
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

object SystemIntents {
    fun openCustomTab(context: Context, url: String) {
        if (!ContentHelpers.isSafeWebUrl(url)) return
        val safeUrl = url.trim()
        runCatching {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(safeUrl))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
            }
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String, toastMsg: String = "Copiato: $text") {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
    }

    fun shareText(context: Context, title: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, title))
    }

    fun openEmail(context: Context, email: String, courseName: String, profName: String) {
        val subject = URLEncoder.encode("[Informatica UNINA - $courseName] Richiesta informazioni", "UTF-8").replace("+", "%20")
        val body = URLEncoder.encode(
            "Gentile Prof. $profName,\n\nLe scrivo in merito al corso di $courseName (CdL Triennale in Informatica).\n\nCordiali saluti,\n",
            "UTF-8"
        ).replace("+", "%20")
        val uri = Uri.parse("mailto:$email?subject=$subject&body=$body")
        runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, uri)) }
            .onFailure { copyToClipboard(context, "Email docente", email, "Email copiata: $email") }
    }

    fun openDocentiUnina(context: Context, profName: String) {
        val q = URLEncoder.encode(profName.replace("Prof.", "").replace("Prof.ssa", "").trim(), "UTF-8")
        openCustomTab(context, "https://www.docenti.unina.it/#!/search?query=$q")
    }

    fun openGoogleMaps(context: Context, lat: Double, lng: Double, label: String) {
        val encoded = URLEncoder.encode(label, "UTF-8")
        val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")
        val intent = Intent(Intent.ACTION_VIEW, geoUri)
        runCatching { context.startActivity(intent) }.onFailure {
            openCustomTab(context, "https://www.google.com/maps/search/?api=1&query=$lat,$lng")
        }
    }

    fun exportExamToCalendar(context: Context, entry: ExamCalendarEntryDto, date: ExamDateDto) {
        val localDate = runCatching { LocalDate.parse(date.iso) }.getOrNull() ?: return
        val startMillis = localDate.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endMillis = localDate.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val channelPart = if (entry.channel.isNotBlank()) " (${entry.channel})" else ""
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "Esame: ${entry.course}$channelPart")
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                "Docente: ${entry.prof}\nEmail: ${entry.email}\n${entry.note}\nVerificare prenotazione su Segrepass."
            )
            putExtra(CalendarContract.Events.EVENT_LOCATION, "Università Federico II - Napoli")
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "Nessuna app calendario trovata", Toast.LENGTH_SHORT).show() }
    }

    fun openPrefilledGithubIssue(context: Context, title: String, body: String, template: String = "") {
        val tEnc = URLEncoder.encode(title, "UTF-8")
        val bEnc = URLEncoder.encode(body, "UTF-8")
        val tpl = if (template.isNotBlank()) "&template=${URLEncoder.encode(template, "UTF-8")}" else ""
        val url = "${BuildConfig.REPO_BASE_URL}/issues/new?title=$tEnc&body=$bEnc$tpl"
        openCustomTab(context, url)
    }

    fun buildBetaDiagnosticsBody(): String {
        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val device = if (Build.MODEL.startsWith(manufacturer, ignoreCase = true)) {
            Build.MODEL
        } else {
            "$manufacturer ${Build.MODEL}"
        }
        return buildString {
            appendLine("### Ambiente")
            appendLine("- **App**: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
            appendLine("- **Android**: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("- **Dispositivo**: $device")
            appendLine()
            appendLine("### Cosa stavi facendo?")
            appendLine()
            appendLine("### Cosa è successo / suggerimento")
            appendLine()
        }
    }

    fun openAppBetaFeedbackIssue(
        context: Context,
        title: String = "[Beta v${BuildConfig.VERSION_NAME}] Feedback / Segnalazione",
        body: String = buildBetaDiagnosticsBody(),
    ) {
        val tEnc = URLEncoder.encode(title, "UTF-8")
        val bEnc = URLEncoder.encode(body, "UTF-8")
        val labelsEnc = URLEncoder.encode("beta-feedback,bug", "UTF-8")
        val url = "${BuildConfig.APP_REPO_URL}/issues/new?title=$tEnc&body=$bEnc&labels=$labelsEnc"
        openCustomTab(context, url)
    }

    fun installApk(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "Abilita l'installazione da questa app nelle impostazioni Android.", Toast.LENGTH_LONG).show() }
    }

    fun exportIcsFile(
        context: Context,
        icsContent: String,
        fileName: String,
        chooserTitle: String,
        subject: String,
    ) {
        if (icsContent.isBlank()) return
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText(icsContent, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/calendar")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val canViewDirect = viewIntent.resolveActivity(context.packageManager) != null
            if (canViewDirect) {
                context.startActivity(Intent.createChooser(viewIntent, chooserTitle))
            } else {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/calendar"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
            }
        }.onFailure {
            Toast.makeText(context, "Impossibile esportare il file calendario (.ics).", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportWeeklyScheduleIcs(
        context: Context,
        icsContent: String,
        fileName: String = "orario-unina.ics",
    ) {
        exportIcsFile(
            context = context,
            icsContent = icsContent,
            fileName = fileName,
            chooserTitle = "Esporta orario (.ics)",
            subject = "Orario lezioni UNINA Informatica",
        )
    }

    fun openLocalFileExternal(
        context: Context,
        localFile: File,
        displayName: String = localFile.name,
    ) {
        val rawName = displayName.ifBlank { localFile.name }
        val ext = rawName.substringAfterLast('.', localFile.extension).let {
            if (it.isNotBlank()) ".$it" else ""
        }
        val mime = ContentHelpers.mimeTypeForExtension(ext)
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (viewIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(Intent.createChooser(viewIntent, "Apri con"))
            } else {
                shareLocalFile(context, localFile, rawName, mime)
            }
        }.onFailure {
            Toast.makeText(context, "Impossibile aprire il file con un'altra app.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareLocalFile(
        context: Context,
        localFile: File,
        title: String = localFile.name,
        mimeOverride: String? = null,
    ) {
        val rawName = title.ifBlank { localFile.name }
        val ext = rawName.substringAfterLast('.', localFile.extension).let {
            if (it.isNotBlank()) ".$it" else ""
        }
        val mime = mimeOverride ?: ContentHelpers.mimeTypeForExtension(ext)
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, rawName)
                clipData = ClipData.newRawUri(rawName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Condividi file"))
        }.onFailure {
            Toast.makeText(context, "Impossibile condividere il file locale.", Toast.LENGTH_SHORT).show()
        }
    }
}

// =========================================================================
// Helper testuali & formattazione italiana (Design System Michela)
// =========================================================================

fun pluralIt(count: Int, singular: String, plural: String): String =
    "$count ${if (count == 1) singular else plural}"

private val MONTHS_SHORT = listOf("gen", "feb", "mar", "apr", "mag", "giu", "lug", "ago", "set", "ott", "nov", "dic")
private val MONTHS_FULL = listOf(
    "gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno",
    "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre",
)

fun monthShortIt(month1To12: Int): String = MONTHS_SHORT.getOrElse(month1To12 - 1) { "" }
fun monthFullIt(month1To12: Int): String = MONTHS_FULL.getOrElse(month1To12 - 1) { "" }

fun formatIsoDayMonthShort(iso: String): String {
    val d = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    return "${d.dayOfMonth} ${monthShortIt(d.monthValue)}"
}

fun formatIsoDayMonthFull(iso: String): String {
    val d = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    return "${d.dayOfMonth} ${monthFullIt(d.monthValue)}"
}

fun formatDurationItalian(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return listOfNotNull(
        if (h > 0) "$h h" else null,
        if (m > 0 || h == 0) "$m min" else null,
    ).joinToString(" ")
}

fun formatDaysCountdown(days: Long): String = when {
    days <= 0L -> "Oggi"
    days == 1L -> "Domani"
    else -> "$days giorni"
}

fun cleanDisplayFileName(rawName: String): String {
    val dot = rawName.lastIndexOf('.')
    val stem = if (dot > 0) rawName.substring(0, dot) else rawName
    return if (stem.length < 4) rawName else stem.replace('_', ' ')
}

fun categoryDisplayIt(cat: String): String = when (cat.lowercase(Locale.ITALIAN)) {
    "slides" -> "Slide"
    "appunti" -> "Appunti"
    "esami/scritto" -> "Tracce scritte"
    "esami/orale" -> "Orali"
    "esercizi" -> "Esercizi"
    "progetti" -> "Progetti"
    "libri" -> "Libri"
    "info-generali" -> "Guide e info"
    "contenuto-non-proprio" -> "Contributi"
    else -> cat.replaceFirstChar { it.uppercase() }
}

fun yearShortIt(yearGroup: String): String = when (yearGroup) {
    "Primo Anno" -> "1° anno"
    "Secondo Anno" -> "2° anno"
    "Terzo Anno" -> "3° anno"
    "Esami a Scelta" -> "a scelta"
    else -> yearGroup
}

fun semesterLabelIt(raw: String): String {
    val s = raw.trim()
    if (s.isBlank()) return ""
    return if (s.contains("semestre", ignoreCase = true)) s else "$s semestre"
}

tailrec fun Context.findActivityWindow(): Window? = when (this) {
    is Activity -> window
    is ContextWrapper -> baseContext.findActivityWindow()
    else -> null
}

/**
 * Imposta temporaneamente icone chiare o scure nella status bar (e opzionalmente nella navigation bar)
 * per schermate full-bleed colorate/scure, ripristinando automaticamente il tema corrente alla chiusura.
 */
@Composable
fun StatusBarLightIconsEffect(
    lightIcons: Boolean,
    applyNavBar: Boolean = false,
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    DisposableEffect(view, lightIcons, applyNavBar, isDark) {
        val window = view.context.findActivityWindow()
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = !lightIcons
        if (applyNavBar) {
            controller?.isAppearanceLightNavigationBars = !lightIcons
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window?.isNavigationBarContrastEnforced = false
            }
        }
        onDispose {
            controller?.isAppearanceLightStatusBars = !isDark
            if (applyNavBar) {
                controller?.isAppearanceLightNavigationBars = !isDark
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window?.isNavigationBarContrastEnforced = true
                }
            }
        }
    }
}

fun fileIconFor(ext: String): ImageVector = when (ext.lowercase()) {
    ".pdf" -> Icons.Rounded.PictureAsPdf
    ".zip", ".7z", ".tar", ".gz" -> Icons.Rounded.FolderZip
    ".png", ".jpg", ".jpeg", ".webp", ".gif" -> Icons.Rounded.Image
    ".java", ".c", ".h", ".cpp", ".hpp", ".py", ".js", ".ts", ".html", ".css", ".sql", ".sh", ".asm" -> Icons.Rounded.Code
    else -> Icons.Rounded.Description
}

fun parseClockMinutes(hhmm: String): Int =
    it.unina.informatica.app.data.repository.ContentHelpers.parseClockMinutes(hhmm)

// =========================================================================
// Mattoni del Design System UNINA Informatica (Michela Della Gatta)
// =========================================================================

@Composable
fun statusColorFor(status: String): Color {
    val isDark = LocalIsDarkTheme.current
    return when (status.lowercase()) {
        "online" -> if (isDark) StatusOnlineGreenDark else StatusOnlineGreen
        "degraded" -> if (isDark) StatusDegradedAmberDark else StatusDegradedAmber
        "maintenance" -> if (isDark) StatusMaintenancePurpleDark else StatusMaintenancePurple
        "down" -> if (isDark) StatusDownRedDark else StatusDownRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun UninaDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = LocalDesignColors.current.line,
    )
}

@Composable
fun UninaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontFamily = ArchivoFonts.displayWide,
            fontWeight = FontWeight.Bold,
            fontSize = 25.sp,
            lineHeight = 29.sp,
            letterSpacing = (-0.2).sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun UninaSubBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro", tint = contentColor)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp, end = 4.dp),
        ) {
            if (subtitle.isNullOrBlank()) {
                Text(
                    text = title,
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = title,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun UninaSectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontFamily = ArchivoFonts.displayWide,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun PillSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val ext = LocalDesignColors.current
    val activeBg = if (isDark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val pad = if (compact) 2.dp else 4.dp
    val btnHeight = if (compact) 44.dp else 44.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(ext.tile)
            .padding(pad)
            .selectableGroup(),
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(btnHeight)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (selected) activeBg else Color.Transparent)
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelect(idx) },
                    )
                    .padding(horizontal = if (compact) 2.dp else 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontFamily = if (compact) ArchivoFonts.condensedTime else ArchivoFonts.body,
                    fontSize = if (compact) 13.5.sp else 15.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun UninaFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val ext = LocalDesignColors.current
    val bg = if (selected) MaterialTheme.colorScheme.primary else ext.tile
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        }
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun UninaSearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val ext = LocalDesignColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(ext.tile)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = ArchivoFonts.body,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Pulisci", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun UninaPillButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val ext = LocalDesignColors.current
    val bg = when {
        primary -> MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.38f)
        else -> ext.tile.copy(alpha = if (enabled) 1f else 0.45f)
    }
    val fg = when {
        primary -> MaterialTheme.colorScheme.onPrimary.copy(alpha = if (enabled) 1f else 0.7f)
        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.45f)
    }
    Row(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontFamily = ArchivoFonts.body,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun UninaActionPill(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val ext = LocalDesignColors.current
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(ext.tile)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        Text(
            text = text,
            fontFamily = ArchivoFonts.body,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun UninaTextLink(
    text: String,
    onClick: () -> Unit,
    trailingIcon: ImageVector? = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            fontFamily = ArchivoFonts.body,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
        if (trailingIcon != null) {
            Icon(trailingIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun UninaFileIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(LocalDesignColors.current.tile),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun CourseCfuBadge(
    cfu: Int,
    tone: CourseTone,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tone.fill),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = cfu.toString(),
            fontFamily = ArchivoFonts.condensedNum,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 27.sp,
            lineHeight = 27.sp,
            color = tone.onFill,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
fun UninaCheckbox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (checked) MaterialTheme.colorScheme.primary else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(7.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun UninaSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (checked) MaterialTheme.colorScheme.primary else Color.Transparent
    val borderColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val thumbColor = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val thumbSize = if (checked) 24.dp else 16.dp
    Box(
        modifier = modifier
            .width(52.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(2.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = if (checked) 4.dp else 6.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

@Composable
fun UninaSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showTopDivider: Boolean = true,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (showTopDivider) UninaDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.45f)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                )
                .padding(vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            UninaSwitch(checked = checked)
        }
    }
}

@Composable
fun UninaSoftField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    minLines: Int = 1,
    singleLine: Boolean = minLines == 1,
    modifier: Modifier = Modifier,
) {
    val ext = LocalDesignColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (minLines > 1) 120.dp else 62.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ext.tile)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                minLines = minLines,
                textStyle = TextStyle(
                    fontFamily = ArchivoFonts.body,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun UninaEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            fontFamily = ArchivoFonts.displayWide,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 27.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = subtitle,
            fontFamily = ArchivoFonts.body,
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actions != null) {
            Spacer(Modifier.height(22.dp))
            actions()
        }
    }
}

@Composable
fun HeroLessonBlock(
    courseName: String,
    prof: String,
    roomCode: String,
    campus: String,
    statusLabel: String,
    timeRange: String,
    progressFraction: Float?,
    onOpenCourse: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = CoursePalette.toneFor(courseName)
    val shortRoom = roomCode.replace("Aula ", "", ignoreCase = true).trim()
    val roomFontSize = when {
        shortRoom.length <= 2 -> 86.sp
        shortRoom.length <= 4 -> 62.sp
        else -> 40.sp
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(tone.fill)
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                Text(
                    text = courseName,
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    lineHeight = 27.sp,
                    color = tone.onFill,
                )
                if (prof.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = prof,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        color = tone.onFill.copy(alpha = 0.9f),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = shortRoom,
                    fontFamily = ArchivoFonts.ultraCondensedNum,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = roomFontSize,
                    lineHeight = roomFontSize * 0.85f,
                    color = tone.onFill,
                    maxLines = 1,
                    softWrap = false,
                )
                if (campus.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = campus,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = tone.onFill.copy(alpha = 0.92f),
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = statusLabel,
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = tone.onFill,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = timeRange,
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = tone.onFill,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }

        if (progressFraction != null) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(tone.onFill.copy(alpha = 0.26f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(tone.onFill),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HeroTranslucentButton(
                text = "Apri il corso",
                icon = Icons.Rounded.School,
                onFill = tone.onFill,
                onClick = onOpenCourse,
                modifier = Modifier.weight(1f),
            )
            HeroTranslucentButton(
                text = "Trova l'aula",
                icon = Icons.Rounded.Map,
                onFill = tone.onFill,
                onClick = onOpenMap,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun HeroTranslucentButton(
    text: String,
    icon: ImageVector? = null,
    onFill: Color,
    solidWhite: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (solidWhite) Color.White else onFill.copy(alpha = 0.14f)
    val fg = if (solidWhite) Color(0xFF0F2C59) else onFill
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            fontFamily = ArchivoFonts.body,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TimelineLessonRow(
    startTime: String,
    courseName: String,
    subtitle: String,
    roomCode: String,
    isFinished: Boolean,
    showTopRail: Boolean,
    showBottomRail: Boolean,
    onClick: () -> Unit,
    onRoomClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val lineColor = LocalDesignColors.current.line
    val bg = MaterialTheme.colorScheme.background
    val tone = CoursePalette.toneFor(courseName)
    val shortRoom = roomCode.replace("Aula ", "", ignoreCase = true).trim()

    val vertPad = if (isFinished) 10.dp else 14.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = if (isFinished) 48.dp else 76.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = startTime,
            fontFamily = ArchivoFonts.condensedTime,
            fontWeight = if (isFinished) FontWeight.Medium else FontWeight.SemiBold,
            fontSize = 16.5.sp,
            color = if (isFinished) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier
                .width(46.dp)
                .padding(vertical = vertPad),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width / 2f
                val midY = size.height / 2f
                if (showTopRail) {
                    drawLine(lineColor, Offset(cx, 0f), Offset(cx, midY), strokeWidth = 2.dp.toPx())
                }
                if (showBottomRail) {
                    drawLine(lineColor, Offset(cx, midY), Offset(cx, size.height), strokeWidth = 2.dp.toPx())
                }
            }
            if (isFinished) {
                Box(
                    modifier = Modifier
                        .background(bg)
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(tone.ink(isDark)),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = vertPad),
        ) {
            Text(
                text = courseName,
                fontFamily = ArchivoFonts.body,
                fontWeight = if (isFinished) FontWeight.Medium else FontWeight.SemiBold,
                fontSize = if (isFinished) 15.sp else 15.5.sp,
                lineHeight = 20.sp,
                color = if (isFinished) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                maxLines = if (isFinished) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!isFinished && subtitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!isFinished && shortRoom.isNotBlank()) {
            Spacer(Modifier.width(10.dp))
            if (onRoomClick != null) {
                Row(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(LocalDesignColors.current.tile)
                        .clickable(onClick = onRoomClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = "Apri aula $shortRoom sulla mappa",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = shortRoom,
                        fontFamily = ArchivoFonts.condensedNum,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            } else {
                Text(
                    text = shortRoom,
                    fontFamily = ArchivoFonts.condensedNum,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(vertical = vertPad),
                )
            }
        }
    }
}

@Composable
fun TimelineBreakRow(
    gapMinutes: Int,
    modifier: Modifier = Modifier,
) {
    val lineColor = LocalDesignColors.current.line
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(56.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxHeight().width(2.dp)) {
                drawLine(
                    color = lineColor,
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "Pausa di ${formatDurationItalian(gapMinutes)}",
            fontFamily = ArchivoFonts.body,
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ExamDateColumn(
    isoDate: String,
    modifier: Modifier = Modifier,
) {
    val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull()
    Column(
        modifier = modifier.width(42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = parsed?.dayOfMonth?.toString() ?: "—",
            fontFamily = ArchivoFonts.condensedNum,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 30.sp,
            lineHeight = 29.sp,
            color = MaterialTheme.colorScheme.primary,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
        Text(
            text = parsed?.let { monthShortIt(it.monthValue) } ?: if (isoDate.isBlank()) "info" else "",
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ExamUpcomingRow(
    isoDate: String,
    courseName: String,
    prof: String,
    daysUntil: Long,
    showTopDivider: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (showTopDivider) UninaDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ExamDateColumn(isoDate = isoDate)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = courseName,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (prof.isNotBlank()) {
                    Text(
                        text = prof,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = formatDaysCountdown(daysUntil),
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = MaterialTheme.colorScheme.onBackground,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
    }
}

// =========================================================================
// Legacy compatibility wrappers (keep existing callers clean during migration)
// =========================================================================

@Composable
fun cardBorderStroke(): BorderStroke =
    BorderStroke(1.dp, LocalDesignColors.current.line)

@Composable
fun BetaBadge(modifier: Modifier = Modifier) {
    val accent = if (LocalIsDarkTheme.current) StatusDegradedAmberDark else StatusDegradedAmber
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Text(
            text = "BETA",
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun StatusPill(
    status: String,
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val dotColor = statusColorFor(status)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    UninaSectionHeader(title = title, trailing = trailing, modifier = modifier)
}

@Composable
fun InfoBadge(
    text: String,
    containerColor: Color = LocalDesignColors.current.tile,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines: Int = 1,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun TimeSlotBadge(
    startTime: String,
    endTime: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = LocalDesignColors.current.tile,
        modifier = modifier.widthIn(min = 66.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = startTime,
                fontFamily = ArchivoFonts.condensedTime,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = endTime,
                fontFamily = ArchivoFonts.condensedTime,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    UninaEmptyState(icon = icon, title = title, subtitle = subtitle, modifier = modifier)
}

/**
 * Bottom sheet riutilizzabile per il Clone Git Selettivo su PC (con Git LFS senza scaricare tutto il repo).
 * Usato sia dalla Scheda Corso sia da Hub.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectiveGitCloneSheet(
    courses: List<CourseDto>,
    initialRelPath: String = "",
    initialCourseName: String = "",
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectableCourses = remember(courses) {
        courses.filter { it.relPath.isNotBlank() }
    }
    var selectedPath by remember(initialRelPath, selectableCourses) {
        mutableStateOf(
            initialRelPath.ifBlank {
                selectableCourses.firstOrNull { it.name.equals(initialCourseName, true) }?.relPath
                    ?: selectableCourses.firstOrNull()?.relPath
                    ?: "Primo Anno"
            }
        )
    }
    var selectedOsIdx by remember { mutableIntStateOf(0) }
    val osList = GitCloneOs.entries
    val activeOs = osList[selectedOsIdx.coerceIn(0, osList.lastIndex)]
    val commandText = remember(selectedPath, activeOs) {
        ContentHelpers.buildSelectiveGitCloneCommand(
            relPath = selectedPath,
            os = activeOs,
            repoUrl = BuildConfig.REPO_BASE_URL,
        )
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
                .padding(bottom = 36.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Clone Git selettivo (PC)",
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Scarica sul computer solo la cartella del corso scelto senza consumare la quota Git LFS.",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (initialRelPath.isBlank() && selectableCourses.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Cartella da scaricare",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(selectableCourses, key = { it.relPath }) { c ->
                        UninaFilterChip(
                            label = CoursePalette.shortName(c.name),
                            selected = selectedPath == c.relPath,
                            onClick = { selectedPath = c.relPath },
                        )
                    }
                }
            } else if (initialCourseName.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = initialCourseName,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                PillSegmentedControl(
                    options = osList.map { it.label },
                    selectedIndex = selectedOsIdx,
                    onSelect = { selectedOsIdx = it },
                    compact = true,
                )
            }

            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ext.tile)
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                Text(
                    text = commandText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UninaPillButton(
                    text = "Condividi",
                    icon = Icons.Rounded.Share,
                    onClick = {
                        SystemIntents.shareText(
                            context,
                            "Comandi Git UNINA Informatica",
                            commandText,
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                UninaPillButton(
                    text = "Copia",
                    icon = Icons.Rounded.ContentCopy,
                    primary = true,
                    onClick = {
                        SystemIntents.copyToClipboard(
                            context,
                            "Comandi Git",
                            commandText,
                            "Comandi Git copiati",
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Popup modale centrato con il riepilogo sintetico delle novità di una versione.
 * Usato sia al primo avvio dopo un aggiornamento sia in anteprima prima di installare un update.
 */
@Composable
fun ChangelogPopupDialog(
    changelog: ReleaseChangelog,
    primaryActionText: String = "Ho capito",
    secondaryActionText: String? = null,
    onPrimaryAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val ext = LocalDesignColors.current
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.background

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(cardBg)
                .then(
                    if (isDark) Modifier.border(1.dp, ext.line, RoundedCornerShape(28.dp))
                    else Modifier
                )
                .padding(22.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color(0xFFE0F2FE)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Novità nella v${changelog.versionName}",
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 23.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (changelog.subtitle.isNotBlank()) {
                        Text(
                            text = changelog.subtitle,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            UninaDivider()
            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                changelog.highlights.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (item.title.isNotBlank()) {
                                Text(
                                    text = item.title,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            if (item.detail.isNotBlank()) {
                                Text(
                                    text = item.detail,
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = if (item.title.isNotBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            UninaDivider()
            Spacer(Modifier.height(16.dp))
            if (secondaryActionText != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    UninaPillButton(
                        text = secondaryActionText,
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.85f),
                    )
                    UninaPillButton(
                        text = primaryActionText,
                        primary = true,
                        onClick = onPrimaryAction,
                        modifier = Modifier.weight(1.15f),
                    )
                }
            } else {
                UninaPillButton(
                    text = primaryActionText,
                    primary = true,
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
