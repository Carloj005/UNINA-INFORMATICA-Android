package it.unina.informatica.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.UninaApp
import it.unina.informatica.app.data.local.ExamRecordEntity
import it.unina.informatica.app.data.local.OfflineFileEntity
import it.unina.informatica.app.data.local.ReadingProgressEntity
import it.unina.informatica.app.data.local.StudySessionEntity
import it.unina.informatica.app.data.model.AppReleasePayload
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.CampusPlacesPayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CatalogPayload
import it.unina.informatica.app.data.model.CommunityPayload
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.DeviceCodePrompt
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.FullTextMatch
import it.unina.informatica.app.data.model.GraduationRulesPayload
import it.unina.informatica.app.data.model.SchedulePayload
import it.unina.informatica.app.data.model.ThemeMode
import it.unina.informatica.app.data.model.ToolsPayload
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.remote.FirebaseCloudService
import it.unina.informatica.app.data.remote.GitHubOAuthClient
import it.unina.informatica.app.data.remote.GoogleSignInCancelledException
import it.unina.informatica.app.data.remote.IssueGatewayClient
import it.unina.informatica.app.data.remote.IssueSubmissionDraft
import it.unina.informatica.app.data.remote.IssueSubmissionResult
import it.unina.informatica.app.data.remote.SelectedAttachment
import it.unina.informatica.app.data.remote.UploadedAttachment
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.PortalDeepLink
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.widget.NextExamGlanceWidget
import it.unina.informatica.app.widget.TodayScheduleGlanceWidget
import it.unina.informatica.app.work.NotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

data class SharedIncomingPayload(
    val title: String = "",
    val text: String = "",
    val mimeType: String = "",
    val fileUris: List<Uri> = emptyList(),
)

data class PomodoroState(
    val courseName: String = "Studio generale",
    val targetMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
)

data class ApkDownloadState(
    val downloading: Boolean = false,
    val progressPct: Int = 0,
    val error: String? = null,
)

data class IssueSubmitState(
    val submitting: Boolean = false,
    val stageLabel: String = "",
    val progress: Float = 0f,
    val result: IssueSubmissionResult? = null,
    val error: String? = null,
)

data class GoogleCloudState(
    val isConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val email: String = "",
    val displayName: String = "",
    val lastSyncAtMs: Long = 0L,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

sealed interface OverlayRoute {
    data class CourseDetail(val course: CourseDto) : OverlayRoute
    data class FileViewer(val file: CatalogFile, val initialPage: Int? = null) : OverlayRoute
    data class Career(val initialTab: Int = 0) : OverlayRoute
    data class ExamPath(val course: CourseDto) : OverlayRoute
    data class Maps(val initialQuery: String = "") : OverlayRoute
    data class Flashcards(val file: CatalogFile) : OverlayRoute
    data object Pomodoro : OverlayRoute
    data class Community(
        val title: String = "",
        val body: String = "",
        val isAppBetaFeedback: Boolean = false,
        val presetId: String = "",
        val prefillCourse: String = "",
        val prefillProf: String = "",
        val prefillCategory: String = "",
        val initialAttachmentUris: List<Uri> = emptyList(),
    ) : OverlayRoute
    data object Status : OverlayRoute
    data object Settings : OverlayRoute
    data object IntroReplay : OverlayRoute
}

class AppStateViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as UninaApp
    val repo = app.container.repository
    val issueGateway: IssueGatewayClient = app.container.issueGateway
    val firebaseCloud: FirebaseCloudService = app.container.firebaseCloud

    private val _profileLoaded = MutableStateFlow(false)
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    private val _googleCloudState = MutableStateFlow(readInitialGoogleCloudState())
    val googleCloudState: StateFlow<GoogleCloudState> = _googleCloudState.asStateFlow()

    private val _issueSubmitState = MutableStateFlow(IssueSubmitState())
    val issueSubmitState: StateFlow<IssueSubmitState> = _issueSubmitState.asStateFlow()

    private val _overlayStack = MutableStateFlow<List<OverlayRoute>>(emptyList())
    val overlayStack: StateFlow<List<OverlayRoute>> = _overlayStack.asStateFlow()

    private fun readInitialGoogleCloudState(): GoogleCloudState {
        val configured = firebaseCloud.isConfigured(app)
        val account = if (configured) firebaseCloud.currentAccount(app) else null
        return GoogleCloudState(
            isConfigured = configured,
            isSignedIn = account != null,
            email = account?.email.orEmpty(),
            displayName = account?.displayName.orEmpty(),
        )
    }

    fun pushOverlay(route: OverlayRoute) {
        _overlayStack.value = _overlayStack.value + route
    }

    fun replaceTopOverlay(route: OverlayRoute) {
        val cur = _overlayStack.value
        _overlayStack.value = if (cur.isNotEmpty()) cur.dropLast(1) + route else listOf(route)
    }

    fun popOverlay() {
        val cur = _overlayStack.value
        if (cur.isNotEmpty()) _overlayStack.value = cur.dropLast(1)
    }

    fun clearOverlays() {
        if (_overlayStack.value.isNotEmpty()) _overlayStack.value = emptyList()
    }

    val profile: StateFlow<UserProfile> = repo.prefs.profileFlow
        .onEach { p ->
            _profileLoaded.value = true
            val cur = _googleCloudState.value
            if (cur.isSignedIn && p.lastCloudSyncAtMs != cur.lastSyncAtMs) {
                _googleCloudState.value = cur.copy(
                    email = cur.email.ifBlank { p.googleEmail },
                    displayName = cur.displayName.ifBlank { p.googleDisplayName },
                    lastSyncAtMs = p.lastCloudSyncAtMs,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserProfile())

    val catalogPayload: StateFlow<CatalogPayload> = repo.catalogPayloadFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CatalogPayload())

    val allFiles: StateFlow<List<CatalogFile>> = repo.allFilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val calendarPayload: StateFlow<CalendarPayload> = repo.calendarPayloadFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CalendarPayload())

    val schedulePayload: StateFlow<SchedulePayload> = repo.schedulePayloadFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SchedulePayload())

    val campusPlaces: StateFlow<CampusPlacesPayload> = repo.campusPlacesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CampusPlacesPayload())

    val graduationRules: StateFlow<GraduationRulesPayload> = repo.graduationRulesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GraduationRulesPayload())

    val community: StateFlow<CommunityPayload> = repo.communityFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CommunityPayload())

    val appRelease: StateFlow<AppReleasePayload> = repo.appReleaseFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppReleasePayload())

    val toolsPayload: StateFlow<ToolsPayload> = repo.toolsPayloadFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ToolsPayload())

    val dietiStatus: StateFlow<DietiStatusPayload> = repo.dietiStatusFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, DietiStatusPayload())

    val offlineFiles: StateFlow<List<OfflineFileEntity>> = repo.offlineFilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<Set<String>> = repo.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val readingProgress: StateFlow<List<ReadingProgressEntity>> = repo.readingProgressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val completedChecklist: StateFlow<Set<String>> = repo.completedChecklistFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val studySessions: StateFlow<List<StudySessionEntity>> = repo.studySessionsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val flashcardProgress: StateFlow<Map<String, Boolean>> = repo.flashcardProgressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val examRecords: StateFlow<List<ExamRecordEntity>> = repo.examRecordsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _searchResults = MutableStateFlow<List<CatalogFile>>(emptyList())
    val searchResults: StateFlow<List<CatalogFile>> = _searchResults.asStateFlow()

    private val _fullTextResults = MutableStateFlow<List<FullTextMatch>>(emptyList())
    val fullTextResults: StateFlow<List<FullTextMatch>> = _fullTextResults.asStateFlow()

    private val _pomodoro = MutableStateFlow(PomodoroState())
    val pomodoro: StateFlow<PomodoroState> = _pomodoro.asStateFlow()

    private val _devicePrompt = MutableStateFlow<DeviceCodePrompt?>(null)
    val devicePrompt: StateFlow<DeviceCodePrompt?> = _devicePrompt.asStateFlow()

    private val _oauthMessage = MutableStateFlow<String?>(null)
    val oauthMessage: StateFlow<String?> = _oauthMessage.asStateFlow()

    private val _apkDownload = MutableStateFlow(ApkDownloadState())
    val apkDownload: StateFlow<ApkDownloadState> = _apkDownload.asStateFlow()

    private val _pendingShare = MutableStateFlow<SharedIncomingPayload?>(null)
    val pendingShare: StateFlow<SharedIncomingPayload?> = _pendingShare.asStateFlow()

    private val _pendingDestination = MutableStateFlow<String?>(null)
    val pendingDestination: StateFlow<String?> = _pendingDestination.asStateFlow()

    private val _pendingDeepLink = MutableStateFlow<PortalDeepLink?>(null)
    val pendingDeepLink: StateFlow<PortalDeepLink?> = _pendingDeepLink.asStateFlow()

    private var pomodoroJob: Job? = null
    private var searchJob: Job? = null
    private var oauthPollJob: Job? = null
    private var cloudAutoSyncJob: Job? = null

    init {
        refreshAll(force = false)
    }

    fun consumeDestination(): String? {
        val d = _pendingDestination.value
        _pendingDestination.value = null
        return d
    }

    fun setIncomingDestination(dest: String) {
        _pendingDestination.value = dest
    }

    fun setIncomingDeepLink(link: PortalDeepLink) {
        _pendingDeepLink.value = link
    }

    fun consumeDeepLink(): PortalDeepLink? {
        val link = _pendingDeepLink.value
        _pendingDeepLink.value = null
        return link
    }

    fun setIncomingShare(payload: SharedIncomingPayload) {
        _pendingShare.value = payload
    }

    fun clearIncomingShare() {
        _pendingShare.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun refreshAll(force: Boolean = true) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            runCatching { repo.syncAll(force = force) }
                .onSuccess {
                    if (force) _statusBanner.value = "Dati aggiornati da GitHub Pages."
                    refreshWidgets()
                }
                .onFailure { err ->
                    if (force || allFiles.value.isEmpty()) {
                        _statusBanner.value = "Modalità offline (${err.message ?: "nessuna rete"})."
                    }
                }
            _isSyncing.value = false
        }
    }

    private fun refreshWidgets() {
        viewModelScope.launch {
            runCatching { NextExamGlanceWidget().updateAll(app) }
            runCatching { TodayScheduleGlanceWidget().updateAll(app) }
        }
    }

    fun markIntroSeen() {
        viewModelScope.launch {
            repo.prefs.updateProfile { p ->
                if (p.introSeen) p else p.copy(introSeen = true)
            }
        }
    }

    fun completeOnboarding(year: Int, channel: String, pinned: Set<String>) {
        viewModelScope.launch {
            repo.prefs.updateProfile {
                it.copy(
                    onboardingDone = true,
                    introSeen = true,
                    year = year,
                    channel = channel,
                    pinnedCourses = pinned,
                    lastSeenVersionCode = BuildConfig.VERSION_CODE,
                )
            }
            refreshWidgets()
            scheduleCloudAutoSync()
        }
    }

    fun markChangelogSeen(versionCode: Int = BuildConfig.VERSION_CODE) {
        viewModelScope.launch {
            repo.prefs.updateProfile { p ->
                if (versionCode > p.lastSeenVersionCode) {
                    p.copy(lastSeenVersionCode = versionCode)
                } else {
                    p
                }
            }
        }
    }

    fun updateAcademicProfile(year: Int, channel: String) {
        viewModelScope.launch {
            repo.prefs.updateProfile { it.copy(year = year, channel = channel) }
            refreshWidgets()
            scheduleCloudAutoSync()
        }
    }

    fun togglePinnedCourse(courseName: String) {
        viewModelScope.launch {
            repo.prefs.updateProfile { p ->
                val next = if (courseName in p.pinnedCourses) p.pinnedCourses - courseName else p.pinnedCourses + courseName
                p.copy(pinnedCourses = next)
            }
            refreshWidgets()
            scheduleCloudAutoSync()
        }
    }

    fun toggleSavedExam(examId: String) {
        viewModelScope.launch {
            repo.prefs.updateProfile { p ->
                val next = if (examId in p.savedExamIds) p.savedExamIds - examId else p.savedExamIds + examId
                p.copy(savedExamIds = next)
            }
            refreshWidgets()
            scheduleCloudAutoSync()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.prefs.updateProfile { it.copy(themeMode = mode) } }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repo.prefs.updateProfile { it.copy(useDynamicColor = enabled) } }
    }

    fun setAmoledDark(enabled: Boolean) {
        viewModelScope.launch { repo.prefs.updateProfile { it.copy(amoledDark = enabled) } }
    }

    fun setPdfDarkMode(enabled: Boolean) {
        viewModelScope.launch { repo.prefs.updateProfile { it.copy(pdfDarkMode = enabled) } }
    }

    fun dismissBetaBanner() {
        viewModelScope.launch { repo.prefs.updateProfile { it.copy(betaBannerDismissed = true) } }
    }

    fun updateNotificationPrefs(
        enabled: Boolean? = null,
        newFiles: Boolean? = null,
        examReminders: Boolean? = null,
        dietiRecovery: Boolean? = null,
    ) {
        viewModelScope.launch {
            repo.prefs.updateProfile {
                it.copy(
                    notificationsEnabled = enabled ?: it.notificationsEnabled,
                    notifyNewFiles = newFiles ?: it.notifyNewFiles,
                    notifyExamReminders = examReminders ?: it.notifyExamReminders,
                    notifyDietiRecovery = dietiRecovery ?: it.notifyDietiRecovery,
                )
            }
        }
    }

    fun runSearch(query: String, fullTextOffline: Boolean) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _fullTextResults.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(180L)
            if (fullTextOffline) {
                _fullTextResults.value = repo.searchOfflineFullText(query)
            } else {
                val needle = ContentHelpers.normalizeForSearch(query)
                val needleTokens = needle.split(' ').filter { it.isNotEmpty() }
                val courses = catalogPayload.value.courses
                val aliasByCourse = courses.associate { c ->
                    c.name to ContentHelpers.normalizeForSearch("${c.name} ${c.aliases} ${c.titleEn} ${c.ssd}")
                }
                val matchedCourseNames = if (needle.isBlank()) {
                    emptySet()
                } else {
                    courses.filter { c ->
                        val aliasTokens = ContentHelpers.normalizeForSearch(c.aliases).split(' ').filter { it.isNotEmpty() }
                        val blob = aliasByCourse[c.name].orEmpty()
                        needleTokens.all { t -> t in aliasTokens || blob.contains(t) }
                    }.map { it.name }.toSet()
                }

                val ftsHits = repo.searchCatalog(query)
                val combined = linkedMapOf<String, CatalogFile>()
                ftsHits.forEach { combined[it.urlPath] = it }

                if (matchedCourseNames.isNotEmpty()) {
                    allFiles.value.forEach { f ->
                        if (f.course in matchedCourseNames && f.urlPath !in combined) {
                            combined[f.urlPath] = f
                        }
                    }
                }

                if (combined.isEmpty() && needle.isNotBlank()) {
                    allFiles.value.forEach { f ->
                        val courseBlob = aliasByCourse[f.course].orEmpty()
                        val fileBlob = ContentHelpers.normalizeForSearch("${f.name} ${f.course} ${f.prof} ${f.cat} ${f.subpath}")
                        if (needleTokens.all { t -> fileBlob.contains(t) || courseBlob.contains(t) }) {
                            combined[f.urlPath] = f
                        }
                    }
                }
                _searchResults.value = combined.values.take(300)
            }
        }
    }

    fun toggleFavorite(urlPath: String) {
        viewModelScope.launch { repo.toggleFavorite(urlPath) }
    }

    fun toggleChecklist(urlPath: String, course: String) {
        viewModelScope.launch { repo.toggleChecklist(urlPath, course) }
    }

    fun deleteOfflineFile(urlPath: String) {
        viewModelScope.launch {
            repo.deleteOfflineFile(urlPath)
            _statusBanner.value = "File rimosso dalla memoria offline."
        }
    }

    fun deleteOfflineFilesForCourse(course: String) {
        viewModelScope.launch {
            val removed = repo.deleteOfflineFilesForCourse(course)
            if (removed > 0) {
                _statusBanner.value = if (removed == 1) {
                    "1 file offline di $course rimosso."
                } else {
                    "$removed file offline di $course rimossi."
                }
            }
        }
    }

    fun clearAllOfflineFiles() {
        viewModelScope.launch {
            val removed = repo.clearAllOfflineFiles()
            if (removed > 0) {
                _statusBanner.value = if (removed == 1) {
                    "1 file offline rimosso. Spazio liberato."
                } else {
                    "$removed file offline rimossi. Spazio liberato."
                }
            }
        }
    }

    fun saveExamGrade(courseName: String, cfu: Int, grade: Int, dateIso: String, isElective: Boolean) {
        viewModelScope.launch {
            repo.upsertExamRecord(courseName, cfu, grade, dateIso, isElective)
            scheduleCloudAutoSync()
        }
    }

    fun removeExamGrade(courseName: String) {
        viewModelScope.launch {
            repo.deleteExamRecord(courseName)
            scheduleCloudAutoSync()
        }
    }

    fun setFlashcardMastered(cardId: String, courseName: String, mastered: Boolean) {
        viewModelScope.launch { repo.setFlashcardMastered(cardId, courseName, mastered) }
    }

    fun clearFlashcardProgressForCourse(courseName: String) {
        viewModelScope.launch { repo.clearFlashcardProgressForCourse(courseName) }
    }

    fun removeReadingProgress(urlPath: String) {
        viewModelScope.launch { repo.removeReadingProgress(urlPath) }
    }

    fun clearReadingProgress() {
        viewModelScope.launch { repo.clearReadingProgress() }
    }

    // Pomodoro Timer
    fun selectPomodoroCourse(courseName: String) {
        val current = _pomodoro.value
        if (current.isBreak) {
            pomodoroJob?.cancel()
            _pomodoro.value = current.copy(
                courseName = courseName,
                isBreak = false,
                targetMinutes = 25,
                remainingSeconds = 25 * 60,
                isRunning = false,
            )
        } else {
            _pomodoro.value = current.copy(courseName = courseName)
        }
    }

    fun setPomodoroMode(isBreak: Boolean) {
        if (_pomodoro.value.isBreak == isBreak) return
        pomodoroJob?.cancel()
        val defaultMin = if (isBreak) 5 else 25
        _pomodoro.value = _pomodoro.value.copy(
            isBreak = isBreak,
            targetMinutes = defaultMin,
            remainingSeconds = defaultMin * 60,
            isRunning = false,
        )
    }

    fun setPomodoroDuration(minutes: Int) {
        pomodoroJob?.cancel()
        _pomodoro.value = _pomodoro.value.copy(
            targetMinutes = minutes,
            remainingSeconds = minutes * 60,
            isRunning = false,
        )
    }

    fun togglePomodoro() {
        val current = _pomodoro.value
        if (current.isRunning) {
            pomodoroJob?.cancel()
            _pomodoro.value = current.copy(isRunning = false)
            return
        }
        val endAtMs = SystemClock.elapsedRealtime() + current.remainingSeconds.coerceAtLeast(1) * 1000L
        _pomodoro.value = current.copy(isRunning = true)
        pomodoroJob?.cancel()
        pomodoroJob = viewModelScope.launch {
            while (_pomodoro.value.isRunning) {
                val remSec = ((endAtMs - SystemClock.elapsedRealtime() + 999L) / 1000L).toInt().coerceAtLeast(0)
                if (remSec != _pomodoro.value.remainingSeconds) {
                    _pomodoro.value = _pomodoro.value.copy(remainingSeconds = remSec)
                }
                if (remSec <= 0) {
                    val finished = _pomodoro.value
                    _pomodoro.value = finished.copy(
                        isRunning = false,
                        remainingSeconds = finished.targetMinutes * 60,
                    )
                    if (finished.isBreak) {
                        _statusBanner.value = "Pausa di ${finished.targetMinutes} min terminata! Torna allo studio."
                        NotificationHelper.postNotification(
                            context = app,
                            channelId = NotificationHelper.CHANNEL_STUDY,
                            notificationId = 1005,
                            title = "Pausa terminata!",
                            body = "Torna allo studio. Buon lavoro!",
                            destination = "pomodoro",
                        )
                    } else {
                        repo.recordStudySession(finished.courseName, finished.targetMinutes)
                        _statusBanner.value = "Sessione di ${finished.targetMinutes} min registrata per ${finished.courseName}!"
                        NotificationHelper.postNotification(
                            context = app,
                            channelId = NotificationHelper.CHANNEL_STUDY,
                            notificationId = 1005,
                            title = "Sessione Pomodoro completata!",
                            body = "${finished.targetMinutes} min registrati per ${finished.courseName}. Prenditi una pausa.",
                            destination = "pomodoro",
                        )
                    }
                    break
                }
                delay(250L)
            }
        }
    }

    fun resetPomodoro() {
        pomodoroJob?.cancel()
        val cur = _pomodoro.value
        _pomodoro.value = cur.copy(remainingSeconds = cur.targetMinutes * 60, isRunning = false)
    }

    // Optional GitHub OAuth Device Flow + Native Issue + Gist Backup
    fun startGithubDeviceFlow(customClientId: String = "") {
        val clientId = customClientId.ifBlank { BuildConfig.GITHUB_OAUTH_CLIENT_ID }
        if (clientId.isBlank()) {
            _oauthMessage.value = "Inserisci il Client ID OAuth GitHub o compila l'app con GITHUB_OAUTH_CLIENT_ID."
            return
        }
        oauthPollJob?.cancel()
        viewModelScope.launch {
            _oauthMessage.value = "Richiesta codice dispositivo a GitHub..."
            runCatching { repo.githubOAuth.requestDeviceCode(clientId) }
                .onSuccess { prompt ->
                    _devicePrompt.value = prompt
                    _oauthMessage.value = "Inserisci ${prompt.userCode} su github.com/login/device"
                    beginPollingDeviceCode(prompt, clientId)
                }
                .onFailure { err ->
                    _oauthMessage.value = err.message ?: "Errore avvio login GitHub"
                }
        }
    }

    private fun beginPollingDeviceCode(prompt: DeviceCodePrompt, clientId: String) {
        oauthPollJob = viewModelScope.launch {
            var waitSec = prompt.intervalSec
            val deadline = System.currentTimeMillis() + prompt.expiresInSec * 1000L
            while (System.currentTimeMillis() < deadline) {
                delay(waitSec * 1000L)
                when (val res = runCatching { repo.githubOAuth.pollAccessToken(prompt.deviceCode, clientId) }.getOrNull()) {
                    GitHubOAuthClient.PollResult.Pending -> Unit
                    is GitHubOAuthClient.PollResult.SlowDown -> waitSec = res.newIntervalSec
                    is GitHubOAuthClient.PollResult.Authorized -> {
                        val user = runCatching { repo.githubOAuth.fetchUsername(res.accessToken) }.getOrDefault("GitHub User")
                        repo.tokenStore.saveGithubToken(res.accessToken)
                        repo.prefs.updateProfile { it.copy(githubUsername = user) }
                        _devicePrompt.value = null
                        _oauthMessage.value = "Connesso come @$user"
                        return@launch
                    }
                    is GitHubOAuthClient.PollResult.Error -> {
                        _devicePrompt.value = null
                        _oauthMessage.value = res.message
                        return@launch
                    }
                    null -> Unit
                }
            }
            _devicePrompt.value = null
            _oauthMessage.value = "Codice scaduto."
        }
    }

    fun disconnectGithub() {
        oauthPollJob?.cancel()
        _devicePrompt.value = null
        repo.tokenStore.clearGithubToken()
        viewModelScope.launch {
            repo.prefs.updateProfile { it.copy(githubUsername = "", backupGistId = "") }
            _oauthMessage.value = "Account GitHub disconnesso."
        }
    }

    fun isGithubLoggedIn(): Boolean = !repo.tokenStore.getGithubToken().isNullOrBlank()

    fun resetIssueSubmitState() {
        _issueSubmitState.value = IssueSubmitState()
    }

    fun submitIssueWithAttachments(
        context: Context,
        draft: IssueSubmissionDraft,
        attachments: List<SelectedAttachment>,
    ) {
        if (_issueSubmitState.value.submitting) return
        viewModelScope.launch {
            _issueSubmitState.value = IssueSubmitState(
                submitting = true,
                stageLabel = if (attachments.isNotEmpty()) "Preparazione allegati..." else "Invio segnalazione...",
                progress = 0.05f,
            )
            val appCtx = context.applicationContext
            val outcome = runCatching {
                val uploaded = mutableListOf<UploadedAttachment>()
                val totalSteps = attachments.size + 1
                attachments.forEachIndexed { idx, att ->
                    _issueSubmitState.value = IssueSubmitState(
                        submitting = true,
                        stageLabel = "Caricamento allegato ${idx + 1}/${attachments.size}: ${att.name}",
                        progress = idx.toFloat() / totalSteps,
                    )
                    val up = issueGateway.uploadAttachment(appCtx, att) { frac ->
                        val overall = (idx + frac) / totalSteps
                        val pct = (frac * 100f).toInt().coerceIn(0, 100)
                        _issueSubmitState.value = IssueSubmitState(
                            submitting = true,
                            stageLabel = "Caricamento ${idx + 1}/${attachments.size}: ${att.name} ($pct%)",
                            progress = overall.coerceIn(0.05f, 0.95f),
                        )
                    }
                    uploaded += up
                }

                _issueSubmitState.value = IssueSubmitState(
                    submitting = true,
                    stageLabel = "Creazione Issue su GitHub...",
                    progress = 0.96f,
                )

                val oauthToken = repo.tokenStore.getGithubToken()
                if (!oauthToken.isNullOrBlank()) {
                    val finalTitle = IssueGatewayClient.formatFinalTitle(draft.preset, draft.title)
                    val bodyMd = IssueGatewayClient.buildLocalMarkdownBody(draft, uploaded)
                    val directAttempt = runCatching {
                        val url = repo.githubOAuth.createIssue(
                            token = oauthToken,
                            title = finalTitle,
                            bodyText = bodyMd,
                            labels = draft.preset.labels,
                            repoSlug = draft.preset.repoSlug,
                        )
                        val num = url.substringAfterLast("/issues/", "").toIntOrNull()
                        IssueSubmissionResult(
                            issueNumber = num,
                            issueUrl = url,
                            repoSlug = draft.preset.repoSlug,
                            submittedViaGithubAccount = true,
                        )
                    }
                    if (directAttempt.isSuccess) {
                        directAttempt.getOrThrow()
                    } else if (issueGateway.isConfigured) {
                        // Fallback trasparente al Cloudflare Worker se il token OAuth è scaduto o senza permessi
                        issueGateway.createIssueViaGateway(draft, uploaded)
                    } else {
                        throw directAttempt.exceptionOrNull()!!
                    }
                } else {
                    issueGateway.createIssueViaGateway(draft, uploaded)
                }
            }

            outcome.onSuccess { res ->
                _issueSubmitState.value = IssueSubmitState(
                    submitting = false,
                    stageLabel = "Segnalazione inviata!",
                    progress = 1f,
                    result = res,
                )
                val suffix = res.issueNumber?.let { " #$it" }.orEmpty()
                _statusBanner.value = "Segnalazione$suffix inviata con successo!"
            }.onFailure { err ->
                _issueSubmitState.value = IssueSubmitState(
                    submitting = false,
                    error = err.message ?: "Errore durante l'invio della segnalazione.",
                )
            }
        }
    }

    fun createNativeIssue(
        title: String,
        body: String,
        labels: List<String>,
        targetRepo: String = "Carloj005/UNINA-INFORMATICA",
        onResult: (Result<String>) -> Unit,
    ) {
        viewModelScope.launch {
            val token = repo.tokenStore.getGithubToken()
            if (token.isNullOrBlank()) {
                onResult(Result.failure(IllegalStateException("Non autenticato su GitHub")))
                return@launch
            }
            val res = runCatching { repo.githubOAuth.createIssue(token, title, body, labels, targetRepo) }
            onResult(res)
        }
    }

    fun syncBackupToGist() {
        viewModelScope.launch {
            val token = repo.tokenStore.getGithubToken()
            if (token.isNullOrBlank()) {
                _oauthMessage.value = "Accedi prima con GitHub per sincronizzare su Gist privato."
                return@launch
            }
            _oauthMessage.value = "Caricamento backup su Gist privato..."
            runCatching {
                val backupJson = repo.exportBackupJson()
                val gid = repo.githubOAuth.uploadPrivateGistBackup(token, profile.value.backupGistId, backupJson)
                repo.prefs.updateProfile { it.copy(backupGistId = gid) }
                gid
            }.onSuccess {
                _oauthMessage.value = "Backup sincronizzato su Gist privato!"
            }.onFailure { err ->
                _oauthMessage.value = "Errore sync Gist: ${err.message}"
            }
        }
    }

    fun restoreBackupFromGist() {
        viewModelScope.launch {
            val token = repo.tokenStore.getGithubToken()
            if (token.isNullOrBlank()) {
                _oauthMessage.value = "Accedi prima con GitHub."
                return@launch
            }
            _oauthMessage.value = "Ripristino backup da Gist privato..."
            runCatching {
                val (gid, content) = repo.githubOAuth.downloadPrivateGistBackup(token, profile.value.backupGistId)
                repo.importBackupJson(content)
                repo.prefs.updateProfile { it.copy(backupGistId = gid) }
            }.onSuccess {
                _oauthMessage.value = "Profilo, libretto e progressi ripristinati da Gist!"
                refreshWidgets()
            }.onFailure { err ->
                _oauthMessage.value = "Errore ripristino Gist: ${err.message}"
            }
        }
    }

    fun exportLocalBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val jsonText = repo.exportBackupJson()
                val out = context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("Impossibile scrivere nel file selezionato.")
                out.use { it.write(jsonText.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                _statusBanner.value = "Backup JSON salvato correttamente."
            }.onFailure { err ->
                _statusBanner.value = "Errore export backup: ${err.message}"
            }
        }
    }

    fun importLocalBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("File vuoto")
                repo.importBackupJson(text)
            }.onSuccess {
                _statusBanner.value = "Backup JSON ripristinato!"
                refreshWidgets()
            }.onFailure { err ->
                _statusBanner.value = "Errore import backup: ${err.message}"
            }
        }
    }

    // Firebase Auth (Google) + Cloud Firestore Spark Free Tier (1 doc users/{uid})
    private fun scheduleCloudAutoSync() {
        if (!firebaseCloud.isConfigured(app) || firebaseCloud.currentAccount(app) == null) return
        cloudAutoSyncJob?.cancel()
        cloudAutoSyncJob = viewModelScope.launch {
            delay(20_000L)
            if (!firebaseCloud.isConfigured(app) || firebaseCloud.currentAccount(app) == null) return@launch
            runCatching {
                val backupJson = repo.exportBackupJson()
                firebaseCloud.uploadBackup(app, backupJson, BuildConfig.VERSION_CODE).getOrThrow()
            }.onSuccess { syncedAtMs ->
                repo.prefs.updateProfile { it.copy(lastCloudSyncAtMs = syncedAtMs) }
                _googleCloudState.value = _googleCloudState.value.copy(lastSyncAtMs = syncedAtMs)
            }
        }
    }

    fun signInWithGoogle(
        activityContext: Context,
        onCompleted: ((restoredExistingBackup: Boolean) -> Unit)? = null,
    ) {
        if (_googleCloudState.value.busy) return
        if (!firebaseCloud.isConfigured(app)) {
            _googleCloudState.value = _googleCloudState.value.copy(
                isConfigured = false,
                busy = false,
                message = null,
                error = "Configurazione Firebase non presente in questa build.",
            )
            return
        }
        viewModelScope.launch {
            _googleCloudState.value = _googleCloudState.value.copy(
                isConfigured = true,
                busy = true,
                message = "Accesso con Google...",
                error = null,
            )
            val signInRes = firebaseCloud.signInWithGoogle(activityContext)
            if (signInRes.isFailure) {
                val err = signInRes.exceptionOrNull()
                val isCancelled = err is GoogleSignInCancelledException
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    message = null,
                    error = if (isCancelled) null else (err?.message ?: "Accesso Google non riuscito."),
                )
                return@launch
            }
            val account = signInRes.getOrThrow()
            repo.prefs.updateProfile {
                it.copy(
                    googleEmail = account.email,
                    googleDisplayName = account.displayName,
                )
            }
            _googleCloudState.value = _googleCloudState.value.copy(
                isSignedIn = true,
                email = account.email,
                displayName = account.displayName,
                message = "Verifica backup sul cloud...",
                error = null,
            )

            val downloadRes = firebaseCloud.downloadBackup(app)
            if (downloadRes.isFailure) {
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    message = null,
                    error = "Connesso, ma lettura cloud non riuscita: ${downloadRes.exceptionOrNull()?.message ?: "riprova."}",
                )
                onCompleted?.invoke(false)
                return@launch
            }

            val remoteJson = downloadRes.getOrNull()
            if (!remoteJson.isNullOrBlank()) {
                runCatching {
                    repo.importBackupJson(remoteJson)
                    val nowMs = System.currentTimeMillis()
                    repo.prefs.updateProfile {
                        it.copy(
                            googleEmail = account.email,
                            googleDisplayName = account.displayName,
                            lastCloudSyncAtMs = nowMs,
                        )
                    }
                    nowMs
                }.onSuccess { nowMs ->
                    refreshWidgets()
                    _googleCloudState.value = _googleCloudState.value.copy(
                        busy = false,
                        lastSyncAtMs = nowMs,
                        message = "Connesso! Profilo, libretto e progressi ripristinati dal cloud.",
                        error = null,
                    )
                    onCompleted?.invoke(true)
                }.onFailure { err ->
                    _googleCloudState.value = _googleCloudState.value.copy(
                        busy = false,
                        message = null,
                        error = "Backup cloud non ripristinabile: ${err.message ?: "formato non valido."}",
                    )
                    onCompleted?.invoke(false)
                }
            } else {
                val uploadRes = runCatching {
                    val localJson = repo.exportBackupJson()
                    firebaseCloud.uploadBackup(app, localJson, BuildConfig.VERSION_CODE).getOrThrow()
                }
                uploadRes.onSuccess { syncedAtMs ->
                    repo.prefs.updateProfile { it.copy(lastCloudSyncAtMs = syncedAtMs) }
                    _googleCloudState.value = _googleCloudState.value.copy(
                        busy = false,
                        lastSyncAtMs = syncedAtMs,
                        message = "Connesso! Backup iniziale salvato su Firebase Cloud.",
                        error = null,
                    )
                }.onFailure { err ->
                    _googleCloudState.value = _googleCloudState.value.copy(
                        busy = false,
                        message = null,
                        error = "Connesso, ma primo salvataggio cloud fallito: ${err.message ?: "riprova."}",
                    )
                }
                onCompleted?.invoke(false)
            }
        }
    }

    fun syncBackupToFirebase() {
        if (_googleCloudState.value.busy) return
        if (!firebaseCloud.isConfigured(app) || firebaseCloud.currentAccount(app) == null) {
            _googleCloudState.value = _googleCloudState.value.copy(
                error = "Accedi prima con Google per salvare su Cloud.",
                message = null,
            )
            return
        }
        viewModelScope.launch {
            _googleCloudState.value = _googleCloudState.value.copy(
                busy = true,
                message = "Salvataggio su Firebase Cloud...",
                error = null,
            )
            runCatching {
                val backupJson = repo.exportBackupJson()
                firebaseCloud.uploadBackup(app, backupJson, BuildConfig.VERSION_CODE).getOrThrow()
            }.onSuccess { syncedAtMs ->
                repo.prefs.updateProfile { it.copy(lastCloudSyncAtMs = syncedAtMs) }
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    lastSyncAtMs = syncedAtMs,
                    message = "Backup salvato su Firebase Cloud!",
                    error = null,
                )
            }.onFailure { err ->
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    message = null,
                    error = "Errore salvataggio cloud: ${err.message ?: "riprova."}",
                )
            }
        }
    }

    fun restoreBackupFromFirebase() {
        if (_googleCloudState.value.busy) return
        if (!firebaseCloud.isConfigured(app) || firebaseCloud.currentAccount(app) == null) {
            _googleCloudState.value = _googleCloudState.value.copy(
                error = "Accedi prima con Google.",
                message = null,
            )
            return
        }
        viewModelScope.launch {
            _googleCloudState.value = _googleCloudState.value.copy(
                busy = true,
                message = "Ripristino da Firebase Cloud...",
                error = null,
            )
            val res = firebaseCloud.downloadBackup(app)
            if (res.isFailure) {
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    message = null,
                    error = "Errore lettura cloud: ${res.exceptionOrNull()?.message ?: "riprova."}",
                )
                return@launch
            }
            val remoteJson = res.getOrNull()
            if (remoteJson.isNullOrBlank()) {
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    message = "Nessun backup trovato sul tuo account Google.",
                    error = null,
                )
                return@launch
            }
            runCatching {
                repo.importBackupJson(remoteJson)
                val nowMs = System.currentTimeMillis()
                repo.prefs.updateProfile { it.copy(lastCloudSyncAtMs = nowMs) }
                nowMs
            }.onSuccess { nowMs ->
                refreshWidgets()
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    lastSyncAtMs = nowMs,
                    message = "Profilo, libretto e progressi ripristinati dal cloud!",
                    error = null,
                )
            }.onFailure { err ->
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    message = null,
                    error = "Errore ripristino cloud: ${err.message ?: "formato non valido."}",
                )
            }
        }
    }

    fun signOutGoogle() {
        cloudAutoSyncJob?.cancel()
        viewModelScope.launch {
            firebaseCloud.signOut(app)
            repo.prefs.updateProfile {
                it.copy(
                    googleEmail = "",
                    googleDisplayName = "",
                    lastCloudSyncAtMs = 0L,
                )
            }
            _googleCloudState.value = GoogleCloudState(
                isConfigured = firebaseCloud.isConfigured(app),
                isSignedIn = false,
                message = "Account Google disconnesso.",
            )
        }
    }

    fun deleteGoogleAccountAndData() {
        if (_googleCloudState.value.busy) return
        cloudAutoSyncJob?.cancel()
        viewModelScope.launch {
            _googleCloudState.value = _googleCloudState.value.copy(
                busy = true,
                message = "Eliminazione account e dati cloud...",
                error = null,
            )
            val res = firebaseCloud.deleteAccountAndCloudData(app)
            res.onSuccess {
                repo.prefs.updateProfile {
                    it.copy(
                        googleEmail = "",
                        googleDisplayName = "",
                        lastCloudSyncAtMs = 0L,
                    )
                }
                _googleCloudState.value = GoogleCloudState(
                    isConfigured = firebaseCloud.isConfigured(app),
                    isSignedIn = false,
                    message = "Account Google e dati cloud eliminati definitivamente.",
                )
                _statusBanner.value = "Account Google e dati cloud eliminati."
            }.onFailure { err ->
                _googleCloudState.value = _googleCloudState.value.copy(
                    busy = false,
                    message = null,
                    error = err.message ?: "Eliminazione account non riuscita.",
                )
            }
        }
    }

    // In-app GitHub Releases Auto-Updater con verifica URL trusted e SHA-256
    fun downloadAndInstallUpdate(context: Context = app) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (_apkDownload.value.downloading) return
        val rel = appRelease.value
        if (!ContentHelpers.hasNewerRelease(rel, BuildConfig.VERSION_CODE)) return
        if (!ContentHelpers.isTrustedApkReleaseUrl(rel.apkUrl)) {
            _apkDownload.value = ApkDownloadState(
                downloading = false,
                error = "URL aggiornamento non attendibile. Scarica la release ufficiale da GitHub.",
            )
            return
        }
        val appContext = app.applicationContext
        viewModelScope.launch {
            _apkDownload.value = ApkDownloadState(downloading = true, progressPct = 0)
            runCatching {
                val safeName = ContentHelpers.safeUpdateApkFileName(rel.tagName)
                val outFile = File(File(appContext.cacheDir, "updates").apply { mkdirs() }, safeName)
                val actualSha = repo.api.downloadFile(rel.apkUrl, outFile) { done, total ->
                    if (total > 0) {
                        _apkDownload.value = ApkDownloadState(
                            downloading = true,
                            progressPct = ((done * 100) / total).toInt().coerceIn(0, 100),
                        )
                    }
                }
                if (rel.sha256.isNotBlank() && !actualSha.equals(rel.sha256, ignoreCase = true)) {
                    outFile.delete()
                    error("Verifica integrità SHA-256 fallita!")
                }
                outFile
            }.onSuccess { apkFile ->
                _apkDownload.value = ApkDownloadState(downloading = false, progressPct = 100)
                SystemIntents.installApk(appContext, apkFile)
            }.onFailure { err ->
                _apkDownload.value = ApkDownloadState(downloading = false, error = err.message ?: "Download fallito")
            }
        }
    }
}
