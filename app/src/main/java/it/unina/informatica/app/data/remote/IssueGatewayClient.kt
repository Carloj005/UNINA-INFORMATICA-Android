package it.unina.informatica.app.data.remote

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.repository.ContentHelpers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class IssuePreset(
    val id: String,
    val label: String,
    val repoSlug: String,
    val titlePrefix: String,
    val labels: List<String>,
    val isAppRepo: Boolean,
    val showCourseFields: Boolean,
    val showCategoryField: Boolean,
    val showTeamsField: Boolean,
    val showDiagnosticsToggle: Boolean,
    val titleHint: String,
    val descriptionHint: String,
) {
    BUG_APP(
        id = "bug_app",
        label = "Bug App",
        repoSlug = "Carloj005/UNINA-INFORMATICA-Android",
        titlePrefix = "[Bug App]",
        labels = listOf("bug", "beta-feedback", "from-app"),
        isAppRepo = true,
        showCourseFields = false,
        showCategoryField = false,
        showTeamsField = false,
        showDiagnosticsToggle = true,
        titleHint = "es. Crash o glitch grafico in Agenda",
        descriptionHint = "Cosa stavi facendo e cosa è successo? Puoi allegare screenshot o registrazioni schermo.",
    ),
    FEATURE_APP(
        id = "feature_app",
        label = "Idea / Funzionalità",
        repoSlug = "Carloj005/UNINA-INFORMATICA-Android",
        titlePrefix = "[Idea App]",
        labels = listOf("enhancement", "from-app"),
        isAppRepo = true,
        showCourseFields = false,
        showCategoryField = false,
        showTeamsField = false,
        showDiagnosticsToggle = false,
        titleHint = "es. Widget lezioni settimanali o nuova funzione",
        descriptionHint = "Spiega la tua idea e come aiuterebbe gli studenti.",
    ),
    SHARE_MATERIAL(
        id = "share_material",
        label = "Condividi Materiale",
        repoSlug = "Carloj005/UNINA-INFORMATICA",
        titlePrefix = "[Materiale]",
        labels = listOf("enhancement", "materiale", "from-app"),
        isAppRepo = false,
        showCourseFields = true,
        showCategoryField = true,
        showTeamsField = false,
        showDiagnosticsToggle = false,
        titleHint = "es. Appunti completi / Traccia esame 2026",
        descriptionHint = "Descrivi il materiale che stai condividendo (anno accademico, argomenti, eventuali note).",
    ),
    REQUEST_MATERIAL(
        id = "request_material",
        label = "Richiedi Materiale",
        repoSlug = "Carloj005/UNINA-INFORMATICA",
        titlePrefix = "[Richiesta]",
        labels = listOf("enhancement", "richiesta", "from-app"),
        isAppRepo = false,
        showCourseFields = true,
        showCategoryField = false,
        showTeamsField = false,
        showDiagnosticsToggle = false,
        titleHint = "es. Cerco tracce scritte o appunti recenti",
        descriptionHint = "Specifica quali slide, tracce o appunti mancano nel catalogo.",
    ),
    TEAMS_CODE(
        id = "teams_code",
        label = "Codice Teams",
        repoSlug = "Carloj005/UNINA-INFORMATICA",
        titlePrefix = "[Teams]",
        labels = listOf("teams", "from-app"),
        isAppRepo = false,
        showCourseFields = true,
        showCategoryField = false,
        showTeamsField = true,
        showDiagnosticsToggle = false,
        titleHint = "es. Nuovo codice Teams 2026/27",
        descriptionHint = "Indica canale (FG1/FG2/FG3) o eventuali note sul gruppo Teams.",
    ),
    PORTAL_ERROR(
        id = "portal_error",
        label = "Errore Portale",
        repoSlug = "Carloj005/UNINA-INFORMATICA",
        titlePrefix = "[Errore]",
        labels = listOf("bug", "from-app"),
        isAppRepo = false,
        showCourseFields = true,
        showCategoryField = false,
        showTeamsField = false,
        showDiagnosticsToggle = false,
        titleHint = "es. Data esame errata o file duplicato",
        descriptionHint = "Spiega quale informazione nel calendario, nell'orario o nel catalogo va corretta.",
    );

    companion object {
        fun fromId(id: String): IssuePreset =
            entries.firstOrNull { it.id == id } ?: SHARE_MATERIAL
    }
}

data class SelectedAttachment(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
)

@Serializable
data class UploadedAttachment(
    val url: String,
    val name: String,
    val size: Long = 0L,
    val isImage: Boolean = false,
    val isVideo: Boolean = false,
)

data class IssueSubmissionDraft(
    val preset: IssuePreset,
    val title: String,
    val description: String,
    val course: String = "",
    val prof: String = "",
    val category: String = "",
    val teamsCode: String = "",
    val contact: String = "",
    val deviceInfo: String = "",
)

data class IssueSubmissionResult(
    val issueNumber: Int?,
    val issueUrl: String,
    val repoSlug: String,
    val submittedViaGithubAccount: Boolean,
)

class IssueGatewayClient(
    private val json: Json,
    private val baseUrl: String = BuildConfig.ISSUE_GATEWAY_URL,
    private val appSigningSecret: String = BuildConfig.ISSUE_GATEWAY_APP_KEY,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build(),
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && appSigningSecret.isNotBlank()

    suspend fun uploadAttachment(
        context: Context,
        item: SelectedAttachment,
        onProgress: (Float) -> Unit = {},
    ): UploadedAttachment = withContext(Dispatchers.IO) {
        require(isConfigured) { "Gateway Cloudflare non configurato in questa build." }
        val ext = extractExtension(item.name)
        if (ext in BLOCKED_EXTENSIONS) {
            throw IOException("Tipo di file non consentito per sicurezza ($ext). Comprimi eventuali sorgenti in uno ZIP.")
        }

        // Se il ContentResolver non fornisce la dimensione esatta, copia temporaneamente in cache per avere Content-Length esatto
        var tempCopy: File? = null
        val exactLength: Long
        if (item.sizeBytes > 0L) {
            exactLength = item.sizeBytes
        } else {
            val uploadsDir = File(context.cacheDir, "uploads").apply { mkdirs() }
            val tmp = File.createTempFile("unina_up_", ".tmp", uploadsDir)
            tempCopy = tmp
            try {
                val stream = context.contentResolver.openInputStream(item.uri)
                    ?: throw IOException("Impossibile leggere il file selezionato: ${item.name}")
                exactLength = stream.use { input ->
                    copyBounded(input, tmp, MAX_FILE_BYTES)
                }
            } catch (t: Throwable) {
                runCatching { tmp.delete() }
                throw t
            }
        }

        try {
            if (exactLength <= 0L) {
                throw IOException("Il file ${item.name} è vuoto.")
            }
            if (exactLength > MAX_FILE_BYTES) {
                throw IOException("Il file ${item.name} supera il limite massimo di 90 MB.")
            }

            val ts = (System.currentTimeMillis() / 1000L).toString()
            val encodedFilename = encodeUriComponent(item.name)
            val signature = hmacSha256Hex(
                appSigningSecret,
                "upload:$ts:$encodedFilename:$exactLength",
            )
            val mime = item.mimeType.ifBlank { "application/octet-stream" }
            val mediaType = mime.toMediaTypeOrNull() ?: OCTET_STREAM

            val streamingBody = object : RequestBody() {
                override fun contentType(): MediaType = mediaType
                override fun contentLength(): Long = exactLength
                override fun isOneShot(): Boolean = true

                override fun writeTo(sink: BufferedSink) {
                    val stream = if (tempCopy != null) {
                        tempCopy.inputStream()
                    } else {
                        context.contentResolver.openInputStream(item.uri)
                    } ?: throw IOException("Impossibile aprire il file ${item.name}")

                    stream.use { input ->
                        val buf = ByteArray(32 * 1024)
                        var written = 0L
                        var lastPct = -1
                        while (true) {
                            val read = input.read(buf)
                            if (read < 0) break
                            sink.write(buf, 0, read)
                            written += read
                            val pct = ((written * 100L) / exactLength).toInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                onProgress(pct / 100f)
                            }
                        }
                        sink.flush()
                        onProgress(1f)
                    }
                }
            }

            val url = "${baseUrl.trimEnd('/')}/v1/upload"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", APP_USER_AGENT)
                .header("Content-Type", mime)
                .header("X-Unina-Timestamp", ts)
                .header("X-Unina-Filename", encodedFilename)
                .header("X-Unina-Signature", signature)
                .post(streamingBody)
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val parsed = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                if (!resp.isSuccessful) {
                    val msg = parsed?.get("error")?.jsonPrimitive?.content
                        ?: "Upload allegato fallito (HTTP ${resp.code})"
                    throw IOException(msg)
                }
                val fileUrl = parsed?.get("url")?.jsonPrimitive?.content.orEmpty()
                if (fileUrl.isBlank()) throw IOException("Risposta upload non valida dal gateway.")
                UploadedAttachment(
                    url = fileUrl,
                    name = parsed?.get("name")?.jsonPrimitive?.content ?: item.name,
                    size = parsed?.get("size")?.jsonPrimitive?.content?.toLongOrNull() ?: exactLength,
                    isImage = parsed?.get("isImage")?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: false,
                    isVideo = parsed?.get("isVideo")?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: false,
                )
            }
        } finally {
            tempCopy?.delete()
        }
    }

    suspend fun createIssueViaGateway(
        draft: IssueSubmissionDraft,
        attachments: List<UploadedAttachment>,
    ): IssueSubmissionResult = withContext(Dispatchers.IO) {
        require(isConfigured) { "Gateway Cloudflare non configurato in questa build." }

        val payloadObj = GatewayIssueRequest(
            preset = draft.preset.id,
            title = draft.title.trim(),
            description = draft.description.trim(),
            course = draft.course.trim(),
            prof = draft.prof.trim(),
            category = draft.category.trim(),
            teamsCode = draft.teamsCode.trim(),
            contact = draft.contact.trim(),
            deviceInfo = draft.deviceInfo.trim(),
            attachments = attachments,
        )
        val rawBody = json.encodeToString(payloadObj)
        val ts = (System.currentTimeMillis() / 1000L).toString()
        val signature = hmacSha256Hex(appSigningSecret, "issue:$ts:$rawBody")

        val url = "${baseUrl.trimEnd('/')}/v1/issue"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", APP_USER_AGENT)
            .header("Content-Type", "application/json; charset=utf-8")
            .header("X-Unina-Timestamp", ts)
            .header("X-Unina-Signature", signature)
            .post(rawBody.toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            val parsed = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            if (!resp.isSuccessful) {
                val msg = parsed?.get("error")?.jsonPrimitive?.content
                    ?: "Invio segnalazione fallito (HTTP ${resp.code})"
                throw IOException(msg)
            }
            val issueUrl = parsed?.get("issueUrl")?.jsonPrimitive?.content.orEmpty()
            val issueNumber = parsed?.get("issueNumber")?.jsonPrimitive?.content?.toIntOrNull()
            val repo = parsed?.get("repo")?.jsonPrimitive?.content ?: draft.preset.repoSlug
            if (issueUrl.isBlank()) throw IOException("Risposta creazione Issue non valida.")
            IssueSubmissionResult(
                issueNumber = issueNumber,
                issueUrl = issueUrl,
                repoSlug = repo,
                submittedViaGithubAccount = false,
            )
        }
    }

    @Serializable
    private data class GatewayIssueRequest(
        val preset: String,
        val title: String,
        val description: String,
        val course: String = "",
        val prof: String = "",
        val category: String = "",
        val teamsCode: String = "",
        val contact: String = "",
        val deviceInfo: String = "",
        val attachments: List<UploadedAttachment> = emptyList(),
    )

    companion object {
        const val MAX_FILE_BYTES: Long = 90L * 1024L * 1024L
        const val MAX_ATTACHMENTS: Int = 8
        private val APP_USER_AGENT = "UNINA-Informatica-Android/${BuildConfig.VERSION_NAME}"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val OCTET_STREAM = "application/octet-stream".toMediaType()

        val BLOCKED_EXTENSIONS: Set<String> = setOf(
            ".exe", ".apk", ".bat", ".cmd", ".com", ".msi", ".dll", ".scr",
            ".vbs", ".vbe", ".jse", ".wsf", ".wsh", ".ps1", ".psm1",
            ".dmg", ".pkg", ".appimage", ".hta", ".lnk", ".pif", ".cpl", ".reg",
            ".msp", ".deb", ".rpm",
        )

        val MATERIAL_CATEGORIES: List<String> = listOf(
            "slides",
            "appunti",
            "esami/scritto",
            "esami/orale",
            "esercizi",
            "progetti",
            "libri",
        )

        fun extractExtension(fileName: String): String {
            val clean = fileName.trim().substringAfterLast('/').substringAfterLast('\\')
            val dot = clean.lastIndexOf('.')
            if (dot <= 0 || dot == clean.length - 1) return ""
            return clean.substring(dot).lowercase(Locale.ROOT)
        }

        fun isBlockedExtension(fileName: String): Boolean =
            extractExtension(fileName) in BLOCKED_EXTENSIONS

        fun resolveSelectedAttachment(context: Context, uri: Uri): SelectedAttachment {
            var name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "allegato"
            var size = -1L
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            size = cursor.getLong(sizeIdx)
                        }
                    }
                }
            }
            if (size <= 0L) {
                runCatching {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                        if (afd.length > 0L) size = afd.length
                    }
                }
            }
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
                .ifBlank { "application/octet-stream" }
            return SelectedAttachment(
                uri = uri,
                name = name,
                sizeBytes = size.coerceAtLeast(0L),
                mimeType = mime,
            )
        }

        /**
         * Percent-encoding conforme a JavaScript `encodeURIComponent` così la firma HMAC coincide byte-per-byte.
         */
        fun encodeUriComponent(value: String): String = URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .replace("%21", "!")
            .replace("%27", "'")
            .replace("%28", "(")
            .replace("%29", ")")
            .replace("%7E", "~")

        fun hmacSha256Hex(secret: String, message: String): String {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            val raw = mac.doFinal(message.toByteArray(Charsets.UTF_8))
            return raw.joinToString("") { "%02x".format(it) }
        }

        fun formatFinalTitle(preset: IssuePreset, rawTitle: String): String {
            val clean = rawTitle.trim()
            return if (clean.startsWith("[")) clean else "${preset.titlePrefix} $clean"
        }

        fun copyBounded(input: InputStream, destFile: File, maxBytes: Long): Long {
            require(maxBytes > 0L) { "maxBytes must be positive" }
            var total = 0L
            val buf = ByteArray(32 * 1024)
            try {
                FileOutputStream(destFile).use { output ->
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        total += read
                        if (total > maxBytes) {
                            throw IOException(
                                "Il file supera il limite massimo consentito (${ContentHelpers.formatBytes(maxBytes)}).",
                            )
                        }
                        output.write(buf, 0, read)
                    }
                }
                return total
            } catch (t: Throwable) {
                runCatching { destFile.delete() }
                throw t
            }
        }

        fun sanitizeMarkdownLinkLabel(raw: String): String {
            val cleaned = raw
                .replace('\r', ' ')
                .replace('\n', ' ')
                .replace('[', '(')
                .replace(']', ')')
                .replace('`', '\'')
                .trim()
            return cleaned.ifBlank { "allegato" }.take(120)
        }

        fun buildLocalMarkdownBody(
            draft: IssueSubmissionDraft,
            attachments: List<UploadedAttachment>,
        ): String = buildString {
            appendLine("**Tipo segnalazione:** ${draft.preset.label}")
            if (draft.course.isNotBlank()) appendLine("**Corso:** ${draft.course.trim()}")
            if (draft.prof.isNotBlank()) appendLine("**Docente:** ${draft.prof.trim()}")
            if (draft.category.isNotBlank()) appendLine("**Categoria materiale:** ${draft.category.trim()}")
            if (draft.teamsCode.isNotBlank()) appendLine("**Codice / Link Teams:** `${draft.teamsCode.trim().replace("`", "")}`")
            if (draft.contact.isNotBlank()) appendLine("**Autore / Contatto:** ${draft.contact.trim()}")
            appendLine()
            appendLine("### Descrizione")
            appendLine(draft.description.trim())

            val safeAttachments = attachments.filter { att ->
                ContentHelpers.isSafeWebUrl(att.url) &&
                    att.url.none { it.isWhitespace() || it in "()<>`\"'\\" }
            }
            if (safeAttachments.isNotEmpty()) {
                appendLine()
                appendLine("### Allegati")
                for (att in safeAttachments) {
                    val label = sanitizeMarkdownLinkLabel(att.name)
                    val sizeText = if (att.size > 0L) " (${ContentHelpers.formatBytes(att.size)})" else ""
                    when {
                        att.isImage -> {
                            appendLine("![$label](${att.url})")
                            appendLine("- Immagine: [$label](${att.url})$sizeText")
                        }
                        att.isVideo -> appendLine("- Video: [$label](${att.url})$sizeText")
                        else -> appendLine("- File: [$label](${att.url})$sizeText")
                    }
                }
            }

            if (draft.deviceInfo.isNotBlank()) {
                appendLine()
                appendLine("<details>")
                appendLine("<summary>Diagnostica dispositivo</summary>")
                appendLine()
                appendLine("```text")
                appendLine(draft.deviceInfo.trim())
                appendLine("```")
                appendLine("</details>")
            }

            appendLine()
            appendLine("---")
            appendLine("_Inviata dall'app Android UNINA Informatica._")
        }
    }
}
