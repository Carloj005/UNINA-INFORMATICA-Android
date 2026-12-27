package it.unina.informatica.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CommunityPayload
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.DeviceCodePrompt
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.ServiceStatusDto
import it.unina.informatica.app.data.model.ThemeMode
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.remote.IssueGatewayClient
import it.unina.informatica.app.data.remote.IssuePreset
import it.unina.informatica.app.data.remote.IssueSubmissionDraft
import it.unina.informatica.app.data.remote.SelectedAttachment
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.ApkDownloadState
import it.unina.informatica.app.ui.GoogleCloudState
import it.unina.informatica.app.ui.IssueSubmitState
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSectionHeader
import it.unina.informatica.app.ui.components.UninaSoftField
import it.unina.informatica.app.ui.components.UninaSubBar
import it.unina.informatica.app.ui.components.UninaSwitchRow
import it.unina.informatica.app.ui.components.UninaTextLink
import it.unina.informatica.app.ui.components.categoryDisplayIt
import it.unina.informatica.app.ui.components.pluralIt
import it.unina.informatica.app.ui.components.statusColorFor
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import java.util.Locale

private val COMMUNITY_OTHER_CHANNELS = listOf(
    Triple("Gruppi Telegram studenti", "Canali e gruppi del CdL", "https://t.me/+7HOZaOMbgSphNGM0"),
    Triple("Discussioni su GitHub", "Domande, idee e confronti", "https://github.com/Carloj005/UNINA-INFORMATICA/discussions"),
    Triple("Valutazione corsi e docenti", "Modulo anonimo", "https://forms.gle/seGUyzc2HiRxmpDs9"),
    Triple("Valutazione qualità materiale", "Modulo anonimo", "https://forms.gle/KFHXPqoKNj1LyCk67"),
    Triple(
        "Raccolta domande esami orali",
        "Modulo anonimo",
        "https://docs.google.com/forms/d/e/1FAIpQLSfvGQmwT_MQWKN01Ru08KnlvdL-S65TlTPMx-NLvd9kYmX_Xg/viewform",
    ),
)

private val SelectedAttachmentsSaver = listSaver<List<SelectedAttachment>, Any>(
    save = { list ->
        list.flatMap { att -> listOf(att.uri.toString(), att.name, att.sizeBytes, att.mimeType) }
    },
    restore = { flat ->
        flat.chunked(4).mapNotNull { chunk ->
            if (chunk.size < 4) return@mapNotNull null
            val uriStr = chunk[0] as? String ?: return@mapNotNull null
            val name = chunk[1] as? String ?: return@mapNotNull null
            val size = (chunk[2] as? Number)?.toLong() ?: 0L
            val mime = chunk[3] as? String ?: "application/octet-stream"
            SelectedAttachment(Uri.parse(uriStr), name, size, mime)
        }
    },
)

@OptIn(ExperimentalLayoutApi::class)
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
    prefillProf: String = "",
    prefillCategory: String = "",
    initialAttachmentUris: List<Uri> = emptyList(),
    onSubmitIssue: (IssueSubmissionDraft, List<SelectedAttachment>) -> Unit,
    onResetSubmitState: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current

    var selectedPresetId by rememberSaveable(initialPreset.id) { mutableStateOf(initialPreset.id) }
    val selectedPreset = remember(selectedPresetId) { IssuePreset.fromId(selectedPresetId) }
    var title by rememberSaveable(prefillTitle) { mutableStateOf(prefillTitle) }
    var description by rememberSaveable(prefillBody) { mutableStateOf(prefillBody) }
    var course by rememberSaveable(prefillCourse) { mutableStateOf(prefillCourse) }
    var prof by rememberSaveable(prefillProf) { mutableStateOf(prefillProf) }
    var category by rememberSaveable(prefillCategory) { mutableStateOf(prefillCategory.ifBlank { "appunti" }) }
    var teamsCode by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var includeDiagnostics by rememberSaveable { mutableStateOf(true) }
    val initialAttachmentKey = remember(initialAttachmentUris) {
        initialAttachmentUris.joinToString("|") { it.toString() }
    }
    var attachments by rememberSaveable(stateSaver = SelectedAttachmentsSaver) {
        mutableStateOf(emptyList())
    }
    var initialAttachmentsApplied by rememberSaveable(initialAttachmentKey) {
        mutableStateOf(false)
    }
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
                val blockedExt = IssueGatewayClient.extractExtension(resolved.name)
                warnings += "${resolved.name}: formato $blockedExt non consentito per sicurezza."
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

    LaunchedEffect(initialAttachmentKey) {
        if (!initialAttachmentsApplied && initialAttachmentUris.isNotEmpty()) {
            addSelectedUris(initialAttachmentUris)
            initialAttachmentsApplied = true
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
        if (q.isBlank()) courses.take(8)
        else courses.filter {
            it.name.lowercase().contains(q) || it.aliases.lowercase().contains(q)
        }.take(6)
    }

    val canSubmitDirectly = isGatewayConfigured || isGithubLoggedIn
    val isFormValid = title.trim().length >= 4 && description.trim().length >= 5

    // Schermata di conferma pulita dopo invio riuscito (Michela `inviata`)
    val submittedResult = submitState.result
    if (submittedResult != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            UninaSubBar(title = "Segnalazione", onBack = onBack)
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                UninaEmptyState(
                    icon = Icons.Rounded.CheckCircle,
                    iconTint = ext.ok,
                    title = "Segnalazione inviata",
                    subtitle = buildString {
                        if (submittedResult.issueNumber != null) {
                            append("È la numero ${submittedResult.issueNumber}. ")
                        }
                        append(
                            if (submittedResult.submittedViaGithubAccount) {
                                "Aperta col tuo account GitHub su ${submittedResult.repoSlug}."
                            } else {
                                "Puoi seguirne gli sviluppi su GitHub, anche senza account."
                            }
                        )
                    },
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UninaPillButton(
                            text = "Apri su GitHub",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            primary = true,
                            onClick = { SystemIntents.openCustomTab(context, submittedResult.issueUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        UninaPillButton(
                            text = "Copia il link",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = { SystemIntents.copyToClipboard(context, "Link Issue", submittedResult.issueUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        UninaPillButton(
                            text = "Nuova segnalazione",
                            onClick = {
                                onResetSubmitState()
                                title = ""
                                description = ""
                                teamsCode = ""
                                attachments = emptyList()
                                attachmentWarning = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UninaSubBar(
            title = if (selectedPreset.isAppRepo) "Segnala un bug" else "Community",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 44.dp),
        ) {
            // 6 preset pillole orizzontali
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(IssuePreset.entries) { preset ->
                        UninaFilterChip(
                            label = preset.label,
                            selected = selectedPreset == preset,
                            onClick = {
                                selectedPresetId = preset.id
                                if (submitState.error != null) onResetSubmitState()
                            },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = buildString {
                        if (selectedPreset.isAppRepo) {
                            append("Versione ${BuildConfig.VERSION_NAME}. ")
                        }
                        append(
                            if (isGithubLoggedIn && githubUsername.isNotBlank()) {
                                "Invio con @$githubUsername. La segnalazione è pubblica."
                            } else {
                                "Non serve un account GitHub. La segnalazione è pubblica."
                            }
                        )
                    },
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // Campi soft senza bordi (.fld)
            item {
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (selectedPreset.showCourseFields) {
                        UninaSoftField(
                            label = "Corso",
                            value = course,
                            onValueChange = { course = it },
                            placeholder = "Es. Reti, Programmazione 1",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        if (matchingCourses.isNotEmpty() && matchingCourses.none { it.name.equals(course.trim(), true) }) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(matchingCourses, key = { it.name }) { c ->
                                    UninaFilterChip(
                                        label = CoursePalette.shortName(c.name),
                                        selected = false,
                                        onClick = { course = c.name },
                                    )
                                }
                            }
                        }
                        UninaSoftField(
                            label = "Docente, facoltativo",
                            value = prof,
                            onValueChange = { prof = it },
                            placeholder = "Nome del docente",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                    if (selectedPreset.showCategoryField) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Che cosa condividi",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IssueGatewayClient.MATERIAL_CATEGORIES.forEach { cat ->
                                UninaFilterChip(
                                    label = categoryDisplayIt(cat),
                                    selected = category == cat,
                                    onClick = { category = cat },
                                )
                            }
                        }
                    }

                    if (selectedPreset.showTeamsField) {
                        UninaSoftField(
                            label = "Codice o link Microsoft Teams",
                            value = teamsCode,
                            onValueChange = { teamsCode = it },
                            placeholder = "Es. 3hlysq8 oppure https://teams.microsoft.com/...",
                        )
                    }

                    UninaSoftField(
                        label = "Titolo",
                        value = title,
                        onValueChange = { title = it },
                        placeholder = selectedPreset.titleHint,
                    )

                    UninaSoftField(
                        label = "Descrizione",
                        value = description,
                        onValueChange = { description = it },
                        placeholder = selectedPreset.descriptionHint,
                        minLines = 4,
                        singleLine = false,
                    )

                    UninaSoftField(
                        label = "Il tuo nome, facoltativo",
                        value = contact,
                        onValueChange = { contact = it },
                        placeholder = "Nome, nickname o Telegram",
                    )

                    if (selectedPreset.showDiagnosticsToggle) {
                        UninaSwitchRow(
                            title = "Allega i dati del telefono",
                            subtitle = "Versione dell'app, Android e modello",
                            checked = includeDiagnostics,
                            onCheckedChange = { includeDiagnostics = it },
                            showTopDivider = false,
                        )
                    }
                    }
                }
            }

            // Sezione Allegati fino a 90 MB
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(22.dp))
                UninaSectionHeader(
                    title = if (attachments.isEmpty()) "Allegati" else "Allegati (${attachments.size}/${IssueGatewayClient.MAX_ATTACHMENTS})",
                    trailing = {
                        Text(
                            text = "fino a 90 MB",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UninaPillButton(
                        text = "Foto o video",
                        icon = Icons.Rounded.PermMedia,
                        enabled = !submitState.submitting && attachments.size < IssueGatewayClient.MAX_ATTACHMENTS,
                        onClick = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    UninaPillButton(
                        text = "File",
                        icon = Icons.Rounded.AttachFile,
                        enabled = !submitState.submitting && attachments.size < IssueGatewayClient.MAX_ATTACHMENTS,
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f),
                    )
                }

                attachmentWarning?.let { warn ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = warn,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        color = ext.err,
                    )
                }

                if (attachments.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        attachments.forEachIndexed { idx, att ->
                            val isImg = att.mimeType.startsWith("image/")
                            val isVid = att.mimeType.startsWith("video/")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ext.tile)
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                        text = att.name,
                                        fontFamily = ArchivoFonts.body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (att.sizeBytes > 0L) {
                                        Text(
                                            text = ContentHelpers.formatBytes(att.sizeBytes),
                                            fontFamily = ArchivoFonts.body,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(
                                    enabled = !submitState.submitting,
                                    onClick = {
                                        attachments = attachments.toMutableList().apply { removeAt(idx) }
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, "Rimuovi", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Progresso upload / errore
                if (submitState.submitting) {
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(submitState.progress.coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = submitState.stageLabel,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                submitState.error?.let { err ->
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = err,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        color = ext.err,
                    )
                }

                // Pulsante Invia principale + link Apri nel browser
                Spacer(Modifier.height(22.dp))
                if (canSubmitDirectly) {
                    UninaPillButton(
                        text = when {
                            submitState.submitting -> "Invio in corso..."
                            attachments.isNotEmpty() -> "Carica allegati e invia"
                            else -> "Invia"
                        },
                        icon = Icons.AutoMirrored.Rounded.Send,
                        primary = true,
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
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (!isFormValid && !submitState.submitting) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Inserisci almeno un titolo (4+ caratteri) e una breve descrizione.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    UninaTextLink(
                        text = "Apri nel browser",
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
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
                                SystemIntents.openPrefilledGithubIssue(context, finalTitle, description)
                            }
                        },
                    )
                }
                }
            }

            // Bacheca "Materiali cercati" (righe borderless con divisore)
            if (!selectedPreset.isAppRepo) {
                item {
                    Spacer(Modifier.height(28.dp))
                    UninaSectionHeader(
                        title = "Materiali cercati",
                        modifier = Modifier.padding(horizontal = 20.dp),
                        trailing = {
                            Text(
                                text = pluralIt(community.issues.size, "aperta", "aperte"),
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        },
                    )
                }

                if (community.issues.isEmpty()) {
                    item {
                        UninaEmptyState(
                            icon = Icons.Rounded.Campaign,
                            title = "Nessuna richiesta aperta",
                            subtitle = "La bacheca si aggiorna automaticamente da GitHub Pages.",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                } else {
                    itemsIndexed(community.issues, key = { _, it -> it.number }) { idx, issue ->
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                            if (idx > 0) UninaDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { SystemIntents.openCustomTab(context, issue.htmlUrl) }
                                    .padding(vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = issue.title,
                                        fontFamily = ArchivoFonts.body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.5.sp,
                                        lineHeight = 20.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val sub = listOfNotNull(
                                        "Richiesta ${issue.number}",
                                        issue.author.takeIf { it.isNotBlank() }?.let { "@$it" },
                                    ).joinToString(", ")
                                    Text(
                                        text = sub,
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // Altri canali (Telegram, Discussions, Moduli anonimi)
                item {
                    Spacer(Modifier.height(26.dp))
                    UninaSectionHeader(
                        title = "Altri canali",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
                itemsIndexed(COMMUNITY_OTHER_CHANNELS) { idx, (label, sub, url) ->
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        if (idx > 0) UninaDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { SystemIntents.openCustomTab(context, url) }
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = label,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = sub,
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun statusLabelItalian(raw: String): String = when (raw.lowercase()) {
    "online" -> "Online"
    "degraded" -> "Lento"
    "maintenance" -> "Manutenzione"
    "down" -> "Down"
    else -> "Non verificato"
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ServicesStatusScreen(
    status: DietiStatusPayload,
    isSyncing: Boolean = false,
    onRefresh: () -> Unit,
    onReportCalendarError: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    val formattedCheckedAt = remember(status.checkedAt) {
        ContentHelpers.formatIsoTimestampLocal(status.checkedAt)
    }
    val downExtraServices = remember(status.extraServices) {
        status.extraServices.filter { !it.status.equals("online", ignoreCase = true) }
    }
    val dietiStatusNorm = status.status.lowercase()
    val bigHeadline = when (dietiStatusNorm) {
        "online" -> "Portale DIETI online"
        "degraded" -> "Portale DIETI lento"
        "maintenance" -> "DIETI in manutenzione"
        "down" -> "Portale DIETI offline"
        else -> {
            val downDieti = status.services.filter { !it.status.equals("online", ignoreCase = true) }
            if (status.services.isNotEmpty() && downDieti.isEmpty()) "Portale DIETI online"
            else "Stato servizi DIETI"
        }
    }

    val historyWindow = remember(status.history) {
        status.history.takeLast(36)
    }
    var selectedBarIdx by remember(historyWindow) { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UninaSubBar(
            title = "Stato servizi",
            onBack = onBack,
            actions = {
                IconButton(onClick = onRefresh, enabled = !isSyncing, modifier = Modifier.size(48.dp)) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Aggiorna",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )

        PullToRefreshBox(
            isRefreshing = isSyncing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 44.dp),
        ) {
            item {
                Text(
                    text = bigHeadline,
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = buildString {
                        val dietiText = if (dietiStatusNorm == "online") {
                            "Il portale del CdL e la pagina del calendario esami rispondono correttamente."
                        } else {
                            status.summary.ifBlank { "Stato DIETI: ${status.label}." }
                        }
                        append(dietiText)
                        if (dietiStatusNorm == "online" && downExtraServices.isNotEmpty()) {
                            val names = downExtraServices.joinToString(", ") {
                                it.name.replace(" UNINA", "").trim()
                            }
                            append(" Attenzione: $names non risponde al momento.")
                        }
                        if (formattedCheckedAt.isNotBlank() && formattedCheckedAt != "—") {
                            append(" Ultimo controllo: $formattedCheckedAt (ogni 30 min).")
                        } else {
                            append(" Controllo automatico ogni 30 minuti.")
                        }
                    },
                    fontFamily = ArchivoFonts.body,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Banner rassicurante quando DIETI è offline o in manutenzione
                if (dietiStatusNorm == "down" || dietiStatusNorm == "maintenance") {
                    Spacer(Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(ext.tile)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "L'app continua a funzionare",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Catalogo, appunti salvati offline, codici Teams e calendario esami già sincronizzato restano sempre consultabili qui.",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Barra storico uptime interattiva
                if (historyWindow.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(ext.tile)
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Ultimi ${historyWindow.size} controlli",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            status.uptimePct?.let { pct ->
                                val formattedPct = if (pct % 1.0 == 0.0) {
                                    "${pct.toInt()}%"
                                } else {
                                    String.format(Locale.ITALIAN, "%.1f%%", pct)
                                }
                                Text(
                                    text = "$formattedPct uptime",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            historyWindow.forEachIndexed { idx, pt ->
                                val isSel = selectedBarIdx == idx
                                val dimmed = selectedBarIdx != null && !isSel
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (isSel) 32.dp else 28.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            statusColorFor(pt.s).copy(alpha = if (dimmed) 0.35f else 1f)
                                        )
                                        .clickable {
                                            selectedBarIdx = if (isSel) null else idx
                                        },
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        val inspected = selectedBarIdx?.let { historyWindow.getOrNull(it) }
                        if (inspected != null) {
                            val detail = listOfNotNull(
                                ContentHelpers.formatIsoTimestampLocal(inspected.t).takeIf { it != "—" },
                                statusLabelItalian(inspected.s),
                                if (inspected.ms > 0) "${inspected.ms} ms" else null,
                            ).joinToString(" · ")
                            Text(
                                text = detail,
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        } else {
                            Text(
                                text = "Tocca una barra per vedere data, stato e latenza",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "online" to "Online",
                                "degraded" to "Lento",
                                "maintenance" to "Manutenzione",
                                "down" to "Down",
                            ).forEach { (code, lbl) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(statusColorFor(code)),
                                    )
                                    Text(
                                        text = lbl,
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }

            if (status.services.isNotEmpty()) {
                item {
                    UninaSectionHeader(title = "Portale DIETI")
                }
                itemsIndexed(status.services, key = { idx, s -> "dieti_${s.id}_$idx" }) { idx, svc ->
                    ServiceStatusRow(
                        svc = svc,
                        showTopDivider = idx > 0,
                        onClick = { SystemIntents.openCustomTab(context, svc.url) },
                    )
                }
            }

            if (status.extraServices.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(22.dp))
                    UninaSectionHeader(title = "Altri servizi UNINA")
                }
                itemsIndexed(status.extraServices, key = { idx, s -> "extra_${s.id}_$idx" }) { idx, svc ->
                    ServiceStatusRow(
                        svc = svc,
                        showTopDivider = idx > 0,
                        onClick = { SystemIntents.openCustomTab(context, svc.url) },
                    )
                }
            }

            item {
                Spacer(Modifier.height(26.dp))
                UninaPillButton(
                    text = "Segnala problema calendario",
                    icon = Icons.Rounded.Flag,
                    onClick = onReportCalendarError,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        }
    }
}

@Composable
private fun ServiceStatusRow(
    svc: ServiceStatusDto,
    showTopDivider: Boolean,
    onClick: () -> Unit,
) {
    val ext = LocalDesignColors.current
    val isOnline = svc.status.equals("online", ignoreCase = true)
    val dotColor = statusColorFor(svc.status)
    val detailText = if (isOnline && svc.latencyMs > 0) {
        "Online, risponde in ${String.format(Locale.ITALIAN, "%.1f", svc.latencyMs / 1000.0)} s"
    } else {
        svc.detail.ifBlank { if (isOnline) "Online" else "Non raggiungibile" }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showTopDivider) UninaDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = svc.name,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = detailText,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = if (isOnline) MaterialTheme.colorScheme.onSurfaceVariant else ext.err,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserProfile,
    appRelease: AppReleasePayload,
    apkDownload: ApkDownloadState,
    googleCloudState: GoogleCloudState,
    isGithubLoggedIn: Boolean,
    devicePrompt: DeviceCodePrompt?,
    oauthMessage: String?,
    onUpdateAcademic: (year: Int, channel: String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAmoledDark: (Boolean) -> Unit,
    onUpdateNotifPrefs: (enabled: Boolean?, newFiles: Boolean?, exams: Boolean?, dieti: Boolean?) -> Unit,
    onSignInGoogle: () -> Unit,
    onSyncGoogleCloud: () -> Unit,
    onRestoreGoogleCloud: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onDeleteGoogleAccount: () -> Unit,
    onStartGithubLogin: (customClientId: String) -> Unit,
    onDisconnectGithub: () -> Unit,
    onSyncGist: () -> Unit,
    onRestoreGist: () -> Unit,
    onExportLocalBackup: (Uri) -> Unit,
    onImportLocalBackup: (Uri) -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenInstalledChangelog: () -> Unit,
    onPreviewUpdateChangelog: () -> Unit,
    onOpenIntroReplay: () -> Unit,
    onOpenBetaFeedback: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    var customClientId by rememberSaveable { mutableStateOf("") }
    var showDeleteGoogleDialog by rememberSaveable { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportLocalBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportLocalBackup(uri) }

    val hasUpdate = BuildConfig.ENABLE_SELF_UPDATE && ContentHelpers.hasNewerRelease(appRelease, BuildConfig.VERSION_CODE)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UninaSubBar(title = "Impostazioni", onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 44.dp),
        ) {
            // PROFILO
            item {
                UninaSectionHeader(title = "Profilo")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(1, 2, 3).forEach { y ->
                        UninaFilterChip(
                            label = "$y° anno",
                            selected = profile.year == y,
                            onClick = {
                                val ch = if (y > 1 && profile.channel == "FG3") "FG1" else profile.channel
                                onUpdateAcademic(y, ch)
                            },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                val channels = if (profile.year == 1) listOf("FG1", "FG2", "FG3") else listOf("FG1", "FG2")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    channels.forEach { ch ->
                        UninaFilterChip(
                            label = ch,
                            selected = profile.channel == ch,
                            onClick = { onUpdateAcademic(profile.year, ch) },
                        )
                    }
                }
            }

            // ASPETTO
            item {
                Spacer(Modifier.height(30.dp))
                UninaSectionHeader(title = "Aspetto")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        ThemeMode.SYSTEM to "Sistema",
                        ThemeMode.LIGHT to "Chiaro",
                        ThemeMode.DARK to "Scuro",
                    ).forEach { (mode, lbl) ->
                        UninaFilterChip(
                            label = lbl,
                            selected = profile.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    UninaSwitchRow(
                        title = "Colori dello sfondo",
                        subtitle = "Prende la tinta dallo sfondo del telefono. I corsi tengono il loro colore",
                        checked = profile.useDynamicColor,
                        onCheckedChange = onSetDynamicColor,
                        showTopDivider = false,
                    )
                }
                UninaSwitchRow(
                    title = "Nero pieno",
                    subtitle = "Nel tema scuro, per gli schermi OLED",
                    checked = profile.amoledDark,
                    enabled = profile.themeMode != ThemeMode.LIGHT,
                    onCheckedChange = onSetAmoledDark,
                    showTopDivider = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                )
            }

            // NOTIFICHE
            item {
                Spacer(Modifier.height(26.dp))
                UninaSectionHeader(title = "Notifiche")
                UninaSwitchRow(
                    title = "Notifiche automatiche",
                    subtitle = "Un controllo leggero ogni 6 ore",
                    checked = profile.notificationsEnabled,
                    onCheckedChange = { onUpdateNotifPrefs(it, null, null, null) },
                    showTopDivider = false,
                )
                UninaSwitchRow(
                    title = "Nuovi file nei corsi fissati",
                    subtitle = "Slide e tracce appena caricate",
                    checked = profile.notifyNewFiles,
                    enabled = profile.notificationsEnabled,
                    onCheckedChange = { onUpdateNotifPrefs(null, it, null, null) },
                )
                UninaSwitchRow(
                    title = "Appelli salvati",
                    subtitle = "7 giorni prima e il giorno prima",
                    checked = profile.notifyExamReminders,
                    enabled = profile.notificationsEnabled,
                    onCheckedChange = { onUpdateNotifPrefs(null, null, it, null) },
                )
                UninaSwitchRow(
                    title = "Sito DIETI di nuovo online",
                    subtitle = "Dopo un'interruzione",
                    checked = profile.notifyDietiRecovery,
                    enabled = profile.notificationsEnabled,
                    onCheckedChange = { onUpdateNotifPrefs(null, null, null, it) },
                )
            }

            // BACKUP LOCALE
            item {
                Spacer(Modifier.height(26.dp))
                UninaSectionHeader(title = "Backup")
                Text(
                    text = "Libretto, caselle e progressi in un file.",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UninaPillButton(
                        text = "Esporta",
                        icon = Icons.Rounded.Upload,
                        onClick = { exportLauncher.launch("unina-informatica-backup.json") },
                        modifier = Modifier.weight(1f),
                    )
                    UninaPillButton(
                        text = "Importa",
                        icon = Icons.Rounded.Download,
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // ACCOUNT GOOGLE (Cloud gratuito Firebase Spark + Eliminazione account Play Store)
            item {
                Spacer(Modifier.height(28.dp))
                UninaSectionHeader(title = "Account Google · Cloud")
                Text(
                    text = "Sincronizza gratis libretto, corsi e progressi su Firebase Spark, senza costi.",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))

                if (googleCloudState.isSignedIn) {
                    val accountTitle = googleCloudState.displayName.ifBlank {
                        googleCloudState.email.ifBlank { "Account Google" }
                    }
                    Text(
                        text = "Connesso come $accountTitle",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (googleCloudState.email.isNotBlank() && googleCloudState.email != accountTitle) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = googleCloudState.email,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (googleCloudState.lastSyncAtMs > 0L) {
                        val formattedSync = remember(googleCloudState.lastSyncAtMs) {
                            java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.ITALIAN)
                                .format(java.util.Date(googleCloudState.lastSyncAtMs))
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Ultimo sync: $formattedSync",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UninaPillButton(
                            text = "Salva su Cloud",
                            icon = Icons.Rounded.CloudUpload,
                            primary = true,
                            enabled = !googleCloudState.busy,
                            onClick = onSyncGoogleCloud,
                            modifier = Modifier.weight(1f),
                        )
                        UninaPillButton(
                            text = "Ripristina",
                            icon = Icons.Rounded.CloudDownload,
                            enabled = !googleCloudState.busy,
                            onClick = onRestoreGoogleCloud,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    UninaPillButton(
                        text = "Disconnetti Google",
                        enabled = !googleCloudState.busy,
                        onClick = onSignOutGoogle,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(27.dp))
                            .background(ext.err.copy(alpha = if (googleCloudState.busy) 0.06f else 0.12f))
                            .clickable(
                                enabled = !googleCloudState.busy,
                                role = Role.Button,
                                onClick = { showDeleteGoogleDialog = true },
                            )
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = ext.err.copy(alpha = if (googleCloudState.busy) 0.45f else 1f),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Elimina account e dati cloud",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.err.copy(alpha = if (googleCloudState.busy) 0.45f else 1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    if (!googleCloudState.isConfigured) {
                        Text(
                            text = "Configurazione Firebase non presente in questa build.",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ext.tile)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    UninaPillButton(
                        text = if (googleCloudState.busy) "Accesso in corso..." else "Accedi con Google",
                        icon = Icons.Rounded.AccountCircle,
                        primary = googleCloudState.isConfigured,
                        enabled = googleCloudState.isConfigured && !googleCloudState.busy,
                        onClick = onSignInGoogle,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                googleCloudState.message?.let { msg ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = msg,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                googleCloudState.error?.let { errMsg ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errMsg,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        color = ext.err,
                    )
                }
            }

            // ACCOUNT GITHUB OPZIONALE (OAuth Device Flow + Gist)
            item {
                Spacer(Modifier.height(28.dp))
                UninaSectionHeader(title = "Account GitHub")
                Text(
                    text = "Facoltativo. Salva il backup in un tuo Gist privato e firma le segnalazioni.",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))

                if (isGithubLoggedIn) {
                    Text(
                        text = "Connesso come @${profile.githubUsername.ifBlank { "GitHub" }}",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UninaPillButton(
                            text = "Salva su Gist",
                            icon = Icons.Rounded.CloudUpload,
                            primary = true,
                            onClick = onSyncGist,
                            modifier = Modifier.weight(1f),
                        )
                        UninaPillButton(
                            text = "Ripristina",
                            icon = Icons.Rounded.CloudDownload,
                            onClick = onRestoreGist,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    UninaPillButton(
                        text = "Disconnetti GitHub",
                        onClick = onDisconnectGithub,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    if (BuildConfig.GITHUB_OAUTH_CLIENT_ID.isBlank()) {
                        UninaSoftField(
                            label = "GitHub OAuth Client ID",
                            value = customClientId,
                            onValueChange = { customClientId = it },
                            placeholder = "Ov23li...",
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    UninaPillButton(
                        text = "Collega l'account",
                        icon = Icons.Rounded.Link,
                        onClick = { onStartGithubLogin(customClientId.trim()) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    devicePrompt?.let { p ->
                        Spacer(Modifier.height(14.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(ext.tile)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Codice dispositivo: ${p.userCode}",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UninaPillButton(
                                    text = "Copia",
                                    icon = Icons.Rounded.ContentCopy,
                                    onClick = { SystemIntents.copyToClipboard(context, "Codice GitHub", p.userCode) },
                                    modifier = Modifier.weight(1f),
                                )
                                UninaPillButton(
                                    text = "Apri GitHub",
                                    primary = true,
                                    onClick = { SystemIntents.openCustomTab(context, p.verificationUri) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                oauthMessage?.let { msg ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = msg,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // VERSIONE & AGGIORNAMENTI
            item {
                Spacer(Modifier.height(28.dp))
                UninaSectionHeader(title = "Versione")
                Spacer(Modifier.height(4.dp))
                VersionMetaRow(label = "Installata", value = BuildConfig.VERSION_NAME.replace("-", " "), showTopDivider = false)
                if (BuildConfig.ENABLE_SELF_UPDATE) {
                    VersionMetaRow(
                        label = "Ultima disponibile",
                        value = appRelease.versionName.ifBlank { BuildConfig.VERSION_NAME }.replace("-", " "),
                        showTopDivider = true,
                    )
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    UninaDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenInstalledChangelog)
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Novità di questa versione",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    UninaDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenIntroReplay)
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Rivedi presentazione app",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    UninaDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                SystemIntents.openCustomTab(
                                    context,
                                    "${BuildConfig.APP_REPO_URL}/blob/main/docs/PRIVACY_POLICY.md",
                                )
                            }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Privacy e cancellazione dati",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (BuildConfig.ENABLE_SELF_UPDATE) {
                    if (apkDownload.downloading) {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((apkDownload.progressPct / 100f).coerceIn(0.05f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Download aggiornamento: ${apkDownload.progressPct}%",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (hasUpdate) {
                        Spacer(Modifier.height(12.dp))
                        UninaTextLink(
                            text = "Cosa c'è di nuovo",
                            onClick = onPreviewUpdateChangelog,
                        )
                        Spacer(Modifier.height(6.dp))
                        UninaPillButton(
                            text = "Aggiorna a v${appRelease.versionName}",
                            icon = Icons.Rounded.SystemUpdate,
                            primary = true,
                            onClick = onInstallUpdate,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    apkDownload.error?.let { errMsg ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = errMsg,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = ext.err,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                if (BuildConfig.ENABLE_SELF_UPDATE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UninaPillButton(
                            text = "Segnala bug",
                            icon = Icons.Rounded.BugReport,
                            onClick = onOpenBetaFeedback,
                            modifier = Modifier.weight(1.15f),
                        )
                        UninaPillButton(
                            text = "Versioni",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = {
                                SystemIntents.openCustomTab(
                                    context,
                                    appRelease.releaseUrl.ifBlank { "${BuildConfig.APP_REPO_URL}/releases" },
                                )
                            },
                            modifier = Modifier.weight(0.95f),
                        )
                    }
                } else {
                    UninaPillButton(
                        text = "Segnala bug",
                        icon = Icons.Rounded.BugReport,
                        onClick = onOpenBetaFeedback,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showDeleteGoogleDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteGoogleDialog = false },
            title = {
                Text(
                    text = "Elimina account e dati cloud",
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "Questa azione elimina definitivamente il backup salvato su Firebase Cloud e scollega l'account Google associato all'app. I dati locali sul dispositivo non verranno toccati.",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteGoogleDialog = false
                        onDeleteGoogleAccount()
                    },
                ) {
                    Text(
                        text = "Elimina definitivamente",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Bold,
                        color = ext.err,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteGoogleDialog = false }) {
                    Text("Annulla", fontFamily = ArchivoFonts.body)
                }
            },
        )
    }
}

@Composable
private fun VersionMetaRow(
    label: String,
    value: String,
    showTopDivider: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showTopDivider) UninaDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontFamily = ArchivoFonts.body,
                fontSize = 15.5.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = value,
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                color = MaterialTheme.colorScheme.onBackground,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
    }
}
