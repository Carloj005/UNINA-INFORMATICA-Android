package it.unina.informatica.app.data.repository

import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.OralFlashcard
import it.unina.informatica.app.data.model.ZipEntryPreview
import java.io.File
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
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
            .filter { it.length >= 2 }
            .take(8)
        if (tokens.isEmpty()) return ""
        return tokens.joinToString(" ") { "$it*" }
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
     * Trasforma i file Markdown di `esami/orale/` (es. `Domande Orale Riccio.md`, `Domande...md`)
     * in flashcard Q&A interattive supportando sia intestazioni `### 1. ...` sia elenchi numerati `1. **Domanda**`.
     */
    fun parseOralMarkdownFlashcards(markdown: String, sourceFileName: String): List<OralFlashcard> {
        val cards = mutableListOf<OralFlashcard>()
        val headingRegex = Regex("""(?m)^#{2,4}\s+(?:(\d+)[.)\-:\s]+)?(.+)$""")
        val matches = headingRegex.findAll(markdown).toList()

        if (matches.size >= 3) {
            for (i in matches.indices) {
                val m = matches[i]
                val rawTitle = m.groupValues[2].trim().removePrefix("**").removeSuffix("**").trim()
                val titleLow = rawTitle.lowercase(Locale.ITALIAN)
                if (titleLow.contains("indice") || titleLow.contains("domande più quotate") ||
                    titleLow.contains("come usare") || titleLow.contains("premessa")
                ) {
                    continue
                }
                val start = m.range.last + 1
                val end = if (i + 1 < matches.size) matches[i + 1].range.first else markdown.length
                val answer = markdown.substring(start, end).trim()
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
        }

        if (cards.isEmpty()) {
            // Fallback: blocchi numerati `1. **Domanda**\nRisposta...`
            val itemRegex = Regex("""(?m)^(\d+)\.\s+\*\*(.+?)\*\*\s*$""")
            val itemMatches = itemRegex.findAll(markdown).toList()
            for (i in itemMatches.indices) {
                val m = itemMatches[i]
                val start = m.range.last + 1
                val end = if (i + 1 < itemMatches.size) itemMatches[i + 1].range.first else markdown.length
                val answer = markdown.substring(start, end).trim()
                if (answer.isBlank()) continue
                val num = m.groupValues[1].toIntOrNull() ?: (i + 1)
                cards += OralFlashcard(
                    id = "${sourceFileName}#${num}",
                    number = num,
                    question = m.groupValues[2].trim(),
                    answer = answer,
                    sourceFile = sourceFileName,
                )
            }
        }
        return cards
    }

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
