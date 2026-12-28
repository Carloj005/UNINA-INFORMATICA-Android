package it.unina.informatica.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.remote.IssuePreset
import it.unina.informatica.app.data.repository.AppChangelog
import it.unina.informatica.app.data.repository.CareerCalculator
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.PortalDeepLink
import it.unina.informatica.app.data.repository.ReleaseChangelog
import it.unina.informatica.app.ui.components.ChangelogPopupDialog
import it.unina.informatica.app.ui.screens.AgendaScreen
import it.unina.informatica.app.ui.screens.ArchiveFilterRequest
import it.unina.informatica.app.ui.screens.ArchiveScreen
import it.unina.informatica.app.ui.screens.CampusMapsScreen
import it.unina.informatica.app.ui.screens.CareerScreen
import it.unina.informatica.app.ui.screens.CommunityScreen
import it.unina.informatica.app.ui.screens.CourseDetailScreen
import it.unina.informatica.app.ui.screens.CoursesScreen
import it.unina.informatica.app.ui.screens.ExamPathScreen
import it.unina.informatica.app.ui.screens.FileViewerScreen
import it.unina.informatica.app.ui.screens.FirstRunFlowScreen
import it.unina.informatica.app.ui.screens.FlashcardsScreen
import it.unina.informatica.app.ui.screens.HomeScreen
import it.unina.informatica.app.ui.screens.HubScreen
import it.unina.informatica.app.ui.screens.PomodoroScreen
import it.unina.informatica.app.ui.screens.ServicesStatusScreen
import it.unina.informatica.app.ui.screens.SettingsScreen
import it.unina.informatica.app.ui.screens.showcase.AppShowcaseScreen
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.LocalDesignColors

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Oggi", Icons.Rounded.Home),
    ARCHIVE("Archivio", Icons.Rounded.Folder),
    COURSES("Corsi", Icons.Rounded.School),
    AGENDA("Agenda", Icons.Rounded.CalendarMonth),
    HUB("Hub", Icons.Rounded.GridView),
}

@Composable
fun MainAppHost(vm: AppStateViewModel) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val ext = LocalDesignColors.current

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
    val toolsPayload by vm.toolsPayload.collectAsState()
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
    val googleCloudState by vm.googleCloudState.collectAsState()
    val apkDownload by vm.apkDownload.collectAsState()
    val issueSubmitState by vm.issueSubmitState.collectAsState()
    val pendingShare by vm.pendingShare.collectAsState()
    val pendingDest by vm.pendingDestination.collectAsState()
    val pendingDeepLink by vm.pendingDeepLink.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTabIdx by rememberSaveable { mutableIntStateOf(0) }
    var agendaInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var agendaTabNonce by rememberSaveable { mutableIntStateOf(0) }
    var pendingArchiveFilter by remember { mutableStateOf<ArchiveFilterRequest?>(null) }
    var manualChangelog by remember { mutableStateOf<ReleaseChangelog?>(null) }
    var manualChangelogIsUpdate by remember { mutableStateOf(false) }
    val overlayStack by vm.overlayStack.collectAsState()

    LaunchedEffect(currentTabIdx, overlayStack.lastOrNull()) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    fun pushOverlay(route: OverlayRoute) = vm.pushOverlay(route)
    fun replaceTopOverlay(route: OverlayRoute) = vm.replaceTopOverlay(route)
    fun popOverlay() = vm.popOverlay()
    fun openArchiveFiltered(req: ArchiveFilterRequest) {
        vm.clearOverlays()
        pendingArchiveFilter = req
        currentTabIdx = MainTab.ARCHIVE.ordinal
    }
    fun openCalendarReport() {
        vm.resetIssueSubmitState()
        pushOverlay(
            OverlayRoute.Community(
                title = "[Calendario] ",
                presetId = IssuePreset.PORTAL_ERROR.id,
            )
        )
    }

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
    LaunchedEffect(pendingDest, profileLoaded, profile.onboardingDone) {
        if (!profileLoaded || !profile.onboardingDone) return@LaunchedEffect
        val dest = vm.consumeDestination() ?: return@LaunchedEffect
        when (dest) {
            "home" -> { vm.clearOverlays(); currentTabIdx = MainTab.HOME.ordinal }
            "archive" -> { vm.clearOverlays(); currentTabIdx = MainTab.ARCHIVE.ordinal }
            "courses" -> { vm.clearOverlays(); currentTabIdx = MainTab.COURSES.ordinal }
            "agenda" -> {
                vm.clearOverlays()
                agendaInitialTab = 0
                agendaTabNonce++
                currentTabIdx = MainTab.AGENDA.ordinal
            }
            "schedule" -> {
                vm.clearOverlays()
                agendaInitialTab = 1
                agendaTabNonce++
                currentTabIdx = MainTab.AGENDA.ordinal
            }
            "maps" -> { vm.clearOverlays(); pushOverlay(OverlayRoute.Maps()) }
            "career" -> { vm.clearOverlays(); pushOverlay(OverlayRoute.Career(0)) }
            "pomodoro" -> { vm.clearOverlays(); pushOverlay(OverlayRoute.Pomodoro) }
            "status" -> { vm.clearOverlays(); pushOverlay(OverlayRoute.Status) }
        }
    }

    // Gestione Deep Link dal Portale Web GitHub Pages
    LaunchedEffect(pendingDeepLink, profileLoaded, profile.onboardingDone, catalog.courses.size, isSyncing) {
        if (!profileLoaded || !profile.onboardingDone) return@LaunchedEffect
        val link = pendingDeepLink ?: return@LaunchedEffect
        if (link is PortalDeepLink.Courses && link.course.isNotBlank() && catalog.courses.isEmpty() && isSyncing) {
            return@LaunchedEffect
        }
        vm.consumeDeepLink()
        when (link) {
            PortalDeepLink.Home -> {
                vm.clearOverlays()
                currentTabIdx = MainTab.HOME.ordinal
            }
            is PortalDeepLink.Archive -> {
                openArchiveFiltered(
                    ArchiveFilterRequest(
                        cat = link.cat.ifBlank { "Tutti" },
                        yearGroup = link.yearGroup.ifBlank { "Tutti" },
                        course = link.course,
                        subpath = link.subpath,
                        query = link.query,
                        prof = link.prof,
                    )
                )
            }
            is PortalDeepLink.Courses -> {
                vm.clearOverlays()
                currentTabIdx = MainTab.COURSES.ordinal
                if (link.course.isNotBlank()) {
                    val found = catalog.courses.firstOrNull { it.name.equals(link.course, ignoreCase = true) }
                        ?: catalog.courses.firstOrNull {
                            it.name.contains(link.course, ignoreCase = true) ||
                                link.course.contains(it.name, ignoreCase = true)
                        }
                    if (found != null) {
                        pushOverlay(OverlayRoute.CourseDetail(found))
                    }
                }
            }
            PortalDeepLink.CalendarExams -> {
                vm.clearOverlays()
                agendaInitialTab = 0
                agendaTabNonce++
                currentTabIdx = MainTab.AGENDA.ordinal
            }
            PortalDeepLink.Maps -> {
                vm.clearOverlays()
                pushOverlay(OverlayRoute.Maps())
            }
        }
    }

    // Gestione Android Share Sheet -> apre Community/Issue precompilata con eventuale file già allegato
    LaunchedEffect(pendingShare, profileLoaded, profile.onboardingDone) {
        if (!profileLoaded || !profile.onboardingDone) return@LaunchedEffect
        val shared = pendingShare ?: return@LaunchedEffect
        val draftTitle = shared.title.ifBlank { "" }
        val draftBody = shared.text.trim()
        vm.resetIssueSubmitState()
        pushOverlay(
            OverlayRoute.Community(
                title = draftTitle,
                body = draftBody,
                presetId = IssuePreset.SHARE_MATERIAL.id,
                initialAttachmentUris = shared.fileUris,
            )
        )
        vm.clearIncomingShare()
    }

    if (!profileLoaded) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }

    if (!profile.onboardingDone) {
        FirstRunFlowScreen(
            initialIntroSeen = profile.introSeen,
            courses = catalog.courses,
            isSyncing = isSyncing,
            googleCloudState = googleCloudState,
            isGithubLoggedIn = vm.isGithubLoggedIn(),
            githubUsername = profile.githubUsername,
            devicePrompt = devicePrompt,
            oauthMessage = oauthMessage,
            onMarkIntroSeen = vm::markIntroSeen,
            onSignInWithGoogle = { onCompleted -> vm.signInWithGoogle(context, onCompleted) },
            onStartGithubLogin = vm::startGithubDeviceFlow,
            onRestoreGithubGist = vm::restoreBackupFromGist,
            onRetrySync = { vm.refreshAll(force = true) },
            onFinishAcademic = { year, channel, pinned ->
                vm.completeOnboarding(year, channel, pinned)
            },
        )
        return
    }

    val openCourseByName: (String) -> Unit = { name ->
        val found = catalog.courses.firstOrNull { it.name.equals(name, true) }
            ?: catalog.courses.firstOrNull { it.name.contains(name, true) || name.contains(it.name, true) }
        if (found != null) {
            pushOverlay(OverlayRoute.CourseDetail(found))
        } else {
            vm.clearOverlays()
            currentTabIdx = MainTab.COURSES.ordinal
        }
    }

    val passedCourseNames = remember(examRecords) { examRecords.map { it.courseName }.toSet() }
    val careerSummary = remember(examRecords, graduationRules) {
        CareerCalculator.calculate(
            examRecords.map { ExamRecordBackup(it.courseName, it.cfu, it.grade, it.dateIso, it.isElective) },
            graduationRules,
        )
    }
    val oralMdFiles = remember(allFiles) {
        allFiles
            .filter { it.isMarkdown && it.cat.contains("orale", ignoreCase = true) }
            .sortedWith(
                compareByDescending<CatalogFile> {
                    it.name.contains("rispost", ignoreCase = true) || it.name.contains("riccio", ignoreCase = true)
                }.thenBy { it.course }
            )
    }

    val openBetaFeedback = {
        vm.resetIssueSubmitState()
        pushOverlay(
            OverlayRoute.Community(
                isAppBetaFeedback = true,
                presetId = IssuePreset.BUG_APP.id,
            )
        )
    }

    BackHandler(enabled = overlayStack.isNotEmpty()) {
        popOverlay()
    }

    // Mantiene lo Scaffold montato sotto gli overlay così scroll, ricerca e filtri non vanno mai persi al Back
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = ext.nav,
                    tonalElevation = 0.dp,
                ) {
                    MainTab.entries.forEachIndexed { idx, tab ->
                        NavigationBarItem(
                            selected = currentTabIdx == idx,
                            onClick = { currentTabIdx = idx },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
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
                        onOpenFile = { f, pg -> pushOverlay(OverlayRoute.FileViewer(f, pg)) },
                        onRemoveReadingProgress = vm::removeReadingProgress,
                        onClearReadingProgress = vm::clearReadingProgress,
                        onOpenAgendaExams = {
                            agendaInitialTab = 0
                            agendaTabNonce++
                            currentTabIdx = MainTab.AGENDA.ordinal
                        },
                        onOpenAgendaSchedule = {
                            agendaInitialTab = 1
                            agendaTabNonce++
                            currentTabIdx = MainTab.AGENDA.ordinal
                        },
                        onOpenArchive = {
                            vm.clearOverlays()
                            currentTabIdx = MainTab.ARCHIVE.ordinal
                        },
                        onOpenArchiveFiltered = ::openArchiveFiltered,
                        onOpenRoomOnMap = { roomId -> pushOverlay(OverlayRoute.Maps(roomId)) },
                        onOpenStatus = { pushOverlay(OverlayRoute.Status) },
                        onInstallUpdate = { vm.downloadAndInstallUpdate(context) },
                        onPreviewUpdateChangelog = {
                            manualChangelog = AppChangelog.forAvailableUpdate(appRelease)
                            manualChangelogIsUpdate = true
                        },
                        onOpenBetaFeedback = openBetaFeedback,
                    )

                    MainTab.ARCHIVE -> ArchiveScreen(
                        allFiles = allFiles,
                        searchResults = searchResults,
                        fullTextResults = fullTextResults,
                        offlineFiles = offlineFiles,
                        favorites = favorites,
                        incomingFilter = pendingArchiveFilter,
                        onConsumeIncomingFilter = { pendingArchiveFilter = null },
                        onSearch = vm::runSearch,
                        onOpenFile = { f, pg -> pushOverlay(OverlayRoute.FileViewer(f, pg)) },
                        onToggleFavorite = vm::toggleFavorite,
                        onDeleteOffline = vm::deleteOfflineFile,
                        onDeleteOfflineCourse = vm::deleteOfflineFilesForCourse,
                        onClearAllOffline = vm::clearAllOfflineFiles,
                    )

                    MainTab.COURSES -> CoursesScreen(
                        courses = catalog.courses,
                        pinnedCourses = profile.pinnedCourses,
                        onTogglePin = vm::togglePinnedCourse,
                        onOpenCourse = { c -> pushOverlay(OverlayRoute.CourseDetail(c)) },
                    )

                    MainTab.AGENDA -> AgendaScreen(
                        profile = profile,
                        calendar = calendar,
                        schedule = schedule,
                        isSyncing = isSyncing,
                        onRefresh = { vm.refreshAll(force = true) },
                        initialTab = agendaInitialTab,
                        tabRequestNonce = agendaTabNonce,
                        onToggleSaveExam = vm::toggleSavedExam,
                        onOpenRoomOnMap = { roomId -> pushOverlay(OverlayRoute.Maps(roomId)) },
                        onOpenCourse = openCourseByName,
                        onOpenSettings = { pushOverlay(OverlayRoute.Settings) },
                        onReportCalendarError = ::openCalendarReport,
                    )

                    MainTab.HUB -> HubScreen(
                        profile = profile,
                        courses = catalog.courses,
                        allFiles = allFiles,
                        examRecords = examRecords,
                        graduationRules = graduationRules,
                        careerSummary = careerSummary,
                        dietiStatus = dietiStatus,
                        community = community,
                        oralFiles = oralMdFiles,
                        onOpenCareer = { tab -> pushOverlay(OverlayRoute.Career(tab)) },
                        onOpenMaps = { pushOverlay(OverlayRoute.Maps()) },
                        onOpenPomodoro = { pushOverlay(OverlayRoute.Pomodoro) },
                        onOpenFlashcards = { f -> pushOverlay(OverlayRoute.Flashcards(f)) },
                        onOpenFile = { f -> pushOverlay(OverlayRoute.FileViewer(f)) },
                        onOpenArchiveInfoGenerali = {
                            openArchiveFiltered(ArchiveFilterRequest(cat = "info-generali"))
                        },
                        onOpenCommunity = {
                            vm.resetIssueSubmitState()
                            pushOverlay(OverlayRoute.Community(presetId = IssuePreset.SHARE_MATERIAL.id))
                        },
                        onOpenBetaFeedback = openBetaFeedback,
                        onOpenStatus = { pushOverlay(OverlayRoute.Status) },
                        onOpenSettings = { pushOverlay(OverlayRoute.Settings) },
                    )
                }
            }
        }

        val currentOverlay = overlayStack.lastOrNull()
        if (currentOverlay != null) {
            val needsStatusBarPadding = currentOverlay !is OverlayRoute.CourseDetail &&
                currentOverlay !is OverlayRoute.FileViewer &&
                currentOverlay !is OverlayRoute.IntroReplay
            val needsNavBarPadding = currentOverlay !is OverlayRoute.CourseDetail &&
                currentOverlay !is OverlayRoute.FileViewer &&
                currentOverlay !is OverlayRoute.Flashcards &&
                currentOverlay !is OverlayRoute.IntroReplay
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (needsStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
                        .then(if (needsNavBarPadding) Modifier.navigationBarsPadding() else Modifier),
                ) {
                when (currentOverlay) {
                    is OverlayRoute.CourseDetail -> {
                        val courseFiles = remember(allFiles, currentOverlay.course.name) {
                            allFiles.filter { it.course == currentOverlay.course.name }
                        }
                        val courseTools = remember(toolsPayload, currentOverlay.course.name) {
                            toolsPayload.tools.filter {
                                it.course.equals(currentOverlay.course.name, ignoreCase = true) &&
                                    ContentHelpers.isSafeWebUrl(it.webUrl)
                            }
                        }
                        val offlinePaths = remember(offlineFiles) { offlineFiles.map { it.urlPath }.toSet() }
                        CourseDetailScreen(
                            course = currentOverlay.course,
                            files = courseFiles,
                            calendar = calendar,
                            courseTools = courseTools,
                            passedCourseNames = passedCourseNames,
                            isPinned = currentOverlay.course.name in profile.pinnedCourses,
                            completedChecklist = completedChecklist,
                            offlinePaths = offlinePaths,
                            favorites = favorites,
                            onBack = ::popOverlay,
                            onTogglePin = { vm.togglePinnedCourse(currentOverlay.course.name) },
                            onToggleChecklist = { path -> vm.toggleChecklist(path, currentOverlay.course.name) },
                            onToggleFavorite = vm::toggleFavorite,
                            onOpenFile = { f -> pushOverlay(OverlayRoute.FileViewer(f)) },
                            onOpenFlashcards = { f -> pushOverlay(OverlayRoute.Flashcards(f)) },
                            onStartPomodoroForCourse = { cName ->
                                vm.selectPomodoroCourse(cName)
                                pushOverlay(OverlayRoute.Pomodoro)
                            },
                            onOpenReportIssue = { t, b ->
                                vm.resetIssueSubmitState()
                                pushOverlay(
                                    OverlayRoute.Community(
                                        title = t,
                                        body = b,
                                        presetId = IssuePreset.SHARE_MATERIAL.id,
                                        prefillCourse = currentOverlay.course.name,
                                    )
                                )
                            },
                            onOpenReportTeams = { profName ->
                                vm.resetIssueSubmitState()
                                pushOverlay(
                                    OverlayRoute.Community(
                                        presetId = IssuePreset.TEAMS_CODE.id,
                                        prefillCourse = currentOverlay.course.name,
                                        prefillProf = profName,
                                    )
                                )
                            },
                        )
                    }

                    is OverlayRoute.FileViewer -> {
                        FileViewerScreen(
                            file = currentOverlay.file,
                            initialPage = currentOverlay.initialPage,
                            pdfDarkMode = profile.pdfDarkMode,
                            isFavorite = currentOverlay.file.urlPath in favorites,
                            repo = vm.repo,
                            onTogglePdfDarkMode = { vm.setPdfDarkMode(it) },
                            onToggleFavorite = { vm.toggleFavorite(currentOverlay.file.urlPath) },
                            onSwitchFile = { other -> replaceTopOverlay(OverlayRoute.FileViewer(other, null)) },
                            onBack = ::popOverlay,
                        )
                    }

                    is OverlayRoute.Career -> {
                        CareerScreen(
                            courses = catalog.courses,
                            examRecords = examRecords,
                            rules = graduationRules,
                            calendar = calendar,
                            profile = profile,
                            initialTab = currentOverlay.initialTab,
                            onSaveExam = vm::saveExamGrade,
                            onDeleteExam = vm::removeExamGrade,
                            onToggleSaveExam = vm::toggleSavedExam,
                            onOpenCourse = { c -> pushOverlay(OverlayRoute.CourseDetail(c)) },
                            onOpenExamPath = { c -> pushOverlay(OverlayRoute.ExamPath(c)) },
                            onBack = ::popOverlay,
                        )
                    }

                    is OverlayRoute.ExamPath -> {
                        ExamPathScreen(
                            course = currentOverlay.course,
                            courses = catalog.courses,
                            examRecords = examRecords,
                            rules = graduationRules,
                            onSaveExam = vm::saveExamGrade,
                            onDeleteExam = vm::removeExamGrade,
                            onOpenCourse = { c -> pushOverlay(OverlayRoute.CourseDetail(c)) },
                            onOpenExamPath = { c -> pushOverlay(OverlayRoute.ExamPath(c)) },
                            onBack = ::popOverlay,
                        )
                    }

                    is OverlayRoute.Maps -> {
                        CampusMapsScreen(
                            campusData = campusPlaces,
                            initialQuery = currentOverlay.initialQuery,
                            onBack = ::popOverlay,
                        )
                    }

                    is OverlayRoute.Flashcards -> {
                        FlashcardsScreen(
                            sourceFile = currentOverlay.file,
                            availableDecks = oralMdFiles,
                            repo = vm.repo,
                            masteredMap = flashcardProgress,
                            onSelectDeck = { other -> replaceTopOverlay(OverlayRoute.Flashcards(other)) },
                            onMarkCard = vm::setFlashcardMastered,
                            onResetDeck = { vm.clearFlashcardProgressForCourse(currentOverlay.file.course) },
                            onBack = ::popOverlay,
                        )
                    }

                    OverlayRoute.Pomodoro -> {
                        PomodoroScreen(
                            state = pomodoro,
                            courses = catalog.courses,
                            pinnedCourses = profile.pinnedCourses,
                            sessions = studySessions,
                            onSelectCourse = vm::selectPomodoroCourse,
                            onSetMode = vm::setPomodoroMode,
                            onSetDuration = vm::setPomodoroDuration,
                            onToggle = vm::togglePomodoro,
                            onReset = vm::resetPomodoro,
                            onBack = ::popOverlay,
                        )
                    }

                    is OverlayRoute.Community -> {
                        val resolvedPreset = when {
                            currentOverlay.presetId.isNotBlank() -> IssuePreset.fromId(currentOverlay.presetId)
                            currentOverlay.isAppBetaFeedback -> IssuePreset.BUG_APP
                            else -> IssuePreset.SHARE_MATERIAL
                        }
                        CommunityScreen(
                            community = community,
                            courses = catalog.courses,
                            isGithubLoggedIn = vm.isGithubLoggedIn(),
                            githubUsername = profile.githubUsername,
                            isGatewayConfigured = vm.issueGateway.isConfigured,
                            submitState = issueSubmitState,
                            initialPreset = resolvedPreset,
                            prefillTitle = currentOverlay.title,
                            prefillBody = currentOverlay.body,
                            prefillCourse = currentOverlay.prefillCourse,
                            prefillProf = currentOverlay.prefillProf,
                            prefillCategory = currentOverlay.prefillCategory,
                            initialAttachmentUris = currentOverlay.initialAttachmentUris,
                            onSubmitIssue = { draft, attachments ->
                                vm.submitIssueWithAttachments(context, draft, attachments)
                            },
                            onResetSubmitState = vm::resetIssueSubmitState,
                            onBack = {
                                vm.resetIssueSubmitState()
                                popOverlay()
                            },
                        )
                    }

                    OverlayRoute.Status -> {
                        ServicesStatusScreen(
                            status = dietiStatus,
                            isSyncing = isSyncing,
                            onRefresh = { vm.refreshAll(force = true) },
                            onReportCalendarError = ::openCalendarReport,
                            onBack = ::popOverlay,
                        )
                    }

                    OverlayRoute.Settings -> {
                        SettingsScreen(
                            profile = profile,
                            appRelease = appRelease,
                            apkDownload = apkDownload,
                            googleCloudState = googleCloudState,
                            isGithubLoggedIn = vm.isGithubLoggedIn(),
                            devicePrompt = devicePrompt,
                            oauthMessage = oauthMessage,
                            onUpdateAcademic = vm::updateAcademicProfile,
                            onSetThemeMode = vm::setThemeMode,
                            onSetDynamicColor = vm::setDynamicColor,
                            onSetAmoledDark = vm::setAmoledDark,
                            onUpdateNotifPrefs = vm::updateNotificationPrefs,
                            onSignInGoogle = { vm.signInWithGoogle(context) },
                            onSyncGoogleCloud = vm::syncBackupToFirebase,
                            onRestoreGoogleCloud = vm::restoreBackupFromFirebase,
                            onSignOutGoogle = vm::signOutGoogle,
                            onDeleteGoogleAccount = vm::deleteGoogleAccountAndData,
                            onStartGithubLogin = vm::startGithubDeviceFlow,
                            onDisconnectGithub = vm::disconnectGithub,
                            onSyncGist = vm::syncBackupToGist,
                            onRestoreGist = vm::restoreBackupFromGist,
                            onExportLocalBackup = { uri -> vm.exportLocalBackupToUri(context, uri) },
                            onImportLocalBackup = { uri -> vm.importLocalBackupFromUri(context, uri) },
                            onInstallUpdate = { vm.downloadAndInstallUpdate(context) },
                            onOpenInstalledChangelog = {
                                manualChangelog = AppChangelog.forInstalledVersion(
                                    versionCode = BuildConfig.VERSION_CODE,
                                    versionName = BuildConfig.VERSION_NAME,
                                    remoteRelease = appRelease,
                                )
                                manualChangelogIsUpdate = false
                            },
                            onPreviewUpdateChangelog = {
                                manualChangelog = AppChangelog.forAvailableUpdate(appRelease)
                                manualChangelogIsUpdate = true
                            },
                            onOpenIntroReplay = { pushOverlay(OverlayRoute.IntroReplay) },
                            onOpenBetaFeedback = openBetaFeedback,
                            onBack = ::popOverlay,
                        )
                    }

                    OverlayRoute.IntroReplay -> {
                        AppShowcaseScreen(
                            replayOnly = true,
                            onFinishOrSkip = ::popOverlay,
                        )
                    }
                }
                }
            }
        }

        val showAutoChangelog = profileLoaded &&
            profile.onboardingDone &&
            profile.lastSeenVersionCode < BuildConfig.VERSION_CODE

        val activeManual = manualChangelog
        if (activeManual != null) {
            ChangelogPopupDialog(
                changelog = activeManual,
                primaryActionText = if (manualChangelogIsUpdate) "Aggiorna ora" else "Ho capito",
                secondaryActionText = if (manualChangelogIsUpdate) "Chiudi" else null,
                onPrimaryAction = {
                    val triggerUpdate = manualChangelogIsUpdate
                    manualChangelog = null
                    manualChangelogIsUpdate = false
                    if (triggerUpdate) {
                        vm.downloadAndInstallUpdate(context)
                    }
                },
                onDismiss = {
                    manualChangelog = null
                    manualChangelogIsUpdate = false
                },
            )
        } else if (showAutoChangelog) {
            val installedChangelog = remember(appRelease.versionCode, appRelease.notes) {
                AppChangelog.forInstalledVersion(
                    versionCode = BuildConfig.VERSION_CODE,
                    versionName = BuildConfig.VERSION_NAME,
                    remoteRelease = appRelease,
                )
            }
            ChangelogPopupDialog(
                changelog = installedChangelog,
                primaryActionText = "Ho capito",
                onPrimaryAction = { vm.markChangelogSeen(BuildConfig.VERSION_CODE) },
                onDismiss = { vm.markChangelogSeen(BuildConfig.VERSION_CODE) },
            )
        }
    }
}
