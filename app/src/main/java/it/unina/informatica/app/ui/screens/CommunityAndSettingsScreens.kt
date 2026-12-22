package it.unina.informatica.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CommunityPayload
import it.unina.informatica.app.data.model.DeviceCodePrompt
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.ThemeMode
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.ApkDownloadState
import it.unina.informatica.app.ui.components.BetaBadge
import it.unina.informatica.app.ui.components.EmptyStateCard
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.StatusPill
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.cardBorderStroke
import it.unina.informatica.app.ui.components.pluralIt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommunityScreen(
    community: CommunityPayload,
    isGithubLoggedIn: Boolean,
    prefillTitle: String = "",
    prefillBody: String = "",
    isAppBetaFeedback: Boolean = false,
    onCreateNativeIssue: (title: String, body: String, labels: List<String>, onDone: (Result<String>) -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember(prefillTitle) { mutableStateOf(prefillTitle) }
    var body by remember(prefillBody) { mutableStateOf(prefillBody) }
    var submitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(if (isAppBetaFeedback) "Feedback App Beta" else "Community & Segnalazioni")
                        if (isAppBetaFeedback) BetaBadge()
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
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (isAppBetaFeedback) {
                                "Segnala un bug o un suggerimento per l'App Android (Beta)"
                            } else {
                                "Invia materiale, codice Teams o segnalazione"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (isAppBetaFeedback) {
                            Text(
                                "La segnalazione verrà aperta sul repository dell'app Android con versione e modello telefono già compilati.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = {
                                Text(
                                    if (isAppBetaFeedback) "Titolo (es. [Beta] Problema Agenda)"
                                    else "Titolo (es. [Materiale] Appunti Reti)"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = {
                                Text(
                                    if (isAppBetaFeedback) "Descrivi il bug o il miglioramento"
                                    else "Dettagli, corso, docente, link o allegato"
                                )
                            },
                            minLines = if (isAppBetaFeedback) 6 else 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        feedback?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isGithubLoggedIn) {
                                Button(
                                    enabled = !submitting && title.isNotBlank(),
                                    onClick = {
                                        submitting = true
                                        val labels = if (isAppBetaFeedback) listOf("beta-feedback", "bug") else listOf("enhancement")
                                        onCreateNativeIssue(title.trim(), body.trim(), labels) { res ->
                                            submitting = false
                                            feedback = res.fold(
                                                onSuccess = { url -> "Issue creata su GitHub: $url" },
                                                onFailure = { e -> "Errore: ${e.message}" },
                                            )
                                        }
                                    },
                                ) { Text(if (submitting) "Invio..." else "Crea Issue in-app") }
                            }
                            OutlinedButton(
                                onClick = {
                                    if (isAppBetaFeedback) {
                                        SystemIntents.openAppBetaFeedbackIssue(
                                            context,
                                            title.ifBlank { "[Beta v${BuildConfig.VERSION_NAME}] Feedback / Bug" },
                                            body.ifBlank { SystemIntents.buildBetaDiagnosticsBody() },
                                        )
                                    } else {
                                        SystemIntents.openPrefilledGithubIssue(
                                            context,
                                            title.ifBlank { "[Materiale] Contributo da App Android" },
                                            body,
                                        )
                                    }
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Apri su GitHub")
                            }
                        }
                    }
                }
            }

            if (!isAppBetaFeedback) {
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
