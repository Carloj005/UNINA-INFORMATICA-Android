package it.unina.informatica.app.data.remote

import it.unina.informatica.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class UninaApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')

    /**
     * Esegue una `Call` OkHttp su `Dispatchers.IO` collegando la cancellazione della coroutine
     * direttamente a `call.cancel()` (su thread IO), così il socket viene chiuso subito sia in fase
     * di connessione sia durante la lettura dello stream.
     */
    private suspend fun <T> executeCancellable(
        call: Call,
        block: (Response) -> T,
    ): T = withContext(Dispatchers.IO) {
        coroutineScope {
            val finished = AtomicBoolean(false)
            val cancelWatcher = launch(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) {
                try {
                    awaitCancellation()
                } finally {
                    if (!finished.get()) {
                        call.cancel()
                    }
                }
            }
            try {
                call.execute().use { resp ->
                    currentCoroutineContext().ensureActive()
                    block(resp)
                }
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                throw e
            } finally {
                finished.set(true)
                cancelWatcher.cancel()
            }
        }
    }

    suspend fun fetchRelativeText(relPath: String): String =
        fetchAbsoluteText("$baseUrl/${relPath.trimStart('/')}")

    suspend fun fetchAbsoluteText(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        return executeCancellable(client.newCall(req)) { resp ->
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code} su $url")
            }
            resp.body?.string() ?: throw IOException("Corpo vuoto da $url")
        }
    }

    /**
     * Scarica un singolo file su disco calcolandone contestualmente lo SHA-256.
     * Usa un file temporaneo univoco e interrompe subito la chiamata OkHttp se la coroutine viene cancellata,
     * evitando spreco di banda Git LFS e dati mobili.
     */
    suspend fun downloadFile(
        url: String,
        destFile: File,
        onProgress: ((downloaded: Long, total: Long) -> Unit)? = null,
    ): String = withContext(Dispatchers.IO) {
        val parentDir = destFile.parentFile?.apply { mkdirs() }
        val tempFile = File.createTempFile("unina_dl_", ".part", parentDir)
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            val ctx = currentCoroutineContext()
            executeCancellable(client.newCall(req)) { resp ->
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
                            ctx.ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            ctx.ensureActive()
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            copied += read
                            onProgress?.invoke(copied, total)
                        }
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Throwable) {
            tempFile.delete()
            currentCoroutineContext().ensureActive()
            throw e
        }
    }

    companion object {
        const val USER_AGENT = "UNINA-Informatica-Android/${BuildConfig.VERSION_NAME}"
    }
}
