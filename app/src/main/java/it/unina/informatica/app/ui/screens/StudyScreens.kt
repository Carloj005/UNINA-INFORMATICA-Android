package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import it.unina.informatica.app.ui.components.EmptyStateCard
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.cardBorderStroke
import it.unina.informatica.app.ui.components.pluralIt
import it.unina.informatica.app.ui.components.statusColorFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardsScreen(
    sourceFile: CatalogFile,
    availableDecks: List<CatalogFile> = emptyList(),
    repo: UninaRepository,
    masteredMap: Map<String, Boolean>,
    onSelectDeck: (CatalogFile) -> Unit = {},
    onMarkCard: (cardId: String, courseName: String, mastered: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var cards by remember(sourceFile.urlPath) { mutableStateOf<List<OralFlashcard>>(emptyList()) }
    var loading by remember(sourceFile.urlPath) { mutableStateOf(true) }
    var errorMsg by remember(sourceFile.urlPath) { mutableStateOf<String?>(null) }
    var currentIndex by remember(sourceFile.urlPath) { mutableIntStateOf(0) }
    var showAnswer by remember(sourceFile.urlPath) { mutableStateOf(false) }
    var onlyToReview by remember(sourceFile.urlPath) { mutableStateOf(false) }

    LaunchedEffect(sourceFile.urlPath) {
        loading = true
        errorMsg = null
        runCatching {
            val localFile = repo.ensureFileOffline(sourceFile)
            val md = withContext(Dispatchers.IO) { localFile.readText(Charsets.UTF_8) }
            ContentHelpers.parseOralMarkdownFlashcards(md, sourceFile.name)
        }.onSuccess { parsed ->
            cards = parsed
            currentIndex = 0
            showAnswer = false
        }.onFailure { err ->
            errorMsg = err.message ?: "Errore caricamento domande orali"
        }
        loading = false
    }

    val activeDeck = remember(cards, masteredMap, onlyToReview) {
        if (!onlyToReview) cards else cards.filter { masteredMap[it.id] != true }
    }
    val safeIdx = currentIndex.coerceIn(0, (activeDeck.size - 1).coerceAtLeast(0))
    val currentCard = activeDeck.getOrNull(safeIdx)
    val masteredCount = cards.count { masteredMap[it.id] == true }
    val onlineGreen = statusColorFor("online")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Quiz Orale • ${sourceFile.course}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (availableDecks.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableDecks, key = { it.urlPath }) { deck ->
                        FilterChip(
                            selected = deck.urlPath == sourceFile.urlPath,
                            onClick = { if (deck.urlPath != sourceFile.urlPath) onSelectDeck(deck) },
                            label = { Text(deck.course, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }

            when {
                loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(10.dp))
                        Text("Generazione flashcard da ${sourceFile.name}...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                errorMsg != null -> {
                    EmptyStateCard(Icons.Rounded.Quiz, "Errore caricamento", errorMsg.orEmpty())
                }
                cards.isEmpty() -> {
                    EmptyStateCard(
                        Icons.Rounded.Quiz,
                        "Nessuna domanda strutturata trovata",
                        "Apri il file direttamente nel lettore Markdown per consultarlo per esteso.",
                    )
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Padronanza: $masteredCount / ${cards.size}", style = MaterialTheme.typography.labelLarge)
                        FilterChip(
                            selected = onlyToReview,
                            onClick = {
                                onlyToReview = !onlyToReview
                                currentIndex = 0
                                showAnswer = false
                            },
                            label = { Text("Da ripassare (${cards.size - masteredCount})") },
                        )
                    }
                    LinearProgressIndicator(
                        progress = { masteredCount.toFloat() / cards.size.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (currentCard == null) {
                        EmptyStateCard(
                            Icons.Rounded.Check,
                            "Tutte le domande completate!",
                            "Ottimo lavoro! Disattiva il filtro se vuoi ripassarle tutte da capo.",
                        )
                    } else {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = cardBorderStroke(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    InfoBadge("Domanda ${safeIdx + 1} di ${activeDeck.size}")
                                    if (masteredMap[currentCard.id] == true) {
                                        InfoBadge("La so", onlineGreen.copy(alpha = 0.16f), onlineGreen)
                                    }
                                }
                                Text(
                                    currentCard.question,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (showAnswer) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            currentCard.answer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(14.dp),
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.height(24.dp))
                                    OutlinedButton(
                                        onClick = { showAnswer = true },
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                    ) {
                                        Icon(Icons.Rounded.Visibility, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Mostra risposta")
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onMarkCard(currentCard.id, sourceFile.course, false)
                                    showAnswer = false
                                    currentIndex = (safeIdx + 1) % activeDeck.size.coerceAtLeast(1)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Da ripassare")
                            }
                            Button(
                                onClick = {
                                    onMarkCard(currentCard.id, sourceFile.course, true)
                                    showAnswer = false
                                    currentIndex = (safeIdx + 1) % activeDeck.size.coerceAtLeast(1)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("La so!")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PomodoroScreen(
    state: PomodoroState,
    courses: List<CourseDto>,
    pinnedCourses: Set<String> = emptySet(),
    sessions: List<StudySessionEntity>,
    onSelectCourse: (String) -> Unit,
    onSetDuration: (Int) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    val weekCutoff = remember { System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000 }
    val weeklyMinutes = remember(sessions) {
        sessions.filter { it.completedAt >= weekCutoff }.sumOf { it.durationMinutes }
    }
    val byCourse = remember(sessions) {
        sessions.groupBy { it.courseName }.mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .entries.sortedByDescending { it.value }
    }
    val orderedCourses = remember(courses, pinnedCourses) {
        courses.sortedWith(compareByDescending<CourseDto> { it.name in pinnedCourses }.thenBy { it.name })
    }

    val mins = state.remainingSeconds / 60
    val secs = state.remainingSeconds % 60
    val progress = 1f - (state.remainingSeconds.toFloat() / (state.targetMinutes * 60).coerceAtLeast(1))

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Timer Studio Pomodoro") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            state.courseName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            String.format(Locale.ITALIAN, "%02d:%02d", mins, secs),
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = onToggle) {
                                Icon(if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.isRunning) "Pausa" else "Avvia")
                            }
                            OutlinedButton(onClick = onReset) {
                                Icon(Icons.Rounded.Replay, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Reset")
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(25, 45, 50, 60).forEach { m ->
                                FilterChip(
                                    selected = state.targetMinutes == m,
                                    onClick = { onSetDuration(m) },
                                    label = { Text("$m min", maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            }

            if (orderedCourses.isNotEmpty()) {
                item {
                    Text("Collega la sessione a un corso:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "__general__") {
                            FilterChip(
                                selected = state.courseName == "Studio generale",
                                onClick = { onSelectCourse("Studio generale") },
                                label = { Text("Studio generale", maxLines = 1) },
                            )
                        }
                        items(orderedCourses, key = { it.name }) { c ->
                            FilterChip(
                                selected = state.courseName == c.name,
                                onClick = { onSelectCourse(c.name) },
                                label = { Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Statistiche settimana", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Totale ultimi 7 giorni: ${weeklyMinutes / 60}h ${weeklyMinutes % 60}m (${pluralIt(sessions.size, "sessione totale", "sessioni totali")})",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            if (byCourse.isEmpty()) {
                item {
                    EmptyStateCard(
                        Icons.Rounded.Timer,
                        "Nessuna sessione completata",
                        "Completa un ciclo Pomodoro per tenere traccia delle ore dedicate a ogni esame.",
                    )
                }
            } else {
                items(byCourse, key = { it.key }) { (course, totalMin) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = cardBorderStroke(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(course, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            InfoBadge("${totalMin / 60}h ${totalMin % 60}m")
                        }
                    }
                }
            }
        }
    }
}
