package it.unina.informatica.app

import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.FilesCompactDto
import it.unina.informatica.app.data.repository.ContentHelpers
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentHelpersTest {

    @Test
    fun unpacksCompactCatalogRowsCorrectly() {
        val compact = FilesCompactDto(
            ygs = listOf("Terzo Anno"),
            crs = listOf("Reti e Programmazione Distribuita"),
            prs = listOf("Prof. Alberto Finzi"),
            cts = listOf("slides"),
            dirs = listOf("Terzo%20Anno/Primo%20Semestre/Reti/Prof-AlbertoFinzi/slides"),
            rows = listOf(
                JsonArray(
                    listOf(
                        JsonPrimitive("Lezione 30 The Link Layer - MAC Sublayer.pdf"),
                        JsonPrimitive(2076187L),
                        JsonPrimitive(0),
                        JsonPrimitive(0),
                        JsonPrimitive(0),
                        JsonPrimitive(0),
                        JsonPrimitive(0),
                    )
                )
            ),
        )
        val unpacked = CatalogFile.unpack(compact)
        assertEquals(1, unpacked.size)
        val f = unpacked.first()
        assertEquals(".pdf", f.ext)
        assertTrue(f.isPdf)
        assertEquals("Reti e Programmazione Distribuita", f.course)
        assertTrue(f.urlPath.endsWith("Lezione%2030%20The%20Link%20Layer%20-%20MAC%20Sublayer.pdf"))
    }

    @Test
    fun matchesItalianAndEnglishSlideCounterparts() {
        val en = CatalogFile(
            urlPath = "Terzo/Reti/Prof-AlbertoFinzi/slides/Lezione%2030%20MAC.pdf",
            name = "Lezione 30 The Link Layer - MAC Sublayer.pdf",
            ext = ".pdf", size = 100, yearGroup = "Terzo Anno",
            course = "Reti e Programmazione Distribuita", prof = "Prof. Alberto Finzi",
            cat = "slides", subpath = "", dateIso = "", dateDisplay = "",
        )
        val itSlide = CatalogFile(
            urlPath = "Terzo/Reti/Prof-AlbertoFinzi/slides/italiano/Lezione%2030%20MAC.pdf",
            name = "Lezione 30 Livello di Collegamento - Sottolivello MAC.pdf",
            ext = ".pdf", size = 100, yearGroup = "Terzo Anno",
            course = "Reti e Programmazione Distribuita", prof = "Prof. Alberto Finzi",
            cat = "slides", subpath = "italiano", dateIso = "", dateDisplay = "",
        )
        val match = ContentHelpers.findLanguageCounterpart(en, listOf(en, itSlide))
        assertNotNull(match)
        assertEquals(itSlide.urlPath, match?.urlPath)
    }

    @Test
    fun parsesOralMarkdownQuestionsIntoFlashcards() {
        val sampleMd = """
            # Domande Orale

            ### 1. Cosa fa il Distance Vector?
            Ogni nodo scambia stime di distanza con i propri vicini applicando Bellman-Ford.

            ### 2. Cos'è il Poisoned Reverse?
            Se il nodo z instrada verso x tramite y, annuncia distanza infinita a y per evitare loop a due nodi.

            ### 3. Differenza tra CSMA/CD e CSMA/CA?
            CSMA/CD rileva e interrompe collisioni su cavo; CSMA/CA le previene su Wi-Fi con backoff e ACK.
        """.trimIndent()
        val cards = ContentHelpers.parseOralMarkdownFlashcards(sampleMd, "Domande.md")
        assertEquals(3, cards.size)
        assertEquals("Cosa fa il Distance Vector?", cards[0].question)
        assertTrue(cards[1].answer.contains("distanza infinita"))
    }

    @Test
    fun detectsNewerReleaseVersionCode() {
        val older = AppReleasePayload(versionCode = 10000, apkUrl = "https://example.com/app.apk")
        val newer = AppReleasePayload(versionCode = 10100, apkUrl = "https://example.com/app.apk")
        assertFalse(ContentHelpers.hasNewerRelease(older, 10000))
        assertTrue(ContentHelpers.hasNewerRelease(newer, 10000))
    }

    @Test
    fun buildsSafeFtsQuery() {
        assertEquals("bellman* ford* reti*", ContentHelpers.buildFtsQuery("Bellman-Ford, Rèti!"))
    }
}
