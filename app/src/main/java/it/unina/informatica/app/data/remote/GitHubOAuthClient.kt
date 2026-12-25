package it.unina.informatica.app.data.remote

import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.DeviceCodePrompt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Integrazione GitHub opzionale via OAuth Device Flow:
 * - Nessun client_secret nell'APK.
 * - Scope minimi: `gist` (backup privato) e `public_repo` (creazione Issue nativa).
 */
class GitHubOAuthClient(
    private val json: Json,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build(),
) {
    val isConfigured: Boolean
        get() = BuildConfig.GITHUB_OAUTH_CLIENT_ID.isNotBlank()

    suspend fun requestDeviceCode(clientId: String = BuildConfig.GITHUB_OAUTH_CLIENT_ID): DeviceCodePrompt =
        withContext(Dispatchers.IO) {
            require(clientId.isNotBlank()) { "Client ID OAuth GitHub non configurato." }
            val body = FormBody.Builder()
                .add("client_id", clientId)
                .add("scope", "gist public_repo")
                .build()
            val req = Request.Builder()
                .url("https://github.com/login/device/code")
                .header("Accept", "application/json")
                .header("User-Agent", UninaApiClient.USER_AGENT)
                .post(body)
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IOException("Errore avvio Device Flow (HTTP ${resp.code}): $raw")
                val obj = json.decodeFromString<DeviceCodeResponse>(raw)
                DeviceCodePrompt(
                    deviceCode = obj.deviceCode,
                    userCode = obj.userCode,
                    verificationUri = obj.verificationUri,
                    expiresInSec = obj.expiresIn,
                    intervalSec = obj.interval.coerceAtLeast(5),
                )
            }
        }

    sealed interface PollResult {
        data object Pending : PollResult
        data class SlowDown(val newIntervalSec: Int) : PollResult
        data class Authorized(val accessToken: String) : PollResult
        data class Error(val message: String) : PollResult
    }

    suspend fun pollAccessToken(
        deviceCode: String,
        clientId: String = BuildConfig.GITHUB_OAUTH_CLIENT_ID,
    ): PollResult = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("client_id", clientId)
            .add("device_code", deviceCode)
            .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
            .build()
        val req = Request.Builder()
            .url("https://github.com/login/oauth/access_token")
            .header("Accept", "application/json")
            .header("User-Agent", UninaApiClient.USER_AGENT)
            .post(body)
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            return@withContext parsePollResponse(resp.code, raw, json)
        }
    }

    private fun githubApiRequest(url: String, token: String): Request.Builder =
        Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", UninaApiClient.USER_AGENT)
            .header("X-GitHub-Api-Version", GITHUB_API_VERSION)

    suspend fun fetchUsername(token: String): String = withContext(Dispatchers.IO) {
        val req = githubApiRequest("https://api.github.com/user", token)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Token GitHub non valido (HTTP ${resp.code})")
            json.parseToJsonElement(raw).jsonObject["login"]?.jsonPrimitive?.content.orEmpty()
        }
    }

    suspend fun createIssue(
        token: String,
        title: String,
        bodyText: String,
        labels: List<String> = listOf("enhancement"),
        repoSlug: String = "Carloj005/UNINA-INFORMATICA",
    ): String = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("title", title)
            put("body", bodyText)
            put("labels", kotlinx.serialization.json.JsonArray(labels.map { JsonPrimitive(it) }))
        }.toString()
        val req = githubApiRequest("https://api.github.com/repos/$repoSlug/issues", token)
            .post(payload.toRequestBody(JSON_MEDIA))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Creazione Issue fallita (HTTP ${resp.code}): $raw")
            json.parseToJsonElement(raw).jsonObject["html_url"]?.jsonPrimitive?.content.orEmpty()
        }
    }

    suspend fun uploadPrivateGistBackup(
        token: String,
        existingGistId: String,
        backupJson: String,
    ): String = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("description", "UNINA Informatica App - Backup privato libretto e progressi")
            put("public", false)
            put(
                "files",
                buildJsonObject {
                    put(
                        BACKUP_FILENAME,
                        buildJsonObject {
                            put("content", backupJson)
                        }
                    )
                }
            )
        }.toString()

        val url = if (existingGistId.isNotBlank()) {
            "https://api.github.com/gists/$existingGistId"
        } else {
            "https://api.github.com/gists"
        }
        val reqBuilder = githubApiRequest(url, token)
        val req = if (existingGistId.isNotBlank()) {
            reqBuilder.patch(payload.toRequestBody(JSON_MEDIA)).build()
        } else {
            reqBuilder.post(payload.toRequestBody(JSON_MEDIA)).build()
        }
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                if (existingGistId.isNotBlank() && resp.code == 404) {
                    return@withContext uploadPrivateGistBackup(token, "", backupJson)
                }
                throw IOException("Salvataggio Gist fallito (HTTP ${resp.code})")
            }
            json.parseToJsonElement(raw).jsonObject["id"]?.jsonPrimitive?.content.orEmpty()
        }
    }

    suspend fun downloadPrivateGistBackup(token: String, gistId: String): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val initialId = gistId.ifBlank { findExistingBackupGistId(token) }
            require(initialId.isNotBlank()) { "Nessun backup Gist trovato su questo account GitHub." }

            val firstAttempt = fetchGistBackupContent(token, initialId)
            if (firstAttempt != null) return@withContext initialId to firstAttempt

            // Fallback se il gistId salvato localmente è stato eliminato su GitHub (HTTP 404)
            if (gistId.isNotBlank()) {
                val discoveredId = findExistingBackupGistId(token)
                if (discoveredId.isNotBlank() && discoveredId != initialId) {
                    val secondAttempt = fetchGistBackupContent(token, discoveredId)
                    if (secondAttempt != null) return@withContext discoveredId to secondAttempt
                }
            }
            throw IOException("Nessun backup Gist trovato su questo account GitHub.")
        }

    /**
     * Scarica il contenuto del file backup dal Gist indicato. Ritorna `null` solo su HTTP 404.
     * Supporta file troncati scaricando da `raw_url` SOLO se l'host è `https://gist.githubusercontent.com`.
     */
    private fun fetchGistBackupContent(token: String, gistId: String): String? {
        val req = githubApiRequest("https://api.github.com/gists/$gistId", token)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 404) return null
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Download Gist fallito (HTTP ${resp.code})")
            val root = json.parseToJsonElement(raw).jsonObject
            val files = root["files"]?.jsonObject ?: throw IOException("Gist privo di file")
            val fileObj = files[BACKUP_FILENAME]?.jsonObject
                ?: throw IOException("File $BACKUP_FILENAME non trovato nel Gist")
            val isTruncated = fileObj["truncated"]?.jsonPrimitive?.content?.equals("true", ignoreCase = true) == true
            val inlineContent = fileObj["content"]?.jsonPrimitive?.content
            if (!isTruncated && !inlineContent.isNullOrBlank()) {
                return inlineContent
            }
            val rawUrl = fileObj["raw_url"]?.jsonPrimitive?.content.orEmpty()
            if (rawUrl.isBlank()) {
                return inlineContent?.takeIf { it.isNotBlank() }
                    ?: throw IOException("Contenuto backup vuoto")
            }
            if (!isTrustedGistRawUrl(rawUrl)) {
                throw IOException("URL raw Gist non attendibile.")
            }
            val rawReq = Request.Builder()
                .url(rawUrl)
                .header("Authorization", "Bearer $token")
                .header("User-Agent", UninaApiClient.USER_AGENT)
                .get()
                .build()
            client.newCall(rawReq).execute().use { rawResp ->
                if (!rawResp.isSuccessful) {
                    throw IOException("Download raw Gist fallito (HTTP ${rawResp.code})")
                }
                return rawResp.body?.string()?.takeIf { it.isNotBlank() }
                    ?: throw IOException("Contenuto backup vuoto")
            }
        }
    }

    private fun findExistingBackupGistId(token: String): String {
        val req = githubApiRequest("https://api.github.com/gists?per_page=100", token)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return ""
            val arr = json.parseToJsonElement(resp.body?.string().orEmpty())
            val list = arr as? kotlinx.serialization.json.JsonArray ?: return ""
            for (elem in list) {
                val obj = elem as? JsonObject ?: continue
                val files = obj["files"] as? JsonObject ?: continue
                if (BACKUP_FILENAME in files) {
                    return obj["id"]?.jsonPrimitive?.content.orEmpty()
                }
            }
            return ""
        }
    }

    @Serializable
    private data class DeviceCodeResponse(
        @SerialName("device_code") val deviceCode: String,
        @SerialName("user_code") val userCode: String,
        @SerialName("verification_uri") val verificationUri: String,
        @SerialName("expires_in") val expiresIn: Int = 900,
        val interval: Int = 5,
    )

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private const val BACKUP_FILENAME = "unina_informatica_backup.json"
        private const val GITHUB_API_VERSION = "2022-11-28"

        fun isTrustedGistRawUrl(url: String): Boolean {
            val parsed = url.trim().toHttpUrlOrNull() ?: return false
            return parsed.scheme == "https" && parsed.host == "gist.githubusercontent.com"
        }

        fun parsePollResponse(httpCode: Int, rawBody: String, json: Json): PollResult {
            val obj = runCatching { json.parseToJsonElement(rawBody).jsonObject }.getOrNull()
            if (obj == null) {
                return if (httpCode >= 500) {
                    PollResult.Pending
                } else {
                    PollResult.Error("Risposta non valida da GitHub (HTTP $httpCode)")
                }
            }
            val token = obj["access_token"]?.jsonPrimitive?.content
            if (!token.isNullOrBlank()) return PollResult.Authorized(token)
            return when (val err = obj["error"]?.jsonPrimitive?.content) {
                "authorization_pending" -> PollResult.Pending
                "slow_down" -> PollResult.SlowDown(
                    (obj["interval"]?.jsonPrimitive?.content?.toIntOrNull() ?: 10).coerceAtLeast(10)
                )
                "expired_token" -> PollResult.Error("Codice scaduto: riprova la procedura.")
                "access_denied" -> PollResult.Error("Autorizzazione annullata dall'utente.")
                else -> {
                    if (httpCode >= 500) {
                        PollResult.Pending
                    } else {
                        PollResult.Error(obj["error_description"]?.jsonPrimitive?.content ?: (err ?: "Errore OAuth"))
                    }
                }
            }
        }
    }
}
