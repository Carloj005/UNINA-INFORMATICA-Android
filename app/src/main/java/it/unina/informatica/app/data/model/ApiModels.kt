package it.unina.informatica.app.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import java.net.URLEncoder

@Serializable
data class ApiMeta(
    val schemaVersion: Int = 1,
    val generatedAt: String = "",
    val generatedAtIso: String = "",
    val hashes: ApiHashes = ApiHashes(),
    val endpoints: ApiEndpoints = ApiEndpoints(),
    val stats: MetaStats = MetaStats(),
)

@Serializable
data class ApiHashes(
    val catalog: String = "",
    val calendar: String = "",
    val schedule: String = "",
    val campusPlaces: String = "",
    val graduationRules: String = "",
    val community: String = "",
    val appRelease: String = "",
    val tools: String = "",
)

@Serializable
data class ApiEndpoints(
    val catalog: String = "api/v1/catalog.json",
    val calendar: String = "api/v1/calendar.json",
    val schedule: String = "api/v1/schedule.json",
    val campusPlaces: String = "api/v1/campus_places.json",
    val graduationRules: String = "api/v1/graduation_rules.json",
    val community: String = "api/v1/community.json",
    val appRelease: String = "api/v1/app_release.json",
    val tools: String = "api/v1/tools.json",
    val statusLive: String = "https://raw.githubusercontent.com/Carloj005/UNINA-INFORMATICA/status-data/dieti_status.json",
    val statusFallback: String = "data/dieti_status.json",
)

@Serializable
data class MetaStats(
    val totalFiles: Int = 0,
    val totalCourses: Int = 0,
    val teamsCount: Int = 0,
    val totalExamDates: Int = 0,
)

@Serializable
data class CatalogPayload(
    val stats: CatalogStats = CatalogStats(),
    val recentUpdates: List<RecentUpdateDto> = emptyList(),
    val courses: List<CourseDto> = emptyList(),
    val filesCompact: FilesCompactDto = FilesCompactDto(),
)

@Serializable
data class CatalogStats(
    val totalFiles: Int = 0,
    val totalCourses: Int = 0,
    val totalBytes: Long = 0,
    val teamsCount: Int = 0,
    val generatedAt: String = "",
)

@Serializable
data class RecentUpdateDto(
    val date: String = "",
    val action: String = "",
    val yearGroup: String = "",
    val course: String = "",
    val prof: String = "",
    val cat: String = "",
    val subpath: String = "",
    val label: String = "",
)

@Serializable
data class CourseDto(
    val name: String = "",
    val aliases: String = "",
    val titleEn: String = "",
    val yearGroup: String = "",
    val semester: String = "",
    val cfu: String = "6",
    val ssd: String = "",
    val propedeuticita: String = "",
    val modalita: String = "",
    val obiettivi: String = "",
    val matIcon: String = "",
    val matLevel: String = "",
    val fileCount: Int = 0,
    val relPath: String = "",
    val urlPath: String = "",
    val profs: List<ProfDto> = emptyList(),
)

@Serializable
data class ProfDto(
    val folder: String = "",
    val display: String = "",
    val teamsCode: String = "",
    val teamsUrl: String = "",
    val fileCount: Int = 0,
    val urlPath: String = "",
)

@Serializable
data class FilesCompactDto(
    val ygs: List<String> = emptyList(),
    val crs: List<String> = emptyList(),
    val prs: List<String> = emptyList(),
    val cts: List<String> = emptyList(),
    val dirs: List<String> = emptyList(),
    val rows: List<JsonArray> = emptyList(),
)

data class CatalogFile(
    val urlPath: String,
    val name: String,
    val ext: String,
    val size: Long,
    val yearGroup: String,
    val course: String,
    val prof: String,
    val cat: String,
    val subpath: String,
    val dateIso: String,
    val dateDisplay: String,
) {
    val rawDownloadUrl: String
        get() = "https://github.com/Carloj005/UNINA-INFORMATICA/raw/master/$urlPath"

    val webPortalShareUrl: String
        get() {
            val encodedName = URLEncoder.encode(name, "UTF-8")
            val courseParam = if (course.isNotBlank()) {
                "&course=${URLEncoder.encode(course, "UTF-8")}"
            } else {
                ""
            }
            return "https://carloj005.github.io/UNINA-INFORMATICA/?q=$encodedName$courseParam#catalogo"
        }

    val githubBlobUrl: String
        get() = "https://github.com/Carloj005/UNINA-INFORMATICA/blob/master/$urlPath"

    val isPdf: Boolean get() = ext == ".pdf"
    val isZip: Boolean get() = ext == ".zip"
    val isMarkdown: Boolean get() = ext == ".md"
    val isImage: Boolean get() = ext in IMAGE_EXTS
    val isCodeOrText: Boolean get() = ext in TEXT_CODE_EXTS

    companion object {
        val IMAGE_EXTS = setOf(".png", ".jpg", ".jpeg", ".webp", ".gif")
        val TEXT_CODE_EXTS = setOf(
            ".md", ".txt", ".c", ".h", ".cpp", ".hpp", ".cc", ".java", ".py",
            ".js", ".ts", ".html", ".css", ".json", ".sql", ".sh", ".makefile",
            ".lisp", ".lsp", ".cl", ".pro", ".pl", ".asm", ".s", ".xml", ".csv", ".yml", ".yaml"
        )

        fun unpack(compact: FilesCompactDto): List<CatalogFile> {
            val out = ArrayList<CatalogFile>(compact.rows.size)
            for (row in compact.rows) {
                if (row.size < 7) continue
                val name = (row[0] as? JsonPrimitive)?.content ?: continue
                val size = (row[1] as? JsonPrimitive)?.longOrNull ?: 0L
                val yg = compact.ygs.getOrNull((row[2] as? JsonPrimitive)?.intOrNull ?: -1) ?: ""
                val cr = compact.crs.getOrNull((row[3] as? JsonPrimitive)?.intOrNull ?: -1) ?: ""
                val pr = compact.prs.getOrNull((row[4] as? JsonPrimitive)?.intOrNull ?: -1) ?: ""
                val ct = compact.cts.getOrNull((row[5] as? JsonPrimitive)?.intOrNull ?: -1) ?: ""
                val dir = compact.dirs.getOrNull((row[6] as? JsonPrimitive)?.intOrNull ?: -1) ?: ""
                val subpath = (row.getOrNull(7) as? JsonPrimitive)?.content ?: ""
                val dateIso = (row.getOrNull(8) as? JsonPrimitive)?.content ?: ""
                val dateDisplay = (row.getOrNull(9) as? JsonPrimitive)?.content ?: ""
                val encodedName = encodeSegment(name)
                val fullPath = if (dir.isNotEmpty()) "$dir/$encodedName" else encodedName
                val dot = name.lastIndexOf('.')
                val ext = if (dot >= 0) name.substring(dot).lowercase() else ""
                out += CatalogFile(
                    urlPath = fullPath,
                    name = name,
                    ext = ext,
                    size = size,
                    yearGroup = yg,
                    course = cr,
                    prof = pr,
                    cat = ct,
                    subpath = subpath,
                    dateIso = dateIso,
                    dateDisplay = dateDisplay,
                )
            }
            return out
        }

        private fun encodeSegment(segment: String): String =
            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
    }
}

@Serializable
data class CalendarPayload(
    val academicYear: String = "",
    val sourcePageUrl: String = "",
    val pdfUrl: String = "",
    val sessionTitle: String = "",
    val pdfModifiedAt: String = "",
    val totalEntries: Int = 0,
    val totalDates: Int = 0,
    val entries: List<ExamCalendarEntryDto> = emptyList(),
)

@Serializable
data class ExamCalendarEntryDto(
    val id: String = "",
    val yearGroup: String = "",
    val semester: String = "",
    val regolamento: String = "",
    val course: String = "",
    val repoCourse: String = "",
    val aliases: String = "",
    val prof: String = "",
    val email: String = "",
    val channel: String = "",
    val dates: List<ExamDateDto> = emptyList(),
    val note: String = "",
)

@Serializable
data class ExamDateDto(
    val iso: String = "",
    val display: String = "",
    val day: Int = 1,
    val month: Int = 1,
    val year: Int = 2027,
    val monthKey: String = "",
    val weekLabel: String = "",
    val isTentative: Boolean = false,
    val warning: String = "",
)

@Serializable
data class SchedulePayload(
    val academicYear: String = "",
    val semester: Int = 1,
    val semesterLabel: String = "",
    val pdfUrl: String = "",
    val note: String = "",
    val entries: List<ScheduleEntryDto> = emptyList(),
)

@Serializable
data class ScheduleEntryDto(
    val year: Int = 1,
    val channel: String = "FG1",
    val dayOfWeek: Int = 1,
    val startTime: String = "",
    val endTime: String = "",
    val course: String = "",
    val professor: String = "",
    val roomId: String = "",
    val campus: String = "",
)

@Serializable
data class CampusPlacesPayload(
    val campuses: List<CampusDto> = emptyList(),
    val places: List<CampusPlaceDto> = emptyList(),
)

@Serializable
data class CampusDto(
    val id: String = "",
    val name: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val mapImageUrl: String = "",
)

@Serializable
data class CampusPlaceDto(
    val id: String = "",
    val name: String = "",
    val campus: String = "",
    val building: String = "",
    val floor: String = "",
    val category: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val notes: String = "",
)

@Serializable
data class GraduationRulesPayload(
    val academicYear: String = "2026/2027",
    val degreeName: String = "",
    val source: String = "",
    val totalCfuRequired: Int = 180,
    val electiveCfuRequired: Int = 12,
    val internshipCfu: Int = 5,
    val finalExamCfu: Int = 4,
    val englishCfu: Int = 3,
    val commissionMinPoints: Int = 1,
    val commissionMaxPoints: Int = 6,
    val speedBonus: SpeedBonusRules = SpeedBonusRules(),
    val averageBonus: AverageBonusRules = AverageBonusRules(),
    val lode: LodeRules = LodeRules(),
)

@Serializable
data class SpeedBonusRules(
    val within3Years: Int = 5,
    val within4Years: Int = 2,
    val beyond4Years: Int = 0,
)

@Serializable
data class AverageBonusRules(
    val minBase110: Double = 81.0,
    val slopeNumerator: Double = 3.0,
    val slopeDenominator: Double = 22.0,
    val offset: Double = 11.0,
    val maxPoints: Double = 4.0,
    val formulaDescription: String = "",
)

@Serializable
data class LodeRules(
    val minWeightedAverage30: Double = 28.0,
    val minFinalScore: Int = 110,
    val requiresUnanimousCommission: Boolean = true,
    val note: String = "",
)

@Serializable
data class CommunityPayload(
    val generatedAt: String = "",
    val issues: List<CommunityIssueDto> = emptyList(),
)

@Serializable
data class CommunityIssueDto(
    val number: Int = 0,
    val title: String = "",
    val htmlUrl: String = "",
    val labels: List<String> = emptyList(),
    val createdAt: String = "",
    val author: String = "",
    val comments: Int = 0,
)

@Serializable
data class AppReleasePayload(
    val repo: String = "Carloj005/UNINA-INFORMATICA-Android",
    val tagName: String = "",
    val versionName: String = "",
    val versionCode: Int = 0,
    val publishedAt: String = "",
    val releaseUrl: String = "https://github.com/Carloj005/UNINA-INFORMATICA-Android/releases",
    val apkUrl: String = "",
    val apkSize: Long = 0,
    val sha256: String = "",
    val notes: String = "",
)

@Serializable
data class DietiStatusPayload(
    val status: String = "unknown",
    val label: String = "Non verificato",
    val summary: String = "",
    val checkedAt: String = "",
    val url: String = "",
    val httpStatus: Int = 0,
    val latencyMs: Int = 0,
    val uptimePct: Double? = null,
    val services: List<ServiceStatusDto> = emptyList(),
    val extraServices: List<ServiceStatusDto> = emptyList(),
    val history: List<StatusHistoryPointDto> = emptyList(),
)

@Serializable
data class ServiceStatusDto(
    val id: String = "",
    val name: String = "",
    val url: String = "",
    val status: String = "unknown",
    val httpStatus: Int = 0,
    val latencyMs: Int = 0,
    val detail: String = "",
)

@Serializable
data class StatusHistoryPointDto(
    val t: String = "",
    val s: String = "unknown",
    val ms: Int = 0,
    val c: Int = 0,
)

@Serializable
data class ToolsPayload(
    val schemaVersion: Int = 1,
    val tools: List<StudyToolDto> = emptyList(),
)

@Serializable
data class StudyToolDto(
    val id: String = "",
    val course: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "",
    val webUrl: String = "",
    val repoUrl: String = "",
    val offlineReady: Boolean = true,
)
