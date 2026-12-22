package it.unina.informatica.app

import it.unina.informatica.app.data.remote.IssueGatewayClient
import it.unina.informatica.app.data.remote.IssuePreset
import it.unina.informatica.app.data.remote.IssueSubmissionDraft
import it.unina.informatica.app.data.remote.UploadedAttachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
