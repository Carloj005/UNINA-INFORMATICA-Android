package it.unina.informatica.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CommunityPayload
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.DeviceCodePrompt
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.ThemeMode
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.remote.IssueGatewayClient
import it.unina.informatica.app.data.remote.IssuePreset
import it.unina.informatica.app.data.remote.IssueSubmissionDraft
import it.unina.informatica.app.data.remote.SelectedAttachment
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.ApkDownloadState
import it.unina.informatica.app.ui.IssueSubmitState
import it.unina.informatica.app.ui.components.BetaBadge
import it.unina.informatica.app.ui.components.EmptyStateCard
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.StatusPill
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.cardBorderStroke
import it.unina.informatica.app.ui.components.pluralIt
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme
import it.unina.informatica.app.ui.theme.StatusOnlineGreen
import it.unina.informatica.app.ui.theme.StatusOnlineGreenDark

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommunityScreen(
    community: CommunityPayload,
    courses: List<CourseDto>,
    isGithubLoggedIn: Boolean,
    githubUsername: String,
    isGatewayConfigured: Boolean,
    submitState: IssueSubmitState,
    initialPreset: IssuePreset = IssuePreset.SHARE_MATERIAL,
    prefillTitle: String = "",
    prefillBody: String = "",
    prefillCourse: String = "",
    initialAttachmentUri: Uri? = null,
    onSubmitIssue: (IssueSubmissionDraft, List<SelectedAttachment>) -> Unit,
    onResetSubmitState: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val successColor = if (isDark) StatusOnlineGreenDark else StatusOnlineGreen

    var selectedPreset by remember(initialPreset) { mutableStateOf(initialPreset) }
    var title by remember(prefillTitle) { mutableStateOf(prefillTitle) }
    var description by remember(prefillBody) { mutableStateOf(prefillBody) }
    var course by remember(prefillCourse) { mutableStateOf(prefillCourse) }
    var prof by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("appunti") }
    var teamsCode by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var includeDiagnostics by remember { mutableStateOf(true) }
    var attachments by remember { mutableStateOf<List<SelectedAttachment>>(emptyList()) }
    var attachmentWarning by remember { mutableStateOf<String?>(null) }

    fun addSelectedUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val existingUris = attachments.map { it.uri }.toSet()
        val updated = attachments.toMutableList()
        val warnings = mutableListOf<String>()
        for (uri in uris) {
            if (uri in existingUris) continue
            if (updated.size >= IssueGatewayClient.MAX_ATTACHMENTS) {
                warnings += "Massimo ${IssueGatewayClient.MAX_ATTACHMENTS} allegati per segnalazione."
                break
            }
            val resolved = IssueGatewayClient.resolveSelectedAttachment(context, uri)
            if (IssueGatewayClient.isBlockedExtension(resolved.name)) {
                val ext = IssueGatewayClient.extractExtension(resolved.name)
                warnings += "${resolved.name}: formato $ext non consentito per sicurezza."
                continue
            }
            if (resolved.sizeBytes > IssueGatewayClient.MAX_FILE_BYTES) {
                warnings += "${resolved.name}: supera il limite di 90 MB."
                continue
            }
            updated += resolved
        }
        attachments = updated
        attachmentWarning = warnings.firstOrNull()
    }

    LaunchedEffect(initialAttachmentUri) {
        if (initialAttachmentUri != null) {
            addSelectedUris(listOf(initialAttachmentUri))
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(IssueGatewayClient.MAX_ATTACHMENTS)
    ) { uris -> addSelectedUris(uris) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> addSelectedUris(uris) }

    val matchingCourses = remember(courses, course) {
        val q = course.trim().lowercase()
        if (q.isBlank()) courses.take(10)
        else courses.filter {
            it.name.lowercase().contains(q) || it.aliases.lowercase().contains(q)
        }.take(8)
    }

    val canSubmitDirectly = isGatewayConfigured || isGithubLoggedIn
    val isFormValid = title.trim().length >= 4 && description.trim().length >= 5

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            if (selectedPreset.isAppRepo) "Segnalazioni & Idee App" else "Community & Segnalazioni",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (selectedPreset.isAppRepo && BuildConfig.IS_BETA) BetaBadge()
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Card risultato positivo dopo invio
            submitState.result?.let { res ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = cardBorderStroke(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = successColor)
                                Text(
                                    "Segnalazione${res.issueNumber?.let { " #$it" }.orEmpty()} inviata!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = successColor,
                                )
                            }
                            Text(
                                if (res.submittedViaGithubAccount) {
                                    "Aperta col tuo account GitHub su ${res.repoSlug}."
                                } else {
                                    "Pubblicata senza account GitHub su ${res.repoSlug}. Puoi seguire gli aggiornamenti dal link qui sotto."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(onClick = { SystemIntents.openCustomTab(context, res.issueUrl) }) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Apri su GitHub")
                                }
                                OutlinedButton(onClick = {
                                    SystemIntents.copyToClipboard(context, "Link Issue", res.issueUrl)
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copia link")
                                }
                                TextButton(onClick = {
                                    onResetSubmitState()
                                    title = ""
                                    description = ""
                                    teamsCode = ""
                                    attachments = emptyList()
                                    attachmentWarning = null
                                }) {
                                    Text("Nuova segnalazione")
                                }
                            }
                        }
                    }
                }
            }

            // Selettore 6 preset
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Scegli il tipo di segnalazione", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(IssuePreset.entries) { preset ->
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = {
                                    selectedPreset = preset
                                    if (submitState.result != null || submitState.error != null) {
                                        onResetSubmitState()
                                    }
                                },
                                label = { Text(preset.label) },
                            )
                        }
                    }
                    Text(
                        buildString {
                            append(
                                if (isGithubLoggedIn && githubUsername.isNotBlank()) {
                                    "Invio diretto con @$githubUsername"
                                } else {
                                    "Invio diretto senza account GitHub"
                                }
                            )
                            append(" • Destinazione: ${selectedPreset.repoSlug.substringAfter('/')}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Form principale + allegati
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (selectedPreset.showCourseFields) {
                            OutlinedTextField(
                                value = course,
                                onValueChange = { course = it },
                                label = { Text("Corso (es. Reti, Programmazione 1)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (matchingCourses.isNotEmpty() && matchingCourses.none { it.name.equals(course.trim(), true) }) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(matchingCourses, key = { it.name }) { c ->
                                        SuggestionChip(
                                            onClick = { course = c.name },
                                            label = { Text(c.name, maxLines = 1) },
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = prof,
                                onValueChange = { prof = it },
                                label = { Text("Docente (opzionale)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (selectedPreset.showCategoryField) {
                            Text("Categoria materiale", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IssueGatewayClient.MATERIAL_CATEGORIES.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat) },
                                    )
                                }
                            }
                        }

                        if (selectedPreset.showTeamsField) {
                            OutlinedTextField(
                                value = teamsCode,
                                onValueChange = { teamsCode = it },
                                label = { Text("Codice o link Microsoft Teams") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Titolo (${selectedPreset.titleHint})") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Descrizione") },
                            placeholder = { Text(selectedPreset.descriptionHint) },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = contact,
                            onValueChange = { contact = it },
                            label = { Text("Il tuo nome, nickname o @Telegram (opzionale)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (selectedPreset.showDiagnosticsToggle) {
                            ToggleSettingRow(
                                title = "Includi diagnostica dispositivo",
                                subtitle = "v${BuildConfig.VERSION_NAME} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.MODEL}",
                                checked = includeDiagnostics,
                                onCheckedChange = { includeDiagnostics = it },
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Sezione allegati (immagini, video, PDF, ZIP, qualsiasi file fino a 90 MB)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Allegati (${attachments.size}/${IssueGatewayClient.MAX_ATTACHMENTS})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "Foto, video, PDF, ZIP • max 90 MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    enabled = !submitState.submitting && attachments.size < IssueGatewayClient.MAX_ATTACHMENTS,
                                    onClick = {
                                        mediaPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                ) {
                                    Icon(Icons.Rounded.PermMedia, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Foto / Video")
                                }
                                OutlinedButton(
                                    enabled = !submitState.submitting && attachments.size < IssueGatewayClient.MAX_ATTACHMENTS,
                                    onClick = { filePicker.launch(arrayOf("*/*")) },
                                ) {
                                    Icon(Icons.Rounded.AttachFile, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("PDF / ZIP / File")
                                }
                            }

                            attachmentWarning?.let { warn ->
                                Text(warn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }

                            attachments.forEachIndexed { idx, att ->
                                val isImg = att.mimeType.startsWith("image/")
                                val isVid = att.mimeType.startsWith("video/")
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            when {
                                                isImg -> Icons.Rounded.Image
                                                isVid -> Icons.Rounded.Videocam
                                                else -> Icons.Rounded.Description
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                att.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (att.sizeBytes > 0L) {
                                                Text(
                                                    ContentHelpers.formatBytes(att.sizeBytes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        IconButton(
                                            enabled = !submitState.submitting,
                                            onClick = {
                                                attachments = attachments.toMutableList().apply { removeAt(idx) }
                                            },
                                        ) {
                                            Icon(Icons.Rounded.Close, "Rimuovi allegato", Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        if (submitState.submitting) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    progress = { submitState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    submitState.stageLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        submitState.error?.let { err ->
                            Text(
                                err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (canSubmitDirectly) {
                                Button(
                                    enabled = !submitState.submitting && isFormValid,
                                    onClick = {
                                        val diag = if (selectedPreset.showDiagnosticsToggle && includeDiagnostics) {
                                            "App: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})\n" +
                                                "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
                                                "Dispositivo: ${Build.MANUFACTURER} ${Build.MODEL}"
                                        } else ""
                                        val draft = IssueSubmissionDraft(
                                            preset = selectedPreset,
                                            title = title.trim(),
                                            description = description.trim(),
                                            course = if (selectedPreset.showCourseFields) course.trim() else "",
                                            prof = if (selectedPreset.showCourseFields) prof.trim() else "",
                                            category = if (selectedPreset.showCategoryField) category else "",
                                            teamsCode = if (selectedPreset.showTeamsField) teamsCode.trim() else "",
                                            contact = contact.trim(),
                                            deviceInfo = diag,
                                        )
                                        onSubmitIssue(draft, attachments)
                                    },
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        when {
                                            submitState.submitting -> "Invio in corso..."
                                            attachments.isNotEmpty() -> "Carica allegati e invia"
                                            else -> "Invia segnalazione"
                                        }
                                    )
                                }
                            }
                            TextButton(
                                enabled = !submitState.submitting,
                                onClick = {
                                    val finalTitle = IssueGatewayClient.formatFinalTitle(
                                        selectedPreset,
                                        title.ifBlank { selectedPreset.label },
                                    )
                                    if (selectedPreset.isAppRepo) {
                                        SystemIntents.openAppBetaFeedbackIssue(
                                            context,
                                            finalTitle,
                                            description.ifBlank { SystemIntents.buildBetaDiagnosticsBody() },
                                        )
                                    } else {
                                        SystemIntents.openPrefilledGithubIssue(
                                            context,
                                            finalTitle,
                                            description,
                                        )
                                    }
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Apri nel browser")
                            }
                        }

                        if (!isFormValid && !submitState.submitting) {
                            Text(
                                "Inserisci almeno un titolo (4+ caratteri) e una breve descrizione per inviare.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!selectedPreset.isAppRepo) {
                item {
                    Text(
                        "Bacheca \"Materiali cercati\" (${pluralIt(community.issues.size, "aperta", "aperte")})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (community.issues.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Rounded.Campaign,
                            "Nessuna richiesta aperta al momento",
                            "La bacheca si aggiorna automaticamente via GitHub Pages (zero rate-limit su eduroam).",
                        )
                    }
                } else {
                    items(community.issues, key = { it.number }) { issue ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { SystemIntents.openCustomTab(context, issue.htmlUrl) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = cardBorderStroke(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("#${issue.number} • ${issue.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    issue.labels.take(3).forEach { lb -> InfoBadge(lb) }
                                    if (issue.author.isNotBlank()) InfoBadge("@${issue.author}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesStatusScreen(
    status: DietiStatusPayload,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val formattedCheckedAt = remember(status.checkedAt) {
        ContentHelpers.formatIsoTimestampLocal(status.checkedAt)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Stato Servizi UNINA") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
                actions = {
                    IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "Aggiorna") }
                },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Portale CdL DIETI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusPill(status = status.status, label = status.label)
                        }
                        Text(status.summary.ifBlank { "Monitoraggio automatico ogni 30 minuti." }, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Ultimo controllo: $formattedCheckedAt • Uptime recente: ${status.uptimePct?.let { "$it%" } ?: "—"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val allServices = status.services + status.extraServices
            items(allServices, key = { it.id }) { svc ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { SystemIntents.openCustomTab(context, svc.url) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(svc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(svc.detail.ifBlank { svc.url }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(status = svc.status, label = svc.status.replaceFirstChar { it.uppercase() })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserProfile,
    appRelease: AppReleasePayload,
    apkDownload: ApkDownloadState,
    isGithubLoggedIn: Boolean,
    devicePrompt: DeviceCodePrompt?,
    oauthMessage: String?,
    onUpdateAcademic: (year: Int, channel: String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAmoledDark: (Boolean) -> Unit,
    onUpdateNotifPrefs: (enabled: Boolean?, newFiles: Boolean?, exams: Boolean?, dieti: Boolean?) -> Unit,
    onStartGithubLogin: (customClientId: String) -> Unit,
    onDisconnectGithub: () -> Unit,
    onSyncGist: () -> Unit,
    onRestoreGist: () -> Unit,
    onExportLocalBackup: (Uri) -> Unit,
    onImportLocalBackup: (Uri) -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenBetaFeedback: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var customClientId by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportLocalBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportLocalBackup(uri) }

    val hasUpdate = ContentHelpers.hasNewerRelease(appRelease, BuildConfig.VERSION_CODE)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Impostazioni & Backup") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Profilo accademico
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Profilo Studente", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(1, 2, 3).forEach { y ->
                                FilterChip(
                                    selected = profile.year == y,
                                    onClick = {
                                        val ch = if (y > 1 && profile.channel == "FG3") "FG1" else profile.channel
                                        onUpdateAcademic(y, ch)
                                    },
                                    label = { Text("${y}° Anno") },
                                )
                            }
                        }
                        val channels = if (profile.year == 1) listOf("FG1", "FG2", "FG3") else listOf("FG1", "FG2")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            channels.forEach { ch ->
                                FilterChip(
                                    selected = profile.channel == ch,
                                    onClick = { onUpdateAcademic(profile.year, ch) },
                                    label = { Text(ch) },
                                )
                            }
                        }
                    }
                }
            }

            // Tema e aspetto
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Aspetto & Tema", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                ThemeMode.SYSTEM to "Sistema",
                                ThemeMode.LIGHT to "Chiaro",
                                ThemeMode.DARK to "Scuro",
                            ).forEach { (mode, lbl) ->
                                FilterChip(
                                    selected = profile.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            ToggleSettingRow(
                                title = "Material You (Dynamic Color)",
                                subtitle = "Adatta la palette ai colori dello sfondo Android",
                                checked = profile.useDynamicColor,
                                onCheckedChange = onSetDynamicColor,
                            )
                        }
                        ToggleSettingRow(
                            title = "Nero AMOLED puro",
                            subtitle = "Sfondo #000000 in tema scuro per display OLED",
                            checked = profile.amoledDark,
                            onCheckedChange = onSetAmoledDark,
                        )
                    }
                }
            }

            // Notifiche WorkManager
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Notifiche in Background", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        ToggleSettingRow(
                            title = "Abilita notifiche automatiche",
                            subtitle = "Controllo leggero (< 1 KB) ogni 6 ore",
                            checked = profile.notificationsEnabled,
                            onCheckedChange = { onUpdateNotifPrefs(it, null, null, null) },
                        )
                        ToggleSettingRow(
                            title = "Nuovi file nei corsi fissati",
                            subtitle = "Avvisa quando escono nuove slide o tracce",
                            checked = profile.notifyNewFiles,
                            onCheckedChange = { onUpdateNotifPrefs(null, it, null, null) },
                        )
                        ToggleSettingRow(
                            title = "Promemoria appelli & cambi DIETI",
                            subtitle = "Avvisi a 7 giorni e 1 giorno dagli esami salvati",
                            checked = profile.notifyExamReminders,
                            onCheckedChange = { onUpdateNotifPrefs(null, null, it, null) },
                        )
                        ToggleSettingRow(
                            title = "Ripristino sito DIETI",
                            subtitle = "Notifica quando torna online dopo un down",
                            checked = profile.notifyDietiRecovery,
                            onCheckedChange = { onUpdateNotifPrefs(null, null, null, it) },
                        )
                    }
                }
            }

            // Backup Locale JSON
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Backup Locale (Libretto, Checklist & Progressi)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { exportLauncher.launch("unina-informatica-backup.json") },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Backup, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Esporta JSON")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.CloudDownload, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Importa JSON")
                            }
                        }
                    }
                }
            }

            // Login GitHub OAuth Device Flow Opzionale + Backup Gist Privato
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Account GitHub Opzionale (OAuth Device Flow)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Permette backup cloud sul tuo Gist privato e creazione Issue nativa. Token cifrato in Android Keystore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (isGithubLoggedIn) {
                            Text("Connesso come @${profile.githubUsername.ifBlank { "GitHub" }}", fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onSyncGist, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.CloudUpload, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salva su Gist")
                                }
                                OutlinedButton(onClick = onRestoreGist, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.CloudDownload, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ripristina")
                                }
                            }
                            OutlinedButton(onClick = onDisconnectGithub) { Text("Disconnetti GitHub") }
                        } else {
                            if (BuildConfig.GITHUB_OAUTH_CLIENT_ID.isBlank()) {
                                OutlinedTextField(
                                    value = customClientId,
                                    onValueChange = { customClientId = it },
                                    label = { Text("GitHub OAuth Client ID (opzionale)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Button(onClick = { onStartGithubLogin(customClientId.trim()) }) {
                                Text("Collega account GitHub")
                            }
                            devicePrompt?.let { p ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Codice: ${p.userCode}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(onClick = { SystemIntents.copyToClipboard(context, "Codice GitHub", p.userCode) }) {
                                                Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Copia")
                                            }
                                            Button(onClick = { SystemIntents.openCustomTab(context, p.verificationUri) }) {
                                                Text("Apri GitHub")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        oauthMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Versione & Auto-Updater GitHub Releases
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Versione App & Aggiornamenti", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (BuildConfig.IS_BETA) BetaBadge()
                        }
                        Text(
                            "Installata: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})" +
                                if (appRelease.versionName.isNotBlank()) " • Ultima su GitHub: v${appRelease.versionName}" else "",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (BuildConfig.IS_BETA) {
                            Text(
                                "Stai usando la Beta pubblica per studenti tester. Gli aggiornamenti vengono notificati automaticamente in-app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (apkDownload.downloading) {
                            LinearProgressIndicator(progress = { apkDownload.progressPct / 100f }, modifier = Modifier.fillMaxWidth())
                            Text("Download APK: ${apkDownload.progressPct}%", style = MaterialTheme.typography.labelSmall)
                        } else if (hasUpdate) {
                            Button(onClick = onInstallUpdate) {
                                Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Aggiorna a v${appRelease.versionName}")
                            }
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (BuildConfig.IS_BETA) {
                                    Button(onClick = onOpenBetaFeedback) {
                                        Icon(Icons.Rounded.BugReport, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Segnala bug Beta")
                                    }
                                }
                                OutlinedButton(onClick = { SystemIntents.openCustomTab(context, appRelease.releaseUrl) }) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("GitHub Releases")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
