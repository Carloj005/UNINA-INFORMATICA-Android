package it.unina.informatica.app.ui.screens.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.ui.components.UninaSwitch
import it.unina.informatica.app.ui.components.statusColorFor
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme
import it.unina.informatica.app.ui.theme.UninaBgLight
import it.unina.informatica.app.ui.theme.UninaOn2Light
import it.unina.informatica.app.ui.theme.UninaOnLight
import it.unina.informatica.app.ui.theme.UninaTileLight
import java.util.Locale
import kotlin.math.abs

/**
 * Capitolo 5 — Carriera, Voto di Laurea & Propedeuticità (F27, F28, F29, F30)
 * Beat A (0.00..0.36): Hub Carriera + Libretto tastierino -> tap 30L -> barra CFU & media crescono live
 * Beat B (0.36..0.68): Torre Voto di Laurea a 4 livelli cresce fino a 110 (3 anni + bonus)
 * Beat C (0.68..1.00): Grafo Propedeuticità -> Programmazione 1 superata sblocca Strutture Dati & Algoritmi
 */
@Composable
fun Chapter5CareerScene(
    progress: Float,
    reducedMotion: Boolean,
) {
    val ext = LocalDesignColors.current
    val targets = rememberShowcaseTargets()
    val currentBeat = when {
        progress < 0.36f -> 0
        progress < 0.68f -> 1
        else -> 2
    }

    val pKey30L = targets.point("key_30L", 0.82f, 0.48f)
    val pSeg3y = targets.point("seg_3y", 0.22f, 0.09f)
    val pNodeProg1 = targets.point("node_prog1", 0.50f, 0.24f)

    val pointerX: Float
    val pointerY: Float
    val tap: Float
    when (currentBeat) {
        0 -> {
            val g = segmentProgress(progress, 0.06f, 0.17f, reducedMotion)
            pointerX = lerpFloat(0.28f, pKey30L.x, g)
            pointerY = lerpFloat(0.32f, pKey30L.y, g)
            tap = tapPulse(progress, 0.17f, 0.25f, reducedMotion)
        }
        1 -> {
            val g = segmentProgress(progress, 0.37f, 0.43f, reducedMotion)
            pointerX = lerpFloat(0.60f, pSeg3y.x, g)
            pointerY = lerpFloat(0.26f, pSeg3y.y, g)
            tap = tapPulse(progress, 0.43f, 0.50f, reducedMotion)
        }
        else -> {
            val g = segmentProgress(progress, 0.70f, 0.77f, reducedMotion)
            pointerX = lerpFloat(0.65f, pNodeProg1.x, g)
            pointerY = lerpFloat(0.54f, pNodeProg1.y, g)
            tap = tapPulse(progress, 0.77f, 0.85f, reducedMotion)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .showcaseStageRoot(targets),
    ) {
        val compact = maxHeight < 330.dp || maxWidth < 310.dp
        val pad = if (compact) 10.dp else 15.dp

        ShowcaseBeatCrossfade(beatIndex = currentBeat, reducedMotion = reducedMotion) { beat ->
            val p = if (beat == currentBeat) {
                progress
            } else {
                when (beat) {
                    0 -> 0.35f
                    1 -> if (beat < currentBeat) 0.67f else 0.37f
                    else -> 0.99f
                }
            }
            val gradeAdded = p >= 0.21f || reducedMotion
            val towerAnim = segmentProgress(p, 0.42f, 0.62f, reducedMotion)
            val prereqUnlocked = p >= 0.80f || (beat == 2 && reducedMotion)

            when (beat) {
                0 -> {
                    // Beat A: Hub Hero Carriera + Libretto keypad + esame appena registrato
                    val cfuNow = if (gradeAdded) 123 else 114
                    val avgNow = if (gradeAdded) "27,92" else "27,40"
                    val barFill = if (gradeAdded) 0.70f else 0.63f

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(ext.deep)
                                .padding(if (compact) 12.dp else 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "$cfuNow",
                                        fontFamily = ArchivoFonts.condensedNum,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (compact) 34.sp else 40.sp,
                                        lineHeight = 34.sp,
                                        color = Color.White,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                    Text(
                                        text = "CFU su 180",
                                        fontFamily = ArchivoFonts.body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.padding(bottom = 3.dp),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Media", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = Color(0xFFC9DAF5))
                                    Text(
                                        text = avgNow,
                                        fontFamily = ArchivoFonts.condensedNum,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = Color.White,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }

                            // Barra segmentata multicolore
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.16f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth(barFill)
                                        .fillMaxHeight(),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    val segs = if (gradeAdded) {
                                        listOf(
                                            CoursePalette.toneFor("Programmazione 1").inkDark to 1.2f,
                                            CoursePalette.toneFor("Architettura degli Elaboratori").inkDark to 1f,
                                            CoursePalette.toneFor("Sistemi Operativi").inkDark to 1f,
                                            CoursePalette.toneFor("Analisi e Progettazione di Algoritmi").inkDark to 1.1f,
                                        )
                                    } else {
                                        listOf(
                                            CoursePalette.toneFor("Programmazione 1").inkDark to 1.2f,
                                            CoursePalette.toneFor("Architettura degli Elaboratori").inkDark to 1f,
                                            CoursePalette.toneFor("Sistemi Operativi").inkDark to 1f,
                                        )
                                    }
                                    segs.forEach { (col, w) ->
                                        Box(Modifier.weight(w).fillMaxHeight().background(col))
                                    }
                                }
                            }
                        }

                        // Mini-foglio Registra voto Libretto
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(ext.tile)
                                .padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Registra · Algoritmi (9 CFU)",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                if (gradeAdded) {
                                    StageTinyTag("Salvato!", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("27", "28", "29", "30", "30L").forEach { g ->
                                    val active = g == "30L" && gradeAdded
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .then(if (g == "30L") Modifier.showcaseTarget(targets, "key_30L") else Modifier)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = g,
                                            fontFamily = ArchivoFonts.condensedNum,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                            }
                        }

                        if (!compact) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (gradeAdded) MaterialTheme.colorScheme.primaryContainer else ext.tile)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = if (gradeAdded) "Libretto · 14 esami registrati" else "Libretto · 13 esami registrati",
                                        fontFamily = ArchivoFonts.body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = if (gradeAdded) "Ultimo: Algoritmi · 30L (9 CFU)" else "Include esami a scelta e lodi",
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StageTinyTag(
                                    text = if (gradeAdded) "+9 CFU" else "Hub",
                                    containerColor = if (gradeAdded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    contentColor = if (gradeAdded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // Beat B: Simulatore Torre Voto di Laurea fino a 110
                    val displayedScore = (103 + (7 * towerAnim)).toInt().coerceIn(103, 110)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                    ) {
                        // Segmented 3 anni | 4 anni | Di più
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp))
                                .background(ext.tile)
                                .padding(3.dp),
                        ) {
                            listOf("3 anni", "4 anni", "Di più").forEachIndexed { idx, lbl ->
                                val sel = idx == 0
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .then(if (idx == 0) Modifier.showcaseTarget(targets, "seg_3y") else Modifier)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = lbl,
                                        fontFamily = ArchivoFonts.condensedTime,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Torre 4 blocchi impilati
                            Column(
                                modifier = Modifier
                                    .width(if (compact) 94.dp else 108.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(ext.deep)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                StageTinyTag("IN CORSO", Color.White.copy(alpha = 0.16f), Color.White)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$displayedScore",
                                        fontFamily = ArchivoFonts.ultraCondensedNum,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (compact) 42.sp else 50.sp,
                                        lineHeight = 44.sp,
                                        color = Color.White,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                    Text("su 110", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = Color(0xFFC9DAF5))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (compact) 66.dp else 88.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    listOf(
                                        0.45f to ext.tower1,
                                        0.66f to ext.tower2,
                                        0.85f to ext.tower3,
                                        1.00f to Color.White,
                                    ).forEach { (h, col) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight((0.20f + (h - 0.20f) * towerAnim).coerceIn(0.15f, 1f))
                                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                .background(col),
                                        )
                                    }
                                }
                            }

                            // Legenda componenti voto
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    text = "Proiezione laurea",
                                    fontFamily = ArchivoFonts.displayWide,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                listOf(
                                    Triple("Base media 27,9", "102", ext.tower1),
                                    Triple("Bonus in corso", "+3", ext.tower2),
                                    Triple("Lodi accumulate", "+2", ext.tower3),
                                    Triple("Prova finale", "+3", ext.tower4),
                                ).forEach { (lbl, pts, dotCol) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(Modifier.size(9.dp).clip(CircleShape).background(dotCol))
                                            Text(lbl, fontFamily = ArchivoFonts.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(pts, fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground)
                                    }
                                }
                                if (!compact) {
                                    Spacer(Modifier.height(2.dp))
                                    StageTinyTag(
                                        text = "Media target 110: 27,8",
                                        containerColor = ext.tile,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Beat C: Grafo Propedeuticità & Percorso Esame
                    val lineColor = if (prereqUnlocked) MaterialTheme.colorScheme.primary else ext.line
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
                    ) {
                        Text(
                            text = "Propedeuticità · Cosa sblocca cosa",
                            fontFamily = ArchivoFonts.displayWide,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 15.sp else 16.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )

                        // Nodo radice: Programmazione 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .showcaseTarget(targets, "node_prog1")
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (prereqUnlocked) MaterialTheme.colorScheme.primary else ext.tile)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "Programmazione 1",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (prereqUnlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = if (prereqUnlocked) "Superato (29) · ne apre 2" else "Prerequisito del 1° anno",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 11.5.sp,
                                    color = if (prereqUnlocked) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (prereqUnlocked) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                            }
                        }

                        // Connettore verticale + 2 esami figli sbloccati
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(if (compact) 86.dp else 98.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(lineColor),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "Strutture Dati (APSD)" to "19 gen",
                                    "Algoritmi" to "26 gen",
                                ).forEach { (name, nextDate) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (prereqUnlocked) MaterialTheme.colorScheme.primaryContainer else ext.tile)
                                            .padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = name,
                                            fontFamily = ArchivoFonts.body,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        StageTinyTag(
                                            text = if (prereqUnlocked) "Sbloccato · $nextDate" else "Bloccato",
                                            containerColor = if (prereqUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                            contentColor = if (prereqUnlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ShowcaseTouchPointerOverlay(
            xFraction = pointerX,
            yFraction = pointerY,
            tapStrength = tap,
            visible = true,
            reducedMotion = reducedMotion,
        )
    }
}

/**
 * Capitolo 6 — Studio & Mappe Campus (F31, F32, F33)
 * Beat A (0.00..0.34): Timer Pomodoro colorato -> tap Avvia -> scandisce 25:00 -> 24:58 + barre 7 giorni
 * Beat B (0.34..0.67): Flashcard ("In sviluppo") -> tap flip Domanda -> Risposta -> tap "La so" (12 -> 13)
 * Beat C (0.67..1.00): Mappe MSA / Via Claudio -> digita "T2" -> Hero Aula T2 + mappa zoom + pin + Portami lì
 */
@Composable
fun Chapter6StudyMapsScene(
    progress: Float,
    reducedMotion: Boolean,
) {
    val ext = LocalDesignColors.current
    val isDark = LocalIsDarkTheme.current
    val targets = rememberShowcaseTargets()
    val currentBeat = when {
        progress < 0.34f -> 0
        progress < 0.67f -> 1
        else -> 2
    }

    val pPomoPlay = targets.point("btn_pomo_play", 0.28f, 0.44f)
    val pFlashCard = targets.point("card_flash", 0.50f, 0.50f)
    val pLaSo = targets.point("btn_laso", 0.74f, 0.88f)
    val pMapsGo = targets.point("btn_maps_go", 0.76f, 0.25f)

    val pointerX: Float
    val pointerY: Float
    val tap: Float
    when (currentBeat) {
        0 -> {
            val g = segmentProgress(progress, 0.04f, 0.12f, reducedMotion)
            pointerX = lerpFloat(0.55f, pPomoPlay.x, g)
            pointerY = lerpFloat(0.20f, pPomoPlay.y, g)
            tap = tapPulse(progress, 0.12f, 0.20f, reducedMotion)
        }
        1 -> {
            if (progress < 0.54f) {
                val g = segmentProgress(progress, 0.37f, 0.45f, reducedMotion)
                pointerX = lerpFloat(0.70f, pFlashCard.x, g)
                pointerY = lerpFloat(0.28f, pFlashCard.y, g)
                tap = tapPulse(progress, 0.45f, 0.52f, reducedMotion)
            } else {
                val g = segmentProgress(progress, 0.52f, 0.58f, reducedMotion)
                pointerX = lerpFloat(pFlashCard.x, pLaSo.x, g)
                pointerY = lerpFloat(pFlashCard.y, pLaSo.y, g)
                tap = tapPulse(progress, 0.58f, 0.65f, reducedMotion)
            }
        }
        else -> {
            val g = segmentProgress(progress, 0.74f, 0.80f, reducedMotion)
            pointerX = lerpFloat(0.45f, pMapsGo.x, g)
            pointerY = lerpFloat(0.58f, pMapsGo.y, g)
            tap = tapPulse(progress, 0.80f, 0.88f, reducedMotion)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .showcaseStageRoot(targets),
    ) {
        val compact = maxHeight < 330.dp || maxWidth < 310.dp
        val pad = if (compact) 10.dp else 15.dp

        ShowcaseBeatCrossfade(beatIndex = currentBeat, reducedMotion = reducedMotion) { beat ->
            val p = if (beat == currentBeat) {
                progress
            } else {
                when (beat) {
                    0 -> 0.33f
                    1 -> if (beat < currentBeat) 0.66f else 0.35f
                    else -> 0.99f
                }
            }
            val pomoStarted = p >= 0.14f || reducedMotion
            val pomoSec = if (!pomoStarted) 0 else (59 - ((p - 0.14f) / 0.20f * 2f).toInt().coerceIn(0, 2))
            val pomoText = if (!pomoStarted) "25:00" else String.format(Locale.ITALIAN, "24:%02d", pomoSec)
            val pomoFrac = if (!pomoStarted) 0f else lerpFloat(0.06f, 0.22f, segmentProgress(p, 0.14f, 0.33f, reducedMotion))

            val cardFlipped = p >= 0.49f || (beat == 1 && reducedMotion)
            val cardMastered = p >= 0.59f || (beat == 1 && reducedMotion)
            val flipSqueeze = if (reducedMotion) 1f else {
                val t = ((p - 0.45f) / 0.08f).coerceIn(0f, 1f)
                if (p in 0.45f..0.53f) (abs(t - 0.5f) * 2f).coerceAtLeast(0.15f) else 1f
            }

            val mapQuery = typedPrefix("T2", p, 0.70f, 0.78f, reducedMotion)
            val roomFocused = p >= 0.80f || (beat == 2 && reducedMotion)
            val mapZoom = lerpFloat(1.0f, 1.22f, segmentProgress(p, 0.80f, 0.96f, reducedMotion))

            when (beat) {
                0 -> {
                    // Beat A: Pomodoro + Statistiche 7 giorni
                    val tone = CoursePalette.toneFor("Analisi e Progettazione di Algoritmi")
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(tone.fill)
                                .padding(if (compact) 12.dp else 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Algoritmi · Studio", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = tone.onFill)
                            Text(
                                text = pomoText,
                                fontFamily = ArchivoFonts.ultraCondensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (compact) 46.sp else 54.sp,
                                lineHeight = 46.sp,
                                color = tone.onFill,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(tone.onFill.copy(alpha = 0.25f)),
                            ) {
                                Box(Modifier.fillMaxWidth(pomoFrac).fillMaxHeight().background(tone.onFill))
                            }
                            Spacer(Modifier.height(2.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .showcaseTarget(targets, "btn_pomo_play")
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tone.onFill.copy(alpha = 0.18f)),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(if (pomoStarted) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = tone.onFill, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (pomoStarted) "Pausa" else "Avvia", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = tone.onFill)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tone.onFill.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("25 / 45 / 50 min", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, color = tone.onFill)
                                }
                            }
                        }

                        // Ultimi 7 giorni
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ext.tile)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Ultimi 7 giorni", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground)
                                Text("4h 35m", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            Box(Modifier.fillMaxWidth(if (pomoStarted) 0.86f else 0.72f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(tone.ink(isDark)))
                            Box(Modifier.fillMaxWidth(0.52f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(CoursePalette.toneFor("Reti e Programmazione Distribuita").ink(isDark)))
                        }
                    }
                }

                1 -> {
                    // Beat B: Flashcard ("In sviluppo") con flip live
                    val deckTone = CoursePalette.toneFor("Economia e Organizzazione Aziendale")
                    val knownCount = if (cardMastered) 13 else 12
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
                    ) {
                        // Banner esplicito "In sviluppo"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ext.tile)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(Icons.Rounded.Science, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Flashcard orali · In sviluppo (Beta)",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$knownCount domande su 24 le sai", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onBackground)
                            Text("${(knownCount * 100) / 24}%", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }

                        // Card domanda/risposta che si gira
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .showcaseTarget(targets, "card_flash")
                                .graphicsLayer { scaleX = flipSqueeze }
                                .clip(RoundedCornerShape(22.dp))
                                .background(deckTone.fill)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (cardFlipped) "Risposta · Domanda 13 di 24" else "Domanda 13 di 24",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = deckTone.onFill.copy(alpha = 0.88f),
                            )
                            Text(
                                text = if (cardFlipped) {
                                    "MergeSort garantisce complessità Θ(n log n) anche nel caso peggiore, usando spazio O(n)."
                                } else {
                                    "Qual è la complessità asintotica di MergeSort?"
                                },
                                fontFamily = if (cardFlipped) ArchivoFonts.body else ArchivoFonts.displayWide,
                                fontWeight = if (cardFlipped) FontWeight.Medium else FontWeight.Bold,
                                fontSize = if (cardFlipped) 13.5.sp else 17.sp,
                                lineHeight = if (cardFlipped) 19.sp else 22.sp,
                                color = deckTone.onFill,
                            )
                            Text(
                                text = if (cardFlipped) "Tocca per nascondere" else "Tocca per girare la card",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = deckTone.onFill.copy(alpha = 0.78f),
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ext.tile),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Da ripassare", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onBackground)
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .showcaseTarget(targets, "btn_laso")
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("La so", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }

                else -> {
                    // Beat C: Mappe Campus MSA / Via Claudio + ricerca T2 + Hero aula + zoom pin
                    val primaryColor = MaterialTheme.colorScheme.primary
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StageTinyTag("Monte Sant'Angelo", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                            StageTinyTag("Via Claudio", ext.tile, MaterialTheme.colorScheme.onBackground)
                            Spacer(Modifier.weight(1f))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ext.tile)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Search, null, tint = primaryColor, modifier = Modifier.size(13.dp))
                                Text(if (mapQuery.isEmpty()) "Aula..." else mapQuery, fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onBackground)
                            }
                        }

                        // Hero blu aula selezionata
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(ext.deep)
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Aula T2", fontFamily = ArchivoFonts.displayWide, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                Text("Edificio 5A · Piano Terra · MSA", fontFamily = ArchivoFonts.body, fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.85f))
                            }
                            Box(modifier = Modifier.showcaseTarget(targets, "btn_maps_go")) {
                                MiniIconPill(Icons.Rounded.Directions, "Portami lì", Color.White, Color(0xFF0F2C59))
                            }
                        }

                        // Piantina schematica campus zoomabile con pin pulsante
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(ext.tile),
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = mapZoom
                                        scaleY = mapZoom
                                    },
                            ) {
                                val lineCol = primaryColor.copy(alpha = 0.22f)
                                val blockCol = primaryColor.copy(alpha = 0.14f)
                                drawLine(lineCol, Offset(0f, size.height * 0.65f), Offset(size.width, size.height * 0.40f), strokeWidth = 10f, cap = StrokeCap.Round)
                                drawLine(lineCol, Offset(size.width * 0.30f, 0f), Offset(size.width * 0.55f, size.height), strokeWidth = 8f, cap = StrokeCap.Round)
                                drawRoundRect(blockCol, topLeft = Offset(size.width * 0.12f, size.height * 0.15f), size = androidx.compose.ui.geometry.Size(size.width * 0.26f, size.height * 0.32f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f))
                                drawRoundRect(primaryColor.copy(alpha = if (roomFocused) 0.32f else 0.18f), topLeft = Offset(size.width * 0.52f, size.height * 0.22f), size = androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.36f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f))
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 26.dp, bottom = 10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(primaryColor)
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.LocationOn, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Edificio 5A · T2", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        ShowcaseTouchPointerOverlay(
            xFraction = pointerX,
            yFraction = pointerY,
            tapStrength = tap,
            visible = true,
            reducedMotion = reducedMotion,
        )
    }
}

/**
 * Capitolo 7 — Community & Stato Servizi (F34, F35, F36)
 * Beat A (0.00..0.52): Preset Condividi Materiale + titolo digitato + allegato 2,4 MB (senza GitHub) -> inviato #48
 * Beat B (0.52..1.00): Stato Servizi UNINA -> grafico 24 barre uptime -> tap barra mostra data/stato/latenza
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chapter7CommunityStatusScene(
    progress: Float,
    reducedMotion: Boolean,
) {
    val ext = LocalDesignColors.current
    val targets = rememberShowcaseTargets()
    val currentBeat = if (progress >= 0.52f) 1 else 0

    val pBtnSend = targets.point("btn_send", 0.50f, 0.88f)
    val pUptimeBar = targets.point("uptime_bar_17", 0.71f, 0.31f)

    val pointerX: Float
    val pointerY: Float
    val tap: Float
    if (currentBeat == 0) {
        val g = segmentProgress(progress, 0.24f, 0.34f, reducedMotion)
        pointerX = lerpFloat(0.40f, pBtnSend.x, g)
        pointerY = lerpFloat(0.50f, pBtnSend.y, g)
        tap = tapPulse(progress, 0.34f, 0.43f, reducedMotion)
    } else {
        val g = segmentProgress(progress, 0.58f, 0.69f, reducedMotion)
        pointerX = lerpFloat(0.30f, pUptimeBar.x, g)
        pointerY = lerpFloat(0.55f, pUptimeBar.y, g)
        tap = tapPulse(progress, 0.69f, 0.78f, reducedMotion)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .showcaseStageRoot(targets),
    ) {
        val compact = maxHeight < 330.dp || maxWidth < 310.dp
        val pad = if (compact) 10.dp else 15.dp

        ShowcaseBeatCrossfade(beatIndex = currentBeat, reducedMotion = reducedMotion) { beat ->
            val p = if (beat == currentBeat) progress else if (beat < currentBeat) 0.51f else 0.53f
            val typedTitle = typedPrefix("Appunti Reti completi", p, 0.06f, 0.24f, reducedMotion)
            val attached = p >= 0.26f || reducedMotion
            val sent = p >= 0.38f || reducedMotion
            val selectedBar = if (p >= 0.72f || (beat == 1 && reducedMotion)) 17 else null

            if (beat == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Community", fontFamily = ArchivoFonts.displayWide, fontWeight = FontWeight.Bold, fontSize = 16.5.sp, color = MaterialTheme.colorScheme.onBackground)
                        StageTinyTag("Senza account GitHub", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    // Preset chips
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        StageTinyTag("Condividi Materiale", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                        StageTinyTag("Bug App", ext.tile, MaterialTheme.colorScheme.onBackground)
                        StageTinyTag("Teams", ext.tile, MaterialTheme.colorScheme.onBackground)
                        StageTinyTag("Materiali cercati", ext.tile, MaterialTheme.colorScheme.onBackground)
                    }

                    // Campo titolo con digitazione animata
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ext.tile)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text("Titolo segnalazione", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (typedTitle.isEmpty()) "Es. Appunti lezioni..." else typedTitle,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    if (attached) {
                        MiniIconPill(
                            Icons.Rounded.AttachFile,
                            "reti_lez05.pdf · 2,4 MB (max 90 MB)",
                            ext.tile,
                            MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    if (sent) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .showcaseTarget(targets, "btn_send")
                                .clip(RoundedCornerShape(16.dp))
                                .background(ext.ok.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = ext.ok, modifier = Modifier.size(19.dp))
                            Text(
                                text = "Segnalazione #48 inviata via Gateway!",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = ext.ok,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .showcaseTarget(targets, "btn_send")
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Invia segnalazione", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            } else {
                // Beat B: Stato Servizi UNINA + grafico 24 controlli toccabile
                val samples = listOf(
                    "online", "online", "online", "online", "degraded", "online",
                    "online", "online", "online", "online", "online", "online",
                    "online", "online", "degraded", "online", "online", "online",
                    "online", "online", "online", "online", "online", "online",
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Tutto online", fontFamily = ArchivoFonts.displayWide, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
                        StageTinyTag("99,4% uptime", ext.ok.copy(alpha = 0.16f), ext.ok)
                    }

                    // Barra storico uptime
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ext.tile)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Ultimi 36 controlli automatici (ogni 30 min)", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            samples.forEachIndexed { idx, st ->
                                val isSel = selectedBar == idx
                                val dim = selectedBar != null && !isSel
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (isSel) 30.dp else 24.dp)
                                        .then(if (idx == 17) Modifier.showcaseTarget(targets, "uptime_bar_17") else Modifier)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(statusColorFor(st).copy(alpha = if (dim) 0.35f else 1f)),
                                )
                            }
                        }
                        Text(
                            text = if (selectedBar != null) "Oggi 12:30 · Online · 142 ms" else "Tocca una barra per data, stato e latenza",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = if (selectedBar != null) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            color = if (selectedBar != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Servizi monitorati
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Portale DIETI · 0,1s", "Segrepass · 0,3s").forEach { svc ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.tile)
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(ext.ok))
                                Text(svc, fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    if (!compact) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ext.tile.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CloudDone, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Anche se DIETI è offline, l'app resta consultabile",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        ShowcaseTouchPointerOverlay(
            xFraction = pointerX,
            yFraction = pointerY,
            tapStrength = tap,
            visible = true,
            reducedMotion = reducedMotion,
        )
    }
}

/**
 * Capitolo 8 — Temi, Cloud, Privacy & Integrazioni Android (F37..F44)
 * Beat A (0.00..0.52): Impostazioni -> tap switch Tema scuro AMOLED (inversione live!) + Notifiche + Cloud Spark / GitHub / JSON / Privacy
 * Beat B (0.52..1.00): Widget Glance Home + App Shortcuts + Deep Link Portale + Android Share Sheet
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chapter8SettingsSystemScene(
    progress: Float,
    reducedMotion: Boolean,
) {
    val ext = LocalDesignColors.current
    val targets = rememberShowcaseTargets()
    val currentBeat = if (progress >= 0.52f) 1 else 0

    val pSwAmoled = targets.point("sw_amoled", 0.84f, 0.24f)
    val pSwNotif = targets.point("sw_notif", 0.84f, 0.42f)
    val pShare = targets.point("card_share", 0.50f, 0.72f)

    val pointerX: Float
    val pointerY: Float
    val tap: Float
    if (currentBeat == 0) {
        if (progress < 0.30f) {
            val g = segmentProgress(progress, 0.08f, 0.20f, reducedMotion)
            pointerX = lerpFloat(0.45f, pSwAmoled.x, g)
            pointerY = lerpFloat(0.50f, pSwAmoled.y, g)
            tap = tapPulse(progress, 0.20f, 0.28f, reducedMotion)
        } else {
            val g = segmentProgress(progress, 0.28f, 0.34f, reducedMotion)
            pointerX = lerpFloat(pSwAmoled.x, pSwNotif.x, g)
            pointerY = lerpFloat(pSwAmoled.y, pSwNotif.y, g)
            tap = tapPulse(progress, 0.34f, 0.42f, reducedMotion)
        }
    } else {
        val g = segmentProgress(progress, 0.72f, 0.82f, reducedMotion)
        pointerX = lerpFloat(0.50f, pShare.x, g)
        pointerY = lerpFloat(0.88f, pShare.y, g)
        tap = tapPulse(progress, 0.82f, 0.90f, reducedMotion)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .showcaseStageRoot(targets),
    ) {
        val compact = maxHeight < 330.dp || maxWidth < 310.dp
        val pad = if (compact) 10.dp else 15.dp

        ShowcaseBeatCrossfade(beatIndex = currentBeat, reducedMotion = reducedMotion) { beat ->
            val p = if (beat == currentBeat) progress else if (beat < currentBeat) 0.51f else 0.53f
            val amoledPreviewOn = p >= 0.24f || reducedMotion
            val notifOn = p >= 0.36f || reducedMotion
            val shareSheetSlide = segmentProgress(p, 0.66f, 0.80f, reducedMotion)

            if (beat == 0) {
                // Beat A: Switch tema Chiaro -> Nero pieno AMOLED live!
                val bg = if (amoledPreviewOn) Color.Black else UninaBgLight
                val tile = if (amoledPreviewOn) Color(0xFF141B29) else UninaTileLight
                val fg = if (amoledPreviewOn) Color(0xFFF1F5F9) else UninaOnLight
                val sub = if (amoledPreviewOn) Color(0xFFA3B3C9) else UninaOn2Light
                val accent = if (amoledPreviewOn) Color(0xFF60A5FA) else Color(0xFF1D4ED8)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bg)
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Impostazioni", fontFamily = ArchivoFonts.displayWide, fontWeight = FontWeight.Bold, fontSize = 16.5.sp, color = fg)
                        StageTinyTag(
                            text = if (amoledPreviewOn) "Nero AMOLED" else "Tema Chiaro",
                            containerColor = accent.copy(alpha = 0.18f),
                            contentColor = accent,
                        )
                    }

                    // Switch Tema scuro AMOLED
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tile)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DarkMode, null, tint = accent, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Scuro & Nero AMOLED", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = fg)
                                Text("Supporta Material You", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = sub)
                            }
                        }
                        Box(modifier = Modifier.showcaseTarget(targets, "sw_amoled")) {
                            UninaSwitch(checked = amoledPreviewOn)
                        }
                    }

                    // Switch Notifiche pre-appello
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tile)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = accent, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Notifiche & Sync 6h", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = fg)
                                Text("Nuovi file, appelli 7g/1g, DIETI", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = sub)
                            }
                        }
                        Box(modifier = Modifier.showcaseTarget(targets, "sw_notif")) {
                            UninaSwitch(checked = notifOn)
                        }
                    }

                    // Cloud, JSON, GitHub, Privacy & Eliminazione account
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MiniIconPill(Icons.Rounded.CloudDone, "Google Spark 0 €", tile, fg)
                        MiniIconPill(Icons.Rounded.Code, "GitHub Gist", tile, fg)
                        MiniIconPill(Icons.Rounded.PrivacyTip, "Privacy & Elimina", tile, fg)
                        StageTinyTag("Backup JSON · Novità", tile, sub)
                    }
                }
            } else {
                // Beat B: Widget Glance Home + Shortcuts + Deep Link + Share Sheet
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Widgets, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                        Text("Integrata con Android", fontFamily = ArchivoFonts.displayWide, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                    }

                    // 2 Widget Home Glance
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(ext.deep)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text("PROSSIMO ESAME", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, color = Color(0xFFC9DAF5))
                            Text("Reti", fontFamily = ArchivoFonts.displayWide, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, maxLines = 1)
                            Text("14 gen · tra 6g", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(ext.tile)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text("OGGI · DIETI ONLINE", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, color = ext.ok)
                            Text("Algoritmi", fontFamily = ArchivoFonts.displayWide, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
                            Text("09:30 · Aula T2", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Shortcuts & Deep Link portale
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        MiniIconPill(Icons.Rounded.Link, "Deep Link Portale Web", ext.tile, MaterialTheme.colorScheme.onBackground)
                        StageTinyTag("App Shortcuts", ext.tile, MaterialTheme.colorScheme.onBackground)
                    }

                    // Android Share Sheet che sale dal basso
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .showcaseTarget(targets, "card_share")
                            .graphicsLayer {
                                translationY = (1f - shareSheetSlide) * 48f
                                alpha = (0.35f + 0.65f * shareSheetSlide).coerceIn(0f, 1f)
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(Icons.Rounded.Share, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Condividi da altre app (Share Sheet)",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            text = "traccia_esame.pdf → allegato pronto in Community",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        ShowcaseTouchPointerOverlay(
            xFraction = pointerX,
            yFraction = pointerY,
            tapStrength = tap,
            visible = true,
            reducedMotion = reducedMotion,
        )
    }
}
