package it.unina.informatica.app.data.remote

import it.unina.informatica.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class UninaApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')

    suspend fun fetchRelativeText(relPath: String): String =
        fetchAbsoluteText("$baseUrl/${relPath.trimStart('/')}")

    suspend fun fetchAbsoluteText(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code} su $url")
            }
            resp.body?.string() ?: throw IOException("Corpo vuoto da $url")
        }
    }

    /**
     * Scarica un singolo file su disco calcolandone contestualmente lo SHA-256.
     * Mai usato per download massivi di intere cartelle per rispettare la quota Git LFS.
     */
    suspend fun downloadFile(
        url: String,
        destFile: File,
        onProgress: ((downloaded: Long, total: Long) -> Unit)? = null,
    ): String = withContext(Dispatchers.IO) {
        destFile.parentFile?.mkdirs()
        val tempFile = File(destFile.parentFile, "${destFile.name}.part")
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("Download fallito (HTTP ${resp.code})")
                }
                val body = resp.body ?: throw IOException("Corpo risposta vuoto")
                val total = body.contentLength()
                var copied = 0L
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    tempFile.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            copied += read
                            onProgress?.invoke(copied, total)
                        }
                    }
                }
            }
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
    }

    companion object {
        const val USER_AGENT = "UNINA-Informatica-Android/${BuildConfig.VERSION_NAME}"
    }
}
