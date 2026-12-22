package it.unina.informatica.app.data.repository

import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.ExamCalendarEntryDto
import it.unina.informatica.app.data.model.OralFlashcard
import it.unina.informatica.app.data.model.ZipEntryPreview
import java.io.File
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.zip.ZipInputStream

object ContentHelpers {

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.ITALIAN, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.ITALIAN, "%.1f MB", mb)
        return String.format(Locale.ITALIAN, "%.2f GB", mb / 1024.0)
    }

    fun normalizeForSearch(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(Locale.ITALIAN), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""[^a-z0-9]+"""), " ")
            .trim()
    }

    fun buildFtsQuery(userInput: String): String {
        val tokens = normalizeForSearch(userInput)
            .split(' ')
            .filter { it.isNotEmpty() }
            .take(8)
        if (tokens.isEmpty()) return ""
        return tokens.joinToString(" ") { "$it*" }
    }

    /**
     * Verifica se un appello DIETI appartiene al canale selezionato dallo studente.
     * Canali vuoti, "A-Z", "FG A-Z", "Tutti" o "Unico" valgono per tutti i canali.
     */
    fun matchesChannel(entryChannel: String, userChannel: String): Boolean {
        val target = userChannel.trim()
        if (target.isBlank() || target.equals("ALL", ignoreCase = true) || target.equals("Tutti", ignoreCase = true)) {
            return true
        }
        val ch = entryChannel.trim()
        if (ch.isBlank()) return true
        if (ch.contains("A-Z", ignoreCase = true) ||
            ch.equals("Tutti", ignoreCase = true) ||
            ch.equals("Unico", ignoreCase = true)
        ) {
            return true
        }
        return ch.contains(target, ignoreCase = true)
    }

    /**
     * Scarta righe-nota spezzate dal PDF DIETI (es. "Mutua docenti e date da Algebra",
     * "nuovo regolamento (vedi date in", "tabella precedente)") che non rappresentano un docente reale.
     */
    fun isRealExamEntry(entry: ExamCalendarEntryDto): Boolean {
        val profLow = entry.prof.trim().lowercase(Locale.ITALIAN)
        if (profLow.isBlank()) return entry.dates.isNotEmpty()
        val noteMarkers = listOf(
            "mutua ",
            "tabella precedente",
            "vedi date",
            "vedi calendario",
            "nuovo regolamento",
            "vecchio regolamento",
            "tabella ii anno",
            "tabella iii anno",
        )
        return noteMarkers.none { profLow.contains(it) }
    }

    /**
     * Formatta un timestamp ISO-8601 UTC (es. `2026-12-22T09:00:46Z`) in data/ora locale italiana (`22/12/2026 10:00`).
     */
    fun formatIsoTimestampLocal(iso: String): String {
        if (iso.isBlank()) return "—"
        return runCatching {
            val instant = Instant.parse(iso.trim())
            val local = instant.atZone(ZoneId.systemDefault())
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ITALIAN).format(local)
        }.getOrElse { iso }
    }

    /**
     * Trova la slide corrispondente EN <-> IT (es. `slides/Lezione 20...pdf` <-> `slides/italiano/Lezione 20...pdf`).
     */
    fun findLanguageCounterpart(current: CatalogFile, courseFiles: List<CatalogFile>): CatalogFile? {
        if (!current.isPdf) return null
        val lessonKey = extractLessonKey(current.name) ?: return null
        val isCurrentItalian = current.subpath.equals("italiano", ignoreCase = true) ||
            current.urlPath.contains("/italiano/", ignoreCase = true)
        val isCurrentLegacy = current.name.contains("(2024-2025)")

        return courseFiles.firstOrNull { candidate ->
            if (candidate.urlPath == current.urlPath || !candidate.isPdf) return@firstOrNull false
            if (candidate.prof != current.prof || candidate.cat != current.cat) return@firstOrNull false
            val candItalian = candidate.subpath.equals("italiano", ignoreCase = true) ||
                candidate.urlPath.contains("/italiano/", ignoreCase = true)
            if (candItalian == isCurrentItalian) return@firstOrNull false
            val candLegacy = candidate.name.contains("(2024-2025)")
            if (candLegacy != isCurrentLegacy) return@firstOrNull false
            extractLessonKey(candidate.name) == lessonKey
        }
    }

    internal fun extractLessonKey(fileName: String): String? {
        val m = Regex("""Lezion[ei]\s+(\d+(?:-\d+)?)""", RegexOption.IGNORE_CASE).find(fileName)
        return m?.groupValues?.get(1)?.trimStart('0')?.ifEmpty { "0" }
    }

    /**
     * Trasforma i file Markdown di `esami/orale/` in flashcard Q&A interattive supportando tutti i formati
     * reali del repository UNINA-INFORMATICA:
     * 1. `**1. Domanda...**` (usato da Programmazione 1 Riccio, Sistemi Operativi Finzi, Economia Piccirillo)
     * 2. `1. **Domanda...**`
     * 3. Intestazioni `### 1. Domanda...` o `### Sessione X` (es. Architettura Rossi)
     */
    fun parseOralMarkdownFlashcards(markdown: String, sourceFileName: String): List<OralFlashcard> {
        val normalized = markdown.replace("\r\n", "\n")

        // 1. Formato principale nel repo: `**1. Domanda...**`
        val boldNumberedRegex = Regex("""(?m)^\*\*(\d+)[.)\-:\s]+(.+?)\*\*\s*$""")
        val boldMatches = boldNumberedRegex.findAll(normalized).toList()
        if (boldMatches.size >= 2) {
            val sectionHeaderRegex = Regex("""(?m)^#{1,3}\s+.*$""")
            val cards = mutableListOf<OralFlashcard>()
            for (i in boldMatches.indices) {
                val m = boldMatches[i]
                val num = m.groupValues[1].toIntOrNull() ?: (i + 1)
                val question = cleanInlineMarkdown(m.groupValues[2])
                val start = m.range.last + 1
                val rawEnd = if (i + 1 < boldMatches.size) boldMatches[i + 1].range.first else normalized.length
                val rawSlice = normalized.substring(start, rawEnd)
                // Taglia eventuale intestazione `## Sezione N` successiva che precede la domanda successiva
                val nextHeading = sectionHeaderRegex.find(rawSlice)
                val answerSlice = if (nextHeading != null && nextHeading.range.first > 10) {
                    rawSlice.substring(0, nextHeading.range.first)
                } else {
                    rawSlice
                }
                val answer = cleanBlockMarkdown(answerSlice)
                if (answer.length < 10) continue
                cards += OralFlashcard(
                    id = "${sourceFileName}#${num}",
                    number = num,
                    question = question,
                    answer = answer,
                    sourceFile = sourceFileName,
                )
            }
            if (cards.isNotEmpty()) return cards
        }

        // 2. Formato elenco numerato: `1. **Domanda**`
        val itemRegex = Regex("""(?m)^(\d+)\.\s+\*\*(.+?)\*\*\s*$""")
        val itemMatches = itemRegex.findAll(normalized).toList()
        if (itemMatches.size >= 2) {
            val cards = mutableListOf<OralFlashcard>()
            for (i in itemMatches.indices) {
                val m = itemMatches[i]
                val start = m.range.last + 1
                val end = if (i + 1 < itemMatches.size) itemMatches[i + 1].range.first else normalized.length
                val answer = cleanBlockMarkdown(normalized.substring(start, end))
                if (answer.isBlank()) continue
                val num = m.groupValues[1].toIntOrNull() ?: (i + 1)
                cards += OralFlashcard(
                    id = "${sourceFileName}#${num}",
                    number = num,
                    question = cleanInlineMarkdown(m.groupValues[2]),
                    answer = answer,
                    sourceFile = sourceFileName,
                )
            }
            if (cards.isNotEmpty()) return cards
        }

        // 3. Formato intestazioni `### 1. ...` / `### Sessione ...` (escludendo prefazioni/indici/meta)
        val headingRegex = Regex("""(?m)^#{2,4}\s+(?:(\d+)[.)\-:\s]+)?(.+)$""")
        val headingMatches = headingRegex.findAll(normalized).toList()
        if (headingMatches.size >= 3) {
            val skipKeywords = listOf(
                "indice", "domande più quotate", "come usare", "premessa",
                "informazioni generali", "resoconti ed esperienze", "disclaimer", "introduzione"
            )
            val cards = mutableListOf<OralFlashcard>()
            for (i in headingMatches.indices) {
                val m = headingMatches[i]
                val rawTitle = cleanInlineMarkdown(m.groupValues[2])
                val titleLow = rawTitle.lowercase(Locale.ITALIAN)
                if (skipKeywords.any { titleLow.contains(it) }) continue
                val start = m.range.last + 1
                val end = if (i + 1 < headingMatches.size) headingMatches[i + 1].range.first else normalized.length
                val answer = cleanBlockMarkdown(normalized.substring(start, end))
                if (answer.length < 15) continue
                val num = m.groupValues[1].toIntOrNull() ?: (cards.size + 1)
                cards += OralFlashcard(
                    id = "${sourceFileName}#${num}",
                    number = num,
                    question = rawTitle,
                    answer = answer,
                    sourceFile = sourceFileName,
                )
            }
            if (cards.isNotEmpty()) return cards
        }

        return emptyList()
    }

    internal fun cleanInlineMarkdown(text: String): String = text
        .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
        .replace(Regex("""\*(.+?)\*"""), "$1")
        .replace(Regex("""`([^`]+)`"""), "$1")
        .trim()

    internal fun cleanBlockMarkdown(text: String): String = text
        .lines()
        .map { line ->
            val trimmed = line.trim()
            when {
                trimmed == "---" || trimmed == "***" -> ""
                trimmed.startsWith("* ") || trimmed.startsWith("- ") -> "• " + cleanInlineMarkdown(trimmed.substring(2))
                trimmed.startsWith("> ") -> cleanInlineMarkdown(trimmed.substring(2))
                else -> cleanInlineMarkdown(trimmed)
            }
        }
        .joinToString("\n")
        .replace(Regex("""\n{3,}"""), "\n\n")
        .trim()

    fun listZipEntries(zipFile: File): List<ZipEntryPreview> {
        val out = mutableListOf<ZipEntryPreview>()
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.name.startsWith("__MACOSX/") && !entry.name.endsWith(".DS_Store")) {
                    out += ZipEntryPreview(
                        path = entry.name.trimEnd('/'),
                        size = entry.size.coerceAtLeast(0L),
                        isDirectory = entry.isDirectory,
                    )
                }
                zis.closeEntry()
            }
        }
        return out.sortedWith(compareBy<ZipEntryPreview> { !it.isDirectory }.thenBy { it.path.lowercase() })
    }

    fun readZipEntryText(zipFile: File, targetPath: String, maxBytes: Int = 256 * 1024): String {
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (entry.name.trimEnd('/') == targetPath.trimEnd('/')) {
                    val bytes = zis.readBytes()
                    val sliced = if (bytes.size > maxBytes) bytes.copyOf(maxBytes) else bytes
                    return String(sliced, Charsets.UTF_8)
                }
                zis.closeEntry()
            }
        }
        return "File non trovato nell'archivio ZIP."
    }

    fun hasNewerRelease(release: AppReleasePayload, currentVersionCode: Int): Boolean {
        if (release.apkUrl.isBlank() || release.versionCode <= 0) return false
        return release.versionCode > currentVersionCode
    }

    fun daysUntilIsoDate(isoDate: String, today: LocalDate = LocalDate.now()): Long? {
        return runCatching {
            val target = LocalDate.parse(isoDate)
            ChronoUnit.DAYS.between(today, target)
        }.getOrNull()
    }

    fun dayOfWeekItalian(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Lunedì"
        2 -> "Martedì"
        3 -> "Mercoledì"
        4 -> "Giovedì"
        5 -> "Venerdì"
        6 -> "Sabato"
        7 -> "Domenica"
        else -> ""
    }

    fun todayDayNumber(today: LocalDate = LocalDate.now()): Int = when (today.dayOfWeek) {
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 5
        DayOfWeek.SATURDAY -> 6
        DayOfWeek.SUNDAY -> 7
    }

    fun extractSnippet(body: String, query: String, radius: Int = 90): String {
        val clean = body.replace(Regex("""\s+"""), " ").trim()
        val firstToken = normalizeForSearch(query).split(' ').firstOrNull { it.length >= 2 }.orEmpty()
        if (firstToken.isBlank()) return clean.take(160)
        val idx = clean.lowercase(Locale.ITALIAN).indexOf(firstToken)
        if (idx < 0) return clean.take(160)
        val start = (idx - radius).coerceAtLeast(0)
        val end = (idx + firstToken.length + radius).coerceAtMost(clean.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < clean.length) "…" else ""
        return prefix + clean.substring(start, end) + suffix
    }
}
