package it.unina.informatica.app.ui.screens.showcase

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.LocalDesignColors

/**
 * Nuova schermata interattiva di presentazione dell'app (riprogettata da zero).
 *
 * Mostra tutte le 44 funzionalità (`F01`–`F44`) "recitate" direttamente su uno stage
 * fedele al design system dell'app, con dati realistici locali (zero API reali),
 * controlli completi (play/pausa, avanti/indietro, barra di avanzamento a capitoli,
 * salto al capitolo, "Salta presentazione") e pieno supporto a `ANIMATOR_DURATION_SCALE == 0f`
 * (equivalente Android di `prefers-reduced-motion`).
 */
@Composable
fun AppShowcaseScreen(
    replayOnly: Boolean,
    onFinishOrSkip: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    val chapters = ShowcaseTimelineSpec.chapters
    val reducedMotion = remember(context) { ShowcaseMotionPolicy.isReducedMotion(context) }

    var chapterIdx by rememberSaveable { mutableIntStateOf(0) }
    var isPlaying by rememberSaveable { mutableStateOf(!reducedMotion) }
    var progress by rememberSaveable { mutableFloatStateOf(if (reducedMotion) 0.85f else 0f) }

    val safeChapterIdx = chapterIdx.coerceIn(0, chapters.lastIndex)
    val chapter = chapters[safeChapterIdx]
    val chaptersListState = rememberLazyListState()
    val lastChapterProgress = remember { FloatArray(chapters.size) }
    lastChapterProgress[safeChapterIdx] = progress

    // Mantiene visibile il chip del capitolo attivo nella barra di salto rapido
    LaunchedEffect(safeChapterIdx) {
        runCatching { chaptersListState.animateScrollToItem(safeChapterIdx) }
    }

    // Orologio frame-synced a 60/120fps per l'avanzamento fluido dei capitoli
    LaunchedEffect(safeChapterIdx, isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        val durationMs = chapter.durationMs.coerceAtLeast(1_000L)
        var lastNanos = 0L
        while (isPlaying) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaMs = ((frameNanos - lastNanos) / 1_000_000.0).toFloat()
                    val next = progress + (deltaMs / durationMs.toFloat())
                    if (next >= 1f) {
                        val nextIdx = ShowcaseTimelineSpec.nextChapterIndex(safeChapterIdx)
                        if (nextIdx != null) {
                            chapterIdx = nextIdx
                            progress = 0f
                        } else {
                            // Fine dell'ultimo capitolo: resta sul frame finale senza chiudere all'improvviso
                            progress = 1f
                            isPlaying = false
                        }
                    } else {
                        progress = next
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    fun jumpToChapter(target: Int) {
        val clamped = target.coerceIn(0, chapters.lastIndex)
        chapterIdx = clamped
        progress = if (reducedMotion) 0.85f else 0f
    }

    fun jumpToBeat(beatIdx: Int) {
        val beat = chapter.beats.getOrNull(beatIdx) ?: return
        progress = if (reducedMotion) {
            (beat.startFraction + beat.endFraction) * 0.5f + 0.12f
        } else {
            (beat.startFraction + 0.01f).coerceAtMost(0.99f)
        }
    }

    BackHandler(enabled = safeChapterIdx > 0 || replayOnly) {
        val prev = ShowcaseTimelineSpec.prevChapterIndex(safeChapterIdx)
        if (prev != null) {
            jumpToChapter(prev)
        } else if (replayOnly) {
            onFinishOrSkip()
        }
    }

    val activeBeatIdx = ShowcaseTimelineSpec.activeBeatIndex(chapter, progress)
    val activeBeat = chapter.beats[activeBeatIdx]

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Barra superiore: barra avanzamento segmentata + titolo capitolo + "Salta presentazione"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    chapters.indices.forEach { idx ->
                        val segFill = when {
                            idx < safeChapterIdx -> 1f
                            idx > safeChapterIdx -> 0f
                            else -> progress.coerceIn(0f, 1f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ext.line)
                                .semantics { contentDescription = "Capitolo ${idx + 1}: ${chapters[idx].title}" }
                                .clickable { jumpToChapter(idx) },
                        ) {
                            if (segFill > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(segFill)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${chapter.number}/${chapters.size} · ${chapter.title}",
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.weight(1f),
                    )
                    val skipText = if (replayOnly) "Chiudi" else "Salta presentazione"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button, onClick = onFinishOrSkip)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = skipText,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 2. Barra salto diretto al capitolo (edge-to-edge)
            LazyRow(
                state = chaptersListState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(chapters, key = { _, ch -> ch.id }) { idx, ch ->
                    UninaFilterChip(
                        label = ch.shortLabel,
                        selected = idx == safeChapterIdx,
                        onClick = { jumpToChapter(idx) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 3. Stage interattivo live (componenti fedeli all'app che recitano le funzioni)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, ext.line, RoundedCornerShape(28.dp)),
            ) {
                AnimatedContent(
                    targetState = safeChapterIdx,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val forward = targetState >= initialState
                            (fadeIn(tween(240)) + slideInHorizontally(tween(240)) {
                                if (forward) it / 8 else -it / 8
                            }) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) {
                                if (forward) -it / 8 else it / 8
                            })
                        }
                    },
                    label = "showcase_chapter_stage",
                ) { idx ->
                    val sceneProgress = if (idx == safeChapterIdx) {
                        progress
                    } else {
                        lastChapterProgress.getOrElse(idx) { if (idx < safeChapterIdx) 1f else 0f }
                    }
                    when (idx) {
                        0 -> Chapter1OnboardingScene(progress = sceneProgress, reducedMotion = reducedMotion)
                        1 -> Chapter2TodayScene(progress = sceneProgress, reducedMotion = reducedMotion)
                        2 -> Chapter3ArchiveViewerScene(progress = sceneProgress, reducedMotion = reducedMotion)
                        3 -> Chapter4CoursesAgendaScene(progress = sceneProgress, reducedMotion = reducedMotion)
                        4 -> Chapter5CareerScene(progress = sceneProgress, reducedMotion = reducedMotion)
                        5 -> Chapter6StudyMapsScene(progress = sceneProgress, reducedMotion = reducedMotion)
                        6 -> Chapter7CommunityStatusScene(progress = sceneProgress, reducedMotion = reducedMotion)
                        else -> Chapter8SettingsSystemScene(progress = sceneProgress, reducedMotion = reducedMotion)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 4. Didascalia sincronizzata + selettore rapido sotto-scena (Beat A / B / C)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ext.tile)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedContent(
                    targetState = activeBeat.caption,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                        }
                    },
                    label = "showcase_caption",
                ) { captionText ->
                    Text(
                        text = captionText,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        lineHeight = 18.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.heightIn(min = 37.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        chapter.beats.indices.forEach { bIdx ->
                            val active = bIdx == activeBeatIdx
                            Box(
                                modifier = Modifier
                                    .height(24.dp)
                                    .width(if (active) 34.dp else 26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    )
                                    .semantics { contentDescription = "Scena ${bIdx + 1}" }
                                    .clickable(role = Role.Button) { jumpToBeat(bIdx) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${bIdx + 1}",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        text = if (reducedMotion) "Animazioni ridotte" else "Scena ${activeBeatIdx + 1}/${chapter.beats.size}",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 5. Controlli trasporto: Indietro, Play/Pausa, Avanti / Scegli l'account
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding(),
            ) {
                UninaDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Indietro (capitolo precedente)
                    val canGoBack = safeChapterIdx > 0
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(ext.tile.copy(alpha = if (canGoBack) 1f else 0.45f))
                            .clickable(
                                enabled = canGoBack,
                                role = Role.Button,
                                onClickLabel = "Capitolo precedente",
                            ) {
                                ShowcaseTimelineSpec.prevChapterIndex(safeChapterIdx)?.let(::jumpToChapter)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Capitolo precedente",
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = if (canGoBack) 1f else 0.4f),
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    // Play / Pausa
                    UninaPillButton(
                        text = if (isPlaying && !reducedMotion) "Pausa" else "Play",
                        icon = if (isPlaying && !reducedMotion) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        primary = false,
                        enabled = !reducedMotion,
                        onClick = {
                            if (!isPlaying && progress >= 0.99f) {
                                if (safeChapterIdx == chapters.lastIndex) {
                                    chapterIdx = 0
                                }
                                progress = 0f
                            }
                            isPlaying = !isPlaying
                        },
                        modifier = Modifier.weight(0.95f),
                    )

                    // Avanti / Scegli l'account / Chiudi
                    val isLast = safeChapterIdx == chapters.lastIndex
                    val nextLabel = when {
                        !isLast -> "Avanti"
                        replayOnly -> "Fine"
                        else -> "Inizia"
                    }
                    UninaPillButton(
                        text = nextLabel,
                        primary = true,
                        onClick = {
                            val nextIdx = ShowcaseTimelineSpec.nextChapterIndex(safeChapterIdx)
                            if (nextIdx != null) {
                                jumpToChapter(nextIdx)
                            } else {
                                onFinishOrSkip()
                            }
                        },
                        modifier = Modifier.weight(1.05f),
                    )
                }
            }
        }
    }
}
