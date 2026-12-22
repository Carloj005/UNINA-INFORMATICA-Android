package it.unina.informatica.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.ExamCalendarEntryDto
import it.unina.informatica.app.data.model.ExamDateDto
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

object SystemIntents {
    fun openCustomTab(context: Context, url: String) {
        if (url.isBlank()) return
        runCatching {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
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
}

fun pluralIt(count: Int, singular: String, plural: String): String =
    "$count ${if (count == 1) singular else plural}"

@Composable
fun statusColorFor(status: String): Color {
    val isDark = LocalIsDarkTheme.current
    return when (status.lowercase()) {
        "online" -> if (isDark) StatusOnlineGreenDark else StatusOnlineGreen
        "degraded" -> if (isDark) StatusDegradedAmberDark else StatusDegradedAmber
        "maintenance" -> if (isDark) StatusMaintenancePurpleDark else StatusMaintenancePurple
        "down" -> if (isDark) StatusDownRedDark else StatusDownRed
        else -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    }
}

@Composable
fun cardBorderStroke(): BorderStroke =
    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

@Composable
fun StatusPill(
    status: String,
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val dotColor = statusColorFor(status)
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(999.dp),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.28f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = dotColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) trailing()
    }
}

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
fun InfoBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines: Int = 1,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier.widthIn(min = 66.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = startTime,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = endTime,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = cardBorderStroke(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
