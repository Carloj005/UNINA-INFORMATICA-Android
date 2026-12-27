package it.unina.informatica.app.ui.screens

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.data.local.StudySessionEntity
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.OralFlashcard
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.UninaRepository
import it.unina.informatica.app.ui.PomodoroState
import it.unina.informatica.app.ui.components.HeroTranslucentButton
import it.unina.informatica.app.ui.components.PillSegmentedControl
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSectionHeader
import it.unina.informatica.app.ui.components.UninaSubBar
import it.unina.informatica.app.ui.components.findActivityWindow
import it.unina.informatica.app.ui.components.formatDurationItalian
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

@Composable
fun FlashcardsScreen(
    sourceFile: CatalogFile,
    availableDecks: List<CatalogFile> = emptyList(),
    repo: UninaRepository,
    masteredMap: Map<String, Boolean>,
    onSelectDeck: (CatalogFile) -> Unit = {},
    onMarkCard: (cardId: String, courseName: String, mastered: Boolean) -> Unit,
    onResetDeck: () -> Unit = {},
    onBack: () -> Unit,
) {
    var cards by remember(sourceFile.urlPath) { mutableStateOf<List<OralFlashcard>>(emptyList()) }
    var loading by remember(sourceFile.urlPath) { mutableStateOf(true) }
    var errorMsg by remember(sourceFile.urlPath) { mutableStateOf<String?>(null) }
    var retryNonce by remember(sourceFile.urlPath) { mutableIntStateOf(0) }
    var currentIndex by rememberSaveable(sourceFile.urlPath) { mutableIntStateOf(0) }
    var showAnswer by rememberSaveable(sourceFile.urlPath) { mutableStateOf(false) }
    var onlyToReview by rememberSaveable(sourceFile.urlPath) { mutableStateOf(false) }
    var shuffled by rememberSaveable(sourceFile.urlPath) { mutableStateOf(false) }
    var shuffleSeed by rememberSaveable(sourceFile.urlPath) { mutableIntStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(sourceFile.urlPath, retryNonce) {
        loading = true
        errorMsg = null
        runCatching {
            val localFile = repo.ensureFileOffline(sourceFile)
            val md = withContext(Dispatchers.IO) { localFile.readText(Charsets.UTF_8) }
            ContentHelpers.parseOralMarkdownFlashcards(md, sourceFile.name)
        }.onSuccess { parsed ->
            cards = parsed
        }.onFailure { err ->
            errorMsg = err.message ?: "Errore caricamento domande orali"
        }
        loading = false
    }

    val orderedCards = remember(cards, shuffled, shuffleSeed) {
        if (!shuffled) cards else cards.shuffled(Random(shuffleSeed))
    }
    val activeDeck = remember(orderedCards, masteredMap, onlyToReview) {
        if (!onlyToReview) orderedCards else orderedCards.filter { masteredMap[it.id] != true }
    }
    val safeIdx = currentIndex.coerceIn(0, (activeDeck.size - 1).coerceAtLeast(0))
    val currentCard = activeDeck.getOrNull(safeIdx)
    val masteredCount = cards.count { masteredMap[it.id] == true }
    val tone = CoursePalette.toneFor(sourceFile.course)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UninaSubBar(title = "Quiz orale", onBack = onBack)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(LocalDesignColors.current.tile)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Rounded.Science,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "In sviluppo · Mazzi e domande possono cambiare.",
                fontFamily = ArchivoFonts.body,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (availableDecks.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(availableDecks, key = { it.urlPath }) { deck ->
                        UninaFilterChip(
                            label = CoursePalette.shortName(deck.course),
                            selected = deck.urlPath == sourceFile.urlPath,
                            onClick = { if (deck.urlPath != sourceFile.urlPath) onSelectDeck(deck) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
            when {
                loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Preparo le domande di ${CoursePalette.shortName(sourceFile.course)}...",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                errorMsg != null -> {
                    UninaEmptyState(
                        icon = Icons.Rounded.Quiz,
                        title = "Non riesco a caricare le domande",
                        subtitle = errorMsg.orEmpty(),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    ) {
                        UninaPillButton(
                            text = "Riprova",
                            icon = Icons.Rounded.Refresh,
                            primary = true,
                            onClick = { retryNonce++ },
                        )
                    }
                }

                cards.isEmpty() -> {
                    UninaEmptyState(
                        icon = Icons.Rounded.Quiz,
                        title = "Nessuna domanda strutturata trovata",
                        subtitle = "Apri il file direttamente dal catalogo per leggerlo per esteso.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }

                else -> {
                    Text(
                        text = if (masteredCount == 1) {
                            "1 domanda su ${cards.size} la sai"
                        } else {
                            "$masteredCount domande su ${cards.size} le sai"
                        },
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )

                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((masteredCount.toFloat() / cards.size.coerceAtLeast(1)).coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }

                    if (cards.size > 1 || masteredCount > 0) {
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (activeDeck.size > 1) {
                                item(key = "__prev__") {
                                    UninaFilterChip(
                                        label = "Precedente",
                                        selected = false,
                                        leadingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        onClick = {
                                            currentIndex = ContentHelpers.prevFlashcardIndex(safeIdx, activeDeck.size)
                                            showAnswer = false
                                        },
                                    )
                                }
                            }
                            if (cards.size > 1) {
                                item(key = "__shuffle__") {
                                    UninaFilterChip(
                                        label = "Mescola",
                                        selected = shuffled,
                                        leadingIcon = Icons.Rounded.Shuffle,
                                        onClick = {
                                            if (!shuffled) {
                                                shuffleSeed++
                                                shuffled = true
                                            } else {
                                                shuffled = false
                                            }
                                            currentIndex = 0
                                            showAnswer = false
                                        },
                                    )
                                }
                            }
                            if (masteredCount in 1 until cards.size) {
                                item(key = "__review__") {
                                    UninaFilterChip(
                                        label = if (onlyToReview) "Tutte" else "Da ripassare",
                                        selected = onlyToReview,
                                        onClick = {
                                            onlyToReview = !onlyToReview
                                            currentIndex = 0
                                            showAnswer = false
                                        },
                                    )
                                }
                            }
                            if (masteredCount > 0) {
                                item(key = "__reset__") {
                                    UninaFilterChip(
                                        label = "Ricomincia",
                                        selected = false,
                                        leadingIcon = Icons.Rounded.Replay,
                                        onClick = { showResetDialog = true },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (currentCard == null) {
                        UninaEmptyState(
                            icon = Icons.Rounded.Check,
                            title = "Le sai tutte",
                            subtitle = "Hai completato tutte le domande da ripassare di questo corso.",
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            UninaPillButton(
                                text = "Ripassa tutto da capo",
                                primary = true,
                                onClick = {
                                    onlyToReview = false
                                    currentIndex = 0
                                    showAnswer = false
                                },
                            )
                        }
                    } else {
                        // Grande card colorata del corso (.dom / .dom.q) — tap per girare
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                        ) {
                            val compactCard = maxHeight < 290.dp
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(if (compactCard) 26.dp else 32.dp))
                                    .background(tone.fill)
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = if (showAnswer) "Nascondi risposta" else "Mostra la risposta",
                                    ) { showAnswer = !showAnswer }
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        horizontal = if (compactCard) 20.dp else 24.dp,
                                        vertical = if (compactCard) 18.dp else 26.dp,
                                    ),
                                verticalArrangement = if (showAnswer) Arrangement.Top else Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Domanda ${safeIdx + 1} di ${activeDeck.size}",
                                        fontFamily = ArchivoFonts.body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (compactCard) 14.sp else 15.sp,
                                        color = tone.onFill.copy(alpha = 0.9f),
                                    )
                                    if (masteredMap[currentCard.id] == true) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(tone.onFill.copy(alpha = 0.16f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Icon(Icons.Rounded.Check, null, tint = tone.onFill, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = "La so",
                                                fontFamily = ArchivoFonts.body,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = tone.onFill,
                                            )
                                        }
                                    }
                                }

                                if (showAnswer) {
                                    Spacer(Modifier.height(if (compactCard) 14.dp else 20.dp))
                                    Text(
                                        text = currentCard.question,
                                        fontFamily = ArchivoFonts.displayWide,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (compactCard) 19.sp else 21.sp,
                                        lineHeight = if (compactCard) 24.sp else 27.sp,
                                        color = tone.onFill,
                                    )
                                    Spacer(Modifier.height(if (compactCard) 14.dp else 18.dp))
                                    Text(
                                        text = currentCard.answer,
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 15.5.sp,
                                        lineHeight = 24.sp,
                                        color = tone.onFill.copy(alpha = 0.95f),
                                    )
                                    Spacer(Modifier.height(if (compactCard) 14.dp else 20.dp))
                                    Text(
                                        text = "Tocca la card per nascondere la risposta",
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 13.sp,
                                        color = tone.onFill.copy(alpha = 0.72f),
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier.padding(top = if (compactCard) 14.dp else 36.dp),
                                        verticalArrangement = Arrangement.spacedBy(if (compactCard) 10.dp else 18.dp),
                                    ) {
                                        Text(
                                            text = currentCard.question,
                                            fontFamily = ArchivoFonts.displayWide,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (compactCard) 23.sp else 29.sp,
                                            lineHeight = if (compactCard) 29.sp else 36.sp,
                                            color = tone.onFill,
                                        )
                                        Text(
                                            text = "Tocca la card per vedere la risposta",
                                            fontFamily = ArchivoFonts.body,
                                            fontSize = 13.5.sp,
                                            color = tone.onFill.copy(alpha = 0.75f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Barra azioni sticky in basso (.piede)
        if (!loading && currentCard != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!showAnswer) {
                    UninaPillButton(
                        text = "Mostra la risposta",
                        icon = Icons.Rounded.Visibility,
                        primary = true,
                        onClick = { showAnswer = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    UninaPillButton(
                        text = "Da ripassare",
                        onClick = {
                            onMarkCard(currentCard.id, sourceFile.course, false)
                            showAnswer = false
                            currentIndex = ContentHelpers.nextFlashcardIndexAfterReview(
                                currentIdx = safeIdx,
                                activeDeckSize = activeDeck.size,
                                onlyToReview = onlyToReview,
                                markedMastered = false,
                            )
                        },
                        modifier = Modifier.weight(1.1f),
                    )
                    UninaPillButton(
                        text = "La so",
                        primary = true,
                        onClick = {
                            onMarkCard(currentCard.id, sourceFile.course, true)
                            showAnswer = false
                            currentIndex = ContentHelpers.nextFlashcardIndexAfterReview(
                                currentIdx = safeIdx,
                                activeDeckSize = activeDeck.size,
                                onlyToReview = onlyToReview,
                                markedMastered = true,
                            )
                        },
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        val courseShort = CoursePalette.shortName(sourceFile.course)
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(
                    text = "Ricominciare questo mazzo?",
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "Verranno azzerate le domande segnate come \"La so\" per $courseShort. Gli altri corsi restano intatti.",
                    fontFamily = ArchivoFonts.body,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetDeck()
                        onlyToReview = false
                        currentIndex = 0
                        showAnswer = false
                    },
                ) {
                    Text(
                        text = "Ricomincia",
                        color = LocalDesignColors.current.err,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Annulla")
                }
            },
        )
    }
}

@Composable
fun PomodoroScreen(
    state: PomodoroState,
    courses: List<CourseDto>,
    pinnedCourses: Set<String> = emptySet(),
    sessions: List<StudySessionEntity>,
    onSelectCourse: (String) -> Unit,
    onSetMode: (Boolean) -> Unit = {},
    onSetDuration: (Int) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val ext = LocalDesignColors.current
    val view = LocalView.current
    var showAllCourses by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(view, state.isRunning) {
        val window = view.context.findActivityWindow()
        if (state.isRunning) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val weekCutoff = remember { System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000 }
    val weeklySessions = remember(sessions) { sessions.filter { it.completedAt >= weekCutoff } }
    val weeklyMinutes = remember(weeklySessions) { weeklySessions.sumOf { it.durationMinutes } }
    val byCourse = remember(weeklySessions) {
        weeklySessions.groupBy { it.courseName }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .entries
            .sortedByDescending { it.value }
    }
    val maxCourseMinutes = byCourse.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1

    val orderedCourseNames = remember(courses, pinnedCourses, state.courseName) {
        val base = courses
            .sortedWith(compareByDescending<CourseDto> { it.name in pinnedCourses }.thenBy { it.name })
            .map { it.name }
        val pinned = base.filter { it in pinnedCourses }
        val result = linkedSetOf<String>()
        result += state.courseName
        result.addAll(pinned)
        result.addAll(base)
        result += "Studio generale"
        result.toList()
    }
    val visibleCourseNames = if (showAllCourses || orderedCourseNames.size <= 5) {
        orderedCourseNames
    } else {
        orderedCourseNames.take(5)
    }

    val mins = state.remainingSeconds / 60
    val secs = state.remainingSeconds % 60
    val progress = 1f - (state.remainingSeconds.toFloat() / (state.targetMinutes * 60).coerceAtLeast(1))
    val activeTone = CoursePalette.toneFor(state.courseName)
    val heroFill = if (state.isBreak) ext.deep else activeTone.fill
    val heroOnFill = if (state.isBreak) Color.White else activeTone.onFill
    val heroTitle = if (state.isBreak) {
        if (state.targetMinutes <= 5) "Pausa breve" else "Pausa"
    } else {
        state.courseName
    }
    val durationPresets = if (state.isBreak) listOf(5, 10, 15) else listOf(25, 45, 50, 60)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UninaSubBar(title = "Pomodoro", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 44.dp),
        ) {
            // Switch Studio / Pausa
            item {
                PillSegmentedControl(
                    options = listOf("Studio", "Pausa"),
                    selectedIndex = if (state.isBreak) 1 else 0,
                    onSelect = { onSetMode(it == 1) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(14.dp))
            }

            // Card Hero Timer gigante colorata del corso (o calma in Pausa)
            item {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(heroFill)
                        .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 20.dp),
                ) {
                    val timerSize = when {
                        maxWidth < 290.dp -> 86.sp
                        maxWidth < 330.dp -> 98.sp
                        else -> 112.sp
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = heroTitle,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = heroOnFill,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = String.format(Locale.ITALIAN, "%02d:%02d", mins, secs),
                            fontFamily = ArchivoFonts.ultraCondensedNum,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = timerSize,
                            lineHeight = timerSize * 0.88f,
                            color = heroOnFill,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (progress > 0.005f) {
                            Spacer(Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(heroOnFill.copy(alpha = 0.25f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(heroOnFill),
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HeroTranslucentButton(
                                text = if (state.isRunning) "Pausa" else "Avvia",
                                icon = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                onFill = heroOnFill,
                                onClick = onToggle,
                                modifier = Modifier.weight(1f),
                            )
                            HeroTranslucentButton(
                                text = "Azzera",
                                icon = Icons.Rounded.Replay,
                                onFill = heroOnFill,
                                onClick = onReset,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Durate (Studio: 25/45/50/60 min — Pausa: 5/10/15 min)
            item {
                Spacer(Modifier.height(18.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(durationPresets) { m ->
                        UninaFilterChip(
                            label = "$m min",
                            selected = state.targetMinutes == m,
                            onClick = { onSetDuration(m) },
                        )
                    }
                }
            }

            // "Cosa studi" — visibile solo in modalità Studio
            if (!state.isBreak) {
                item {
                    Spacer(Modifier.height(28.dp))
                    UninaSectionHeader(title = "Cosa studi", modifier = Modifier.padding(horizontal = 20.dp))
                }
                itemsIndexed(visibleCourseNames, key = { _, name -> "pom_$name" }) { idx, name ->
                    val tone = CoursePalette.toneFor(name)
                    val selected = state.courseName == name
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        if (idx > 0) UninaDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable { onSelectCourse(name) }
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tone.ink(isDark)),
                            )
                            Text(
                                text = name,
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selezionato",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
                if (orderedCourseNames.size > 5) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        UninaPillButton(
                            text = if (showAllCourses) "Mostrane meno" else "Tutti i corsi (${orderedCourseNames.size})",
                            onClick = { showAllCourses = !showAllCourses },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        )
                    }
                }
            }

            // "Ultimi 7 giorni" — barre colorate proporzionali (.bar1)
            item {
                Spacer(Modifier.height(30.dp))
                UninaSectionHeader(
                    title = "Ultimi 7 giorni",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    trailing = if (weeklyMinutes > 0) {
                        {
                            Text(
                                text = formatDurationItalian(weeklyMinutes),
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    } else null,
                )
            }

            if (byCourse.isEmpty()) {
                item {
                    UninaEmptyState(
                        icon = Icons.Rounded.Timer,
                        title = "Nessuna sessione completata",
                        subtitle = "Completa un ciclo Pomodoro per tenere traccia delle ore dedicate a ogni esame.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            } else {
                items(byCourse, key = { "stat_${it.key}" }) { (courseName, totalMin) ->
                    val tone = CoursePalette.toneFor(courseName)
                    val fraction = (totalMin.toFloat() / maxCourseMinutes.toFloat()).coerceIn(0.08f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = courseName,
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                            )
                            Text(
                                text = formatDurationItalian(totalMin),
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(tone.ink(isDark)),
                        )
                    }
                }
            }
        }
    }
}
