package it.unina.informatica.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import it.unina.informatica.app.data.local.CachedJsonBlobEntity
import it.unina.informatica.app.data.local.CatalogFileEntity
import it.unina.informatica.app.data.local.CourseChecklistEntity
import it.unina.informatica.app.data.local.ExamRecordEntity
import it.unina.informatica.app.data.local.FavoriteFileEntity
import it.unina.informatica.app.data.local.FlashcardProgressEntity
import it.unina.informatica.app.data.local.OfflineDocPageEntity
import it.unina.informatica.app.data.local.OfflineFileEntity
import it.unina.informatica.app.data.local.PreferencesStore
import it.unina.informatica.app.data.local.ReadingProgressEntity
import it.unina.informatica.app.data.local.SecureTokenStore
import it.unina.informatica.app.data.local.StudySessionEntity
import it.unina.informatica.app.data.local.UninaDatabase
import it.unina.informatica.app.data.model.ApiMeta
import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.CampusPlacesPayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CatalogPayload
import it.unina.informatica.app.data.model.CommunityPayload
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.model.FlashcardProgressBackup
import it.unina.informatica.app.data.model.FullTextMatch
import it.unina.informatica.app.data.model.GraduationRulesPayload
import it.unina.informatica.app.data.model.ReadingProgressBackup
import it.unina.informatica.app.data.model.SchedulePayload
import it.unina.informatica.app.data.model.StudySessionBackup
import it.unina.informatica.app.data.model.ToolsPayload
import it.unina.informatica.app.data.model.UserBackupSnapshot
import it.unina.informatica.app.data.remote.GitHubOAuthClient
import it.unina.informatica.app.data.remote.UninaApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

data class SyncDiffResult(
    val synced: Boolean,
    val newFilesInPinnedCourses: List<CatalogFile> = emptyList(),
    val calendarChanged: Boolean = false,
    val dietiRecovered: Boolean = false,
)

class UninaRepository(
    private val context: Context,
    private val db: UninaDatabase,
    val prefs: PreferencesStore,
    val tokenStore: SecureTokenStore,
    val api: UninaApiClient,
    val githubOAuth: GitHubOAuthClient,
    val json: Json,
) {
    private val offlineDir: File by lazy {
        File(context.filesDir, "offline_docs").apply { mkdirs() }
    }
    private val indexingScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeIndexingPaths = ConcurrentHashMap.newKeySet<String>()

    init {
        runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
    }

    val allFilesFlow: Flow<List<CatalogFile>> = db.catalogDao().observeAllFiles().map { list ->
        list.map { it.toDomain() }
    }

    val offlineFilesFlow: Flow<List<OfflineFileEntity>> = db.offlineDao().observeOfflineFiles()
    val favoritesFlow: Flow<Set<String>> = db.offlineDao().observeFavorites().map { l -> l.map { it.urlPath }.toSet() }
    val readingProgressFlow: Flow<List<ReadingProgressEntity>> = db.studyDao().observeReadingProgress()
    val completedChecklistFlow: Flow<Set<String>> = db.studyDao().observeCompletedChecklist().map { l -> l.map { it.urlPath }.toSet() }
    val studySessionsFlow: Flow<List<StudySessionEntity>> = db.studyDao().observeStudySessions()
    val flashcardProgressFlow: Flow<Map<String, Boolean>> = db.studyDao().observeFlashcardProgress().map { l ->
        l.associate { it.cardId to it.mastered }
    }
    val examRecordsFlow: Flow<List<ExamRecordEntity>> = db.careerDao().observeExamRecords()

    val catalogPayloadFlow: Flow<CatalogPayload> = observeTypedBlob(KEY_CATALOG, CatalogPayload())
    val calendarPayloadFlow: Flow<CalendarPayload> = observeTypedBlob(KEY_CALENDAR, CalendarPayload())
    val schedulePayloadFlow: Flow<SchedulePayload> = observeTypedBlob(KEY_SCHEDULE, SchedulePayload())
    val campusPlacesFlow: Flow<CampusPlacesPayload> = observeTypedBlob(KEY_CAMPUS, CampusPlacesPayload())
    val graduationRulesFlow: Flow<GraduationRulesPayload> = observeTypedBlob(KEY_GRAD_RULES, GraduationRulesPayload())
    val communityFlow: Flow<CommunityPayload> = observeTypedBlob(KEY_COMMUNITY, CommunityPayload())
    val appReleaseFlow: Flow<AppReleasePayload> = observeTypedBlob(KEY_APP_RELEASE, AppReleasePayload())
    val toolsPayloadFlow: Flow<ToolsPayload> = observeTypedBlob(KEY_TOOLS, ToolsPayload())
    val dietiStatusFlow: Flow<DietiStatusPayload> = observeTypedBlob(KEY_DIETI_STATUS, DietiStatusPayload())

    private inline fun <reified T> observeTypedBlob(key: String, defaultValue: T): Flow<T> =
        db.blobDao().observeBlob(key).map { blob ->
            if (blob == null) defaultValue
            else runCatching { json.decodeFromString<T>(blob.json) }.getOrDefault(defaultValue)
        }

    /**
     * Sincronizzazione intelligente tramite `api/v1/meta.json` (< 1.2 KB):
     * scarica solo i payload il cui hash SHA-256 è cambiato rispetto alla cache locale.
     */
    suspend fun syncAll(force: Boolean = false): SyncDiffResult = withContext(Dispatchers.IO) {
        val metaRaw = api.fetchRelativeText("api/v1/meta.json")
        val meta = json.decodeFromString<ApiMeta>(metaRaw)
        val profile = prefs.getProfile()
        var newFilesPinned = emptyList<CatalogFile>()
        var calendarChanged = false

        // 1. Catalogo + indice Room FTS4
        val oldCatalogBlob = db.blobDao().getBlob(KEY_CATALOG)
        if (force || oldCatalogBlob == null || oldCatalogBlob.hash != meta.hashes.catalog) {
            val prevPaths = db.catalogDao().getAllFilePathsSync().toSet()
            val catRaw = api.fetchRelativeText(meta.endpoints.catalog)
            val catPayload = json.decodeFromString<CatalogPayload>(catRaw)
            val unpacked = CatalogFile.unpack(catPayload.filesCompact)
            val aliasByCourse = catPayload.courses.associate { it.name to it.aliases }
            val entities = unpacked.map { f ->
                val alias = aliasByCourse[f.course].orEmpty()
                CatalogFileEntity(
                    urlPath = f.urlPath,
                    name = f.name,
                    ext = f.ext,
                    size = f.size,
                    yearGroup = f.yearGroup,
                    course = f.course,
                    prof = f.prof,
                    cat = f.cat,
                    subpath = f.subpath,
                    dateIso = f.dateIso,
                    dateDisplay = f.dateDisplay,
                    searchText = ContentHelpers.normalizeForSearch(
                        "${f.name} ${f.course} $alias ${f.prof} ${f.yearGroup} ${f.cat} ${f.subpath} ${f.dateDisplay}"
                    ),
                )
            }
            db.catalogDao().replaceAll(entities)
            db.blobDao().putBlob(CachedJsonBlobEntity(KEY_CATALOG, catRaw, meta.hashes.catalog, System.currentTimeMillis()))
            if (prevPaths.isNotEmpty() && profile.pinnedCourses.isNotEmpty()) {
                newFilesPinned = unpacked.filter { f ->
                    f.urlPath !in prevPaths && f.course in profile.pinnedCourses
                }
            }
        }

        // 2. Calendario Esami DIETI
        val oldCalBlob = db.blobDao().getBlob(KEY_CALENDAR)
        if (force || oldCalBlob == null || oldCalBlob.hash != meta.hashes.calendar) {
            val raw = api.fetchRelativeText(meta.endpoints.calendar)
            db.blobDao().putBlob(CachedJsonBlobEntity(KEY_CALENDAR, raw, meta.hashes.calendar, System.currentTimeMillis()))
            calendarChanged = oldCalBlob != null
        }

        // 3. Altri dataset leggeri (schedule, campus, graduation rules, community, app_release)
        syncBlobIfChanged(KEY_SCHEDULE, meta.endpoints.schedule, meta.hashes.schedule, force)
        syncBlobIfChanged(KEY_CAMPUS, meta.endpoints.campusPlaces, meta.hashes.campusPlaces, force)
        syncBlobIfChanged(KEY_GRAD_RULES, meta.endpoints.graduationRules, meta.hashes.graduationRules, force)
        syncBlobIfChanged(KEY_COMMUNITY, meta.endpoints.community, meta.hashes.community, force)
        syncBlobIfChanged(KEY_APP_RELEASE, meta.endpoints.appRelease, meta.hashes.appRelease, force)
        if (meta.endpoints.tools.isNotBlank()) {
            syncBlobIfChanged(KEY_TOOLS, meta.endpoints.tools, meta.hashes.tools, force)
        }

        // 4. Stato live DIETI + Segrepass + Docenti (da status-data, fallback Pages)
        var dietiRecovered = false
        val statusRaw = runCatching { api.fetchAbsoluteText(meta.endpoints.statusLive) }
            .getOrElse { runCatching { api.fetchRelativeText(meta.endpoints.statusFallback) }.getOrNull() }
        if (!statusRaw.isNullOrBlank()) {
            val statusObj = runCatching { json.decodeFromString<DietiStatusPayload>(statusRaw) }.getOrNull()
            if (statusObj != null) {
                val prevStatus = prefs.getLastDietiStatus()
                if (prevStatus in setOf("down", "maintenance") && statusObj.status == "online") {
                    dietiRecovered = true
                }
                prefs.setLastDietiStatus(statusObj.status)
                db.blobDao().putBlob(CachedJsonBlobEntity(KEY_DIETI_STATUS, statusRaw, statusObj.checkedAt, System.currentTimeMillis()))
            }
        }

        SyncDiffResult(
            synced = true,
            newFilesInPinnedCourses = newFilesPinned,
            calendarChanged = calendarChanged,
            dietiRecovered = dietiRecovered,
        )
    }

    private suspend fun syncBlobIfChanged(key: String, endpoint: String, hash: String, force: Boolean) {
        val existing = db.blobDao().getBlob(key)
        if (!force && existing != null && existing.hash == hash && hash.isNotBlank()) return
        runCatching {
            val raw = api.fetchRelativeText(endpoint)
            db.blobDao().putBlob(CachedJsonBlobEntity(key, raw, hash, System.currentTimeMillis()))
        }
    }

    suspend fun searchCatalog(query: String): List<CatalogFile> = withContext(Dispatchers.IO) {
        val fts = ContentHelpers.buildFtsQuery(query)
        if (fts.isBlank()) return@withContext emptyList()
        runCatching { db.catalogDao().searchFilesFts(fts).map { it.toDomain() } }
            .getOrDefault(emptyList())
    }

    suspend fun searchOfflineFullText(query: String): List<FullTextMatch> = withContext(Dispatchers.IO) {
        val fts = ContentHelpers.buildFtsQuery(query)
        if (fts.isBlank()) return@withContext emptyList()
        runCatching {
            db.offlineDao().searchFullText(fts).map { page ->
                FullTextMatch(
                    urlPath = page.urlPath,
                    fileName = page.fileName,
                    course = page.course,
                    pageNumber = page.pageNumber,
                    snippet = ContentHelpers.extractSnippet(page.bodyText, query),
                )
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Scarica un singolo file (LFS-safe, cache persistente per hash del percorso) e avvia
     * in background (non bloccante) l'indicizzazione full-text locale se PDF o Markdown/testo.
     */
    suspend fun ensureFileOffline(
        file: CatalogFile,
        onProgress: ((downloaded: Long, total: Long) -> Unit)? = null,
    ): File = withContext(Dispatchers.IO) {
        val existing = db.offlineDao().getOfflineFile(file.urlPath)
        if (existing != null) {
            val f = File(existing.localPath)
            if (f.exists() && f.length() > 0L) {
                if (!existing.fullTextIndexed) {
                    launchBackgroundIndexing(file, f)
                }
                return@withContext f
            }
        }
        val safeId = sha256Short(file.urlPath)
        val localFile = File(offlineDir, "${safeId}${file.ext.ifBlank { ".bin" }}")
        api.downloadFile(file.rawDownloadUrl, localFile, onProgress)
        val entity = OfflineFileEntity(
            urlPath = file.urlPath,
            fileName = file.name,
            course = file.course,
            localPath = localFile.absolutePath,
            sizeBytes = localFile.length(),
            downloadedAt = System.currentTimeMillis(),
            fullTextIndexed = false,
        )
        db.offlineDao().upsertOfflineFile(entity)
        launchBackgroundIndexing(file, localFile)
        localFile
    }

    private fun launchBackgroundIndexing(file: CatalogFile, localFile: File) {
        if (!activeIndexingPaths.add(file.urlPath)) return
        indexingScope.launch {
            try {
                indexOfflineDocumentText(file, localFile)
            } finally {
                activeIndexingPaths.remove(file.urlPath)
            }
        }
    }

    private suspend fun indexOfflineDocumentText(file: CatalogFile, localFile: File) {
        val pages = mutableListOf<OfflineDocPageEntity>()
        runCatching {
            if (file.isPdf) {
                PDDocument.load(localFile).use { doc ->
                    val stripper = PDFTextStripper()
                    val count = doc.numberOfPages.coerceAtMost(250)
                    for (p in 1..count) {
                        stripper.startPage = p
                        stripper.endPage = p
                        val txt = ContentHelpers.sanitizeExtractedText(stripper.getText(doc)).trim()
                        if (txt.length >= 10) {
                            pages += OfflineDocPageEntity(
                                urlPath = file.urlPath,
                                fileName = file.name,
                                course = file.course,
                                pageNumber = p,
                                bodyText = txt,
                            )
                        }
                    }
                }
            } else if (file.isCodeOrText && localFile.length() <= 1_500_000L) {
                val txt = ContentHelpers.sanitizeExtractedText(localFile.readText(Charsets.UTF_8)).trim()
                if (txt.isNotBlank()) {
                    pages += OfflineDocPageEntity(
                        urlPath = file.urlPath,
                        fileName = file.name,
                        course = file.course,
                        pageNumber = 1,
                        bodyText = txt,
                    )
                }
            }
        }
        db.withTransaction {
            val current = db.offlineDao().getOfflineFile(file.urlPath) ?: return@withTransaction
            if (pages.isNotEmpty()) {
                db.offlineDao().replaceDocPages(file.urlPath, pages)
            }
            db.offlineDao().upsertOfflineFile(current.copy(fullTextIndexed = true))
        }
    }

    suspend fun deleteOfflineFile(urlPath: String) = withContext(Dispatchers.IO) {
        val localPath = db.withTransaction {
            val existing = db.offlineDao().getOfflineFile(urlPath)
            db.offlineDao().deletePagesForFile(urlPath)
            db.offlineDao().deleteOfflineFile(urlPath)
            existing?.localPath
        }
        if (localPath != null) {
            runCatching { File(localPath).delete() }
        }
    }

    suspend fun deleteOfflineFilesForCourse(course: String): Int = withContext(Dispatchers.IO) {
        val items = db.withTransaction {
            val list = db.offlineDao().getOfflineFilesForCourseSync(course)
            list.forEach { item ->
                db.offlineDao().deletePagesForFile(item.urlPath)
                db.offlineDao().deleteOfflineFile(item.urlPath)
            }
            list
        }
        items.forEach { item ->
            runCatching { File(item.localPath).delete() }
        }
        items.size
    }

    suspend fun clearAllOfflineFiles(): Int = withContext(Dispatchers.IO) {
        val items = db.withTransaction {
            val list = db.offlineDao().getAllOfflineFilesSync()
            db.offlineDao().clearAllDocPages()
            db.offlineDao().clearAllOfflineFiles()
            list
        }
        items.forEach { item ->
            runCatching { File(item.localPath).delete() }
        }
        items.size
    }

    suspend fun toggleFavorite(urlPath: String) = withContext(Dispatchers.IO) {
        val current = favoritesFlow.first()
        if (urlPath in current) {
            db.offlineDao().removeFavorite(urlPath)
        } else {
            db.offlineDao().addFavorite(FavoriteFileEntity(urlPath, System.currentTimeMillis()))
        }
    }

    suspend fun saveReadingProgress(file: CatalogFile, page: Int, totalPages: Int) = withContext(Dispatchers.IO) {
        db.studyDao().upsertReadingProgress(
            ReadingProgressEntity(
                urlPath = file.urlPath,
                fileName = file.name,
                course = file.course,
                lastPage = page,
                totalPages = totalPages,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun removeReadingProgress(urlPath: String) = withContext(Dispatchers.IO) {
        db.studyDao().deleteReadingProgress(urlPath)
    }

    suspend fun clearReadingProgress() = withContext(Dispatchers.IO) {
        db.studyDao().clearReadingProgress()
    }

    suspend fun toggleChecklist(urlPath: String, course: String) = withContext(Dispatchers.IO) {
        val completed = completedChecklistFlow.first()
        db.studyDao().upsertChecklist(
            CourseChecklistEntity(
                urlPath = urlPath,
                course = course,
                completed = urlPath !in completed,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun upsertExamRecord(courseName: String, cfu: Int, grade: Int, dateIso: String, isElective: Boolean) =
        withContext(Dispatchers.IO) {
            db.careerDao().upsertExamRecord(
                ExamRecordEntity(courseName, cfu, grade, dateIso, isElective)
            )
        }

    suspend fun deleteExamRecord(courseName: String) = withContext(Dispatchers.IO) {
        db.careerDao().deleteExamRecord(courseName)
    }

    suspend fun recordStudySession(courseName: String, durationMinutes: Int) = withContext(Dispatchers.IO) {
        db.studyDao().insertStudySession(
            StudySessionEntity(
                courseName = courseName,
                durationMinutes = durationMinutes,
                completedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun setFlashcardMastered(cardId: String, courseName: String, mastered: Boolean) =
        withContext(Dispatchers.IO) {
            db.studyDao().upsertFlashcardProgress(
                FlashcardProgressEntity(cardId, courseName, mastered, System.currentTimeMillis())
            )
        }

    suspend fun clearFlashcardProgressForCourse(courseName: String) =
        withContext(Dispatchers.IO) {
            db.studyDao().clearFlashcardProgressForCourse(courseName)
        }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val snapshot = UserBackupSnapshot(
            formatVersion = 1,
            exportedAtEpochMs = System.currentTimeMillis(),
            profile = prefs.getProfile(),
            exams = db.careerDao().getExamRecordsSync().map {
                ExamRecordBackup(it.courseName, it.cfu, it.grade, it.dateIso, it.isElective)
            },
            completedChecklistPaths = completedChecklistFlow.first().toList(),
            favoritePaths = favoritesFlow.first().toList(),
            readingProgress = readingProgressFlow.first().map {
                ReadingProgressBackup(it.urlPath, it.fileName, it.course, it.lastPage, it.totalPages, it.updatedAt)
            },
            studySessions = studySessionsFlow.first().map {
                StudySessionBackup(it.courseName, it.durationMinutes, it.completedAt)
            },
            flashcardProgress = db.studyDao().observeFlashcardProgress().first().map {
                FlashcardProgressBackup(it.cardId, it.courseName, it.mastered, it.updatedAt)
            },
        )
        json.encodeToString(snapshot)
    }

    suspend fun importBackupJson(rawJson: String) = withContext(Dispatchers.IO) {
        val rawSnap = json.decodeFromString<UserBackupSnapshot>(rawJson)
        val snap = ContentHelpers.validateAndSanitizeBackup(rawSnap)
        val currentProfile = prefs.getProfile()

        db.withTransaction {
            db.careerDao().clearExamRecords()
            snap.exams.forEach {
                db.careerDao().upsertExamRecord(ExamRecordEntity(it.courseName, it.cfu, it.grade, it.dateIso, it.isElective))
            }
            db.studyDao().clearChecklist()
            snap.completedChecklistPaths.forEach { path ->
                val course = db.catalogDao().getFile(path)?.course ?: ""
                db.studyDao().upsertChecklist(CourseChecklistEntity(path, course, true, System.currentTimeMillis()))
            }
            db.offlineDao().clearFavorites()
            snap.favoritePaths.forEach { path ->
                db.offlineDao().addFavorite(FavoriteFileEntity(path, System.currentTimeMillis()))
            }
            db.studyDao().clearReadingProgress()
            snap.readingProgress.forEach {
                db.studyDao().upsertReadingProgress(
                    ReadingProgressEntity(it.urlPath, it.fileName, it.course, it.lastPage, it.totalPages, it.updatedAt)
                )
            }
            db.studyDao().clearStudySessions()
            snap.studySessions.forEach {
                db.studyDao().insertStudySession(StudySessionEntity(0, it.courseName, it.durationMinutes, it.completedAt))
            }
            db.studyDao().clearFlashcardProgress()
            snap.flashcardProgress.forEach {
                db.studyDao().upsertFlashcardProgress(
                    FlashcardProgressEntity(it.cardId, it.courseName, it.mastered, it.updatedAt)
                )
            }
        }

        prefs.saveProfile(
            snap.profile.copy(
                onboardingDone = true,
                introSeen = currentProfile.introSeen || snap.profile.introSeen,
                githubUsername = currentProfile.githubUsername.ifBlank { snap.profile.githubUsername },
                backupGistId = currentProfile.backupGistId.ifBlank { snap.profile.backupGistId },
                googleEmail = currentProfile.googleEmail.ifBlank { snap.profile.googleEmail },
                googleDisplayName = currentProfile.googleDisplayName.ifBlank { snap.profile.googleDisplayName },
                lastCloudSyncAtMs = maxOf(currentProfile.lastCloudSyncAtMs, snap.profile.lastCloudSyncAtMs),
                lastSeenVersionCode = maxOf(currentProfile.lastSeenVersionCode, snap.profile.lastSeenVersionCode),
            )
        )
    }

    suspend fun getFileByUrlPath(urlPath: String): CatalogFile? = withContext(Dispatchers.IO) {
        db.catalogDao().getFile(urlPath)?.toDomain()
    }

    suspend fun getCourseFilesSync(course: String): List<CatalogFile> = withContext(Dispatchers.IO) {
        db.catalogDao().getCourseFilesSync(course).map { it.toDomain() }
    }

    private fun CatalogFileEntity.toDomain() = CatalogFile(
        urlPath = urlPath,
        name = name,
        ext = ext,
        size = size,
        yearGroup = yearGroup,
        course = course,
        prof = prof,
        cat = cat,
        subpath = subpath,
        dateIso = dateIso,
        dateDisplay = dateDisplay,
    )

    private fun sha256Short(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val KEY_CATALOG = "catalog"
        const val KEY_CALENDAR = "calendar"
        const val KEY_SCHEDULE = "schedule"
        const val KEY_CAMPUS = "campus_places"
        const val KEY_GRAD_RULES = "graduation_rules"
        const val KEY_COMMUNITY = "community"
        const val KEY_APP_RELEASE = "app_release"
        const val KEY_TOOLS = "tools"
        const val KEY_DIETI_STATUS = "dieti_status"
    }
}
