package it.unina.informatica.app

import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.ExamCalendarEntryDto
import it.unina.informatica.app.data.model.ExamDateDto
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.model.FilesCompactDto
import it.unina.informatica.app.data.model.FlashcardProgressBackup
import it.unina.informatica.app.data.model.ProfDto
import it.unina.informatica.app.data.model.ReadingProgressBackup
import it.unina.informatica.app.data.model.RecentUpdateDto
import it.unina.informatica.app.data.model.ScheduleEntryDto
import it.unina.informatica.app.data.model.StudySessionBackup
import it.unina.informatica.app.data.model.StudyToolDto
import it.unina.informatica.app.data.model.ToolsPayload
import it.unina.informatica.app.data.model.UserBackupSnapshot
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.ExamRegolamentoFilter
import it.unina.informatica.app.data.repository.GitCloneOs
import it.unina.informatica.app.data.repository.PortalDeepLink
import it.unina.informatica.app.data.repository.RecentUpdateTarget
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FilterInputStream
import java.nio.file.Files
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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
    fun parsesBoldNumberedOralQuestionsAndSkipsMetadataSections() {
        val sampleMd = """
            # Domande d'esame — Programmazione 1 (Prof. Daniel Riccio)

            ## Informazioni Generali
            Appello tipico con domande teoriche e pratiche.

            **1. Cosa significa che un puntatore è un riferimento indiretto?**
            Un puntatore contiene l'**indirizzo** di memoria di una variabile e permette accesso indiretto tramite `*p`.

            **2. Qual è la differenza tra `malloc` e `calloc`?**
            - `malloc` alloca memoria non inizializzata.
            - `calloc` azzera tutti i byte allocati.

            ## Resoconti ed Esperienze
            Esame durato 20 minuti, docente molto disponibile.
        """.trimIndent()
        val cards = ContentHelpers.parseOralMarkdownFlashcards(sampleMd, "Domande Orale Riccio.md")
        assertEquals(2, cards.size)
        assertEquals("Cosa significa che un puntatore è un riferimento indiretto?", cards[0].question)
        assertTrue(cards[0].answer.contains("indirizzo"))
        assertFalse(cards[0].answer.contains("**"))
        assertEquals("Qual è la differenza tra malloc e calloc?", cards[1].question)
        assertTrue(cards[1].answer.contains("azzera tutti i byte"))
    }

    @Test
    fun matchesChannelIncludesSharedAndBlankChannels() {
        assertTrue(ContentHelpers.matchesChannel("", "FG1"))
        assertTrue(ContentHelpers.matchesChannel("A-Z", "FG2"))
        assertTrue(ContentHelpers.matchesChannel("FG A-Z", "FG3"))
        assertTrue(ContentHelpers.matchesChannel("Tutti", "FG1"))
        assertTrue(ContentHelpers.matchesChannel("FG1 (A-DE)", "FG1"))
        assertFalse(ContentHelpers.matchesChannel("FG2 (DF-M)", "FG1"))
        assertTrue(ContentHelpers.matchesChannel("FG2", "ALL"))
    }

    @Test
    fun formatsIsoTimestampToLocalReadableString() {
        val formatted = ContentHelpers.formatIsoTimestampLocal("2026-12-22T09:15:00Z")
        assertTrue(formatted.matches(Regex("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}")))
        assertEquals("—", ContentHelpers.formatIsoTimestampLocal(""))
    }

    @Test
    fun filtersOutFootnoteCalendarEntries() {
        val realEntry = ExamCalendarEntryDto(
            id = "cal-1",
            course = "Algebra",
            prof = "Maria Rosaria Celentani",
            channel = "FG1 (A-DE)",
            dates = listOf(ExamDateDto("2027-01-07", "07/01/2027")),
        )
        val blankProfWithDate = ExamCalendarEntryDto(
            id = "cal-74",
            course = "Tecnologie Web",
            prof = "",
            channel = "",
            dates = listOf(ExamDateDto("2027-01-18", "18/01/2027")),
        )
        val footnote1 = ExamCalendarEntryDto(
            id = "cal-21",
            course = "Algebra (9 cfu)",
            prof = "Mutua docenti e date da Algebra",
            channel = "",
            dates = listOf(ExamDateDto("2027-01-07", "07/01/2027")),
        )
        val footnote2 = ExamCalendarEntryDto(
            id = "cal-23",
            course = "Algebra (9 cfu)",
            prof = "tabella precedente)",
            channel = "",
            dates = listOf(ExamDateDto("2027-01-07", "07/01/2027")),
        )
        assertTrue(ContentHelpers.isRealExamEntry(realEntry))
        assertTrue(ContentHelpers.isRealExamEntry(blankProfWithDate))
        assertFalse(ContentHelpers.isRealExamEntry(footnote1))
        assertFalse(ContentHelpers.isRealExamEntry(footnote2))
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
        assertEquals("c* o*", ContentHelpers.buildFtsQuery("C O"))
    }

    @Test
    fun comparesFileNamesNaturallyWithNumbers() {
        val raw = listOf("10.jpg", "2.jpg", "1.jpg", "page_12.png", "page_2.png", "page_1.png")
        val sorted = raw.sortedWith { a, b -> ContentHelpers.compareNatural(a, b) }
        assertEquals(
            listOf("1.jpg", "2.jpg", "10.jpg", "page_1.png", "page_2.png", "page_12.png"),
            sorted,
        )
    }

    @Test
    fun buildsSelectiveGitCloneCommandForAllOperatingSystems() {
        val path = "Primo Anno/Primo Semestre/Programmazione"
        val bash = ContentHelpers.buildSelectiveGitCloneCommand(path, GitCloneOs.BASH)
        assertTrue(bash.contains("GIT_LFS_SKIP_SMUDGE=1 git clone"))
        assertTrue(bash.contains("git lfs pull --include=\"$path/**\""))

        val ps = ContentHelpers.buildSelectiveGitCloneCommand(path, GitCloneOs.POWERSHELL)
        assertTrue(ps.contains("\$env:GIT_LFS_SKIP_SMUDGE=\"1\"; git clone"))
        assertTrue(ps.contains("git lfs pull --include=\"$path/**\""))

        val cmd = ContentHelpers.buildSelectiveGitCloneCommand(path, GitCloneOs.CMD)
        assertTrue(cmd.contains("set GIT_LFS_SKIP_SMUDGE=1 && git clone"))
        assertTrue(cmd.contains("git lfs pull --include=\"$path/**\""))
    }

    @Test
    fun resolvesRecentUpdateToSingleFileOrFolderFilter() {
        val singleFile = CatalogFile(
            urlPath = "Primo/Geometria/Prof-Cioffi/appunti/Appunti.pdf",
            name = "Appunti.pdf",
            ext = ".pdf", size = 1000, yearGroup = "Primo Anno",
            course = "Geometria", prof = "Prof.ssa Francesca Cioffi",
            cat = "appunti", subpath = "", dateIso = "2026-12-20", dateDisplay = "20/12/2026",
        )
        val folderFile1 = CatalogFile(
            urlPath = "Primo/Geometria/Prof-Cioffi/appunti/Annunziata/Lez1.pdf",
            name = "Lez1.pdf",
            ext = ".pdf", size = 500, yearGroup = "Primo Anno",
            course = "Geometria", prof = "Prof.ssa Francesca Cioffi",
            cat = "appunti", subpath = "Appunti-Lezione-Annunziata", dateIso = "2026-12-20", dateDisplay = "20/12/2026",
        )
        val folderFile2 = folderFile1.copy(
            urlPath = "Primo/Geometria/Prof-Cioffi/appunti/Annunziata/Lez2.pdf",
            name = "Lez2.pdf",
        )
        val files = listOf(singleFile, folderFile1, folderFile2)

        val exactTarget = ContentHelpers.resolveRecentUpdateMatch(
            RecentUpdateDto(
                date = "20/12/2026", action = "Nuovo", yearGroup = "Primo Anno",
                course = "Geometria", prof = "Prof.ssa Francesca Cioffi",
                cat = "appunti", subpath = "", label = "Appunti.pdf",
            ),
            files,
        )
        assertTrue(exactTarget is RecentUpdateTarget.SingleFile)
        assertEquals(singleFile.urlPath, (exactTarget as RecentUpdateTarget.SingleFile).file.urlPath)

        val folderTarget = ContentHelpers.resolveRecentUpdateMatch(
            RecentUpdateDto(
                date = "20/12/2026", action = "Aggiornato", yearGroup = "Primo Anno",
                course = "Geometria", prof = "Prof.ssa Francesca Cioffi",
                cat = "appunti", subpath = "Appunti-Lezione-Annunziata", label = "Appunti-Lezione-Annunziata",
            ),
            files,
        )
        assertTrue(folderTarget is RecentUpdateTarget.FolderFilter)
        val ff = folderTarget as RecentUpdateTarget.FolderFilter
        assertEquals("Geometria", ff.course)
        assertEquals("appunti", ff.cat)
        assertEquals("Appunti-Lezione-Annunziata", ff.subpath)

        val fallbackTarget = ContentHelpers.resolveRecentUpdateMatch(
            RecentUpdateDto(
                date = "20/12/2026", action = "Nuovo", yearGroup = "Terzo Anno",
                course = "Corso Vuoto", prof = "", cat = "slides", subpath = "", label = "Intro.pdf",
            ),
            files,
        )
        assertTrue(fallbackTarget is RecentUpdateTarget.CourseFallback)
        assertEquals("Corso Vuoto", (fallbackTarget as RecentUpdateTarget.CourseFallback).course)
    }

    @Test
    fun filtersExamRegolamentoCorrectly() {
        assertTrue(ContentHelpers.matchesExamRegolamento("Nuovo Regolamento", ExamRegolamentoFilter.ATTUALI))
        assertTrue(ContentHelpers.matchesExamRegolamento("Esami a Scelta", ExamRegolamentoFilter.ATTUALI))
        assertFalse(ContentHelpers.matchesExamRegolamento("Vecchio Regolamento", ExamRegolamentoFilter.ATTUALI))

        assertTrue(ContentHelpers.matchesExamRegolamento("Nuovo Regolamento", ExamRegolamentoFilter.NUOVO))
        assertFalse(ContentHelpers.matchesExamRegolamento("Esami a Scelta", ExamRegolamentoFilter.NUOVO))

        assertTrue(ContentHelpers.matchesExamRegolamento("Esami a Scelta", ExamRegolamentoFilter.SCELTA))
        assertTrue(ContentHelpers.matchesExamRegolamento("Vecchio Regolamento", ExamRegolamentoFilter.VECCHIO))
        assertTrue(ContentHelpers.matchesExamRegolamento("Vecchio Regolamento", ExamRegolamentoFilter.TUTTI))
    }

    @Test
    fun keepsNoteOnlyExamEntriesWithoutDates() {
        val claEnglish = ExamCalendarEntryDto(
            id = "cal-cla",
            course = "Inglese (CLA)",
            prof = "",
            dates = emptyList(),
            note = "Prove gestite dal Centro Linguistico di Ateneo (CLA)",
        )
        val lmElective = ExamCalendarEntryDto(
            id = "cal-pdc",
            course = "Parallel and distributed computing",
            prof = "Antonio Maratea",
            dates = emptyList(),
            note = "Consultare il calendario di Laurea Magistrale",
        )
        assertTrue(ContentHelpers.isRealExamEntry(claEnglish))
        assertTrue(ContentHelpers.isRealExamEntry(lmElective))
    }

    @Test
    fun rejectsBrokenBlankExamEntryWithoutDatesAndNote() {
        val emptyRow = ExamCalendarEntryDto(
            id = "cal-29",
            course = "Riga spezzata",
            prof = "",
            dates = emptyList(),
            note = "",
        )
        val blankNoteRow = ExamCalendarEntryDto(
            id = "cal-30",
            course = "Riga vuota",
            prof = "   ",
            dates = emptyList(),
            note = "   ",
        )
        assertFalse(ContentHelpers.isRealExamEntry(emptyRow))
        assertFalse(ContentHelpers.isRealExamEntry(blankNoteRow))
    }

    @Test
    fun parsesClockMinutesForChronologicalSorting() {
        assertEquals(540, ContentHelpers.parseClockMinutes("9:00"))
        assertEquals(540, ContentHelpers.parseClockMinutes("09:00"))
        assertEquals(660, ContentHelpers.parseClockMinutes("11:00"))
        assertEquals(855, ContentHelpers.parseClockMinutes("14:15"))
        assertEquals(0, ContentHelpers.parseClockMinutes(""))
        assertEquals(0, ContentHelpers.parseClockMinutes("invalid"))

        val sorted = listOf("14:00", "11:00", "9:00", "08:30").sortedBy(ContentHelpers::parseClockMinutes)
        assertEquals(listOf("08:30", "9:00", "11:00", "14:00"), sorted)
    }

    @Test
    fun selectsUpcomingExamsRespectingRegolamentoSavedAndYearFallback() {
        val today = LocalDate.of(2027, 1, 5)
        val newEntry = ExamCalendarEntryDto(
            id = "cal-new",
            yearGroup = "Secondo Anno",
            regolamento = "Nuovo Regolamento",
            course = "Algoritmi e Strutture Dati",
            repoCourse = "Algoritmi e Strutture Dati",
            prof = "Prof. Nuovo",
            channel = "FG1 (A-DE)",
            dates = listOf(ExamDateDto("2027-01-20", "20/01/2027")),
        )
        val oldEntrySameCourse = ExamCalendarEntryDto(
            id = "cal-old",
            yearGroup = "Secondo Anno",
            regolamento = "Vecchio Regolamento",
            course = "Algoritmi e Strutture Dati (VO)",
            repoCourse = "Algoritmi e Strutture Dati",
            prof = "Prof. Vecchio",
            channel = "FG1 (A-DE)",
            dates = listOf(ExamDateDto("2027-01-12", "12/01/2027")),
        )
        val otherChannelEntry = ExamCalendarEntryDto(
            id = "cal-fg2",
            yearGroup = "Secondo Anno",
            regolamento = "Nuovo Regolamento",
            course = "Sistemi Operativi",
            repoCourse = "Sistemi Operativi",
            prof = "Prof. FG2",
            channel = "FG2 (DF-M)",
            dates = listOf(ExamDateDto("2027-01-15", "15/01/2027")),
        )
        val all = listOf(newEntry, oldEntrySameCourse, otherChannelEntry)

        // 1. Corso fissato: filtra Vecchio Regolamento, tiene Nuovo Regolamento
        val pinnedOnly = ContentHelpers.selectUpcomingExamsForStudent(
            entries = all,
            year = 2,
            channel = "FG1",
            pinnedCourses = setOf("Algoritmi e Strutture Dati"),
            savedExamIds = emptySet(),
            today = today,
            includeYearFallbackWhenPinnedEmpty = true,
        )
        assertEquals(listOf("cal-new"), pinnedOnly.map { it.first.id })

        // 2. Esame salvato esplicitamente: incluso anche se Vecchio Regolamento
        val explicitSaved = ContentHelpers.selectUpcomingExamsForStudent(
            entries = all,
            year = 2,
            channel = "FG1",
            pinnedCourses = emptySet(),
            savedExamIds = setOf("cal-old"),
            today = today,
            includeYearFallbackWhenPinnedEmpty = false,
        )
        assertEquals(listOf("cal-old"), explicitSaved.map { it.first.id })

        // 3. Nessun salvato e nessun fissato (caso widget): fallback su yearGroup + channel ATTUALI
        val widgetFallback = ContentHelpers.selectUpcomingExamsForStudent(
            entries = all,
            year = 2,
            channel = "FG1",
            pinnedCourses = emptySet(),
            savedExamIds = emptySet(),
            today = today,
            includeYearFallbackWhenPinnedEmpty = false,
        )
        assertEquals(listOf("cal-new"), widgetFallback.map { it.first.id })
    }

    @Test
    fun buildsValidRfc5545WeeklyScheduleIcs() {
        // 2027-01-04 è un Lunedì (dayOfWeek = 1)
        val monday = LocalDate.of(2027, 1, 4)
        val entries = listOf(
            ScheduleEntryDto(
                year = 2,
                channel = "FG1",
                dayOfWeek = 5, // Venerdì -> 2027-01-08
                startTime = "14:00",
                endTime = "16:00",
                course = "Calcolo Numerico",
                professor = "S. Cuomo",
                roomId = "A8",
                campus = "MSA",
            ),
            ScheduleEntryDto(
                year = 2,
                channel = "FG1",
                dayOfWeek = 5, // Venerdì -> 2027-01-08 (prima di 14:00)
                startTime = "9:00",
                endTime = "11:00",
                course = "Analisi, Algebra; Strutture\\Test",
                professor = "Prof. A, Prof. B",
                roomId = "Aula T7",
                campus = "MSA",
            ),
            ScheduleEntryDto(
                year = 2,
                channel = "FG2", // altro canale: deve essere escluso
                dayOfWeek = 1,
                startTime = "08:30",
                endTime = "10:30",
                course = "Sistemi Operativi",
                professor = "Prof. X",
                roomId = "T1",
                campus = "MSA",
            ),
            ScheduleEntryDto(
                year = 2,
                channel = "FG1",
                dayOfWeek = 2, // Martedì -> 2027-01-05 (prima di Venerdì)
                startTime = "11:00",
                endTime = "13:00",
                course = "Geometria",
                professor = "F. Cioffi",
                roomId = "T7",
                campus = "MSA",
            ),
        )

        val ics = ContentHelpers.buildWeeklyScheduleIcs(
            entries = entries,
            year = 2,
            channel = "FG1",
            academicYear = "2026/2027",
            today = monday,
        )

        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
        // Verifica CRLF puro (nessun LF isolato)
        assertFalse(ics.replace("\r\n", "").contains("\n"))
        assertTrue(ics.contains("VERSION:2.0\r\n"))
        assertTrue(ics.contains("RRULE:FREQ=WEEKLY;COUNT=14\r\n"))
        assertFalse(ics.contains("Sistemi Operativi"))

        // Verifica escape RFC 5545 (virgole, punto e virgola, backslash)
        assertTrue(ics.contains("SUMMARY:Analisi\\, Algebra\\; Strutture\\\\Test\r\n"))
        assertTrue(ics.contains("LOCATION:Aula T7\\, MSA\r\n"))
        assertTrue(ics.contains("LOCATION:Aula A8\\, MSA\r\n"))
        assertTrue(ics.contains("DESCRIPTION:Docente: Prof. A\\, Prof. B\\n2° Anno\\, canale FG1\\nA.A. 2026/2027\r\n"))

        // Verifica ordine cronologico: Martedì 11:00 -> Venerdì 09:00 -> Venerdì 14:00
        val idxTue = ics.indexOf("DTSTART;TZID=Europe/Rome:20270105T110000")
        val idxFri9 = ics.indexOf("DTSTART;TZID=Europe/Rome:20270108T090000")
        val idxFri14 = ics.indexOf("DTSTART;TZID=Europe/Rome:20270108T140000")
        assertTrue(idxTue in 1 until idxFri9)
        assertTrue(idxFri9 < idxFri14)
        assertTrue(ics.contains("DTEND;TZID=Europe/Rome:20270108T110000"))
        assertTrue(ics.contains("DTEND;TZID=Europe/Rome:20270108T160000"))
    }

    @Test
    fun findsNextExamForCoursePreferringAttualiAndStudentChannel() {
        val today = LocalDate.of(2027, 1, 5)
        val entries = listOf(
            ExamCalendarEntryDto(
                id = "so-vo-earlier",
                regolamento = "Vecchio Regolamento",
                course = "Laboratorio di Sistemi Operativi",
                repoCourse = "Sistemi Operativi",
                prof = "Alessandra Rossi",
                channel = "FG1",
                dates = listOf(ExamDateDto("2027-01-08", "08/01/2027")),
            ),
            ExamCalendarEntryDto(
                id = "so-nuovo-fg2",
                regolamento = "Nuovo Regolamento",
                course = "Sistemi Operativi",
                repoCourse = "Sistemi Operativi",
                prof = "Walter Balzano",
                channel = "FG2",
                dates = listOf(ExamDateDto("2027-01-14", "14/01/2027")),
            ),
            ExamCalendarEntryDto(
                id = "so-nuovo-fg1",
                regolamento = "Nuovo Regolamento",
                course = "Sistemi Operativi",
                repoCourse = "Sistemi Operativi",
                prof = "Alberto Finzi",
                channel = "FG1",
                dates = listOf(ExamDateDto("2027-01-15", "15/01/2027")),
            ),
            ExamCalendarEntryDto(
                id = "only-vo",
                regolamento = "Vecchio Regolamento",
                course = "Corso Solo VO",
                repoCourse = "Corso Solo VO",
                prof = "Prof. VO",
                channel = "FG1",
                dates = listOf(ExamDateDto("2027-01-19", "19/01/2027")),
            ),
        )

        // Per FG1: ignora Vecchio Regolamento (08/01) e preferisce FG1 Nuovo (15/01) su FG2 Nuovo (14/01)
        val fg1 = ContentHelpers.findNextExamForCourse("Sistemi Operativi", entries, channel = "FG1", today = today)
        assertNotNull(fg1)
        assertEquals("so-nuovo-fg1", fg1!!.first.id)
        assertEquals("2027-01-15", fg1.second.iso)

        // Per FG3 (nessuna entry FG3): fallback su altro canale ma SEMPRE dentro ATTUALI (14/01, non VO 08/01)
        val fg3 = ContentHelpers.findNextExamForCourse("Sistemi Operativi", entries, channel = "FG3", today = today)
        assertNotNull(fg3)
        assertEquals("so-nuovo-fg2", fg3!!.first.id)
        assertEquals("2027-01-14", fg3.second.iso)

        // Se un corso ha SOLO Vecchio Regolamento, usa fallback su VO
        val voOnly = ContentHelpers.findNextExamForCourse("Corso Solo VO", entries, channel = "FG1", today = today)
        assertNotNull(voOnly)
        assertEquals("only-vo", voOnly!!.first.id)
    }

    @Test
    fun advancesAndRewindsFlashcardIndexWithoutSkippingInReviewMode() {
        // In "Da ripassare" su [A, B, C] (size 3): marcando A (idx 0) "La so", B scala a idx 0 -> resta 0!
        assertEquals(0, ContentHelpers.nextFlashcardIndexAfterReview(0, activeDeckSize = 3, onlyToReview = true, markedMastered = true))
        // Marcando B (idx 1) "La so" su 3 carte -> C scala a idx 1 -> resta 1!
        assertEquals(1, ContentHelpers.nextFlashcardIndexAfterReview(1, activeDeckSize = 3, onlyToReview = true, markedMastered = true))
        // Marcando l'ultima carta C (idx 2) "La so" su 3 carte -> wrap a 0!
        assertEquals(0, ContentHelpers.nextFlashcardIndexAfterReview(2, activeDeckSize = 3, onlyToReview = true, markedMastered = true))
        // Ultima carta rimasta -> 0
        assertEquals(0, ContentHelpers.nextFlashcardIndexAfterReview(0, activeDeckSize = 1, onlyToReview = true, markedMastered = true))

        // In "Da ripassare" toccando "Da ripassare" (non esce dal mazzo) -> avanza normalmente
        assertEquals(1, ContentHelpers.nextFlashcardIndexAfterReview(0, activeDeckSize = 3, onlyToReview = true, markedMastered = false))
        // In modalità "Tutte" -> avanza normalmente anche su "La so"
        assertEquals(1, ContentHelpers.nextFlashcardIndexAfterReview(0, activeDeckSize = 3, onlyToReview = false, markedMastered = true))

        // Precedente con wrap-around
        assertEquals(2, ContentHelpers.prevFlashcardIndex(0, activeDeckSize = 3))
        assertEquals(0, ContentHelpers.prevFlashcardIndex(1, activeDeckSize = 3))
        assertEquals(0, ContentHelpers.prevFlashcardIndex(0, activeDeckSize = 1))
    }

    @Test
    fun resolvesMimeTypesForCommonExtensionsAndFallback() {
        assertEquals("application/pdf", ContentHelpers.mimeTypeForExtension(".pdf"))
        assertEquals("application/pdf", ContentHelpers.mimeTypeForExtension("PDF"))
        assertEquals(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            ContentHelpers.mimeTypeForExtension(".docx"),
        )
        assertEquals(
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            ContentHelpers.mimeTypeForExtension(".pptx"),
        )
        assertEquals(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            ContentHelpers.mimeTypeForExtension(".xlsx"),
        )
        assertEquals("application/vnd.oasis.opendocument.text", ContentHelpers.mimeTypeForExtension(".odt"))
        assertEquals("application/vnd.oasis.opendocument.presentation", ContentHelpers.mimeTypeForExtension(".odp"))
        assertEquals("application/vnd.oasis.opendocument.spreadsheet", ContentHelpers.mimeTypeForExtension(".ods"))
        assertEquals("application/zip", ContentHelpers.mimeTypeForExtension(".zip"))
        assertEquals("text/markdown", ContentHelpers.mimeTypeForExtension(".md"))
        assertEquals("text/plain", ContentHelpers.mimeTypeForExtension(".txt"))
        assertEquals("text/plain", ContentHelpers.mimeTypeForExtension(".c"))
        assertEquals("image/png", ContentHelpers.mimeTypeForExtension(".png"))
        assertEquals("image/jpeg", ContentHelpers.mimeTypeForExtension(".jpg"))
        assertEquals("application/octet-stream", ContentHelpers.mimeTypeForExtension(".unknownext"))
        assertEquals("application/octet-stream", ContentHelpers.mimeTypeForExtension(""))
    }

    @Test
    fun extractsSingleZipEntrySafelyAndBlocksZipSlipAndOversize() {
        val tempRoot = Files.createTempDirectory("unina_zip_test").toFile()
        try {
            val zipFile = File(tempRoot, "sample.zip")
            ZipOutputStream(zipFile.outputStream().buffered()).use { zos ->
                zos.putNextEntry(ZipEntry("docs/traccia.pdf"))
                zos.write("%PDF-1.4 sample".toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("../evil.txt"))
                zos.write("escape".toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("docs/big.bin"))
                zos.write(ByteArray(2048) { 0x42 })
                zos.closeEntry()
            }

            val listed = ContentHelpers.listZipEntries(zipFile)
            val listedPdf = listed.firstOrNull { it.path == "docs/traccia.pdf" }
            assertNotNull(listedPdf)
            assertEquals("%PDF-1.4 sample".toByteArray(Charsets.UTF_8).size.toLong(), listedPdf!!.size)

            val destDir = File(tempRoot, "exports")
            val extracted = ContentHelpers.extractSingleZipEntry(zipFile, "docs/traccia.pdf", destDir)
            assertTrue(extracted.exists())
            assertEquals("traccia.pdf", extracted.name)
            assertEquals("%PDF-1.4 sample", extracted.readText(Charsets.UTF_8))
            assertTrue(extracted.canonicalPath.startsWith(destDir.canonicalPath + File.separator))

            // Blocco Zip-Slip (percorso con .. o assoluto)
            assertThrows(IllegalArgumentException::class.java) {
                ContentHelpers.extractSingleZipEntry(zipFile, "../evil.txt", destDir)
            }
            assertThrows(IllegalArgumentException::class.java) {
                ContentHelpers.extractSingleZipEntry(zipFile, "docs/../../evil.txt", destDir)
            }
            assertThrows(IllegalArgumentException::class.java) {
                ContentHelpers.extractSingleZipEntry(zipFile, "/etc/passwd", destDir)
            }

            // Blocco superamento maxBytes
            assertThrows(IllegalArgumentException::class.java) {
                ContentHelpers.extractSingleZipEntry(zipFile, "docs/big.bin", destDir, maxBytes = 1024L)
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun findsCaseInsensitiveNonOverlappingTextMatchRanges() {
        val text = "Puntatore in C: un PUNTATORE punta a memoria; aaaa"
        val ranges = ContentHelpers.findTextMatchRanges(text, "puntatore")
        assertEquals(2, ranges.size)
        assertEquals(0..8, ranges[0])
        assertEquals(19..27, ranges[1])

        // Non sovrapposti su "aaaa" cercando "aa" -> [0..1, 2..3]
        val nonOverlap = ContentHelpers.findTextMatchRanges("aaaa", "aa")
        assertEquals(listOf(0..1, 2..3), nonOverlap)

        // Query vuota o assente
        assertTrue(ContentHelpers.findTextMatchRanges(text, "   ").isEmpty())
        assertTrue(ContentHelpers.findTextMatchRanges(text, "inesistente").isEmpty())
    }

    @Test
    fun cleansUpOnlyStaleFilesOlderThanMaxAge() {
        val tempDir = Files.createTempDirectory("unina_cache_clean").toFile()
        try {
            val nowMs = 1_700_000_000_000L
            val maxAgeMs = 24L * 60L * 60L * 1000L

            val oldFile = File(tempDir, "old.apk").apply {
                writeText("old")
                setLastModified(nowMs - maxAgeMs - 60_000L)
            }
            val freshFile = File(tempDir, "fresh.ics").apply {
                writeText("fresh")
                setLastModified(nowMs - 60_000L)
            }
            val subDir = File(tempDir, "subdir").apply {
                mkdir()
                setLastModified(nowMs - maxAgeMs - 60_000L)
            }

            val deleted = ContentHelpers.cleanupStaleFiles(tempDir, maxAgeMs = maxAgeMs, nowMs = nowMs)
            assertEquals(1, deleted)
            assertFalse(oldFile.exists())
            assertTrue(freshFile.exists())
            assertTrue(subDir.exists())
            assertEquals(0, ContentHelpers.cleanupStaleFiles(File(tempDir, "missing"), maxAgeMs, nowMs))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun cleansUpOnlyStaleFilesMatchingSuffixLeavingValidDocumentsIntact() {
        val tempDir = Files.createTempDirectory("unina_part_clean").toFile()
        try {
            val nowMs = 1_700_000_000_000L
            val maxAgeMs = 24L * 60L * 60L * 1000L

            val stalePart = File(tempDir, "ab12.pdf.part").apply {
                writeText("partial")
                setLastModified(nowMs - maxAgeMs - 60_000L)
            }
            val freshPart = File(tempDir, "cd34.pdf.part").apply {
                writeText("active")
                setLastModified(nowMs - 60_000L)
            }
            val stalePdf = File(tempDir, "ab12.pdf").apply {
                writeText("downloaded-pdf")
                setLastModified(nowMs - maxAgeMs - 10 * 24L * 60L * 60L * 1000L)
            }

            val deleted = ContentHelpers.cleanupStaleFilesMatching(
                dir = tempDir,
                maxAgeMs = maxAgeMs,
                suffix = ".part",
                nowMs = nowMs,
            )
            assertEquals(1, deleted)
            assertFalse(stalePart.exists())
            assertTrue(freshPart.exists())
            assertTrue("Downloaded PDF must never be deleted by .part cleanup", stalePdf.exists())
            assertEquals(0, ContentHelpers.cleanupStaleFilesMatching(File(tempDir, "missing"), maxAgeMs, ".part", nowMs))
            assertEquals(0, ContentHelpers.cleanupStaleFilesMatching(tempDir, maxAgeMs, "", nowMs))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun prunesOnlyExpiredNotifiedExamKeysOlderThanRetention() {
        val today = LocalDate.of(2026, 6, 15)
        val keys = setOf(
            "cal-1:2026-05-01:7d", // 45 giorni fa -> rimossa
            "cal-2:2026-05-16:1d", // esattamente 30 giorni fa -> mantenuta
            "cal-3:2026-06-14:0d", // ieri -> mantenuta
            "cal-4:2026-07-01:7d", // futura -> mantenuta
            "custom-legacy-key",   // formato senza data -> mantenuta senza crash
        )
        val pruned = ContentHelpers.pruneExpiredNotifiedExamKeys(keys, today = today, retentionDays = 30L)
        assertFalse("cal-1:2026-05-01:7d" in pruned)
        assertTrue("cal-2:2026-05-16:1d" in pruned)
        assertTrue("cal-3:2026-06-14:0d" in pruned)
        assertTrue("cal-4:2026-07-01:7d" in pruned)
        assertTrue("custom-legacy-key" in pruned)
        assertTrue(ContentHelpers.pruneExpiredNotifiedExamKeys(emptySet(), today).isEmpty())
    }

    @Test
    fun buildsValidRfc5545IcsForFutureSavedExamsWithValarm() {
        val today = LocalDate.of(2026, 6, 10)
        val entries = listOf(
            ExamCalendarEntryDto(
                id = "cal-ret-1",
                course = "Reti di Calcolatori",
                prof = "Prof. Romano",
                email = "romano@unina.it",
                channel = "FG1",
                note = "Scritto e orale",
                dates = listOf(
                    ExamDateDto(iso = "2026-06-05", display = "05/06/2026"), // passata -> esclusa
                    ExamDateDto(iso = "2026-06-22", display = "22/06/2026"), // futura -> inclusa
                    ExamDateDto(iso = "2026-07-10", display = "10/07/2026"), // futura -> inclusa
                ),
            ),
            ExamCalendarEntryDto(
                id = "cal-other-2",
                course = "Sistemi Operativi",
                prof = "Prof. Finzi",
                channel = "FG2",
                dates = listOf(ExamDateDto(iso = "2026-06-25", display = "25/06/2026")),
            ),
        )

        // Nessun esame salvato -> stringa vuota
        assertEquals("", ContentHelpers.buildSavedExamsIcs(entries, emptySet(), today))

        // Solo date passate -> stringa vuota
        assertEquals(
            "",
            ContentHelpers.buildSavedExamsIcs(entries, setOf("cal-ret-1"), today = LocalDate.of(2026, 8, 1)),
        )

        val ics = ContentHelpers.buildSavedExamsIcs(entries, setOf("cal-ret-1"), today = today)
        assertTrue(ics.contains("\r\n"))
        assertFalse(ics.replace("\r\n", "").contains("\n"))
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
        assertTrue(ics.contains("DTSTART;TZID=Europe/Rome:20260622T090000\r\n"))
        assertTrue(ics.contains("DTEND;TZID=Europe/Rome:20260622T120000\r\n"))
        assertTrue(ics.contains("DTSTART;TZID=Europe/Rome:20260710T090000\r\n"))
        assertFalse(ics.contains("20260605"))
        assertFalse(ics.contains("Sistemi Operativi"))
        assertTrue(ics.contains("UID:unina-exam-cal-ret-1-2026-06-22@unina-informatica\r\n"))
        assertTrue(ics.contains("SUMMARY:Esame: Reti di Calcolatori (FG1)\r\n"))
        assertTrue(ics.contains("BEGIN:VALARM\r\n"))
        assertTrue(ics.contains("TRIGGER:-P1D\r\n"))
        assertTrue(ics.contains("Segrepass"))
    }

    @Test
    fun convertsAndFormatsOneBasedFullTextPagesWithoutOffByOne() {
        assertEquals(0, ContentHelpers.fullTextPageToZeroBasedIndex(1))
        assertEquals(1, ContentHelpers.fullTextPageToZeroBasedIndex(2))
        assertEquals(11, ContentHelpers.fullTextPageToZeroBasedIndex(12))
        assertEquals(0, ContentHelpers.fullTextPageToZeroBasedIndex(0))
        assertEquals(0, ContentHelpers.fullTextPageToZeroBasedIndex(-5))

        assertEquals("pag. 1", ContentHelpers.formatFullTextPageLabel(1))
        assertEquals("pag. 2", ContentHelpers.formatFullTextPageLabel(2))
        assertEquals("pag. 1", ContentHelpers.formatFullTextPageLabel(0))
        assertEquals("pag. 1", ContentHelpers.formatFullTextPageLabel(-3))
    }

    @Test
    fun stripsNullAndControlCharsFromExtractedPdfSnippets() {
        val dirty = "CAPITOLO 2\u0000 TAUTOLOGIE\u0007 & FUNZIONI\u001F\nUna funzione\u0000"
        val clean = ContentHelpers.sanitizeExtractedText(dirty)
        assertFalse(clean.contains('\u0000'))
        assertFalse(clean.contains('\u0007'))
        assertFalse(clean.contains('\u001F'))
        assertTrue(clean.contains("FUNZIONI"))

        val snippet = ContentHelpers.extractSnippet(dirty, "funzioni")
        assertFalse(snippet.contains('\u0000'))
        assertTrue(snippet.contains("FUNZIONI"))
    }

    @Test
    fun buildsValidWebPortalShareUrlWithQueryBeforeHash() {
        val withCourse = CatalogFile(
            urlPath = "Primo%20Anno/Algebra/slides/cap2.pdf",
            name = "cap2.pdf",
            ext = ".pdf",
            size = 1024L,
            yearGroup = "Primo Anno",
            course = "Algebra",
            prof = "Prof.ssa Celentani",
            cat = "slides",
            subpath = "",
            dateIso = "2026-10-10",
            dateDisplay = "10/10/2026",
        )
        assertEquals(
            "https://carloj005.github.io/UNINA-INFORMATICA/?q=cap2.pdf&course=Algebra#catalogo",
            withCourse.webPortalShareUrl,
        )
        // Round-trip con parsePortalDeepLink
        assertEquals(
            PortalDeepLink.Archive(query = "cap2.pdf", course = "Algebra"),
            ContentHelpers.parsePortalDeepLink(withCourse.webPortalShareUrl),
        )

        val withSpaces = withCourse.copy(
            name = "Lezione 30 MAC.pdf",
            course = "Reti e Programmazione Distribuita",
        )
        assertEquals(
            "https://carloj005.github.io/UNINA-INFORMATICA/?q=Lezione+30+MAC.pdf&course=Reti+e+Programmazione+Distribuita#catalogo",
            withSpaces.webPortalShareUrl,
        )
        assertEquals(
            PortalDeepLink.Archive(query = "Lezione 30 MAC.pdf", course = "Reti e Programmazione Distribuita"),
            ContentHelpers.parsePortalDeepLink(withSpaces.webPortalShareUrl),
        )

        val withoutCourse = withCourse.copy(name = "guida.md", course = "")
        assertEquals(
            "https://carloj005.github.io/UNINA-INFORMATICA/?q=guida.md#catalogo",
            withoutCourse.webPortalShareUrl,
        )
    }

    @Test
    fun parsesPortalDeepLinksAcrossAllRoutesLegacyAndForeignHosts() {
        assertEquals(
            PortalDeepLink.Home,
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA/"),
        )
        assertEquals(
            PortalDeepLink.Home,
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA"),
        )
        assertEquals(
            PortalDeepLink.CalendarExams,
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA/#calendario"),
        )
        assertEquals(
            PortalDeepLink.CalendarExams,
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA/?cal_q=Algebra&cal_month=2027-01"),
        )
        assertEquals(
            PortalDeepLink.Courses(),
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA/#corsi"),
        )
        assertEquals(
            PortalDeepLink.Courses(course = "Sistemi Operativi"),
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA/?course=Sistemi+Operativi#corsi"),
        )
        assertEquals(
            PortalDeepLink.Maps,
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA/#mappe"),
        )
        assertEquals(
            PortalDeepLink.Archive(
                query = "cap2",
                course = "Algebra",
                cat = "slides",
                yearGroup = "Primo Anno",
                prof = "Prof.ssa Celentani",
                subpath = "italiano",
            ),
            ContentHelpers.parsePortalDeepLink(
                "https://carloj005.github.io/UNINA-INFORMATICA/?q=cap2&course=Algebra&cat=slides&year=Primo+Anno&prof=Prof.ssa+Celentani&sub=italiano#catalogo"
            ),
        )
        assertEquals(
            PortalDeepLink.Archive(query = "cap2.pdf"),
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA/#catalogo?q=cap2.pdf"),
        )
        assertEquals(
            PortalDeepLink.Archive(query = "bellman", course = "Reti"),
            ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA/?q=bellman&course=Reti"),
        )

        // Host estranei, percorsi diversi o URL malformati -> null
        assertNull(ContentHelpers.parsePortalDeepLink("https://github.com/Carloj005/UNINA-INFORMATICA"))
        assertNull(ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/UNINA-INFORMATICA-Android/"))
        assertNull(ContentHelpers.parsePortalDeepLink("https://carloj005.github.io/altro/"))
        assertNull(ContentHelpers.parsePortalDeepLink("javascript:alert(1)"))
        assertNull(ContentHelpers.parsePortalDeepLink(""))
    }

    @Test
    fun validatesOnlySafeHttpAndHttpsUrlsWithNonEmptyHost() {
        assertTrue(ContentHelpers.isSafeWebUrl("https://carloj005.github.io/UNINA-INFORMATICA/"))
        assertTrue(ContentHelpers.isSafeWebUrl("http://informatica.dieti.unina.it/index.php"))
        assertTrue(ContentHelpers.isSafeWebUrl("  https://www.docenti.unina.it/#!/search?query=Celentani  "))

        assertFalse(ContentHelpers.isSafeWebUrl(""))
        assertFalse(ContentHelpers.isSafeWebUrl("   "))
        assertFalse(ContentHelpers.isSafeWebUrl("javascript:alert(1)"))
        assertFalse(ContentHelpers.isSafeWebUrl("file:///etc/passwd"))
        assertFalse(ContentHelpers.isSafeWebUrl("content://com.android.providers/file"))
        assertFalse(ContentHelpers.isSafeWebUrl("intent://scan/#Intent;scheme=zxing;end"))
        assertFalse(ContentHelpers.isSafeWebUrl("data:text/html,<script>alert(1)</script>"))
        assertFalse(ContentHelpers.isSafeWebUrl("https:///solo-path"))
        assertFalse(ContentHelpers.isSafeWebUrl("https://"))
        assertFalse(ContentHelpers.isSafeWebUrl("https://example.com/\nInjected"))
    }

    @Test
    fun validatesBackupVersionAndSanitizesDirtyBackupSnapshot() {
        val futureErr = assertThrows(IllegalArgumentException::class.java) {
            ContentHelpers.validateAndSanitizeBackup(UserBackupSnapshot(formatVersion = 2))
        }
        assertTrue(futureErr.message.orEmpty().contains("v2"))

        val zeroErr = assertThrows(IllegalArgumentException::class.java) {
            ContentHelpers.validateAndSanitizeBackup(UserBackupSnapshot(formatVersion = 0))
        }
        assertTrue(zeroErr.message.orEmpty().contains("v0"))

        val dirty = UserBackupSnapshot(
            formatVersion = 1,
            profile = UserProfile(
                year = 9, // clamp -> 3
                channel = "fg3", // year > 1 -> fallback FG1
                pinnedCourses = setOf("  Algebra ", "", "   "),
                savedExamIds = setOf("cal-1", " "),
            ),
            exams = listOf(
                ExamRecordBackup("  Algebra  ", 6, 30, " 2026-01-15 "),
                ExamRecordBackup("algebra", 6, 28, "2026-01-16"), // duplicato normalizzato -> scartato
                ExamRecordBackup("   ", 6, 27), // nome vuoto -> scartato
                ExamRecordBackup("Fisica", 6, 17), // voto < 18 -> scartato
                ExamRecordBackup("Analisi", 6, 32), // voto > 31 -> scartato
                ExamRecordBackup("Geometria", 0, 28), // CFU < 1 -> scartato
                ExamRecordBackup("Reti", 31, 28), // CFU > 30 -> scartato
                ExamRecordBackup("Sistemi Operativi", 9, 31, "2026-06-20"), // 30L valido
            ),
            completedChecklistPaths = listOf(" a/b.pdf ", "", "a/b.pdf"),
            favoritePaths = listOf(" ", "x/y.pdf", " x/y.pdf "),
            readingProgress = listOf(
                ReadingProgressBackup("", "vuoto.pdf", "Algebra", 1, 8, 100L),
                ReadingProgressBackup(" a/cap2.pdf ", " cap2.pdf ", " Algebra ", -3, -1, -5L),
            ),
            studySessions = listOf(
                StudySessionBackup(" ", 25, 100L),
                StudySessionBackup("Algebra", 0, 100L),
                StudySessionBackup("Algebra", 601, 100L),
                StudySessionBackup(" Algebra ", 45, 500L),
            ),
            flashcardProgress = listOf(
                FlashcardProgressBackup("", "Algebra", true, 100L),
                FlashcardProgressBackup("card#1", " ", true, 100L),
                FlashcardProgressBackup(" card#1 ", " Algebra ", true, 200L),
                FlashcardProgressBackup("card#1", "Algebra", false, 300L),
            ),
        )

        val clean = ContentHelpers.validateAndSanitizeBackup(dirty)
        assertEquals(3, clean.profile.year)
        assertEquals("FG1", clean.profile.channel)
        assertEquals(setOf("Algebra"), clean.profile.pinnedCourses)
        assertEquals(setOf("cal-1"), clean.profile.savedExamIds)

        assertEquals(2, clean.exams.size)
        assertEquals("Algebra", clean.exams[0].courseName)
        assertEquals("2026-01-15", clean.exams[0].dateIso)
        assertEquals("Sistemi Operativi", clean.exams[1].courseName)
        assertEquals(31, clean.exams[1].grade)

        assertEquals(listOf("a/b.pdf"), clean.completedChecklistPaths)
        assertEquals(listOf("x/y.pdf"), clean.favoritePaths)

        assertEquals(1, clean.readingProgress.size)
        assertEquals("a/cap2.pdf", clean.readingProgress[0].urlPath)
        assertEquals(0, clean.readingProgress[0].lastPage)
        assertEquals(0, clean.readingProgress[0].totalPages)
        assertEquals(0L, clean.readingProgress[0].updatedAt)

        assertEquals(1, clean.studySessions.size)
        assertEquals("Algebra", clean.studySessions[0].courseName)
        assertEquals(45, clean.studySessions[0].durationMinutes)

        assertEquals(1, clean.flashcardProgress.size)
        assertEquals("card#1", clean.flashcardProgress[0].cardId)

        // Verifica anche FG3 permesso al 1° anno
        val firstYearFg3 = ContentHelpers.validateAndSanitizeBackup(
            UserBackupSnapshot(profile = UserProfile(year = 1, channel = "fg3"))
        )
        assertEquals("FG3", firstYearFg3.profile.channel)
    }

    @Test
    fun buildsCourseShareTextWithTeamsAndDeepLinkRoundTrip() {
        val course = CourseDto(
            name = "Reti e Programmazione Distribuita",
            yearGroup = "Terzo Anno",
            semester = "1°",
            cfu = "9",
            profs = listOf(
                ProfDto(folder = "Prof-AlbertoFinzi", display = "Prof. Alberto Finzi", teamsCode = "abc1234"),
                ProfDto(folder = "Prof-Altro", display = "Prof. Altro", teamsCode = ""),
            ),
        )
        val text = ContentHelpers.buildCourseShareText(course)
        assertTrue(text.contains("Reti e Programmazione Distribuita (9 CFU · Terzo Anno · 1° semestre)"))
        assertTrue(text.contains("Codici Teams:"))
        assertTrue(text.contains("Alberto Finzi: abc1234"))
        assertFalse(text.contains("Prof. Altro"))

        val url = Regex("""https://\S+""").find(text)?.value
        assertNotNull(url)
        assertEquals(
            "https://carloj005.github.io/UNINA-INFORMATICA/?course=Reti+e+Programmazione+Distribuita#corsi",
            url,
        )
        assertEquals(
            PortalDeepLink.Courses(course = "Reti e Programmazione Distribuita"),
            ContentHelpers.parsePortalDeepLink(url!!),
        )

        val noTeamsCourse = CourseDto(name = "Algebra", cfu = "6", yearGroup = "Primo Anno", semester = "2°")
        val noTeamsText = ContentHelpers.buildCourseShareText(noTeamsCourse)
        assertFalse(noTeamsText.contains("Codici Teams:"))
        assertTrue(noTeamsText.contains("https://carloj005.github.io/UNINA-INFORMATICA/?course=Algebra#corsi"))
    }

    @Test
    fun formatsExamReminderNotificationBodyWithoutEmptyParensOrDanglingBullets() {
        assertEquals(
            "Domani (07/01/2027) • Maria Rosaria Celentani (FG1). Verifica la prenotazione su Segrepass!",
            ContentHelpers.buildExamReminderNotificationBody("Domani (07/01/2027)", "Maria Rosaria Celentani", "FG1"),
        )
        assertEquals(
            "Domani (07/01/2027) • Maria Rosaria Celentani. Verifica la prenotazione su Segrepass!",
            ContentHelpers.buildExamReminderNotificationBody("Domani (07/01/2027)", "Maria Rosaria Celentani", "   "),
        )
        assertEquals(
            "Tra 7 giorni (18/01/2027) • FG2. Verifica la prenotazione su Segrepass!",
            ContentHelpers.buildExamReminderNotificationBody("Tra 7 giorni (18/01/2027)", "  ", "FG2"),
        )
        assertEquals(
            "OGGI (18/01/2027). Verifica la prenotazione su Segrepass!",
            ContentHelpers.buildExamReminderNotificationBody("OGGI (18/01/2027)", "", "   "),
        )
    }

    @Test
    fun validatesTrustedApkReleaseUrlsAndSanitizesUpdateFileNames() {
        assertTrue(
            ContentHelpers.isTrustedApkReleaseUrl(
                "https://github.com/Carloj005/UNINA-INFORMATICA-Android/releases/download/v1.2.7-beta/UNINA-INFORMATICA-v1.2.7-beta.apk"
            )
        )
        assertTrue(
            ContentHelpers.isTrustedApkReleaseUrl(
                "https://objects.githubusercontent.com/github-production-release-asset-123/app.apk"
            )
        )
        assertTrue(
            ContentHelpers.isTrustedApkReleaseUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset-123/app.apk"
            )
        )

        // Rifiuta HTTP, altri repo, host arbitrari, userinfo `@`, traversal `..`, newline
        assertFalse(
            ContentHelpers.isTrustedApkReleaseUrl(
                "http://github.com/Carloj005/UNINA-INFORMATICA-Android/releases/download/v1.2.7-beta/app.apk"
            )
        )
        assertFalse(
            ContentHelpers.isTrustedApkReleaseUrl(
                "https://github.com/attacker/UNINA-INFORMATICA-Android/releases/download/v1.2.7-beta/app.apk"
            )
        )
        assertFalse(
            ContentHelpers.isTrustedApkReleaseUrl(
                "https://evil.example.com/Carloj005/UNINA-INFORMATICA-Android/releases/download/v1/app.apk"
            )
        )
        assertFalse(
            ContentHelpers.isTrustedApkReleaseUrl(
                "https://github.com@evil.example.com/Carloj005/UNINA-INFORMATICA-Android/releases/download/v1/app.apk"
            )
        )
        assertFalse(
            ContentHelpers.isTrustedApkReleaseUrl(
                "https://user:pass@github.com/Carloj005/UNINA-INFORMATICA-Android/releases/download/v1/app.apk"
            )
        )
        assertFalse(
            ContentHelpers.isTrustedApkReleaseUrl(
                "https://github.com/Carloj005/UNINA-INFORMATICA-Android/releases/../../other/repo.apk"
            )
        )
        assertFalse(ContentHelpers.isTrustedApkReleaseUrl(""))

        // Sanitizzazione filename APK
        assertEquals("unina-v1.2.7-beta.apk", ContentHelpers.safeUpdateApkFileName("v1.2.7-beta"))
        assertEquals("unina-update.apk", ContentHelpers.safeUpdateApkFileName("   "))
        assertEquals("unina-update.apk", ContentHelpers.safeUpdateApkFileName("../.."))
        val traversed = ContentHelpers.safeUpdateApkFileName("../../evil/\\shell;v2")
        assertFalse(traversed.contains(".."))
        assertFalse(traversed.contains("/"))
        assertFalse(traversed.contains("\\"))
        assertTrue(traversed.startsWith("unina-"))
        assertTrue(traversed.endsWith(".apk"))
    }

    @Test
    fun readsBoundedTextWithoutOverReadingAndPreservesUtf8Boundaries() {
        // Stream vuoto
        val empty = ContentHelpers.readBoundedText(ByteArrayInputStream(ByteArray(0)), 64)
        assertEquals("", empty.text)
        assertFalse(empty.truncated)

        // Sotto limite
        val under = ContentHelpers.readBoundedText(ByteArrayInputStream("ciao".toByteArray()), 64)
        assertEquals("ciao", under.text)
        assertFalse(under.truncated)

        // Limite esatto
        val exact = ContentHelpers.readBoundedText(ByteArrayInputStream("12345".toByteArray()), 5)
        assertEquals("12345", exact.text)
        assertFalse(exact.truncated)

        // Troncamento che NON legge oltre maxBytes + 1 su stream enorme
        var bytesReadCount = 0
        val hugePayload = ByteArray(100_000) { 'A'.code.toByte() }
        val countingStream = object : FilterInputStream(ByteArrayInputStream(hugePayload)) {
            override fun read(): Int {
                val r = super.read()
                if (r >= 0) bytesReadCount++
                return r
            }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val n = super.read(b, off, len)
                if (n > 0) bytesReadCount += n
                return n
            }
        }
        val capped = ContentHelpers.readBoundedText(countingStream, 256)
        assertTrue(capped.truncated)
        assertEquals(256, capped.text.length)
        assertTrue("Expected bytesReadCount <= 257, got $bytesReadCount", bytesReadCount <= 257)

        // Confini UTF-8 multi-byte: 2-byte (`è`), 3-byte (`€`), 4-byte (`🎓`)
        val twoByte = "aèb".toByteArray(Charsets.UTF_8) // [a, C3, A8, b]
        val cut2 = ContentHelpers.readBoundedText(ByteArrayInputStream(twoByte), 2)
        assertTrue(cut2.truncated)
        assertEquals("a", cut2.text)
        assertFalse(cut2.text.contains('\uFFFD'))

        val threeByte = "a€b".toByteArray(Charsets.UTF_8) // [a, E2, 82, AC, b]
        val cut3 = ContentHelpers.readBoundedText(ByteArrayInputStream(threeByte), 3)
        assertTrue(cut3.truncated)
        assertEquals("a", cut3.text)
        assertFalse(cut3.text.contains('\uFFFD'))

        val fourByte = "a🎓b".toByteArray(Charsets.UTF_8) // [a, F0, 9F, 8E, 93, b]
        val cut4 = ContentHelpers.readBoundedText(ByteArrayInputStream(fourByte), 4)
        assertTrue(cut4.truncated)
        assertEquals("a", cut4.text)
        assertFalse(cut4.text.contains('\uFFFD'))

        val fit4 = ContentHelpers.readBoundedText(ByteArrayInputStream(fourByte), 5)
        assertTrue(fit4.truncated)
        assertEquals("a🎓", fit4.text)
        assertFalse(fit4.text.contains('\uFFFD'))
    }

    @Test
    fun rejectsCorruptedZipAndReadsBoundedZipEntrySafely() {
        val tempDir = Files.createTempDirectory("unina_zip_r21").toFile()
        try {
            val corrupt = File(tempDir, "corrupt.zip").apply {
                writeText("NOT_A_VALID_ZIP_HEADER_1234567890")
            }
            assertThrows(IllegalArgumentException::class.java) {
                ContentHelpers.listZipEntries(corrupt)
            }
            assertThrows(IllegalArgumentException::class.java) {
                ContentHelpers.readZipEntryTextBounded(corrupt, "missing.txt")
            }

            val validZip = File(tempDir, "valid.zip")
            ZipOutputStream(validZip.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("notes/long.txt"))
                zos.write("X".repeat(500).toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            val bounded = ContentHelpers.readZipEntryTextBounded(validZip, "notes/long.txt", maxBytes = 100)
            assertTrue(bounded.truncated)
            assertEquals(100, bounded.text.length)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun mapsWeekendToMondayForDefaultScheduleDay() {
        assertEquals(1, ContentHelpers.defaultScheduleDay(1))
        assertEquals(2, ContentHelpers.defaultScheduleDay(2))
        assertEquals(3, ContentHelpers.defaultScheduleDay(3))
        assertEquals(4, ContentHelpers.defaultScheduleDay(4))
        assertEquals(5, ContentHelpers.defaultScheduleDay(5))
        assertEquals(1, ContentHelpers.defaultScheduleDay(6)) // Sabato -> Lunedì
        assertEquals(1, ContentHelpers.defaultScheduleDay(7)) // Domenica -> Lunedì
    }

    @Test
    fun formatsCampusPlaceLocationWithoutDanglingCommas() {
        assertEquals(
            "Edificio 5, piano terra",
            ContentHelpers.formatPlaceLocation("  Edificio 5 ", " Piano Terra "),
        )
        assertEquals(
            "Centri Comuni",
            ContentHelpers.formatPlaceLocation("Centri Comuni", "   "),
        )
        assertEquals(
            "primo piano",
            ContentHelpers.formatPlaceLocation("  ", "Primo Piano"),
        )
        assertEquals(
            "",
            ContentHelpers.formatPlaceLocation("", "   "),
        )
    }

    @Test
    fun filtersCourseToolsByNameAndSafeHttpsUrlIgnoringDesktopExtras() {
        val raw = """
            {
              "schemaVersion": 1,
              "tools": [
                {
                  "id": "bdd-esame-30l-suite",
                  "course": "Basi di Dati",
                  "title": "BDD Esame 30L Suite",
                  "subtitle": "Compilatori offline AR e SQLite WASM",
                  "badge": "Web App + Desktop",
                  "webUrl": "https://carloj005.github.io/UNINA-INFORMATICA-BDD-Suite/",
                  "desktopReleasesUrl": "https://github.com/Carloj005/UNINA-INFORMATICA-BDD-Suite/releases",
                  "repoUrl": "https://github.com/Carloj005/UNINA-INFORMATICA-BDD-Suite",
                  "offlineReady": true
                },
                {
                  "id": "unsafe-js",
                  "course": "Basi di Dati",
                  "title": "Bad Link",
                  "webUrl": "javascript:alert(1)"
                },
                {
                  "id": "unsafe-http",
                  "course": "Basi di Dati",
                  "title": "Plain HTTP",
                  "webUrl": "http://example.com/tool"
                },
                {
                  "id": "other-course",
                  "course": "Reti e Programmazione Distribuita",
                  "title": "Reti Lab",
                  "webUrl": "https://example.com/reti"
                }
              ]
            }
        """.trimIndent()

        val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
        val payload = json.decodeFromString<ToolsPayload>(raw)
        val bddTools = ContentHelpers.toolsForCourse(payload, "basi di dati")
        assertEquals(1, bddTools.size)
        assertEquals("bdd-esame-30l-suite", bddTools.first().id)
        assertEquals("https://carloj005.github.io/UNINA-INFORMATICA-BDD-Suite/", bddTools.first().webUrl)

        assertTrue(ContentHelpers.toolsForCourse(payload, "Algoritmi").isEmpty())
        assertTrue(ContentHelpers.toolsForCourse(ToolsPayload(tools = listOf(StudyToolDto(course = "Basi di Dati", webUrl = ""))), "Basi di Dati").isEmpty())
    }
}
