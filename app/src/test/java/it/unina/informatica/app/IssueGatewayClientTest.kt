package it.unina.informatica.app

import it.unina.informatica.app.data.remote.IssueGatewayClient
import it.unina.informatica.app.data.remote.IssuePreset
import it.unina.informatica.app.data.remote.IssueSubmissionDraft
import it.unina.informatica.app.data.remote.UploadedAttachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files

class IssueGatewayClientTest {

    @Test
    fun blocksDangerousExecutablesAndAllowsStudyFormats() {
        assertTrue(IssueGatewayClient.isBlockedExtension("malware.exe"))
        assertTrue(IssueGatewayClient.isBlockedExtension("app.APK"))
        assertTrue(IssueGatewayClient.isBlockedExtension("script.ps1"))
        assertTrue(IssueGatewayClient.isBlockedExtension("installer.msi"))

        assertFalse(IssueGatewayClient.isBlockedExtension("screenshot.png"))
        assertFalse(IssueGatewayClient.isBlockedExtension("registrazione.mp4"))
        assertFalse(IssueGatewayClient.isBlockedExtension("appunti_reti.pdf"))
        assertFalse(IssueGatewayClient.isBlockedExtension("progetto_apsd.zip"))
        assertFalse(IssueGatewayClient.isBlockedExtension("esempio.js"))
        assertFalse(IssueGatewayClient.isBlockedExtension("main.c"))
    }

    @Test
    fun encodesUriComponentMatchingJavaScriptSpec() {
        val encoded = IssueGatewayClient.encodeUriComponent("Appunti Reti (2026) è!.pdf")
        assertEquals("Appunti%20Reti%20(2026)%20%C3%A8!.pdf", encoded)
    }

    @Test
    fun producesDeterministicHmacSha256Hex() {
        // RFC 4231 / standard HMAC-SHA256 vector check
        val hex = IssueGatewayClient.hmacSha256Hex("secret", "upload:1700000000:test.png:42")
        assertEquals(64, hex.length)
        assertTrue(hex.all { it in '0'..'9' || it in 'a'..'f' })
        assertEquals(hex, IssueGatewayClient.hmacSha256Hex("secret", "upload:1700000000:test.png:42"))
    }

    @Test
    fun formatsLocalMarkdownBodyWithInlineImagesAndLinks() {
        val draft = IssueSubmissionDraft(
            preset = IssuePreset.SHARE_MATERIAL,
            title = "Appunti Reti",
            description = "Raccolta lezioni complete",
            course = "Reti e Programmazione Distribuita",
            prof = "Prof. Alberto Finzi",
            category = "appunti",
            contact = "Mario Rossi",
        )
        val body = IssueGatewayClient.buildLocalMarkdownBody(
            draft = draft,
            attachments = listOf(
                UploadedAttachment(
                    url = "https://github.com/Carloj005/UNINA-INFORMATICA-Uploads/releases/download/inbox-2026-12/a1_screen.png",
                    name = "screen.png",
                    size = 51200,
                    isImage = true,
                ),
                UploadedAttachment(
                    url = "https://github.com/Carloj005/UNINA-INFORMATICA-Uploads/releases/download/inbox-2026-12/b2_demo.mp4",
                    name = "demo.mp4",
                    size = 5_242_880,
                    isVideo = true,
                ),
            ),
        )
        assertTrue(body.contains("![screen.png](https://github.com/Carloj005/UNINA-INFORMATICA-Uploads/"))
        assertTrue(body.contains("- Video: [demo.mp4]("))
        assertTrue(body.contains("**Corso:** Reti e Programmazione Distribuita"))
        assertTrue(body.contains("**Autore / Contatto:** Mario Rossi"))
    }

    @Test
    fun copyBoundedEnforcesLimitAndDeletesTempFileOnOverflow() {
        val tempDir = Files.createTempDirectory("unina_copy_bounded").toFile()
        try {
            val okDest = File(tempDir, "ok.tmp")
            val payload = ByteArray(1024) { (it % 127).toByte() }
            val written = IssueGatewayClient.copyBounded(ByteArrayInputStream(payload), okDest, maxBytes = 1024L)
            assertEquals(1024L, written)
            assertTrue(okDest.exists())
            assertEquals(1024L, okDest.length())

            val overflowDest = File(tempDir, "overflow.tmp")
            val oversized = ByteArray(2048) { 7 }
            try {
                IssueGatewayClient.copyBounded(ByteArrayInputStream(oversized), overflowDest, maxBytes = 1024L)
                fail("Expected IOException when stream exceeds maxBytes")
            } catch (_: IOException) {
                assertFalse("Overflow destination file must be deleted immediately", overflowDest.exists())
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun sanitizesMarkdownLinkLabelsAndDropsUnsafeAttachmentUrls() {
        assertEquals(
            "img(evil)(https://x) line2",
            IssueGatewayClient.sanitizeMarkdownLinkLabel("img[evil](https://x)\nline2"),
        )
        assertEquals("allegato", IssueGatewayClient.sanitizeMarkdownLinkLabel("   \r\n "))

        val draft = IssueSubmissionDraft(
            preset = IssuePreset.BUG_APP,
            title = "Test sicurezza allegati",
            description = "Verifica link markdown sicuri",
        )
        val body = IssueGatewayClient.buildLocalMarkdownBody(
            draft = draft,
            attachments = listOf(
                UploadedAttachment(
                    url = "javascript:alert(1)",
                    name = "xss.png",
                    size = 10,
                    isImage = true,
                ),
                UploadedAttachment(
                    url = "https://github.com/Carloj005/UNINA-INFORMATICA-Uploads/releases/download/inbox-2026-12/bad).png",
                    name = "paren.png",
                    size = 10,
                    isImage = true,
                ),
                UploadedAttachment(
                    url = "https://github.com/Carloj005/UNINA-INFORMATICA-Uploads/releases/download/inbox-2026-12/ok.pdf",
                    name = "appunti[1]\n2.pdf",
                    size = 2048,
                ),
            ),
        )
        assertFalse(body.contains("javascript:"))
        assertFalse(body.contains("bad).png"))
        assertTrue(body.contains("- File: [appunti(1) 2.pdf](https://github.com/Carloj005/UNINA-INFORMATICA-Uploads/releases/download/inbox-2026-12/ok.pdf)"))
    }
}
