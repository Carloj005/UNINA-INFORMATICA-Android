package it.unina.informatica.app

import it.unina.informatica.app.data.remote.UninaApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class UninaApiClientTest {

    @Test
    fun downloadsFileAtomicallyWithSha256AndLeavesNoPartFiles() {
        val payload = "UNINA Informatica sample PDF bytes 1234567890".toByteArray(Charsets.UTF_8)
        val expectedSha = MessageDigest.getInstance("SHA-256")
            .digest(payload)
            .joinToString("") { "%02x".format(it) }

        val tempDir = Files.createTempDirectory("unina_api_ok").toFile()
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val serverThread = thread(start = true) {
            runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val out = socket.getOutputStream()
                    val header = "HTTP/1.1 200 OK\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                    out.write(header.toByteArray(Charsets.US_ASCII))
                    out.write(payload)
                    out.flush()
                }
            }
        }

        try {
            val dest = File(tempDir, "notes.pdf")
            val api = UninaApiClient()
            val sha = runBlocking {
                api.downloadFile("http://127.0.0.1:${server.localPort}/notes.pdf", dest)
            }
            assertEquals(expectedSha, sha)
            assertTrue(dest.exists())
            assertEquals(payload.size.toLong(), dest.length())
            val leftoverParts = tempDir.listFiles()?.filter { it.name.endsWith(".part") }.orEmpty()
            assertTrue("Expected zero leftover .part files, found: $leftoverParts", leftoverParts.isEmpty())
        } finally {
            runCatching { server.close() }
            serverThread.join(2000)
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun cancelsOkHttpCallAndCleansUpTempFileWhenCoroutineIsCancelled() {
        val tempDir = Files.createTempDirectory("unina_api_cancel").toFile()
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val firstChunkSent = CountDownLatch(1)
        val releaseServer = CountDownLatch(1)

        val serverThread = thread(start = true) {
            runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val out = socket.getOutputStream()
                    val header = "HTTP/1.1 200 OK\r\nContent-Length: 1048576\r\nConnection: close\r\n\r\n"
                    out.write(header.toByteArray(Charsets.US_ASCII))
                    out.write(ByteArray(4096) { 0x55 })
                    out.flush()
                    firstChunkSent.countDown()
                    releaseServer.await(10, TimeUnit.SECONDS)
                }
            }
        }

        try {
            val dest = File(tempDir, "large.pdf")
            val api = UninaApiClient()
            var caughtCancellation = false
            val startedMs = System.currentTimeMillis()
            runBlocking {
                val job = launch(Dispatchers.IO) {
                    try {
                        api.downloadFile("http://127.0.0.1:${server.localPort}/large.pdf", dest)
                    } catch (e: CancellationException) {
                        caughtCancellation = true
                        throw e
                    }
                }
                assertTrue("Timed out waiting for first chunk", firstChunkSent.await(5, TimeUnit.SECONDS))
                job.cancelAndJoin()
            }
            val elapsedMs = System.currentTimeMillis() - startedMs
            assertTrue("Expected CancellationException on cancel", caughtCancellation)
            assertTrue("Expected rapid socket cancellation (<4s), took ${elapsedMs}ms", elapsedMs < 4000L)
            assertFalse("Destination file must not exist after cancellation", dest.exists())
            val leftoverParts = tempDir.listFiles()?.filter { it.name.endsWith(".part") }.orEmpty()
            assertTrue("Temp .part files must be deleted on cancellation: $leftoverParts", leftoverParts.isEmpty())
        } finally {
            releaseServer.countDown()
            runCatching { server.close() }
            serverThread.join(2000)
            tempDir.deleteRecursively()
        }
    }
}
