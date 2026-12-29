package it.unina.informatica.app

import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.repository.AppChangelog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppChangelogTest {

    @Test
    fun parsesReleaseNotesCleaningMarkdownAndFilteringBoilerplate() {
        val raw = """
            ⚠️ **Versione Beta Pubblica** dell'app Android nativa **UNINA Informatica** (per studenti tester).

            Aiutaci a migliorarla segnalando bug o idee direttamente dall'app (**Hub → Community**).

            ### Novità principali di `v1.3.0-beta`
            - **Nuovo widget orario**: guarda le [lezioni del giorno](https://example.com) direttamente dalla home con `tocco rapido`.
            - **Agenda migliorata** — filtro per *sessione* e promemoria personalizzati.
            - Migliorata la velocità di apertura dei PDF offline.

            ### Dettagli tecnici
            - versionCode: `10300`
            - sha256: `aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa`
            - Compatibile con Android 8.0+ (API 26+)
        """.trimIndent()

        val items = AppChangelog.parseReleaseNotesForUsers(raw)
        assertEquals(3, items.size)

        assertEquals("Nuovo widget orario", items[0].title)
        assertEquals(
            "Guarda le lezioni del giorno direttamente dalla home con tocco rapido.",
            items[0].detail,
        )
        assertFalse(items[0].detail.contains("`"))
        assertFalse(items[0].detail.contains("https://"))

        assertEquals("Agenda migliorata", items[1].title)
        assertEquals("Filtro per sessione e promemoria personalizzati.", items[1].detail)
        assertFalse(items[1].detail.contains("*"))

        assertEquals("", items[2].title)
        assertEquals("Migliorata la velocità di apertura dei PDF offline.", items[2].detail)
        assertTrue(items.none { it.detail.contains("10300") || it.detail.contains("sha256") })
    }

    @Test
    fun resolvesCuratedEntryAndFutureRemoteReleaseForInstalledVersion() {
        val curated = AppChangelog.forInstalledVersion(
            versionCode = 10201,
            versionName = "1.2.1-beta-debug",
        )
        assertEquals("1.2.1-beta", curated.versionName)
        assertEquals(5, curated.highlights.size)
        assertTrue(curated.highlights.first().title.contains("Nuova icona", ignoreCase = true))

        val curated122 = AppChangelog.forInstalledVersion(
            versionCode = 10202,
            versionName = "1.2.2-beta-debug",
        )
        assertEquals("1.2.2-beta", curated122.versionName)
        assertEquals(5, curated122.highlights.size)
        assertTrue(curated122.highlights.any { it.title.contains("Widget", ignoreCase = true) })
        assertTrue(curated122.highlights.any { it.title.contains("Orario", ignoreCase = true) })
        assertTrue(curated122.highlights.any { it.title.contains("Pomodoro", ignoreCase = true) })

        val curated123 = AppChangelog.forInstalledVersion(
            versionCode = 10203,
            versionName = "1.2.3-beta-debug",
        )
        assertEquals("1.2.3-beta", curated123.versionName)
        assertEquals(5, curated123.highlights.size)
        assertTrue(curated123.highlights.any { it.title.contains("offline", ignoreCase = true) })
        assertTrue(curated123.highlights.any { it.title.contains("PDF", ignoreCase = true) })
        assertTrue(curated123.highlights.any { it.title.contains("Quiz orale", ignoreCase = true) })

        val curated124 = AppChangelog.forInstalledVersion(
            versionCode = 10204,
            versionName = "1.2.4-beta-debug",
        )
        assertEquals("1.2.4-beta", curated124.versionName)
        assertEquals(5, curated124.highlights.size)
        assertTrue(curated124.highlights.any { it.title.contains("Trova nel testo", ignoreCase = true) })
        assertTrue(curated124.highlights.any { it.title.contains("PDF", ignoreCase = true) })
        assertTrue(curated124.highlights.any { it.title.contains("Quiz orale", ignoreCase = true) })
        assertTrue(curated124.highlights.any { it.title.contains("Stato preservato", ignoreCase = true) })

        val curated125 = AppChangelog.forInstalledVersion(
            versionCode = 10205,
            versionName = "1.2.5-beta-debug",
        )
        assertEquals("1.2.5-beta", curated125.versionName)
        assertEquals(5, curated125.highlights.size)
        assertTrue(curated125.highlights.any { it.title.contains("Pausa", ignoreCase = true) })
        assertTrue(curated125.highlights.any { it.title.contains(".ics", ignoreCase = true) })
        assertTrue(curated125.highlights.any { it.title.contains("aggiornare", ignoreCase = true) })
        assertTrue(curated125.highlights.any { it.title.contains("Widget", ignoreCase = true) })

        val curated126 = AppChangelog.forInstalledVersion(
            versionCode = 10206,
            versionName = "1.2.6-beta-debug",
        )
        assertEquals("1.2.6-beta", curated126.versionName)
        assertEquals(5, curated126.highlights.size)
        assertTrue(curated126.highlights.any { it.title.contains("PDF", ignoreCase = true) })
        assertTrue(curated126.highlights.any { it.title.contains("Continua a leggere", ignoreCase = true) })
        assertTrue(curated126.highlights.any { it.title.contains("libretto", ignoreCase = true) })
        assertTrue(curated126.highlights.any { it.title.contains("GitHub", ignoreCase = true) })

        val curated127 = AppChangelog.forInstalledVersion(
            versionCode = 10207,
            versionName = "1.2.7-beta-debug",
        )
        assertEquals("1.2.7-beta", curated127.versionName)
        assertEquals(5, curated127.highlights.size)
        assertTrue(curated127.highlights.any { it.title.contains("Link", ignoreCase = true) })
        assertTrue(curated127.highlights.any { it.title.contains("Vai a pagina", ignoreCase = true) })
        assertTrue(curated127.highlights.any { it.title.contains("Condividi", ignoreCase = true) })
        assertTrue(curated127.highlights.any { it.title.contains("Pomodoro", ignoreCase = true) })
        assertTrue(curated127.highlights.any { it.title.contains("Sicurezza", ignoreCase = true) })

        val curated128 = AppChangelog.forInstalledVersion(
            versionCode = 10208,
            versionName = "1.2.8-beta-debug",
        )
        assertEquals("1.2.8-beta", curated128.versionName)
        assertEquals(5, curated128.highlights.size)
        assertTrue(curated128.highlights.any { it.title.contains("Schede corso", ignoreCase = true) })
        assertTrue(curated128.highlights.any { it.title.contains("ZIP", ignoreCase = true) })
        assertTrue(curated128.highlights.any { it.title.contains("Community", ignoreCase = true) })
        assertTrue(curated128.highlights.any { it.title.contains("Orario", ignoreCase = true) })
        assertTrue(curated128.highlights.any { it.title.contains("APK", ignoreCase = true) })

        val curated129 = AppChangelog.forInstalledVersion(
            versionCode = 10209,
            versionName = "1.2.9-beta-debug",
        )
        assertEquals("1.2.9-beta", curated129.versionName)
        assertEquals(4, curated129.highlights.size)
        assertTrue(curated129.highlights.any { it.title.contains("appelli", ignoreCase = true) })
        assertTrue(curated129.highlights.any { it.title.contains("Mappe", ignoreCase = true) })
        assertTrue(curated129.highlights.any { it.title.contains("ZIP", ignoreCase = true) })
        assertTrue(curated129.highlights.any { it.title.contains("preferenze", ignoreCase = true) })

        val curated130 = AppChangelog.forInstalledVersion(
            versionCode = 10300,
            versionName = "1.3.0-debug",
        )
        assertEquals("1.3.0", curated130.versionName)
        assertEquals(4, curated130.highlights.size)
        assertTrue(curated130.highlights.any { it.title.contains("presentazione", ignoreCase = true) })
        assertTrue(curated130.highlights.any { it.title.contains("Google", ignoreCase = true) })
        assertTrue(curated130.highlights.any { it.title.contains("Play Store", ignoreCase = true) })
        assertTrue(curated130.highlights.any { it.title.contains("Flashcard", ignoreCase = true) })

        val curated131 = AppChangelog.forInstalledVersion(
            versionCode = 10301,
            versionName = "1.3.1-debug",
        )
        assertEquals("1.3.1", curated131.versionName)
        assertEquals(3, curated131.highlights.size)
        assertTrue(curated131.highlights.any { it.title.contains("Presentazione interattiva", ignoreCase = true) })
        assertTrue(curated131.highlights.any { it.title.contains("Controlli", ignoreCase = true) })
        assertTrue(curated131.highlights.any { it.title.contains("animazioni ridotte", ignoreCase = true) })

        val curated132 = AppChangelog.forInstalledVersion(
            versionCode = 10302,
            versionName = "1.3.2-debug",
        )
        assertEquals("1.3.2", curated132.versionName)
        assertEquals(3, curated132.highlights.size)
        assertTrue(curated132.highlights.any { it.title.contains("BDD", ignoreCase = true) })
        assertTrue(curated132.highlights.any { it.title.contains("strumenti", ignoreCase = true) })
        assertTrue(curated132.highlights.any { it.title.contains("Google Play", ignoreCase = true) })

        val curated140 = AppChangelog.forInstalledVersion(
            versionCode = 10400,
            versionName = "1.4.0-debug",
        )
        assertEquals("1.4.0", curated140.versionName)
        assertEquals(2, curated140.highlights.size)
        assertTrue(curated140.highlights.any { it.title.contains("NeaCode", ignoreCase = true) })

        val futureRemote = AppReleasePayload(
            versionCode = 10500,
            versionName = "1.5.0",
            notes = """
                - **Ricerca vocale**: trova appunti più velocemente.
                - **Notifiche smart**: avvisi personalizzati per esami.
                ### Dettagli tecnici
                - versionCode: `10500`
            """.trimIndent(),
        )
        val fromRemote = AppChangelog.forInstalledVersion(
            versionCode = 10500,
            versionName = "1.5.0",
            remoteRelease = futureRemote,
        )
        assertEquals("1.5.0", fromRemote.versionName)
        assertEquals(2, fromRemote.highlights.size)
        assertEquals("Ricerca vocale", fromRemote.highlights[0].title)

        val fallback = AppChangelog.forInstalledVersion(
            versionCode = 10900,
            versionName = "1.9.0-beta",
        )
        assertEquals("1.9.0-beta", fallback.versionName)
        assertEquals(1, fallback.highlights.size)
    }

    @Test
    fun buildsAvailableUpdateChangelogWithRichAndEmptyNotes() {
        val rich = AppReleasePayload(
            tagName = "v1.4.0-beta",
            versionName = "1.4.0-beta",
            versionCode = 10400,
            notes = "- **Backup automatico**: salva il libretto senza pensieri.",
        )
        val parsed = AppChangelog.forAvailableUpdate(rich)
        assertEquals("1.4.0-beta", parsed.versionName)
        assertEquals(1, parsed.highlights.size)
        assertEquals("Backup automatico", parsed.highlights[0].title)

        val emptyNotes = AppReleasePayload(
            tagName = "v1.4.1-beta",
            versionName = "1.4.1-beta",
            versionCode = 10401,
            notes = "- versionCode: `10401`\n- sha256: `0000000000000000000000000000000000000000000000000000000000000000`",
        )
        val fallback = AppChangelog.forAvailableUpdate(emptyNotes)
        assertEquals("1.4.1-beta", fallback.versionName)
        assertEquals(1, fallback.highlights.size)
        assertTrue(fallback.highlights[0].detail.isNotBlank())
    }
}
