package it.unina.informatica.app.ui.screens.showcase

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.ui.theme.ArchivoFonts
import kotlin.math.PI
import kotlin.math.sin

data class ShowcaseBeat(
    val id: String,
    val startFraction: Float,
    val endFraction: Float,
    val caption: String,
    val featureIds: List<String>,
)

data class ShowcaseChapter(
    val id: String,
    val number: Int,
    val shortLabel: String,
    val title: String,
    val durationMs: Long,
    val beats: List<ShowcaseBeat>,
) {
    val featureIds: Set<String>
        get() = beats.flatMap { it.featureIds }.toSet()
}

object ShowcaseTimelineSpec {
    val allInventoryIds: List<String> = (1..44).map { "F%02d".format(it) }

    val chapters: List<ShowcaseChapter> = listOf(
        ShowcaseChapter(
            id = "onboarding",
            number = 1,
            shortLabel = "1. Avvio",
            title = "Avvio & Profilo",
            durationMs = 8_500L,
            beats = listOf(
                ShowcaseBeat(
                    id = "ch1_account",
                    startFraction = 0f,
                    endFraction = 0.47f,
                    caption = "Parti subito in locale, oppure sincronizza gratis con Google o GitHub.",
                    featureIds = listOf("F01", "F02"),
                ),
                ShowcaseBeat(
                    id = "ch1_academic",
                    startFraction = 0.47f,
                    endFraction = 1f,
                    caption = "Scegli anno, canale e corsi seguiti: l'app si adatta subito a te.",
                    featureIds = listOf("F03"),
                ),
            ),
        ),
        ShowcaseChapter(
            id = "today",
            number = 2,
            shortLabel = "2. Oggi",
            title = "La tua giornata",
            durationMs = 9_000L,
            beats = listOf(
                ShowcaseBeat(
                    id = "ch2_live",
                    startFraction = 0f,
                    endFraction = 0.50f,
                    caption = "Orario live con aula in corso, pause e stato DIETI sempre visibile.",
                    featureIds = listOf("F04", "F05"),
                ),
                ShowcaseBeat(
                    id = "ch2_feed",
                    startFraction = 0.50f,
                    endFraction = 1f,
                    caption = "Prossimi appelli, materiali recenti, PDF in corso e stato aggiornamenti.",
                    featureIds = listOf("F06", "F07", "F08", "F09"),
                ),
            ),
        ),
        ShowcaseChapter(
            id = "archive_viewer",
            number = 3,
            shortLabel = "3. Archivio",
            title = "Archivio & PDF",
            durationMs = 10_500L,
            beats = listOf(
                ShowcaseBeat(
                    id = "ch3_search",
                    startFraction = 0f,
                    endFraction = 0.48f,
                    caption = "Cerca per sigla, filtra per docente o trova parole dentro i PDF offline.",
                    featureIds = listOf("F10", "F11", "F12", "F13", "F14"),
                ),
                ShowcaseBeat(
                    id = "ch3_viewer",
                    startFraction = 0.48f,
                    endFraction = 1f,
                    caption = "Leggi PDF con pagina scura, cambia IT/EN e apri Markdown, ZIP e foto.",
                    featureIds = listOf("F19", "F20", "F21", "F22", "F23"),
                ),
            ),
        ),
        ShowcaseChapter(
            id = "courses_agenda",
            number = 4,
            shortLabel = "4. Corsi",
            title = "Corsi & Agenda",
            durationMs = 9_500L,
            beats = listOf(
                ShowcaseBeat(
                    id = "ch4_course",
                    startFraction = 0f,
                    endFraction = 0.50f,
                    caption = "Fissa i corsi, spunta i file studiati e copia i codici Teams in un tocco.",
                    featureIds = listOf("F15", "F16", "F17", "F18"),
                ),
                ShowcaseBeat(
                    id = "ch4_agenda",
                    startFraction = 0.50f,
                    endFraction = 1f,
                    caption = "Salva gli appelli DIETI, esporta in .ics e consulta l'orario settimanale.",
                    featureIds = listOf("F24", "F25", "F26"),
                ),
            ),
        ),
        ShowcaseChapter(
            id = "career",
            number = 5,
            shortLabel = "5. Carriera",
            title = "Carriera & 110",
            durationMs = 10_000L,
            beats = listOf(
                ShowcaseBeat(
                    id = "ch5_libretto",
                    startFraction = 0f,
                    endFraction = 0.36f,
                    caption = "Registra i voti nel libretto: CFU e media ponderata crescono all'istante.",
                    featureIds = listOf("F27", "F28"),
                ),
                ShowcaseBeat(
                    id = "ch5_tower",
                    startFraction = 0.36f,
                    endFraction = 0.68f,
                    caption = "Simula il voto di laurea con bonus tempi, lodi e punti tesi fino al 110.",
                    featureIds = listOf("F29"),
                ),
                ShowcaseBeat(
                    id = "ch5_prereqs",
                    startFraction = 0.68f,
                    endFraction = 1f,
                    caption = "Esplora le propedeuticità e scopri quali esami sblocchi per primi.",
                    featureIds = listOf("F30"),
                ),
            ),
        ),
        ShowcaseChapter(
            id = "study_maps",
            number = 6,
            shortLabel = "6. Studio",
            title = "Studio & Mappe",
            durationMs = 9_500L,
            beats = listOf(
                ShowcaseBeat(
                    id = "ch6_pomodoro",
                    startFraction = 0f,
                    endFraction = 0.34f,
                    caption = "Studia col timer Pomodoro del corso e traccia le ore settimanali.",
                    featureIds = listOf("F31"),
                ),
                ShowcaseBeat(
                    id = "ch6_flashcards",
                    startFraction = 0.34f,
                    endFraction = 0.67f,
                    caption = "Ripassa per l'orale con le Flashcard (funzione in via di sviluppo).",
                    featureIds = listOf("F32"),
                ),
                ShowcaseBeat(
                    id = "ch6_maps",
                    startFraction = 0.67f,
                    endFraction = 1f,
                    caption = "Trova aule e laboratori a MSA e Via Claudio e avvia indicazioni.",
                    featureIds = listOf("F33"),
                ),
            ),
        ),
        ShowcaseChapter(
            id = "community_status",
            number = 7,
            shortLabel = "7. Community",
            title = "Community",
            durationMs = 8_500L,
            beats = listOf(
                ShowcaseBeat(
                    id = "ch7_community",
                    startFraction = 0f,
                    endFraction = 0.52f,
                    caption = "Condividi appunti, tracce o bug fino a 90 MB anche senza account GitHub.",
                    featureIds = listOf("F34", "F35"),
                ),
                ShowcaseBeat(
                    id = "ch7_status",
                    startFraction = 0.52f,
                    endFraction = 1f,
                    caption = "Controlla stato DIETI e servizi UNINA con storico interattivo latenza.",
                    featureIds = listOf("F36"),
                ),
            ),
        ),
        ShowcaseChapter(
            id = "settings_system",
            number = 8,
            shortLabel = "8. Sistema",
            title = "Temi & Sistema",
            durationMs = 9_500L,
            beats = listOf(
                ShowcaseBeat(
                    id = "ch8_settings",
                    startFraction = 0f,
                    endFraction = 0.52f,
                    caption = "Tema scuro AMOLED, notifiche, backup JSON, Google Spark e Privacy.",
                    featureIds = listOf("F37", "F38", "F39", "F40", "F41", "F42"),
                ),
                ShowcaseBeat(
                    id = "ch8_android",
                    startFraction = 0.52f,
                    endFraction = 1f,
                    caption = "Widget Home, scorciatoie, deep link portale e condivisione da altre app.",
                    featureIds = listOf("F43", "F44"),
                ),
            ),
        ),
    )

    val totalDurationMs: Long = chapters.sumOf { it.durationMs }

    fun coveredFeatureIds(): Set<String> = chapters.flatMap { it.featureIds }.toSet()

    fun missingFeatureIds(): Set<String> = allInventoryIds.toSet() - coveredFeatureIds()

    fun activeBeatIndex(chapter: ShowcaseChapter, progress: Float): Int {
        val p = progress.coerceIn(0f, 1f)
        val idx = chapter.beats.indexOfLast { p >= it.startFraction }
        return idx.coerceIn(0, chapter.beats.lastIndex)
    }

    fun activeBeat(chapter: ShowcaseChapter, progress: Float): ShowcaseBeat =
        chapter.beats[activeBeatIndex(chapter, progress)]

    fun nextChapterIndex(current: Int): Int? =
        if (current < chapters.lastIndex) current + 1 else null

    fun prevChapterIndex(current: Int): Int? =
        if (current > 0) current - 1 else null
}

object ShowcaseMotionPolicy {
    /**
     * Equivalente Android di `prefers-reduced-motion`: legge `ANIMATOR_DURATION_SCALE`
     * dalle impostazioni di accessibilità/sistema (0f = animazioni disattivate).
     */
    fun isReducedMotion(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)
}

/**
 * Normalizza [progress] nell'intervallo `[start, end]` con curva smoothstep `[0f..1f]`.
 */
fun segmentProgress(progress: Float, start: Float, end: Float, reducedMotion: Boolean = false): Float {
    if (reducedMotion) return if (progress >= start) 1f else 0f
    if (end <= start) return if (progress >= start) 1f else 0f
    val raw = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return raw * raw * (3f - 2f * raw)
}

/**
 * Restituisce un picco `0f -> 1f -> 0f` centrato su un tap nell'intervallo `[start, end]`.
 */
fun tapPulse(progress: Float, start: Float, end: Float, reducedMotion: Boolean = false): Float {
    if (reducedMotion || progress < start || progress > end || end <= start) return 0f
    val t = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return sin(t * PI).toFloat().coerceIn(0f, 1f)
}

/**
 * Digitazione progressiva realistica di [fullText] tra `[start, end]`.
 */
fun typedPrefix(
    fullText: String,
    progress: Float,
    start: Float,
    end: Float,
    reducedMotion: Boolean = false,
): String {
    if (reducedMotion) return if (progress >= start) fullText else ""
    if (progress <= start) return ""
    if (progress >= end || end <= start) return fullText
    val frac = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    val count = (fullText.length * frac).toInt().coerceIn(0, fullText.length)
    return fullText.take(count)
}

fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

/**
 * Registra le coordinate normalizzate (0..1) del centro dei widget interattivi dentro
 * lo stage così che il cursore di tocco atterri al pixel esatto su qualunque schermo/densità.
 */
@Stable
class ShowcaseTargetRegistry {
    var stageRootOffset by mutableStateOf(Offset.Zero)
    var stageSize by mutableStateOf(IntSize.Zero)
    private val centers = mutableStateMapOf<String, Offset>()

    fun updateTarget(key: String, centerInRoot: Offset) {
        if (stageSize.width <= 0 || stageSize.height <= 0) return
        val nx = ((centerInRoot.x - stageRootOffset.x) / stageSize.width.toFloat()).coerceIn(0.05f, 0.95f)
        val ny = ((centerInRoot.y - stageRootOffset.y) / stageSize.height.toFloat()).coerceIn(0.05f, 0.95f)
        val next = Offset(nx, ny)
        val prev = centers[key]
        if (prev == null || kotlin.math.abs(prev.x - next.x) > 0.002f || kotlin.math.abs(prev.y - next.y) > 0.002f) {
            centers[key] = next
        }
    }

    fun point(key: String, fallbackX: Float, fallbackY: Float): Offset =
        centers[key] ?: Offset(fallbackX, fallbackY)
}

@Composable
fun rememberShowcaseTargets(): ShowcaseTargetRegistry = remember { ShowcaseTargetRegistry() }

fun Modifier.showcaseStageRoot(registry: ShowcaseTargetRegistry): Modifier =
    onGloballyPositioned { coords ->
        registry.stageRootOffset = coords.positionInRoot()
        registry.stageSize = coords.size
    }

fun Modifier.showcaseTarget(registry: ShowcaseTargetRegistry, key: String): Modifier =
    onGloballyPositioned { coords ->
        val pos = coords.positionInRoot()
        val center = Offset(
            x = pos.x + coords.size.width / 2f,
            y = pos.y + coords.size.height / 2f,
        )
        registry.updateTarget(key, center)
    }

@Composable
fun ShowcaseBeatCrossfade(
    beatIndex: Int,
    reducedMotion: Boolean,
    content: @Composable (Int) -> Unit,
) {
    AnimatedContent(
        targetState = beatIndex,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                fadeIn(tween(220)) togetherWith fadeOut(tween(140))
            }
        },
        label = "showcase_beat_crossfade",
    ) { bIdx ->
        content(bIdx)
    }
}

/**
 * Cursore di tocco animato (causa -> effetto) reso interamente via `graphicsLayer`
 * per zero layout thrashing e 60fps fluidi. Nascosto automaticamente in modalità reduced-motion.
 */
@Composable
fun ShowcaseTouchPointerOverlay(
    xFraction: Float,
    yFraction: Float,
    tapStrength: Float,
    visible: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible || reducedMotion) return
    val primary = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val sizePx = with(density) { 44.dp.toPx() }
        val tx = (wPx * xFraction.coerceIn(0.05f, 0.95f)) - sizePx / 2f
        val ty = (hPx * yFraction.coerceIn(0.05f, 0.95f)) - sizePx / 2f
        val pressScale = 1f - 0.16f * tapStrength
        val ringScale = 0.85f + 0.95f * tapStrength
        val ringAlpha = (0.55f * (1f - tapStrength * 0.65f) * (0.25f + 0.75f * tapStrength)).coerceIn(0f, 0.65f)

        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    translationX = tx
                    translationY = ty
                },
            contentAlignment = Alignment.Center,
        ) {
            if (tapStrength > 0.02f) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                            alpha = ringAlpha
                        }
                        .clip(CircleShape)
                        .border(2.dp, primary, CircleShape)
                        .background(primary.copy(alpha = 0.14f)),
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.28f))
                    .border(2.dp, Color.White.copy(alpha = 0.92f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(primary),
                )
            }
        }
    }
}

@Composable
internal fun StageTinyTag(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
