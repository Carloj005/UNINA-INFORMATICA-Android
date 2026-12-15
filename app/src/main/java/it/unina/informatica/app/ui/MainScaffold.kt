package it.unina.informatica.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.repository.CareerCalculator
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.screens.AgendaScreen
import it.unina.informatica.app.ui.screens.ArchiveScreen
import it.unina.informatica.app.ui.screens.CampusMapsScreen
import it.unina.informatica.app.ui.screens.CareerScreen
import it.unina.informatica.app.ui.screens.CommunityScreen
import it.unina.informatica.app.ui.screens.CourseDetailScreen
import it.unina.informatica.app.ui.screens.CoursesScreen
import it.unina.informatica.app.ui.screens.FileViewerScreen
import it.unina.informatica.app.ui.screens.FlashcardsScreen
import it.unina.informatica.app.ui.screens.HomeScreen
import it.unina.informatica.app.ui.screens.HubScreen
import it.unina.informatica.app.ui.screens.OnboardingScreen
import it.unina.informatica.app.ui.screens.PomodoroScreen
import it.unina.informatica.app.ui.screens.ServicesStatusScreen
import it.unina.informatica.app.ui.screens.SettingsScreen

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Oggi", Icons.Rounded.Home),
    ARCHIVE("Archivio", Icons.Rounded.Folder),
    COURSES("Corsi", Icons.Rounded.School),
    AGENDA("Agenda", Icons.Rounded.CalendarMonth),
    HUB("Hub", Icons.Rounded.GridView),
}

private sealed interface OverlayRoute {
    data class CourseDetail(val course: CourseDto) : OverlayRoute
    data class FileViewer(val file: CatalogFile, val initialPage: Int? = null) : OverlayRoute
    data class Career(val initialTab: Int = 0) : OverlayRoute
    data class Maps(val initialQuery: String = "") : OverlayRoute
    data class Flashcards(val file: CatalogFile) : OverlayRoute
    data object Pomodoro : OverlayRoute
    data class Community(
        val title: String = "",
        val body: String = "",
        val isAppBetaFeedback: Boolean = false,
    ) : OverlayRoute
    data object Status : OverlayRoute
    data object Settings : OverlayRoute
}

@Composable
fun MainAppHost(vm: AppStateViewModel) {
    val context = LocalContext.current
    val profileLoaded by vm.profileLoaded.collectAsState()
    val profile by vm.profile.collectAsState()
    val catalog by vm.catalogPayload.collectAsState()
    val allFiles by vm.allFiles.collectAsState()
    val calendar by vm.calendarPayload.collectAsState()
    val schedule by vm.schedulePayload.collectAsState()
    val campusPlaces by vm.campusPlaces.collectAsState()
    val graduationRules by vm.graduationRules.collectAsState()
    val community by vm.community.collectAsState()
    val appRelease by vm.appRelease.collectAsState()
    val dietiStatus by vm.dietiStatus.collectAsState()
    val offlineFiles by vm.offlineFiles.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val readingProgress by vm.readingProgress.collectAsState()
    val completedChecklist by vm.completedChecklist.collectAsState()
    val studySessions by vm.studySessions.collectAsState()
    val flashcardProgress by vm.flashcardProgress.collectAsState()
    val examRecords by vm.examRecords.collectAsState()
    val isSyncing by vm.isSyncing.collectAsState()
    val statusBanner by vm.statusBanner.collectAsState()
    val searchResults by vm.searchResults.collectAsState()
    val fullTextResults by vm.fullTextResults.collectAsState()
    val pomodoro by vm.pomodoro.collectAsState()
    val devicePrompt by vm.devicePrompt.collectAsState()
    val oauthMessage by vm.oauthMessage.collectAsState()
    val apkDownload by vm.apkDownload.collectAsState()
    val pendingShare by vm.pendingShare.collectAsState()
    val pendingDest by vm.pendingDestination.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTabIdx by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<OverlayRoute?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(profileLoaded, profile.onboardingDone) {
        if (profileLoaded && profile.onboardingDone && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearStatusBanner()
    }

    // Gestione App Shortcuts e click notifiche
    LaunchedEffect(pendingDest) {
        val dest = vm.consumeDestination() ?: return@LaunchedEffect
        when (dest) {
            "home" -> { overlay = null; currentTabIdx = MainTab.HOME.ordinal }
            "archive" -> { overlay = null; currentTabIdx = MainTab.ARCHIVE.ordinal }
            "courses" -> { overlay = null; currentTabIdx = MainTab.COURSES.ordinal }
            "agenda" -> { overlay = null; currentTabIdx = MainTab.AGENDA.ordinal }
            "maps" -> overlay = OverlayRoute.Maps()
            "career" -> overlay = OverlayRoute.Career(0)
            "status" -> overlay = OverlayRoute.Status
        }
    }

    // Gestione Android Share Sheet -> apre Community/Issue precompilata
    LaunchedEffect(pendingShare) {
        val shared = pendingShare ?: return@LaunchedEffect
        val draftTitle = shared.title.ifBlank { "[Materiale] Contributo da Android" }
        val draftBody = buildString {
            if (shared.text.isNotBlank()) appendLine(shared.text)
            if (shared.fileUri != null) {
                appendLine()
                appendLine("File selezionato su Android: ${shared.fileUri.lastPathSegment ?: shared.fileUri} (${shared.mimeType})")
                appendLine("Nota: trascina/allega il file nella pagina GitHub se stai aprendo la Issue nel browser.")
            }
        }
        overlay = OverlayRoute.Community(draftTitle, draftBody)
        vm.clearIncomingShare()
    }

    if (!profileLoaded) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }

    if (!profile.onboardingDone) {
        OnboardingScreen(
            courses = catalog.courses,
            onFinish = { year, channel, pinned ->
                vm.completeOnboarding(year, channel, pinned)
            },
        )
        return
    }

    val openCourseByName: (String) -> Unit = { name ->
        val found = catalog.courses.firstOrNull { it.name.equals(name, true) }
            ?: catalog.courses.firstOrNull { it.name.contains(name, true) || name.contains(it.name, true) }
        if (found != null) {
            overlay = OverlayRoute.CourseDetail(found)
        } else {
            overlay = null
            currentTabIdx = MainTab.COURSES.ordinal
        }
    }

    val currentOverlay = overlay
    BackHandler(enabled = currentOverlay != null) {
        overlay = null
    }
    if (currentOverlay != null) {
        when (currentOverlay) {
            is OverlayRoute.CourseDetail -> {
                val courseFiles = remember(allFiles, currentOverlay.course.name) {
                    allFiles.filter { it.course == currentOverlay.course.name }
                }
                val offlinePaths = remember(offlineFiles) { offlineFiles.map { it.urlPath }.toSet() }
                CourseDetailScreen(
                    course = currentOverlay.course,
                    files = courseFiles,
                    calendar = calendar,
                    isPinned = currentOverlay.course.name in profile.pinnedCourses,
                    completedChecklist = completedChecklist,
                    offlinePaths = offlinePaths,
                    onBack = { overlay = null },
                    onTogglePin = { vm.togglePinnedCourse(currentOverlay.course.name) },
                    onToggleChecklist = { path -> vm.toggleChecklist(path, currentOverlay.course.name) },
                    onOpenFile = { f -> overlay = OverlayRoute.FileViewer(f) },
                    onOpenFlashcards = { f -> overlay = OverlayRoute.Flashcards(f) },
                    onStartPomodoroForCourse = { cName ->
                        vm.selectPomodoroCourse(cName)
                        overlay = OverlayRoute.Pomodoro
                    },
                    onOpenReportIssue = { t, b -> overlay = OverlayRoute.Community(t, b) },
                )
            }
            is OverlayRoute.FileViewer -> {
                FileViewerScreen(
                    file = currentOverlay.file,
                    initialPage = currentOverlay.initialPage,
                    pdfDarkMode = profile.pdfDarkMode,
                    repo = vm.repo,
                    onTogglePdfDarkMode = { vm.setPdfDarkMode(it) },
                    onSwitchFile = { other -> overlay = OverlayRoute.FileViewer(other, null) },
                    onBack = { overlay = null },
                )
            }
            is OverlayRoute.Career -> {
                CareerScreen(
                    courses = catalog.courses,
                    examRecords = examRecords,
                    rules = graduationRules,
                    initialTab = currentOverlay.initialTab,
                    onSaveExam = vm::saveExamGrade,
                    onDeleteExam = vm::removeExamGrade,
                    onBack = { overlay = null },
                )
            }
            is OverlayRoute.Maps -> {
                CampusMapsScreen(
                    campusData = campusPlaces,
                    initialQuery = currentOverlay.initialQuery,
                    onBack = { overlay = null },
                )
            }
            is OverlayRoute.Flashcards -> {
                FlashcardsScreen(
                    sourceFile = currentOverlay.file,
                    repo = vm.repo,
                    masteredMap = flashcardProgress,
                    onMarkCard = vm::setFlashcardMastered,
                    onBack = { overlay = null },
                )
            }
            OverlayRoute.Pomodoro -> {
                PomodoroScreen(
                    state = pomodoro,
                    courses = catalog.courses,
                    sessions = studySessions,
                    onSelectCourse = vm::selectPomodoroCourse,
                    onSetDuration = vm::setPomodoroDuration,
                    onToggle = vm::togglePomodoro,
                    onReset = vm::resetPomodoro,
                    onBack = { overlay = null },
                )
            }
            is OverlayRoute.Community -> {
                val repoSlug = if (currentOverlay.isAppBetaFeedback) {
                    "Carloj005/UNINA-INFORMATICA-Android"
                } else {
                    "Carloj005/UNINA-INFORMATICA"
                }
                CommunityScreen(
                    community = community,
                    isGithubLoggedIn = vm.isGithubLoggedIn(),
                    prefillTitle = currentOverlay.title,
                    prefillBody = currentOverlay.body,
                    isAppBetaFeedback = currentOverlay.isAppBetaFeedback,
                    onCreateNativeIssue = { title, body, labels, onDone ->
                        vm.createNativeIssue(title, body, labels, repoSlug, onDone)
                    },
                    onBack = { overlay = null },
                )
            }
            OverlayRoute.Status -> {
                ServicesStatusScreen(
                    status = dietiStatus,
                    onRefresh = { vm.refreshAll(force = true) },
                    onBack = { overlay = null },
                )
            }
            OverlayRoute.Settings -> {
                SettingsScreen(
                    profile = profile,
                    appRelease = appRelease,
                    apkDownload = apkDownload,
                    isGithubLoggedIn = vm.isGithubLoggedIn(),
                    devicePrompt = devicePrompt,
                    oauthMessage = oauthMessage,
                    onUpdateAcademic = vm::updateAcademicProfile,
                    onSetThemeMode = vm::setThemeMode,
                    onSetDynamicColor = vm::setDynamicColor,
                    onSetAmoledDark = vm::setAmoledDark,
                    onUpdateNotifPrefs = vm::updateNotificationPrefs,
                    onStartGithubLogin = vm::startGithubDeviceFlow,
                    onDisconnectGithub = vm::disconnectGithub,
                    onSyncGist = vm::syncBackupToGist,
                    onRestoreGist = vm::restoreBackupFromGist,
                    onExportLocalBackup = { uri -> vm.exportLocalBackupToUri(context, uri) },
                    onImportLocalBackup = { uri -> vm.importLocalBackupFromUri(context, uri) },
                    onInstallUpdate = { vm.downloadAndInstallUpdate(context) },
                    onOpenBetaFeedback = {
                        overlay = OverlayRoute.Community(
                            title = "[Beta v${BuildConfig.VERSION_NAME}] ",
                            body = SystemIntents.buildBetaDiagnosticsBody(),
                            isAppBetaFeedback = true,
                        )
                    },
                    onBack = { overlay = null },
                )
            }
        }
        return
    }

    val careerSummary = remember(examRecords, graduationRules) {
        CareerCalculator.calculate(
            examRecords.map { ExamRecordBackup(it.courseName, it.cfu, it.grade, it.dateIso, it.isElective) },
            graduationRules,
        )
    }
    val oralMdFiles = remember(allFiles) {
        allFiles.filter { it.isMarkdown && it.cat.contains("orale", ignoreCase = true) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = currentTabIdx == idx,
                        onClick = { currentTabIdx = idx },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (MainTab.entries[currentTabIdx]) {
                MainTab.HOME -> HomeScreen(
                    profile = profile,
                    catalog = catalog,
                    allFiles = allFiles,
                    calendar = calendar,
                    schedule = schedule,
                    dietiStatus = dietiStatus,
                    readingProgress = readingProgress,
                    appRelease = appRelease,
                    apkDownload = apkDownload,
                    isSyncing = isSyncing,
                    onRefresh = { vm.refreshAll(force = true) },
                    onOpenCourse = openCourseByName,
                    onOpenFile = { f, pg -> overlay = OverlayRoute.FileViewer(f, pg) },
                    onOpenAgenda = { currentTabIdx = MainTab.AGENDA.ordinal },
                    onOpenStatus = { overlay = OverlayRoute.Status },
                    onInstallUpdate = { vm.downloadAndInstallUpdate(context) },
                    onOpenBetaFeedback = {
                        overlay = OverlayRoute.Community(
                            title = "[Beta v${BuildConfig.VERSION_NAME}] ",
                            body = SystemIntents.buildBetaDiagnosticsBody(),
                            isAppBetaFeedback = true,
                        )
                    },
                    onDismissBetaBanner = vm::dismissBetaBanner,
                )
                MainTab.ARCHIVE -> ArchiveScreen(
                    allFiles = allFiles,
                    searchResults = searchResults,
                    fullTextResults = fullTextResults,
                    offlineFiles = offlineFiles,
                    favorites = favorites,
                    onSearch = vm::runSearch,
                    onOpenFile = { f, pg -> overlay = OverlayRoute.FileViewer(f, pg) },
                    onToggleFavorite = vm::toggleFavorite,
                    onDeleteOffline = vm::deleteOfflineFile,
                )
                MainTab.COURSES -> CoursesScreen(
                    courses = catalog.courses,
                    pinnedCourses = profile.pinnedCourses,
                    onTogglePin = vm::togglePinnedCourse,
                    onOpenCourse = { c -> overlay = OverlayRoute.CourseDetail(c) },
                )
                MainTab.AGENDA -> AgendaScreen(
                    profile = profile,
                    calendar = calendar,
                    schedule = schedule,
                    onToggleSaveExam = vm::toggleSavedExam,
                    onOpenRoomOnMap = { roomId -> overlay = OverlayRoute.Maps(roomId) },
                    onOpenCourse = openCourseByName,
                )
                MainTab.HUB -> HubScreen(
                    profile = profile,
                    careerSummary = careerSummary,
                    dietiStatus = dietiStatus,
                    community = community,
                    oralFiles = oralMdFiles,
                    onOpenCareer = { tab -> overlay = OverlayRoute.Career(tab) },
                    onOpenMaps = { overlay = OverlayRoute.Maps() },
                    onOpenPomodoro = { overlay = OverlayRoute.Pomodoro },
                    onOpenFlashcards = { f -> overlay = OverlayRoute.Flashcards(f) },
                    onOpenCommunity = { overlay = OverlayRoute.Community() },
                    onOpenBetaFeedback = {
                        overlay = OverlayRoute.Community(
                            title = "[Beta v${BuildConfig.VERSION_NAME}] ",
                            body = SystemIntents.buildBetaDiagnosticsBody(),
                            isAppBetaFeedback = true,
                        )
                    },
                    onOpenStatus = { overlay = OverlayRoute.Status },
                    onOpenSettings = { overlay = OverlayRoute.Settings },
                )
            }
        }
    }
}
