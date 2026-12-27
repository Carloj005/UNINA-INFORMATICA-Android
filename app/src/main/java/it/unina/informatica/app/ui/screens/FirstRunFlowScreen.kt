package it.unina.informatica.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.R
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.DeviceCodePrompt
import it.unina.informatica.app.ui.GoogleCloudState
import it.unina.informatica.app.ui.components.CourseCfuBadge
import it.unina.informatica.app.ui.components.HeroTranslucentButton
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSoftField
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

enum class FirstRunStep {
    INTRO,
    ACCOUNT,
    ACADEMIC,
}

data class FirstRunSlide(
    val id: String,
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val highlights: List<String>,
    val betaBadge: String? = null,
)

object FirstRunSpec {
    val slides: List<FirstRunSlide> = listOf(
        FirstRunSlide(
            id = "welcome",
            eyebrow = "LAUREA L-31 · FEDERICO II",
            title = "Benvenuto in UNINA Informatica",
            subtitle = "Orario live, appelli DIETI, materiale dei corsi e libretto universitario in un'unica app progettata per funzionare anche offline.",
            highlights = listOf(
                "Catalogo sempre aggiornato da GitHub",
                "Zero pubblicità e tutto fruibile in aula",
            ),
        ),
        FirstRunSlide(
            id = "today_agenda",
            eyebrow = "OGGI & AGENDA LIVE",
            title = "Lezioni in corso e prossimi appelli",
            subtitle = "Sai sempre in che aula andare adesso, quanto manca alla fine della lezione e quando hai il prossimo appello.",
            highlights = listOf(
                "Timeline live per anno e canale FG",
                "Calendario appelli DIETI esportabile .ics",
            ),
        ),
        FirstRunSlide(
            id = "archive_courses",
            eyebrow = "ARCHIVIO, PDF & CORSI",
            title = "Cerca anche dentro i PDF offline",
            subtitle = "Appunti, tracce, slide e codici Microsoft Teams organizzati per docente, con viewer nativo integrato.",
            highlights = listOf(
                "Ricerca full-text nei PDF salvati",
                "Viewer nativo PDF, Markdown e ZIP",
            ),
        ),
        FirstRunSlide(
            id = "career_tools",
            eyebrow = "CARRIERA, MAPPE & STRUMENTI",
            title = "Libretto, voto di laurea e mappe aule",
            subtitle = "Calcola la media, esplora le propedeuticità, trova le aule di MSA e Via Claudio e studia col timer Pomodoro.",
            highlights = listOf(
                "Torre voto di laurea su 110 e propedeuticità",
                "Mappe campus, Pomodoro e Community",
            ),
            betaBadge = "Flashcard orali · In sviluppo",
        ),
        FirstRunSlide(
            id = "privacy_sync",
            eyebrow = "I TUOI DATI RESTANO TUOI",
            title = "Scegli come salvare i tuoi dati",
            subtitle = "Usa l'app solo sul telefono oppure attiva la sincronizzazione gratuita su Google Cloud (Firebase Spark) o GitHub Gist.",
            highlights = listOf(
                "Locale, Google Cloud 0 € oppure GitHub",
                "Backup JSON e cancellazione libera",
            ),
        ),
    )

    fun initialStep(introSeen: Boolean): FirstRunStep =
        if (introSeen) FirstRunStep.ACCOUNT else FirstRunStep.INTRO

    fun previousStep(current: FirstRunStep): FirstRunStep? = when (current) {
        FirstRunStep.INTRO -> null
        FirstRunStep.ACCOUNT -> FirstRunStep.INTRO
        FirstRunStep.ACADEMIC -> FirstRunStep.ACCOUNT
    }
}

@Composable
fun FirstRunFlowScreen(
    initialIntroSeen: Boolean,
    courses: List<CourseDto>,
    isSyncing: Boolean,
    googleCloudState: GoogleCloudState,
    isGithubLoggedIn: Boolean,
    githubUsername: String,
    devicePrompt: DeviceCodePrompt?,
    oauthMessage: String?,
    onMarkIntroSeen: () -> Unit,
    onSignInWithGoogle: (onCompleted: (restoredExistingBackup: Boolean) -> Unit) -> Unit,
    onStartGithubLogin: (customClientId: String) -> Unit,
    onRestoreGithubGist: () -> Unit,
    onRetrySync: () -> Unit,
    onFinishAcademic: (year: Int, channel: String, pinned: Set<String>) -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(FirstRunSpec.initialStep(initialIntroSeen)) }

    when (step) {
        FirstRunStep.INTRO -> {
            IntroShowcaseStep(
                replayOnly = false,
                onFinishOrSkip = {
                    onMarkIntroSeen()
                    step = FirstRunStep.ACCOUNT
                },
            )
        }

        FirstRunStep.ACCOUNT -> {
            BackHandler {
                step = FirstRunStep.INTRO
            }
            AccountChoiceStep(
                googleCloudState = googleCloudState,
                isGithubLoggedIn = isGithubLoggedIn,
                githubUsername = githubUsername,
                devicePrompt = devicePrompt,
                oauthMessage = oauthMessage,
                onBackToIntro = { step = FirstRunStep.INTRO },
                onContinueLocal = { step = FirstRunStep.ACADEMIC },
                onSignInWithGoogle = {
                    onSignInWithGoogle { restored ->
                        if (!restored) {
                            step = FirstRunStep.ACADEMIC
                        }
                    }
                },
                onContinueWithSignedInGoogle = { step = FirstRunStep.ACADEMIC },
                onStartGithubLogin = onStartGithubLogin,
                onRestoreGithubGist = onRestoreGithubGist,
                onContinueWithGithub = { step = FirstRunStep.ACADEMIC },
            )
        }

        FirstRunStep.ACADEMIC -> {
            OnboardingScreen(
                courses = courses,
                isSyncing = isSyncing,
                onRetrySync = onRetrySync,
                onBack = { step = FirstRunStep.ACCOUNT },
                onFinish = onFinishAcademic,
            )
        }
    }
}

@Composable
fun IntroShowcaseStep(
    replayOnly: Boolean,
    onFinishOrSkip: () -> Unit,
) {
    val slides = FirstRunSpec.slides
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val ext = LocalDesignColors.current

    BackHandler(enabled = pagerState.currentPage > 0 || replayOnly) {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (replayOnly) {
            onFinishOrSkip()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Barra superiore con contatore e "Salta" / "Chiudi"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${slides.size}",
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                val skipLabel = if (replayOnly) "Chiudi" else "Salta"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.Button, onClick = onFinishOrSkip)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = skipLabel,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Pager 5 slide animate (scroll interno per zero clipping su 360dp)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val slide = slides[page]
                val isCurrent = pagerState.currentPage == page
                IntroSlidePage(
                    pageIndex = page,
                    slide = slide,
                    isActive = isCurrent,
                )
            }

            // Barra inferiore con indicatori pillola animati + CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding(),
            ) {
                UninaDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        slides.indices.forEach { idx ->
                            val selected = idx == pagerState.currentPage
                            val width by animateDpAsState(
                                targetValue = if (selected) 24.dp else 7.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "dot_w_$idx",
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.5.dp)
                                    .height(7.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else ext.line,
                                    ),
                            )
                        }
                    }

                    val isLast = pagerState.currentPage == slides.lastIndex
                    val primaryCta = when {
                        !isLast -> "Avanti"
                        replayOnly -> "Chiudi"
                        else -> "Scegli l'account"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (pagerState.currentPage > 0) {
                            UninaPillButton(
                                text = "Indietro",
                                primary = false,
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                modifier = Modifier.weight(0.78f),
                            )
                        }
                        UninaPillButton(
                            text = primaryCta,
                            primary = true,
                            onClick = {
                                if (!isLast) {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                } else {
                                    onFinishOrSkip()
                                }
                            },
                            modifier = Modifier.weight(if (pagerState.currentPage > 0) 1.22f else 1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroSlidePage(
    pageIndex: Int,
    slide: FirstRunSlide,
    isActive: Boolean,
) {
    val ext = LocalDesignColors.current
    val entrance by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "slide_entrance_$pageIndex",
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < 380.dp || maxHeight < 540.dp
        val visualHeight = if (compact) 164.dp else 220.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = if (compact) 2.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 11.dp else 18.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(entrance),
            ) {
                when (pageIndex) {
                    0 -> WelcomeSlideVisual(height = visualHeight, compact = compact)
                    1 -> TodayAgendaSlideVisual(height = visualHeight, compact = compact)
                    2 -> ArchiveCoursesSlideVisual(height = visualHeight, compact = compact)
                    3 -> CareerToolsSlideVisual(height = visualHeight, compact = compact, isActive = isActive)
                    else -> PrivacySyncSlideVisual(height = visualHeight, compact = compact)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                Text(
                    text = slide.eyebrow,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = slide.title,
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 23.sp else 26.sp,
                    lineHeight = if (compact) 28.sp else 31.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = slide.subtitle,
                    fontFamily = ArchivoFonts.body,
                    fontSize = if (compact) 14.sp else 15.sp,
                    lineHeight = if (compact) 20.sp else 22.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ext.tile)
                    .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                slide.highlights.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = item,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (compact) 13.5.sp else 14.5.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                slide.betaBadge?.let { badge ->
                    Row(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = badge,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun WelcomeSlideVisual(height: Dp, compact: Boolean) {
    val ext = LocalDesignColors.current
    val infinite = rememberInfiniteTransition(label = "welcome_pulse")
    val ringScale by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ring_scale",
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ring_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(30.dp))
            .background(ext.deep)
            .padding(18.dp),
    ) {
        // Anelli pulsanti concentrati dietro al logo
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (if (compact) -14 else -12).dp)
                .size(if (compact) 98.dp else 138.dp)
                .scale(ringScale)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = ringAlpha)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (if (compact) -14 else -12).dp)
                .size(if (compact) 72.dp else 96.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_brand_logo),
                contentDescription = "Logo UNINA Informatica",
                modifier = Modifier.size(if (compact) 46.dp else 64.dp),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            listOf("31+ Corsi", "Offline", "Open Source").forEach { tag ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = tag,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayAgendaSlideVisual(height: Dp, compact: Boolean) {
    val ext = LocalDesignColors.current
    val infinite = rememberInfiniteTransition(label = "today_live")
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "live_dot",
    )
    val barFraction by infinite.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "lesson_bar",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(30.dp))
            .background(ext.deep)
            .padding(horizontal = 20.dp, vertical = if (compact) 16.dp else 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(Color(0xFF4ADE80)),
                )
                Text(
                    text = "IN CORSO ORA",
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.8.sp,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
            Text(
                text = "T2 · MSA",
                fontFamily = ArchivoFonts.condensedNum,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 20.sp else 23.sp,
                color = Color.White,
                maxLines = 1,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Algoritmi e Strutture Dati",
                fontFamily = ArchivoFonts.displayWide,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 19.sp else 21.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.13f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Rounded.Schedule,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Prossimo appello · Reti · tra 6 giorni",
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArchiveCoursesSlideVisual(height: Dp, compact: Boolean) {
    val ext = LocalDesignColors.current
    val infinite = rememberInfiniteTransition(label = "archive_float")
    val shift by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "badge_float",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(30.dp))
            .background(ext.tile)
            .padding(horizontal = 18.dp, vertical = if (compact) 15.dp else 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Barra ricerca full-text mock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "“teorema di Bayes” · 4 match nei PDF",
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 3 corsi rappresentativi con badge CFU della palette ufficiale
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val samples = listOf(
                Triple("Analisi Matematica 1", 12, shift),
                Triple("Architettura degli Elaboratori", 9, -shift),
                Triple("Reti e Programmazione Distribuita", 6, shift),
            )
            samples.forEach { (name, cfu, dy) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .offset(y = dy.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = if (compact) 10.dp else 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CourseCfuBadge(cfu = cfu, tone = CoursePalette.toneFor(name))
                    Text(
                        text = CoursePalette.shortName(name),
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CareerToolsSlideVisual(height: Dp, compact: Boolean, isActive: Boolean) {
    val ext = LocalDesignColors.current
    val barProgress by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.25f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "tower_grow",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(30.dp))
            .background(ext.deep)
            .padding(horizontal = 18.dp, vertical = if (compact) 16.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Mini-torre voto di laurea 110
        Column(
            modifier = Modifier
                .width(if (compact) 86.dp else 100.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .padding(10.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "110",
                fontFamily = ArchivoFonts.condensedNum,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 34.sp else 40.sp,
                color = Color.White,
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 60.dp else 76.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                listOf(
                    0.42f to ext.tower1,
                    0.65f to ext.tower2,
                    0.84f to ext.tower3,
                    1.0f to Color.White,
                ).forEach { (h, color) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight((h * barProgress).coerceIn(0.12f, 1f))
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(color),
                    )
                }
            }
        }

        // Strumenti + pillola Flashcard In sviluppo
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Strumenti di studio",
                fontFamily = ArchivoFonts.displayWide,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 17.sp else 19.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VisualMiniPill(icon = Icons.Rounded.LocationOn, label = "MSA · Claudio")
                VisualMiniPill(icon = Icons.Rounded.Timer, label = "Pomodoro")
                VisualMiniPill(icon = Icons.Rounded.Science, label = "Flashcard · Beta")
            }
        }
    }
}

@Composable
private fun VisualMiniPill(icon: ImageVector, label: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun PrivacySyncSlideVisual(height: Dp, compact: Boolean) {
    val ext = LocalDesignColors.current
    val infinite = rememberInfiniteTransition(label = "sync_bob")
    val bob by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sync_dy",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(30.dp))
            .background(ext.tile)
            .padding(horizontal = 16.dp, vertical = if (compact) 16.dp else 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val cards = listOf(
                Triple(Icons.Rounded.Smartphone, "Locale", bob),
                Triple(Icons.Rounded.CloudDone, "Google", -bob),
                Triple(Icons.Rounded.Code, "GitHub", bob),
            )
            cards.forEach { (icon, title, dy) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .offset(y = dy.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(vertical = if (compact) 14.dp else 18.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Text(
                        text = title,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = "0 € · Zero pubblicità · Privacy prima di tutto",
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AccountChoiceStep(
    googleCloudState: GoogleCloudState,
    isGithubLoggedIn: Boolean,
    githubUsername: String,
    devicePrompt: DeviceCodePrompt?,
    oauthMessage: String?,
    onBackToIntro: () -> Unit,
    onContinueLocal: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onContinueWithSignedInGoogle: () -> Unit,
    onStartGithubLogin: (customClientId: String) -> Unit,
    onRestoreGithubGist: () -> Unit,
    onContinueWithGithub: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    var githubExpanded by rememberSaveable { mutableStateOf(false) }
    var customClientId by rememberSaveable { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Barra superiore con freccia indietro per rivedere la presentazione
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBackToIntro, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Torna alla presentazione",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = "Presentazione",
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onBackToIntro),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Come vuoi usare l'app?",
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        lineHeight = 32.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Puoi cambiare o collegare un account quando vuoi dalle Impostazioni.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // 1. ACCOUNT LOCALE (Consigliato · Senza login)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(ext.deep)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Account locale",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White,
                            )
                            Text(
                                text = "Consigliato · Senza login",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                    Text(
                        text = "Tutto resta sul telefono, pronto subito e privato. Backup JSON manuale sempre disponibile.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                    HeroTranslucentButton(
                        text = "Continua in locale",
                        solidWhite = true,
                        onFill = Color.White,
                        onClick = onContinueLocal,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 2. GOOGLE · CLOUD GRATUITO (Firebase Spark 0 €)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(ext.tile)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Google · Cloud gratuito",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Firebase Spark 0 €",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Text(
                        text = "Sincronizza gratis libretto, corsi e progressi. Se hai già un backup cloud, viene ripristinato subito.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (googleCloudState.isSignedIn) {
                        val label = googleCloudState.displayName.ifBlank {
                            googleCloudState.email.ifBlank { "Google" }
                        }
                        Text(
                            text = "Connesso come $label",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        UninaPillButton(
                            text = "Continua con Google",
                            icon = Icons.Rounded.AccountCircle,
                            primary = true,
                            enabled = !googleCloudState.busy,
                            onClick = onContinueWithSignedInGoogle,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        if (!googleCloudState.isConfigured) {
                            Text(
                                text = "Configurazione Firebase non presente in questa build.",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                        if (googleCloudState.isConfigured) {
                            UninaPillButton(
                                text = if (googleCloudState.busy) "Accesso in corso..." else "Accedi con Google",
                                icon = Icons.Rounded.AccountCircle,
                                primary = true,
                                enabled = !googleCloudState.busy,
                                onClick = onSignInWithGoogle,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            AccountCardSurfaceButton(
                                text = "Accedi con Google",
                                icon = Icons.Rounded.AccountCircle,
                                enabled = false,
                                onClick = {},
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    googleCloudState.message?.let { msg ->
                        Text(
                            text = msg,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    googleCloudState.error?.let { err ->
                        Text(
                            text = err,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = ext.err,
                        )
                    }
                }

                // 3. GITHUB · GIST & ISSUE (OAuth Device Flow già integrato)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(ext.tile)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "GitHub · Gist & Issue",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Facoltativo · OAuth Device Flow",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = "Salva il backup in un tuo Gist privato e firma le segnalazioni con il tuo profilo GitHub.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (isGithubLoggedIn) {
                        Text(
                            text = "Connesso come @${githubUsername.ifBlank { "GitHub" }}",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AccountCardSurfaceButton(
                                text = "Ripristina",
                                icon = Icons.Rounded.CloudDownload,
                                onClick = onRestoreGithubGist,
                                modifier = Modifier.weight(1f),
                            )
                            UninaPillButton(
                                text = "Continua",
                                primary = true,
                                onClick = onContinueWithGithub,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        val showInlineFlow = githubExpanded || devicePrompt != null
                        if (!showInlineFlow) {
                            AccountCardSurfaceButton(
                                text = "Collega GitHub",
                                icon = Icons.Rounded.Link,
                                onClick = {
                                    githubExpanded = true
                                    if (BuildConfig.GITHUB_OAUTH_CLIENT_ID.isNotBlank()) {
                                        onStartGithubLogin("")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        AnimatedVisibility(visible = showInlineFlow) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (BuildConfig.GITHUB_OAUTH_CLIENT_ID.isBlank() && devicePrompt == null) {
                                    UninaSoftField(
                                        label = "GitHub OAuth Client ID",
                                        value = customClientId,
                                        onValueChange = { customClientId = it },
                                        placeholder = "Ov23li...",
                                    )
                                    UninaPillButton(
                                        text = "Avvia collegamento",
                                        icon = Icons.Rounded.Link,
                                        primary = true,
                                        onClick = { onStartGithubLogin(customClientId.trim()) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                devicePrompt?.let { p ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "Codice dispositivo: ${p.userCode}",
                                            fontFamily = ArchivoFonts.displayWide,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        UninaPillButton(
                                            text = "Copia e apri GitHub",
                                            icon = Icons.Rounded.ContentCopy,
                                            primary = true,
                                            onClick = {
                                                SystemIntents.copyToClipboard(context, "Codice GitHub", p.userCode)
                                                SystemIntents.openCustomTab(context, p.verificationUri)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    oauthMessage?.let { msg ->
                        Text(
                            text = msg,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountCardSurfaceButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val bg = if (isDark) {
        Color.White.copy(alpha = if (enabled) 0.11f else 0.05f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = if (enabled) 1f else 0.55f)
    }
    val fg = MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.45f)
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontFamily = ArchivoFonts.body,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
