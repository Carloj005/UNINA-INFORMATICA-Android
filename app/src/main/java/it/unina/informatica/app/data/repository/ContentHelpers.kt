package it.unina.informatica.app.data.repository

import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.ExamCalendarEntryDto
import it.unina.informatica.app.data.model.ExamDateDto
import it.unina.informatica.app.data.model.OralFlashcard
import it.unina.informatica.app.data.model.RecentUpdateDto
import it.unina.informatica.app.data.model.ScheduleEntryDto
import it.unina.informatica.app.data.model.StudyToolDto
import it.unina.informatica.app.data.model.ToolsPayload
import it.unina.informatica.app.data.model.UserBackupSnapshot
import it.unina.informatica.app.data.model.ZipEntryPreview
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

enum class GitCloneOs(val label: String) {
    BASH("Linux / macOS"),
    POWERSHELL("PowerShell"),
    CMD("Windows CMD"),
}

enum class ExamRegolamentoFilter(val id: String, val label: String) {
    ATTUALI("attuali", "Attuali (Nuovo + Scelta)"),
    NUOVO("nuovo", "Nuovo Regolamento"),
    SCELTA("scelta", "Esami a Scelta"),
    VECCHIO("vecchio", "Vecchio Regolamento"),
    TUTTI("tutti", "Tutti"),
}

sealed interface RecentUpdateTarget {
    data class SingleFile(val file: CatalogFile) : RecentUpdateTarget
    data class FolderFilter(val course: String, val cat: String, val subpath: String) : RecentUpdateTarget
    data class CourseFallback(val course: String) : RecentUpdateTarget
}

sealed interface PortalDeepLink {
    data object Home : PortalDeepLink
    data class Archive(
        val query: String = "",
        val course: String = "",
        val cat: String = "",
        val yearGroup: String = "",
        val prof: String = "",
        val subpath: String = "",
    ) : PortalDeepLink
    data class Courses(val course: String = "") : PortalDeepLink
    data object CalendarExams : PortalDeepLink
    data object Maps : PortalDeepLink
}

data class BoundedTextResult(
    val text: String,
    val truncated: Boolean,
)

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
        if (profLow.isBlank()) return entry.dates.isNotEmpty() || entry.note.isNotBlank()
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
        var zipFileError: Throwable? = null
        // Usa ZipFile (legge la Central Directory con dimensioni reali anche per ZIP con data descriptor)
        val usedZipFile = runCatching {
            ZipFile(zipFile).use { zf ->
                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (!entry.name.startsWith("__MACOSX/") && !entry.name.endsWith(".DS_Store")) {
                        out += ZipEntryPreview(
                            path = entry.name.trimEnd('/'),
                            size = entry.size.coerceAtLeast(0L),
                            isDirectory = entry.isDirectory,
                        )
                    }
                }
            }
            true
        }.onFailure { zipFileError = it }.getOrDefault(false)

        if (!usedZipFile) {
            out.clear()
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
            if (out.isEmpty() && zipFileError != null) {
                throw IllegalArgumentException("Archivio ZIP corrotto o non valido.", zipFileError)
            }
        }
        return out.sortedWith(compareBy<ZipEntryPreview> { !it.isDirectory }.thenBy { it.path.lowercase() })
    }

    /**
     * Legge uno stream testuale UTF-8 a blocchi fino a `maxBytes + 1` byte (senza caricare mai tutto lo stream
     * in memoria). In caso di troncamento taglia eventuali byte UTF-8 multi-byte incompleti sul confine.
     */
    fun readBoundedText(input: InputStream, maxBytes: Int): BoundedTextResult {
        require(maxBytes >= 0) { "maxBytes deve essere >= 0" }
        if (maxBytes == 0) {
            val hasMore = input.read() != -1
            return BoundedTextResult(text = "", truncated = hasMore)
        }
        val cap = maxBytes + 1
        val out = ByteArrayOutputStream(minOf(cap, 16 * 1024))
        val buf = ByteArray(minOf(8192, cap))
        var total = 0
        while (total < cap) {
            val toRead = minOf(buf.size, cap - total)
            val n = input.read(buf, 0, toRead)
            if (n <= 0) break
            out.write(buf, 0, n)
            total += n
        }
        val all = out.toByteArray()
        val truncated = all.size > maxBytes
        val rawLen = if (truncated) maxBytes else all.size
        val safeLen = if (truncated) trimIncompleteTrailingUtf8(all, rawLen) else rawLen
        return BoundedTextResult(
            text = String(all, 0, safeLen, Charsets.UTF_8),
            truncated = truncated,
        )
    }

    internal fun trimIncompleteTrailingUtf8(bytes: ByteArray, length: Int): Int {
        if (length <= 0) return 0
        var i = length - 1
        var continuations = 0
        while (i >= 0 && continuations < 3 && (bytes[i].toInt() and 0xC0) == 0x80) {
            i--
            continuations++
        }
        if (i < 0) return length
        val lead = bytes[i].toInt() and 0xFF
        val expectedLen = when {
            (lead and 0x80) == 0 -> 1
            (lead and 0xE0) == 0xC0 -> 2
            (lead and 0xF0) == 0xE0 -> 3
            (lead and 0xF8) == 0xF0 -> 4
            else -> return length
        }
        val actualLen = length - i
        return if (actualLen < expectedLen) i else length
    }

    fun readZipEntryTextBounded(
        zipFile: File,
        targetPath: String,
        maxBytes: Int = 256 * 1024,
    ): BoundedTextResult {
        val cleanTarget = targetPath.trimEnd('/')
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (entry.name.trimEnd('/') == cleanTarget) {
                    return readBoundedText(zis, maxBytes)
                }
                zis.closeEntry()
            }
        }
        throw IllegalArgumentException("File non trovato nell'archivio ZIP.")
    }

    fun readZipEntryText(zipFile: File, targetPath: String, maxBytes: Int = 256 * 1024): String =
        runCatching { readZipEntryTextBounded(zipFile, targetPath, maxBytes).text }
            .getOrElse { "File non trovato nell'archivio ZIP." }

    /**
     * Restituisce il MIME type appropriato per l'estensione di un file locale (per FileProvider / ACTION_VIEW).
     */
    fun mimeTypeForExtension(ext: String): String {
        val normalized = ext.trim().lowercase(Locale.ROOT).let {
            when {
                it.isEmpty() -> ""
                it.startsWith(".") -> it
                else -> ".$it"
            }
        }
        return when (normalized) {
            ".pdf" -> "application/pdf"
            ".doc" -> "application/msword"
            ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            ".ppt" -> "application/vnd.ms-powerpoint"
            ".pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            ".xls" -> "application/vnd.ms-excel"
            ".xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            ".odt" -> "application/vnd.oasis.opendocument.text"
            ".odp" -> "application/vnd.oasis.opendocument.presentation"
            ".ods" -> "application/vnd.oasis.opendocument.spreadsheet"
            ".zip" -> "application/zip"
            ".ics" -> "text/calendar"
            ".png" -> "image/png"
            ".jpg", ".jpeg" -> "image/jpeg"
            ".webp" -> "image/webp"
            ".gif" -> "image/gif"
            ".bmp" -> "image/bmp"
            ".svg" -> "image/svg+xml"
            ".md", ".markdown" -> "text/markdown"
            ".csv" -> "text/csv"
            ".html", ".htm" -> "text/html"
            ".json" -> "application/json"
            ".xml" -> "application/xml"
            ".txt", ".c", ".h", ".cpp", ".hpp", ".cc", ".java", ".kt", ".py",
            ".js", ".ts", ".sql", ".sh", ".css", ".tex", ".lisp", ".lsp",
            ".cl", ".pro", ".pl", ".asm", ".s", ".yaml", ".yml", ".ini", ".cfg" -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    /**
     * Estrae in sicurezza una SINGOLA entry di uno ZIP dentro `destDir`, con protezione anti Zip-Slip
     * e limite di dimensione (default 50 MB).
     */
    fun extractSingleZipEntry(
        zipFile: File,
        targetPath: String,
        destDir: File,
        maxBytes: Long = 50L * 1024L * 1024L,
    ): File {
        val cleanTarget = targetPath.trim().trimEnd('/')
        require(isSafeZipEntryPath(cleanTarget)) { "Percorso ZIP non sicuro: $targetPath" }

        destDir.mkdirs()
        val canonicalDir = destDir.canonicalPath
        val rawLeaf = cleanTarget.substringAfterLast('/').substringAfterLast('\\')
        val safeLeaf = rawLeaf
            .replace(Regex("""[^\p{L}\p{N}._\-() ]+"""), "_")
            .trim()
            .ifBlank { "allegato" }
        val outFile = File(destDir, safeLeaf)
        require(outFile.canonicalPath.startsWith("$canonicalDir${File.separator}")) {
            "Percorso di estrazione non valido (Zip-Slip)."
        }

        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val entryPath = entry.name.trimEnd('/')
                if (entryPath == cleanTarget) {
                    require(!entry.isDirectory) { "L'elemento selezionato è una cartella." }
                    require(isSafeZipEntryPath(entry.name)) { "Entry ZIP non sicura: ${entry.name}" }
                    if (entry.size > maxBytes) {
                        throw IllegalArgumentException("File nello ZIP troppo grande (limite ${formatBytes(maxBytes)}).")
                    }
                    var totalWritten = 0L
                    val buf = ByteArray(8192)
                    try {
                        outFile.outputStream().buffered().use { out ->
                            while (true) {
                                val read = zis.read(buf)
                                if (read <= 0) break
                                totalWritten += read
                                if (totalWritten > maxBytes) {
                                    throw IllegalArgumentException("File nello ZIP troppo grande (limite ${formatBytes(maxBytes)}).")
                                }
                                out.write(buf, 0, read)
                            }
                        }
                    } catch (e: Exception) {
                        runCatching { outFile.delete() }
                        throw e
                    }
                    zis.closeEntry()
                    return outFile
                }
                zis.closeEntry()
            }
        }
        throw IllegalArgumentException("File non trovato nell'archivio ZIP.")
    }

    internal fun isSafeZipEntryPath(rawPath: String): Boolean {
        if (rawPath.isBlank() || rawPath.contains('\u0000')) return false
        if (rawPath.startsWith("/") || rawPath.startsWith("\\")) return false
        if (Regex("""^[A-Za-z]:""").containsMatchIn(rawPath)) return false
        val segments = rawPath.split('/', '\\')
        return segments.none { it == ".." }
    }

    /**
     * Trova tutti gli intervalli non sovrapposti (case-insensitive) di `query` dentro `text`.
     */
    fun findTextMatchRanges(text: String, query: String): List<IntRange> {
        val needle = query.trim()
        if (needle.isEmpty() || text.isEmpty() || needle.length > text.length) return emptyList()
        val out = mutableListOf<IntRange>()
        var cursor = 0
        while (cursor <= text.length - needle.length) {
            val found = text.indexOf(needle, startIndex = cursor, ignoreCase = true)
            if (found < 0) break
            out += found until (found + needle.length)
            cursor = found + needle.length
        }
        return out
    }

    /**
     * Elimina i file regolari dentro `dir` più vecchi di `maxAgeMs` rispetto a `nowMs`.
     * Restituisce il numero di file eliminati.
     */
    fun cleanupStaleFiles(
        dir: File,
        maxAgeMs: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        if (maxAgeMs < 0L || !dir.exists() || !dir.isDirectory) return 0
        var removed = 0
        dir.listFiles().orEmpty().forEach { file ->
            if (file.isFile && (nowMs - file.lastModified()) > maxAgeMs) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    removed++
                }
            }
        }
        return removed
    }

    /**
     * Elimina solo i file regolari dentro [dir] il cui nome termina con [suffix] (case-insensitive)
     * e più vecchi di [maxAgeMs] rispetto a [nowMs]. Non tocca directory né altri file.
     */
    fun cleanupStaleFilesMatching(
        dir: File,
        maxAgeMs: Long,
        suffix: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        if (maxAgeMs < 0L || suffix.isBlank() || !dir.exists() || !dir.isDirectory) return 0
        var removed = 0
        dir.listFiles().orEmpty().forEach { file ->
            if (file.isFile &&
                file.name.endsWith(suffix, ignoreCase = true) &&
                (nowMs - file.lastModified()) > maxAgeMs
            ) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    removed++
                }
            }
        }
        return removed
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

    /**
     * Giorno predefinito per la schermata Orario: Lun–Ven usa il giorno corrente,
     * nel weekend (Sabato = 6, Domenica = 7) propone Lunedì (1) anziché Venerdì già passato.
     */
    fun defaultScheduleDay(dayOfWeek: Int = todayDayNumber()): Int =
        if (dayOfWeek in 1..5) dayOfWeek else 1

    private val CONTROL_CHARS_REGEX = Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]+""")

    /**
     * Rimuove caratteri di controllo non stampabili (es. NUL `U+0000` emessi da PDFBox su formule)
     * che sporcano gli snippet e rompono i serializer XML di accessibilità Android.
     */
    fun sanitizeExtractedText(raw: String): String =
        raw.replace(CONTROL_CHARS_REGEX, " ")

    fun extractSnippet(body: String, query: String, radius: Int = 90): String {
        val clean = sanitizeExtractedText(body).replace(Regex("""\s+"""), " ").trim()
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

    fun cleanProfName(raw: String): String = raw
        .replace("Prof.ssa ", "", ignoreCase = true)
        .replace("Prof. ", "", ignoreCase = true)
        .trim()

    /**
     * Ordinamento naturale numerico per nomi file/immagini (es. `1.jpg`, `2.jpg`, `10.jpg`).
     */
    fun compareNatural(a: String, b: String): Int {
        var ia = 0
        var ib = 0
        val la = a.length
        val lb = b.length
        while (ia < la && ib < lb) {
            val ca = a[ia]
            val cb = b[ib]
            if (ca.isDigit() && cb.isDigit()) {
                val startA = ia
                while (ia < la && a[ia].isDigit()) ia++
                val startB = ib
                while (ib < lb && b[ib].isDigit()) ib++
                val numA = a.substring(startA, ia).trimStart('0')
                val numB = b.substring(startB, ib).trimStart('0')
                if (numA.length != numB.length) return numA.length.compareTo(numB.length)
                val cmp = numA.compareTo(numB)
                if (cmp != 0) return cmp
                // Tie-break su zeri iniziali (es. "01" vs "1")
                val rawLenCmp = (ia - startA).compareTo(ib - startB)
                if (rawLenCmp != 0) return rawLenCmp
            } else {
                val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (cmp != 0) return cmp
                ia++
                ib++
            }
        }
        if (ia < la || ib < lb) return (la - ia).compareTo(lb - ib)
        return a.compareTo(b)
    }

    /**
     * Genera i comandi di clone selettivo Git LFS (`GIT_LFS_SKIP_SMUDGE=1`) per PC,
     * identici al generatore del portale web UNINA-INFORMATICA.
     */
    fun buildSelectiveGitCloneCommand(
        relPath: String,
        os: GitCloneOs = GitCloneOs.BASH,
        repoUrl: String = "https://github.com/Carloj005/UNINA-INFORMATICA",
    ): String {
        val cleanPath = relPath.trim().trim('/')
        val pullCmd = if (cleanPath.isNotEmpty()) {
            "git lfs pull --include=\"$cleanPath/**\""
        } else {
            "git lfs pull"
        }
        return when (os) {
            GitCloneOs.POWERSHELL -> buildString {
                appendLine("git lfs install")
                appendLine("\$env:GIT_LFS_SKIP_SMUDGE=\"1\"; git clone ${repoUrl}.git")
                appendLine("cd UNINA-INFORMATICA")
                append(pullCmd)
            }
            GitCloneOs.CMD -> buildString {
                appendLine("git lfs install")
                appendLine("set GIT_LFS_SKIP_SMUDGE=1 && git clone ${repoUrl}.git")
                appendLine("cd UNINA-INFORMATICA")
                append(pullCmd)
            }
            GitCloneOs.BASH -> buildString {
                appendLine("git lfs install")
                appendLine("GIT_LFS_SKIP_SMUDGE=1 git clone ${repoUrl}.git")
                appendLine("cd UNINA-INFORMATICA")
                append(pullCmd)
            }
        }
    }

    /**
     * Risolve un elemento di `catalog.recentUpdates` verso:
     * - un singolo file esatto da aprire subito nel Viewer, oppure
     * - una sottocartella / filtro Archivio, oppure
     * - il fallback sulla scheda del corso.
     */
    fun resolveRecentUpdateMatch(
        update: RecentUpdateDto,
        allFiles: List<CatalogFile>,
    ): RecentUpdateTarget {
        val courseFiles = allFiles.filter { f ->
            f.course.equals(update.course, ignoreCase = true) &&
                (update.cat.isBlank() || f.cat.equals(update.cat, ignoreCase = true))
        }
        val label = update.label.trim()
        val subpath = update.subpath.trim()

        // 1. Match esatto per nome file
        val exactFile = courseFiles.firstOrNull { f ->
            f.name.equals(label, ignoreCase = true) &&
                (subpath.isBlank() || f.subpath.equals(subpath, ignoreCase = true))
        }
        if (exactFile != null) return RecentUpdateTarget.SingleFile(exactFile)

        // 2. Match per sottocartella (es. "Appunti-Lezione-Annunziata" o "07-seconda-prova-valutativa")
        val targetFolder = subpath.ifBlank { label }
        if (targetFolder.isNotBlank()) {
            val folderMatches = courseFiles.filter { f ->
                f.subpath.equals(targetFolder, ignoreCase = true) ||
                    f.subpath.startsWith("$targetFolder/", ignoreCase = true) ||
                    f.subpath.endsWith("/$targetFolder", ignoreCase = true)
            }
            if (folderMatches.size == 1) return RecentUpdateTarget.SingleFile(folderMatches.first())
            if (folderMatches.size > 1) {
                return RecentUpdateTarget.FolderFilter(
                    course = update.course,
                    cat = update.cat,
                    subpath = targetFolder,
                )
            }
        }

        // 3. Fallback su filtro corso + categoria se esistono file
        if (courseFiles.size == 1) return RecentUpdateTarget.SingleFile(courseFiles.first())
        if (courseFiles.isNotEmpty()) {
            return RecentUpdateTarget.FolderFilter(
                course = update.course,
                cat = update.cat,
                subpath = subpath,
            )
        }
        return RecentUpdateTarget.CourseFallback(update.course)
    }

    fun matchesExamRegolamento(regolamento: String, filter: ExamRegolamentoFilter): Boolean {
        val reg = regolamento.trim()
        return when (filter) {
            ExamRegolamentoFilter.ATTUALI -> !reg.equals("Vecchio Regolamento", ignoreCase = true)
            ExamRegolamentoFilter.NUOVO -> reg.equals("Nuovo Regolamento", ignoreCase = true)
            ExamRegolamentoFilter.SCELTA -> reg.equals("Esami a Scelta", ignoreCase = true)
            ExamRegolamentoFilter.VECCHIO -> reg.equals("Vecchio Regolamento", ignoreCase = true)
            ExamRegolamentoFilter.TUTTI -> true
        }
    }

    /**
     * Converte un orario "H:MM" o "HH:MM" in minuti dalla mezzanotte per ordinamenti cronologici sicuri.
     */
    fun parseClockMinutes(hhmm: String): Int {
        val parts = hhmm.trim().split(":")
        val h = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: return 0
        val m = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    /**
     * Seleziona i prossimi appelli rilevanti per lo studente (usato sia in HomeScreen che in NextExamGlanceWidget):
     * - Gli esami salvati esplicitamente (`savedExamIds`) vengono SEMPRE inclusi (anche Vecchio Regolamento).
     * - Per corsi fissati (`pinnedCourses`) e fallback `yearGroup + channel` include solo regolamento `ATTUALI`.
     * - Se `savedExamIds` e `pinnedCourses` sono vuoti (o non producono appelli futuri), ricade su `yearGroup + channel` (`ATTUALI`).
     */
    fun selectUpcomingExamsForStudent(
        entries: List<ExamCalendarEntryDto>,
        year: Int,
        channel: String,
        pinnedCourses: Set<String>,
        savedExamIds: Set<String>,
        today: LocalDate = LocalDate.now(),
        includeYearFallbackWhenPinnedEmpty: Boolean = true,
    ): List<Triple<ExamCalendarEntryDto, ExamDateDto, Long>> {
        val yearGroup = when (year) {
            1 -> "Primo Anno"
            2 -> "Secondo Anno"
            else -> "Terzo Anno"
        }

        fun extractSorted(filtered: List<ExamCalendarEntryDto>): List<Triple<ExamCalendarEntryDto, ExamDateDto, Long>> =
            filtered
                .flatMap { entry ->
                    entry.dates.mapNotNull { d ->
                        val days = daysUntilIsoDate(d.iso, today) ?: return@mapNotNull null
                        if (days < 0L) null else Triple(entry, d, days)
                    }
                }
                .sortedBy { it.third }
                .distinctBy { (entry, d, _) -> "${entry.repoCourse.ifBlank { entry.course }.lowercase(Locale.ITALIAN)}|${d.iso}" }

        val allowYearInline = (includeYearFallbackWhenPinnedEmpty && pinnedCourses.isEmpty()) ||
            (savedExamIds.isEmpty() && pinnedCourses.isEmpty())

        val primary = extractSorted(
            entries.filter { entry ->
                if (!isRealExamEntry(entry)) return@filter false
                if (entry.id in savedExamIds) return@filter true
                val isCurrent = matchesExamRegolamento(entry.regolamento, ExamRegolamentoFilter.ATTUALI)
                if (!isCurrent || !matchesChannel(entry.channel, channel)) return@filter false
                entry.repoCourse in pinnedCourses || (allowYearInline && entry.yearGroup == yearGroup)
            }
        )
        if (primary.isNotEmpty() || allowYearInline) return primary

        // Fallback pulito su anno + canale (ATTUALI) se gli esami salvati/fissati non hanno date future
        return extractSorted(
            entries.filter { entry ->
                isRealExamEntry(entry) &&
                    matchesExamRegolamento(entry.regolamento, ExamRegolamentoFilter.ATTUALI) &&
                    matchesChannel(entry.channel, channel) &&
                    entry.yearGroup == yearGroup
            }
        )
    }

    /**
     * Trova il prossimo appello futuro per uno specifico corso (usato in Carriera -> Propedeuticità):
     * - Preferisce sempre il regolamento `ATTUALI` (Nuovo + Scelta) evitando collisioni con `Vecchio Regolamento`.
     * - Ricade su tutte le entry del corso SOLO se non esiste alcuna entry attuale.
     * - Dà priorità al canale dello studente prima di considerare gli altri canali.
     */
    fun findNextExamForCourse(
        courseName: String,
        entries: List<ExamCalendarEntryDto>,
        channel: String,
        today: LocalDate = LocalDate.now(),
    ): Triple<ExamCalendarEntryDto, ExamDateDto, Long>? {
        val normCourse = CareerCalculator.normalizeName(courseName)
        if (normCourse.isBlank()) return null

        val allMatching = entries.filter { entry ->
            isRealExamEntry(entry) && (
                CareerCalculator.normalizeName(entry.repoCourse) == normCourse ||
                    CareerCalculator.normalizeName(entry.course) == normCourse
                )
        }
        if (allMatching.isEmpty()) return null

        val byRegolamento = allMatching
            .filter { matchesExamRegolamento(it.regolamento, ExamRegolamentoFilter.ATTUALI) }
            .ifEmpty { allMatching }

        val byChannel = byRegolamento
            .filter { matchesChannel(it.channel, channel) }
            .ifEmpty { byRegolamento }

        fun earliestUpcoming(pool: List<ExamCalendarEntryDto>): Triple<ExamCalendarEntryDto, ExamDateDto, Long>? =
            pool
                .flatMap { entry ->
                    entry.dates.mapNotNull { d ->
                        val days = daysUntilIsoDate(d.iso, today) ?: return@mapNotNull null
                        if (days < 0L) null else Triple(entry, d, days)
                    }
                }
                .minWithOrNull(compareBy<Triple<ExamCalendarEntryDto, ExamDateDto, Long>> { it.second.iso }.thenBy { it.third })

        return earliestUpcoming(byChannel) ?: earliestUpcoming(byRegolamento)
    }

    /**
     * Calcola il prossimo indice nel mazzo flashcard dopo una valutazione:
     * quando `onlyToReview == true` e la carta viene marcata come "La so" (`markedMastered == true`),
     * la carta esce dal mazzo attivo e la carta successiva scala allo stesso indice senza salti.
     */
    fun nextFlashcardIndexAfterReview(
        currentIdx: Int,
        activeDeckSize: Int,
        onlyToReview: Boolean,
        markedMastered: Boolean,
    ): Int {
        if (activeDeckSize <= 1) return 0
        val safe = currentIdx.coerceIn(0, activeDeckSize - 1)
        return if (onlyToReview && markedMastered) {
            safe % (activeDeckSize - 1)
        } else {
            (safe + 1) % activeDeckSize
        }
    }

    fun prevFlashcardIndex(currentIdx: Int, activeDeckSize: Int): Int {
        if (activeDeckSize <= 1) return 0
        val safe = currentIdx.coerceIn(0, activeDeckSize - 1)
        return if (safe == 0) activeDeckSize - 1 else safe - 1
    }

    /**
     * `OfflineDocPageEntity.pageNumber` è memorizzato 1-based (da PDFBox `1..count`, o `1` per testo):
     * questi helper convertono in indice 0-based per `NativePdfViewer` e formattano la label UI
     * senza richiedere migrazioni DB sui dispositivi già indicizzati.
     */
    fun fullTextPageToZeroBasedIndex(oneBasedPage: Int): Int =
        (oneBasedPage - 1).coerceAtLeast(0)

    fun formatFullTextPageLabel(oneBasedPage: Int): String =
        "pag. ${oneBasedPage.coerceAtLeast(1)}"

    /**
     * Genera un file iCalendar RFC 5545 valido (con terminatori CRLF) per l'orario settimanale
     * dello studente (14 settimane ricorrenti), pronto per importazione in Google Calendar / Calendario Android.
     */
    fun buildWeeklyScheduleIcs(
        entries: List<ScheduleEntryDto>,
        year: Int,
        channel: String,
        academicYear: String = "",
        today: LocalDate = LocalDate.now(),
    ): String {
        val filtered = entries
            .filter {
                it.year == year &&
                    it.channel.equals(channel, ignoreCase = true) &&
                    it.dayOfWeek in 1..7 &&
                    it.course.isNotBlank()
            }
            .sortedWith(
                compareBy<ScheduleEntryDto> { it.dayOfWeek }
                    .thenBy { parseClockMinutes(it.startTime) }
                    .thenBy { it.course }
            )

        val dateFmt = DateTimeFormatter.BASIC_ISO_DATE
        val dtStamp = "${today.format(dateFmt)}T080000Z"
        val calName = buildString {
            append("Orario UNINA Informatica - ${year}° Anno $channel")
            if (academicYear.isNotBlank()) append(" ($academicYear)")
        }

        val sb = StringBuilder()
        fun appendLineCrlf(line: String) {
            sb.append(line).append("\r\n")
        }

        appendLineCrlf("BEGIN:VCALENDAR")
        appendLineCrlf("VERSION:2.0")
        appendLineCrlf("PRODID:-//UNINA Informatica//Orario Lezioni//IT")
        appendLineCrlf("CALSCALE:GREGORIAN")
        appendLineCrlf("METHOD:PUBLISH")
        appendLineCrlf("X-WR-CALNAME:${escapeIcsText(calName)}")
        appendLineCrlf("X-WR-TIMEZONE:Europe/Rome")

        val safeChannelSlug = channel.lowercase(Locale.ROOT).replace(Regex("""[^a-z0-9]"""), "")
        filtered.forEachIndexed { idx, entry ->
            val targetDow = DayOfWeek.of(entry.dayOfWeek)
            val firstDate = today.with(TemporalAdjusters.nextOrSame(targetDow))
            val startMin = parseClockMinutes(entry.startTime).coerceIn(0, 23 * 60 + 59)
            val rawEndMin = parseClockMinutes(entry.endTime)
            val endMin = (if (rawEndMin > startMin) rawEndMin else startMin + 120).coerceAtMost(23 * 60 + 59)

            val startStamp = "${firstDate.format(dateFmt)}T%02d%02d00".format(Locale.ROOT, startMin / 60, startMin % 60)
            val endStamp = "${firstDate.format(dateFmt)}T%02d%02d00".format(Locale.ROOT, endMin / 60, endMin % 60)

            val cleanRoom = entry.roomId.trim()
            val roomLabel = when {
                cleanRoom.isBlank() -> ""
                cleanRoom.startsWith("Aula", ignoreCase = true) || cleanRoom.startsWith("Lab", ignoreCase = true) -> cleanRoom
                else -> "Aula $cleanRoom"
            }
            val location = listOfNotNull(
                roomLabel.takeIf { it.isNotBlank() },
                entry.campus.trim().takeIf { it.isNotBlank() },
            ).joinToString(", ")

            val description = listOfNotNull(
                entry.professor.trim().takeIf { it.isNotBlank() }?.let { "Docente: $it" },
                "${year}° Anno, canale $channel",
                academicYear.trim().takeIf { it.isNotBlank() }?.let { "A.A. $it" },
            ).joinToString("\n")

            appendLineCrlf("BEGIN:VEVENT")
            appendLineCrlf("UID:unina-sched-$year-$safeChannelSlug-d${entry.dayOfWeek}-$idx@unina-informatica")
            appendLineCrlf("DTSTAMP:$dtStamp")
            appendLineCrlf("DTSTART;TZID=Europe/Rome:$startStamp")
            appendLineCrlf("DTEND;TZID=Europe/Rome:$endStamp")
            appendLineCrlf("RRULE:FREQ=WEEKLY;COUNT=14")
            appendLineCrlf("SUMMARY:${escapeIcsText(entry.course.trim())}")
            if (location.isNotBlank()) {
                appendLineCrlf("LOCATION:${escapeIcsText(location)}")
            }
            if (description.isNotBlank()) {
                appendLineCrlf("DESCRIPTION:${escapeIcsText(description)}")
            }
            appendLineCrlf("END:VEVENT")
        }

        appendLineCrlf("END:VCALENDAR")
        return sb.toString()
    }

    /**
     * Genera un file iCalendar RFC 5545 valido (con CRLF) contenente tutte le date future (`>= today`)
     * degli appelli salvati dall'utente, con promemoria `VALARM` 1 giorno prima (`-P1D`).
     * Restituisce stringa vuota se non esistono date future esportabili.
     */
    fun buildSavedExamsIcs(
        entries: List<ExamCalendarEntryDto>,
        savedExamIds: Set<String>,
        today: LocalDate = LocalDate.now(),
    ): String {
        if (savedExamIds.isEmpty()) return ""
        val futurePairs = entries
            .filter { isRealExamEntry(it) && it.id in savedExamIds }
            .flatMap { entry ->
                entry.dates.mapNotNull { date ->
                    val parsed = runCatching { LocalDate.parse(date.iso) }.getOrNull() ?: return@mapNotNull null
                    if (parsed.isBefore(today)) null else Triple(entry, date, parsed)
                }
            }
            .distinctBy { (entry, date, _) -> "${entry.id}|${date.iso}" }
            .sortedWith(
                compareBy<Triple<ExamCalendarEntryDto, ExamDateDto, LocalDate>> { it.second.iso }
                    .thenBy { it.first.course }
                    .thenBy { it.first.channel }
            )

        if (futurePairs.isEmpty()) return ""

        val dateFmt = DateTimeFormatter.BASIC_ISO_DATE
        val dtStamp = "${today.format(dateFmt)}T080000Z"
        val sb = StringBuilder()
        fun appendLineCrlf(line: String) {
            sb.append(line).append("\r\n")
        }

        appendLineCrlf("BEGIN:VCALENDAR")
        appendLineCrlf("VERSION:2.0")
        appendLineCrlf("PRODID:-//UNINA Informatica//Appelli Esami//IT")
        appendLineCrlf("CALSCALE:GREGORIAN")
        appendLineCrlf("METHOD:PUBLISH")
        appendLineCrlf("X-WR-CALNAME:Appelli salvati UNINA Informatica")
        appendLineCrlf("X-WR-TIMEZONE:Europe/Rome")

        futurePairs.forEach { (entry, date, localDate) ->
            val dayBasic = localDate.format(dateFmt)
            val safeId = entry.id.lowercase(Locale.ROOT).replace(Regex("""[^a-z0-9_-]"""), "")
                .ifBlank { "exam" }
            val channelPart = if (entry.channel.isNotBlank()) " (${entry.channel})" else ""
            val summary = "Esame: ${entry.course.trim()}$channelPart"
            val description = listOfNotNull(
                entry.prof.trim().takeIf { it.isNotBlank() }?.let { "Docente: $it" },
                entry.email.trim().takeIf { it.isNotBlank() }?.let { "Email: $it" },
                entry.note.trim().takeIf { it.isNotBlank() },
                "Verificare prenotazione su Segrepass.",
            ).joinToString("\n")

            appendLineCrlf("BEGIN:VEVENT")
            appendLineCrlf("UID:unina-exam-$safeId-${date.iso}@unina-informatica")
            appendLineCrlf("DTSTAMP:$dtStamp")
            appendLineCrlf("DTSTART;TZID=Europe/Rome:${dayBasic}T090000")
            appendLineCrlf("DTEND;TZID=Europe/Rome:${dayBasic}T120000")
            appendLineCrlf("SUMMARY:${escapeIcsText(summary)}")
            appendLineCrlf("LOCATION:${escapeIcsText("Università Federico II - Napoli")}")
            appendLineCrlf("DESCRIPTION:${escapeIcsText(description)}")
            appendLineCrlf("BEGIN:VALARM")
            appendLineCrlf("ACTION:DISPLAY")
            appendLineCrlf("TRIGGER:-P1D")
            appendLineCrlf("DESCRIPTION:${escapeIcsText("Domani esame: ${entry.course.trim()}. Verifica la prenotazione su Segrepass!")}")
            appendLineCrlf("END:VALARM")
            appendLineCrlf("END:VEVENT")
        }

        appendLineCrlf("END:VCALENDAR")
        return sb.toString()
    }

    private val NOTIFIED_KEY_DATE_REGEX = Regex(""":(\d{4}-\d{2}-\d{2})(?::|$)""")

    /**
     * Rimuove dalle chiavi di notifica esame (`entryId:YYYY-MM-DD:milestone`) quelle la cui data
     * è precedente a `today - retentionDays`, evitando crescita indefinita nelle preferenze.
     */
    fun pruneExpiredNotifiedExamKeys(
        keys: Set<String>,
        today: LocalDate = LocalDate.now(),
        retentionDays: Long = 30L,
    ): Set<String> {
        if (keys.isEmpty()) return emptySet()
        val cutoff = today.minusDays(retentionDays.coerceAtLeast(0L))
        return keys.filterTo(linkedSetOf()) { key ->
            val iso = NOTIFIED_KEY_DATE_REGEX.find(key)?.groupValues?.getOrNull(1)
            val parsed = iso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            parsed == null || !parsed.isBefore(cutoff)
        }
    }

    internal fun escapeIcsText(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace("\r\n", "\n")
        .replace("\r", "\n")
        .replace("\n", "\\n")
        .replace(";", "\\;")
        .replace(",", "\\,")

    /**
     * Effettua il parsing dei link del portale web GitHub Pages (`https://carloj005.github.io/UNINA-INFORMATICA/...`)
     * supportando tutti i formati di `app.js` (`#calendario`, `#corsi`, `#mappe`, `?q=&course=&cat=&year=#catalogo`)
     * e il formato legacy `#catalogo?q=...`. Restituisce `null` per host o percorsi estranei.
     */
    fun parsePortalDeepLink(rawUrl: String): PortalDeepLink? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https" && scheme != "http") return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (host != "carloj005.github.io") return null

        val path = uri.rawPath.orEmpty()
        val validPath = path.equals("/UNINA-INFORMATICA", ignoreCase = true) ||
            path.startsWith("/UNINA-INFORMATICA/", ignoreCase = true)
        if (!validPath) return null

        val rawFragment = uri.rawFragment.orEmpty()
        val fragmentRoute = rawFragment.substringBefore('?').trim().lowercase(Locale.ROOT)
        val fragmentQuery = rawFragment.substringAfter('?', "")

        val params = linkedMapOf<String, String>()
        // I parametri nel fragment legacy hanno priorità minore rispetto alla query standard
        parseQueryStringInto(fragmentQuery, params)
        parseQueryStringInto(uri.rawQuery.orEmpty(), params)

        if (fragmentRoute == "calendario" || params.keys.any { it.startsWith("cal_") }) {
            return PortalDeepLink.CalendarExams
        }
        if (fragmentRoute == "mappe" || fragmentRoute == "hub") {
            return PortalDeepLink.Maps
        }
        if (fragmentRoute == "corsi") {
            return PortalDeepLink.Courses(course = params["course"].orEmpty())
        }

        val q = params["q"].orEmpty()
        val course = params["course"].orEmpty()
        val cat = params["cat"].orEmpty()
        val yearGroup = params["year"].orEmpty()
        val prof = params["prof"].orEmpty()
        val subpath = params["sub"].orEmpty()
        val hasCatalogParams = q.isNotBlank() ||
            course.isNotBlank() ||
            cat.isNotBlank() ||
            yearGroup.isNotBlank() ||
            prof.isNotBlank() ||
            subpath.isNotBlank()

        if (fragmentRoute == "catalogo" || hasCatalogParams) {
            return PortalDeepLink.Archive(
                query = q,
                course = course,
                cat = cat,
                yearGroup = yearGroup,
                prof = prof,
                subpath = subpath,
            )
        }

        return PortalDeepLink.Home
    }

    private fun parseQueryStringInto(rawQuery: String, out: MutableMap<String, String>) {
        if (rawQuery.isBlank()) return
        rawQuery.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val eqIdx = pair.indexOf('=')
            val rawKey = if (eqIdx >= 0) pair.substring(0, eqIdx) else pair
            val rawVal = if (eqIdx >= 0) pair.substring(eqIdx + 1) else ""
            val key = decodeQueryComponent(rawKey).trim().lowercase(Locale.ROOT)
            if (key.isEmpty()) return@forEach
            val value = decodeQueryComponent(rawVal).trim()
            if (value.isNotEmpty() || key !in out) {
                out[key] = value
            }
        }
    }

    private fun decodeQueryComponent(raw: String): String =
        runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)

    /**
     * Verifica che un URL esterno sia sicuro da aprire in Custom Tab / browser:
     * accetta solo schemi `http` o `https` con host non vuoto e senza caratteri di controllo.
     */
    fun isSafeWebUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.any { it == '\r' || it == '\n' || it == '\u0000' }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = uri.host?.trim().orEmpty()
        return host.isNotEmpty()
    }

    /**
     * Valida la versione e sanitizza tutti i campi di uno snapshot di backup prima di toccare Room,
     * prevenendo corruzioni o svuotamenti accidentali del database su file non validi o futuri.
     */
    fun validateAndSanitizeBackup(snapshot: UserBackupSnapshot): UserBackupSnapshot {
        if (snapshot.formatVersion != 1) {
            throw IllegalArgumentException(
                "Formato backup non supportato (v${snapshot.formatVersion}). Aggiorna l'app."
            )
        }
        val cleanYear = snapshot.profile.year.coerceIn(1, 3)
        val rawChannel = snapshot.profile.channel.trim().uppercase(Locale.ROOT)
        val cleanChannel = when {
            rawChannel == "FG3" && cleanYear == 1 -> "FG3"
            rawChannel == "FG2" -> "FG2"
            else -> "FG1"
        }
        val cleanProfile = snapshot.profile.copy(
            year = cleanYear,
            channel = cleanChannel,
            pinnedCourses = snapshot.profile.pinnedCourses
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet(),
            savedExamIds = snapshot.profile.savedExamIds
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet(),
            githubUsername = snapshot.profile.githubUsername.trim(),
            backupGistId = snapshot.profile.backupGistId.trim(),
            googleEmail = snapshot.profile.googleEmail.trim().take(160),
            googleDisplayName = snapshot.profile.googleDisplayName.trim().take(120),
            lastCloudSyncAtMs = snapshot.profile.lastCloudSyncAtMs.coerceAtLeast(0L),
        )

        val cleanExams = snapshot.exams
            .map { it.copy(courseName = it.courseName.trim(), dateIso = it.dateIso.trim()) }
            .filter { it.courseName.isNotEmpty() && it.grade in 18..31 && it.cfu in 1..30 }
            .distinctBy { normalizeForSearch(it.courseName) }

        val cleanChecklist = snapshot.completedChecklistPaths
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        val cleanFavorites = snapshot.favoritePaths
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        val cleanReading = snapshot.readingProgress
            .map {
                it.copy(
                    urlPath = it.urlPath.trim(),
                    fileName = it.fileName.trim(),
                    course = it.course.trim(),
                    lastPage = it.lastPage.coerceAtLeast(0),
                    totalPages = it.totalPages.coerceAtLeast(0),
                    updatedAt = it.updatedAt.coerceAtLeast(0L),
                )
            }
            .filter { it.urlPath.isNotEmpty() }
            .distinctBy { it.urlPath }

        val cleanSessions = snapshot.studySessions
            .map {
                it.copy(
                    courseName = it.courseName.trim(),
                    completedAt = it.completedAt.coerceAtLeast(0L),
                )
            }
            .filter { it.courseName.isNotEmpty() && it.durationMinutes in 1..600 }

        val cleanFlashcards = snapshot.flashcardProgress
            .map {
                it.copy(
                    cardId = it.cardId.trim(),
                    courseName = it.courseName.trim(),
                    updatedAt = it.updatedAt.coerceAtLeast(0L),
                )
            }
            .filter { it.cardId.isNotEmpty() && it.courseName.isNotEmpty() }
            .distinctBy { it.cardId }

        return snapshot.copy(
            profile = cleanProfile,
            exams = cleanExams,
            completedChecklistPaths = cleanChecklist,
            favoritePaths = cleanFavorites,
            readingProgress = cleanReading,
            studySessions = cleanSessions,
            flashcardProgress = cleanFlashcards,
        )
    }

    /**
     * Genera un testo condivisibile pulito per un insegnamento con metadati, eventuali codici Teams
     * e link diretto al portale web / deep link app (`?course=...#corsi`).
     */
    fun buildCourseShareText(course: CourseDto): String {
        val name = course.name.trim()
        val metaParts = buildList {
            if (course.cfu.isNotBlank()) add("${course.cfu.trim()} CFU")
            if (course.yearGroup.isNotBlank()) add(course.yearGroup.trim())
            if (course.semester.isNotBlank()) {
                val sem = course.semester.trim()
                add(if (sem.contains("semestre", ignoreCase = true)) sem else "$sem semestre")
            }
        }
        val teamsLines = course.profs.mapNotNull { prof ->
            val code = prof.teamsCode.trim()
            if (code.isBlank()) return@mapNotNull null
            val cleanProf = cleanProfName(prof.display.ifBlank { prof.folder })
            if (cleanProf.isNotBlank()) "- $cleanProf: $code" else "- $code"
        }
        val shareUrl = "https://carloj005.github.io/UNINA-INFORMATICA/?course=${URLEncoder.encode(name, "UTF-8")}#corsi"

        return buildString {
            append(name)
            if (metaParts.isNotEmpty()) {
                append(" (")
                append(metaParts.joinToString(" · "))
                append(")")
            }
            appendLine()
            if (teamsLines.isNotEmpty()) {
                appendLine("Codici Teams:")
                teamsLines.forEach { appendLine(it) }
            }
            append("Materiali e scheda corso: ")
            append(shareUrl)
        }
    }

    /**
     * Compone il testo della notifica pre-appello omettendo in modo pulito docente e/o canale se vuoti.
     */
    fun buildExamReminderNotificationBody(whenText: String, prof: String, channel: String): String {
        val cleanWhen = whenText.trim()
        val cleanProf = prof.trim()
        val cleanChannel = channel.trim()
        val details = when {
            cleanProf.isNotEmpty() && cleanChannel.isNotEmpty() -> "$cleanProf ($cleanChannel)"
            cleanProf.isNotEmpty() -> cleanProf
            cleanChannel.isNotEmpty() -> cleanChannel
            else -> ""
        }
        val prefix = if (details.isNotEmpty()) "$cleanWhen • $details" else cleanWhen
        return "$prefix. Verifica la prenotazione su Segrepass!"
    }

    /**
     * Accetta solo URL HTTPS ufficiali delle GitHub Releases dell'app Android UNINA Informatica,
     * rifiutando HTTP, host estranei, altri repository GitHub, userinfo `@` e caratteri di controllo.
     */
    fun isTrustedApkReleaseUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.any { it == '\r' || it == '\n' || it == '\u0000' }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (uri.rawUserInfo != null) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        val rawPath = uri.rawPath.orEmpty()
        if (rawPath.isEmpty() || rawPath.contains("..")) return false
        return when (host) {
            "github.com" -> rawPath.startsWith("/Carloj005/UNINA-INFORMATICA-Android/releases/")
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com" -> true
            else -> false
        }
    }

    /**
     * Sanitizza un tag release in un nome file sicuro per la cache APK, impedendo path traversal.
     */
    fun safeUpdateApkFileName(tagName: String): String {
        val cleaned = tagName.trim()
            .replace(Regex("""[^A-Za-z0-9._-]"""), "_")
            .replace(Regex("""\.{2,}"""), "_")
            .trim('.', '_', '-')
            .take(64)
        return if (cleaned.isEmpty()) "unina-update.apk" else "unina-$cleaned.apk"
    }

    /**
     * Formatta edificio e piano di un'aula/luogo omettendo pulitamente eventuali campi vuoti.
     */
    fun formatPlaceLocation(building: String, floor: String): String =
        listOf(building.trim(), floor.trim().lowercase(Locale.ITALIAN))
            .filter { it.isNotEmpty() }
            .joinToString(", ")

    /**
     * Verifica che un URL sia strettamente HTTPS valido (rifiuta http in chiaro e schemi non web).
     */
    fun isSafeHttpsUrl(rawUrl: String): Boolean =
        isSafeWebUrl(rawUrl) && rawUrl.trim().startsWith("https://", ignoreCase = true)

    /**
     * Filtra le suite interattive associate a [courseName] assicurando che ogni URL sia HTTPS sicuro
     * (compatibile Play Store: apre solo web app HTTPS, mai link a binari o schemi non sicuri).
     */
    fun toolsForCourse(payload: ToolsPayload, courseName: String): List<StudyToolDto> {
        val target = normalizeForSearch(courseName)
        if (target.isEmpty()) return emptyList()
        return payload.tools
            .filter { tool ->
                normalizeForSearch(tool.course) == target && isSafeHttpsUrl(tool.webUrl)
            }
            .distinctBy { it.id.ifBlank { it.webUrl } }
    }
}
