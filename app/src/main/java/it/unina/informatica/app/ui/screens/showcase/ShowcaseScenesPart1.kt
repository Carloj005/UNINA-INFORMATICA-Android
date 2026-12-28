package it.unina.informatica.app.ui.screens.showcase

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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.ui.components.CourseCfuBadge
import it.unina.informatica.app.ui.components.UninaCheckbox
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.DarkCanvasBg
import it.unina.informatica.app.ui.theme.DarkCanvasTile
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme

/**
 * Capitolo 1 — Avvio & Profilo (F01, F02, F03)
 * Beat A (0.00..0.47): Scelta account 3-way (Locale / Google Spark / GitHub Gist) -> tap "Continua in locale"
 * Beat B (0.47..1.00): Setup accademico -> tap 2° anno + spunta corso Algoritmi -> profilo attivo
 */
@Composable
fun Chapter1OnboardingScene(
    progress: Float,
    reducedMotion: Boolean,
) {
    val ext = LocalDesignColors.current
    val targets = rememberShowcaseTargets()
    val currentBeat = if (progress >= 0.47f) 1 else 0

    val pBtnLocal = targets.point("btn_local", 0.50f, 0.36f)
    val pYear2 = targets.point("year_2", 0.50f, 0.24f)
    val pChkAlgo = targets.point("chk_algo", 0.85f, 0.58f)

    val pointerX: Float
    val pointerY: Float
    val tap: Float
    if (currentBeat == 0) {
        val glide = segmentProgress(progress, 0.05f, 0.20f, reducedMotion)
        pointerX = lerpFloat(0.76f, pBtnLocal.x, glide)
        pointerY = lerpFloat(0.68f, pBtnLocal.y, glide)
        tap = tapPulse(progress, 0.20f, 0.30f, reducedMotion)
    } else if (progress < 0.70f) {
        val glide = segmentProgress(progress, 0.50f, 0.59f, reducedMotion)
        pointerX = lerpFloat(0.22f, pYear2.x, glide)
        pointerY = lerpFloat(0.20f, pYear2.y, glide)
        tap = tapPulse(progress, 0.59f, 0.67f, reducedMotion)
    } else {
        val glide = segmentProgress(progress, 0.67f, 0.75f, reducedMotion)
        pointerX = lerpFloat(pYear2.x, pChkAlgo.x, glide)
        pointerY = lerpFloat(pYear2.y, pChkAlgo.y, glide)
        tap = tapPulse(progress, 0.75f, 0.84f, reducedMotion)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .showcaseStageRoot(targets),
    ) {
        val compact = maxHeight < 330.dp || maxWidth < 310.dp
        val pad = if (compact) 10.dp else 15.dp

        ShowcaseBeatCrossfade(beatIndex = currentBeat, reducedMotion = reducedMotion) { beat ->
            val p = if (beat == currentBeat) progress else if (beat < currentBeat) 0.46f else 0.48f
            val localSelected = p >= 0.24f || reducedMotion
            val yearSelected2 = p >= 0.62f || (beat == 1 && reducedMotion)
            val algoChecked = p >= 0.78f || (beat == 1 && reducedMotion)
            val beatTap = if (beat == currentBeat) tap else 0f

            if (beat == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                ) {
                    Text(
                        text = "Come vuoi usare l'app?",
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 17.sp else 19.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    // Card 1: Locale (hero ext.deep)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(ext.deep)
                            .padding(if (compact) 11.dp else 13.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Smartphone, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Account locale",
                                    fontFamily = ArchivoFonts.displayWide,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Consigliato · Senza login",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                            if (localSelected) {
                                StageTinyTag("Scelto", Color.White.copy(alpha = 0.22f), Color.White)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compact) 34.dp else 38.dp)
                                .showcaseTarget(targets, "btn_local")
                                .graphicsLayer {
                                    val s = 1f - 0.04f * beatTap
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Continua in locale",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = Color(0xFF0F2C59),
                            )
                        }
                    }

                    // Card 2: Google Spark 0 €
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ext.tile)
                            .padding(horizontal = 12.dp, vertical = if (compact) 10.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CloudDone, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google · Cloud gratuito",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Firebase Spark 0 € · Ripristino immediato",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Card 3: GitHub Gist
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ext.tile)
                            .padding(horizontal = 12.dp, vertical = if (compact) 10.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Code, null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GitHub · Gist & Issue",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                            )
                            Text(
                                text = "OAuth Device Flow · Backup privato",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                // Beat B: Setup Accademico (Anno, Canale, Corsi fissati)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Configura il tuo percorso",
                            fontFamily = ArchivoFonts.displayWide,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 15.sp else 18.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (algoChecked) {
                            StageTinyTag(
                                text = "2° · FG1",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    // Anno 1° / 2° / 3°
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { y ->
                            val active = (y == 2 && yearSelected2) || (y == 1 && !yearSelected2)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compact) 36.dp else 52.dp)
                                    .then(if (y == 2) Modifier.showcaseTarget(targets, "year_2") else Modifier)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primary else ext.tile),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${y}°",
                                    fontFamily = ArchivoFonts.condensedNum,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (compact) 21.sp else 27.sp,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }

                    // Canale FG1 / FG2
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("FG1", "FG2").forEach { ch ->
                            val active = ch == "FG1"
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compact) 30.dp else 38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primary else ext.tile),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ch,
                                    fontFamily = ArchivoFonts.condensedNum,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (compact) 15.5.sp else 18.sp,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }

                    if (!compact) {
                        Text(
                            text = "Corsi del 2° anno",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Corsi suggeriti con CourseCfuBadge reale e UninaCheckbox reale
                    val courses = listOf(
                        Triple("Analisi e Progettazione di Algoritmi", 9, algoChecked),
                        Triple("Sistemi Operativi", 9, true),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ext.tile)
                            .padding(horizontal = 10.dp, vertical = if (compact) 3.dp else 6.dp),
                    ) {
                        courses.forEachIndexed { idx, (name, cfu, checked) ->
                            if (idx > 0) UninaDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = if (compact) 4.dp else 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (compact) {
                                    val tone = CoursePalette.toneFor(name)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tone.fill),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$cfu",
                                            fontFamily = ArchivoFonts.condensedNum,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp,
                                            color = tone.onFill,
                                        )
                                    }
                                } else {
                                    CourseCfuBadge(cfu = cfu, tone = CoursePalette.toneFor(name))
                                }
                                Text(
                                    text = CoursePalette.shortName(name),
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (compact) 12.5.sp else 13.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = if (idx == 0) Modifier.showcaseTarget(targets, "chk_algo") else Modifier,
                                ) {
                                    UninaCheckbox(checked = checked, onToggle = {})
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
 * Capitolo 2 — La tua giornata (F04, F05, F06, F07, F08, F09)
 * Beat A (0.00..0.50): Oggi con badge DIETI online, HeroCard lezione live (progress animato) + rail + pausa
 * Beat B (0.50..1.00): Prossimi appelli, Materiali recenti, Continua a leggere (p. 14) + aggiornamento APK/Play
 */
@Composable
fun Chapter2TodayScene(
    progress: Float,
    reducedMotion: Boolean,
) {
    val ext = LocalDesignColors.current
    val targets = rememberShowcaseTargets()
    val currentBeat = if (progress >= 0.50f) 1 else 0

    val pFindRoom = targets.point("btn_find_room", 0.72f, 0.50f)
    val pResume = targets.point("card_resume", 0.50f, 0.58f)

    val pointerX: Float
    val pointerY: Float
    val tap: Float
    if (currentBeat == 0) {
        val g = segmentProgress(progress, 0.14f, 0.27f, reducedMotion)
        pointerX = lerpFloat(0.80f, pFindRoom.x, g)
        pointerY = lerpFloat(0.14f, pFindRoom.y, g)
        tap = tapPulse(progress, 0.27f, 0.37f, reducedMotion)
    } else {
        val g = segmentProgress(progress, 0.56f, 0.70f, reducedMotion)
        pointerX = lerpFloat(0.55f, pResume.x, g)
        pointerY = lerpFloat(0.28f, pResume.y, g)
        tap = tapPulse(progress, 0.70f, 0.80f, reducedMotion)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .showcaseStageRoot(targets),
    ) {
        val compact = maxHeight < 330.dp || maxWidth < 310.dp
        val pad = if (compact) 10.dp else 15.dp

        ShowcaseBeatCrossfade(beatIndex = currentBeat, reducedMotion = reducedMotion) { beat ->
            val p = if (beat == currentBeat) progress else if (beat < currentBeat) 0.49f else 0.51f
            val lessonFraction = lerpFloat(0.42f, 0.72f, segmentProgress(p, 0.05f, 0.45f, reducedMotion))
            val mapHighlighted = p in 0.28f..0.49f || (beat == 0 && reducedMotion)
            val resumeHighlighted = p >= 0.76f || (beat == 1 && reducedMotion)

            if (beat == 0) {
                val algoTone = CoursePalette.toneFor("Analisi e Progettazione di Algoritmi")
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                ) {
                    // Header Oggi + DIETI online
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Lunedì 19 ottobre",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 16.5.sp else 18.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "2° anno, FG1",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ext.tile)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(ext.ok),
                            )
                            Text(
                                text = "DIETI online",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    // Hero Lesson Block fedele al design Michela
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(algoTone.fill)
                            .padding(if (compact) 10.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Algoritmi e Strutture Dati",
                                    fontFamily = ArchivoFonts.displayWide,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (compact) 14.5.sp else 17.sp,
                                    color = algoTone.onFill,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Prof. L. Bianchi · MSA",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 11.5.sp,
                                    color = algoTone.onFill.copy(alpha = 0.88f),
                                )
                            }
                            Text(
                                text = "T2",
                                fontFamily = ArchivoFonts.ultraCondensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (compact) 30.sp else 40.sp,
                                lineHeight = if (compact) 28.sp else 34.sp,
                                color = algoTone.onFill,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Adesso, ancora 42 min",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = algoTone.onFill,
                            )
                            Text(
                                text = "09:30–11:30",
                                fontFamily = ArchivoFonts.condensedTime,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = algoTone.onFill.copy(alpha = 0.9f),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(algoTone.onFill.copy(alpha = 0.28f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(lessonFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(algoTone.onFill),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compact) 28.dp else 32.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(algoTone.onFill.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Apri il corso",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    color = algoTone.onFill,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compact) 28.dp else 32.dp)
                                    .showcaseTarget(targets, "btn_find_room")
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (mapHighlighted) Color.White else algoTone.onFill.copy(alpha = 0.16f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Trova l'aula",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    color = if (mapHighlighted) algoTone.fill else algoTone.onFill,
                                )
                            }
                        }
                    }

                    // Pausa + Lezioni successive su rail
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "12:30",
                            fontFamily = ArchivoFonts.condensedTime,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(CoursePalette.toneFor("Sistemi Operativi").fill),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pausa di 1 h · poi Sistemi Operativi",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Prof.ssa A. Rossi · Aula A5",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!compact) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "14:30",
                                fontFamily = ArchivoFonts.condensedTime,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(CoursePalette.toneFor("Basi di Dati").fill),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Basi di Dati",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Prof. G. Conti · Aula T1 · MSA",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                // Beat B: Prossimi appelli + Materiali recenti + Continua a leggere + Auto-update nota
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
                ) {
                    Text(
                        text = "Prossimi appelli",
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ext.tile)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "14",
                                fontFamily = ArchivoFonts.condensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.primary,
                                lineHeight = 19.sp,
                            )
                            Text("gen", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reti e Programmazione Distribuita",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Prof. M. Verdi · Appello scritto",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StageTinyTag("tra 6g", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    // Materiali recenti
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ext.tile)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Slide Lezione 08 - Protocolli TCP",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Materiali recenti · Reti · Slide",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StageTinyTag("Nuovo", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                    }

                    // Continua a leggere
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .showcaseTarget(targets, "card_resume")
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (resumeHighlighted) MaterialTheme.colorScheme.primaryContainer else ext.tile,
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.AutoStories, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Continua a leggere · Reti",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Dispensa_Socket.pdf, pagina 14",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (resumeHighlighted) {
                            StageTinyTag("p. 14", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                        }
                    }

                    // Nota discreta release / updater (F09)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.tile.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Novità versione & aggiornamenti (Play / GitHub APK)",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

/**
 * Capitolo 3 — Archivio & Viewer Nativo (F10..F14, F19..F23)
 * Beat A (0.00..0.48): Digita "Bayes" -> tap "Dentro i PDF" -> snippet evidenziato + Offline/Libera spazio + Preferiti
 * Beat B (0.48..1.00): Viewer PDF nativo -> Pagina Scura toggle live + IT/EN + badge Markdown / ZIP / Immagini
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chapter3ArchiveViewerScene(
    progress: Float,
    reducedMotion: Boolean,
) {
    val ext = LocalDesignColors.current
    val targets = rememberShowcaseTargets()
    val currentBeat = if (progress >= 0.48f) 1 else 0

    val pTabPdf = targets.point("tab_in_pdf", 0.72f, 0.23f)
    val pBookmark = targets.point("ico_bookmark", 0.87f, 0.41f)
    val pPdfDark = targets.point("btn_pdf_dark", 0.82f, 0.09f)

    val pointerX: Float
    val pointerY: Float
    val tap: Float
    if (currentBeat == 0) {
        if (progress < 0.31f) {
            val g = segmentProgress(progress, 0.16f, 0.23f, reducedMotion)
            pointerX = lerpFloat(0.45f, pTabPdf.x, g)
            pointerY = lerpFloat(0.14f, pTabPdf.y, g)
            tap = tapPulse(progress, 0.23f, 0.30f, reducedMotion)
        } else {
            val g = segmentProgress(progress, 0.30f, 0.35f, reducedMotion)
            pointerX = lerpFloat(pTabPdf.x, pBookmark.x, g)
            pointerY = lerpFloat(pTabPdf.y, pBookmark.y, g)
            tap = tapPulse(progress, 0.35f, 0.42f, reducedMotion)
        }
    } else {
        val g = segmentProgress(progress, 0.58f, 0.69f, reducedMotion)
        pointerX = lerpFloat(0.50f, pPdfDark.x, g)
        pointerY = lerpFloat(0.52f, pPdfDark.y, g)
        tap = tapPulse(progress, 0.69f, 0.79f, reducedMotion)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .showcaseStageRoot(targets),
    ) {
        val compact = maxHeight < 330.dp || maxWidth < 310.dp
        val pad = if (compact) 10.dp else 15.dp

        ShowcaseBeatCrossfade(beatIndex = currentBeat, reducedMotion = reducedMotion) { beat ->
            val p = if (beat == currentBeat) progress else if (beat < currentBeat) 0.47f else 0.49f
            val typedQuery = typedPrefix("Bayes", p, 0.04f, 0.18f, reducedMotion)
            val inPdfTab = p >= 0.25f || reducedMotion
            val bookmarked = p >= 0.36f || reducedMotion
            val pdfDarkOn = p >= 0.72f || (beat == 1 && reducedMotion)
            val downloadFrac = segmentProgress(p, 0.48f, 0.56f, reducedMotion)

            if (beat == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                ) {
                    // Barra ricerca con digitazione animata
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(ext.tile)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (typedQuery.isEmpty()) "Cerca file, sigle (APSD, BD)..." else "$typedQuery|",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = if (typedQuery.isEmpty()) FontWeight.Normal else FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = if (typedQuery.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    // Segmented: Nomi e corsi | Dentro i PDF
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(ext.tile)
                            .padding(3.dp),
                    ) {
                        listOf("Nomi e corsi", "Dentro i PDF").forEachIndexed { idx, label ->
                            val sel = (idx == 1) == inPdfTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .then(if (idx == 1) Modifier.showcaseTarget(targets, "tab_in_pdf") else Modifier)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Risultato full-text evidenziato + segnalibro
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ext.tile)
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Lezione_04_Probabilita.pdf · pag. 14",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildAnnotatedString {
                                    append("...formula del teorema di ")
                                    withStyle(
                                        SpanStyle(
                                            background = ext.highlightBg,
                                            color = ext.onHighlight,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    ) {
                                        append("Bayes")
                                    }
                                    append(" condizionata...")
                                },
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = if (bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(20.dp)
                                .showcaseTarget(targets, "ico_bookmark"),
                        )
                    }

                    if (!compact) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(ext.tile)
                                .padding(11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Esercitazione_03_Inferenza.pdf · pag. 6",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildAnnotatedString {
                                        append("...stima a posteriori di ")
                                        withStyle(
                                            SpanStyle(
                                                background = ext.highlightBg,
                                                color = ext.onHighlight,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        ) {
                                            append("Bayes")
                                        }
                                        append(" su campione...")
                                    },
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            StageTinyTag("Offline", MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Filtri avanzati + Offline / Libera spazio (F12, F13, F14)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StageTinyTag("Slide · Appunti", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        StageTinyTag("Filtri docente", ext.tile, MaterialTheme.colorScheme.onBackground)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ext.tile)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                            Text("Offline 18 MB", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            } else {
                // Beat B: Viewer PDF Nativo con Pagina Scura live + IT/EN + Markdown/ZIP/Immagini
                val viewerBg = if (pdfDarkOn) DarkCanvasBg else MaterialTheme.colorScheme.surface
                val pageBg = if (pdfDarkOn) DarkCanvasTile else Color.White
                val ink = if (pdfDarkOn) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                val mutedInk = if (pdfDarkOn) Color(0xFFA3B3C9) else Color(0xFF475569)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(viewerBg)
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
                ) {
                    // Toolbar Viewer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lezione_04_Probabilita.pdf",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (downloadFrac < 0.99f) "Scaricamento offline..." else "Offline · pag. 14 di 38",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 11.sp,
                                color = mutedInk,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .showcaseTarget(targets, "btn_pdf_dark")
                                    .clip(CircleShape)
                                    .background(if (pdfDarkOn) Color(0xFF60A5FA).copy(alpha = 0.24f) else ext.tile),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.DarkMode,
                                    contentDescription = null,
                                    tint = if (pdfDarkOn) Color(0xFF60A5FA) else mutedInk,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Icon(Icons.Rounded.Bookmark, null, tint = if (pdfDarkOn) Color(0xFF60A5FA) else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Pagina PDF simulata che si inverte in Pagina Scura live!
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(pageBg)
                            .border(1.dp, if (pdfDarkOn) Color(0xFF2A3D5E) else ext.line, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Teorema di Bayes",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ink,
                            )
                            StageTinyTag(
                                text = if (pdfDarkOn) "Pagina scura" else "Originale",
                                containerColor = if (pdfDarkOn) Color(0xFF60A5FA).copy(alpha = 0.2f) else ext.tile,
                                contentColor = if (pdfDarkOn) Color(0xFF60A5FA) else ink,
                            )
                        }
                        Text(
                            text = "P(A|B) = P(B|A) · P(A) / P(B)",
                            fontFamily = ArchivoFonts.condensedTime,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = if (pdfDarkOn) Color(0xFF93C5FD) else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Zoom pinch/doppio tap, swipe pagine e salto diretto.",
                            fontFamily = ArchivoFonts.body,
                            fontSize = 11.5.sp,
                            color = mutedInk,
                            maxLines = 2,
                        )
                    }

                    // Formati & azioni viewer (IT/EN, Markdown, ZIP, Immagini)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val chipBg = if (pdfDarkOn) Color.White.copy(alpha = 0.12f) else ext.tile
                        val chipFg = if (pdfDarkOn) Color.White else MaterialTheme.colorScheme.onBackground
                        MiniIconPill(Icons.Rounded.Translate, "IT / EN", chipBg, chipFg)
                        MiniIconPill(Icons.Rounded.Code, "Markdown", chipBg, chipFg)
                        MiniIconPill(Icons.Rounded.FolderZip, "ZIP in-app", chipBg, chipFg)
                        MiniIconPill(Icons.Rounded.Image, "Foto zoom", chipBg, chipFg)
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
 * Capitolo 4 — Corsi & Agenda (F15..F18, F24..F26)
 * Beat A (0.00..0.50): Scheda Corso Reti -> pin + spunta checklist (62% -> 75%) + copia Teams + Clone Git PC
 * Beat B (0.50..1.00): Agenda Esami (salva appello + Export .ics + Cronologico) -> switch Orario settimanale
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chapter4CoursesAgendaScene(
    progress: Float,
    reducedMotion: Boolean,
) {
    val ext = LocalDesignColors.current
    val targets = rememberShowcaseTargets()
    val currentBeat = if (progress >= 0.50f) 1 else 0
    val showScheduleTabNow = progress >= 0.80f || (currentBeat == 1 && reducedMotion)

    val pChkFile1 = targets.point("chk_file1", 0.86f, 0.44f)
    val pTeams = targets.point("btn_teams", 0.25f, 0.62f)
    val pSaveExam = targets.point("ico_save_exam", 0.86f, 0.36f)
    val pTabOrario = targets.point("tab_orario", 0.74f, 0.09f)

    val pointerX: Float
    val pointerY: Float
    val tap: Float
    if (currentBeat == 0) {
        if (progress < 0.31f) {
            val g = segmentProgress(progress, 0.10f, 0.20f, reducedMotion)
            pointerX = lerpFloat(0.45f, pChkFile1.x, g)
            pointerY = lerpFloat(0.28f, pChkFile1.y, g)
            tap = tapPulse(progress, 0.20f, 0.28f, reducedMotion)
        } else {
            val g = segmentProgress(progress, 0.28f, 0.35f, reducedMotion)
            pointerX = lerpFloat(pChkFile1.x, pTeams.x, g)
            pointerY = lerpFloat(pChkFile1.y, pTeams.y, g)
            tap = tapPulse(progress, 0.35f, 0.43f, reducedMotion)
        }
    } else if (!showScheduleTabNow) {
        val g = segmentProgress(progress, 0.54f, 0.63f, reducedMotion)
        pointerX = lerpFloat(0.50f, pSaveExam.x, g)
        pointerY = lerpFloat(0.24f, pSaveExam.y, g)
        tap = tapPulse(progress, 0.63f, 0.71f, reducedMotion)
    } else {
        val g = segmentProgress(progress, 0.72f, 0.78f, reducedMotion)
        pointerX = lerpFloat(pSaveExam.x, pTabOrario.x, g)
        pointerY = lerpFloat(pSaveExam.y, pTabOrario.y, g)
        tap = tapPulse(progress, 0.78f, 0.86f, reducedMotion)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .showcaseStageRoot(targets),
    ) {
        val compact = maxHeight < 330.dp || maxWidth < 310.dp
        val pad = if (compact) 10.dp else 15.dp

        ShowcaseBeatCrossfade(beatIndex = currentBeat, reducedMotion = reducedMotion) { beat ->
            val p = if (beat == currentBeat) progress else if (beat < currentBeat) 0.49f else 0.51f
            val checklistDone = p >= 0.24f || reducedMotion
            val teamsCopied = p >= 0.37f || reducedMotion
            val examSaved = p >= 0.66f || (beat == 1 && reducedMotion)
            val showScheduleTab = p >= 0.80f || (beat == 1 && reducedMotion)

            if (beat == 0) {
                val retiTone = CoursePalette.toneFor("Reti e Programmazione Distribuita")
                val pct = if (checklistDone) 0.75f else 0.62f
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                ) {
                    // Header corso colorato
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(retiTone.fill)
                            .padding(if (compact) 11.dp else 13.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Reti e Progr. Distribuita",
                                    fontFamily = ArchivoFonts.displayWide,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (compact) 14.5.sp else 16.sp,
                                    color = retiTone.onFill,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "9 CFU · 3° anno · INFO-01/A",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 11.5.sp,
                                    color = retiTone.onFill.copy(alpha = 0.88f),
                                )
                            }
                            Icon(Icons.Rounded.PushPin, null, tint = retiTone.onFill, modifier = Modifier.size(18.dp))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (checklistDone) "6 di 8 file studiati" else "5 di 8 file studiati",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = retiTone.onFill,
                            )
                            Text(
                                text = if (checklistDone) "75%" else "62%",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = retiTone.onFill,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(retiTone.onFill.copy(alpha = 0.28f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(pct)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(retiTone.onFill),
                            )
                        }
                    }

                    // File checklist rows
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ext.tile)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Lezione_06_TCP_Congestion.pdf",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text("Slide · Prof. M. Verdi", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box(modifier = Modifier.showcaseTarget(targets, "chk_file1")) {
                                UninaCheckbox(checked = checklistDone, onToggle = {})
                            }
                        }
                        if (!compact) {
                            UninaDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Esercitazione_Socket_UDP.pdf",
                                        fontFamily = ArchivoFonts.body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text("Esercizi · Prof. M. Verdi", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                UninaCheckbox(checked = true, onToggle = {})
                            }
                        }
                    }

                    // Docenti + Codice Teams + Email + Clone Git PC
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.showcaseTarget(targets, "btn_teams")) {
                            MiniIconPill(
                                icon = if (teamsCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                label = if (teamsCopied) "Teams copiato!" else "Teams x8k9q2p",
                                bg = if (teamsCopied) MaterialTheme.colorScheme.primary else ext.tile,
                                fg = if (teamsCopied) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        MiniIconPill(Icons.Rounded.Email, "Email", ext.tile, MaterialTheme.colorScheme.onBackground)
                        MiniIconPill(Icons.Rounded.Code, "Clone Git PC", ext.tile, MaterialTheme.colorScheme.onBackground)
                    }
                }
            } else {
                // Beat B: Agenda (Esami -> Orario)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                ) {
                    // Switch Esami | Orario
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(ext.tile)
                            .padding(3.dp),
                    ) {
                        listOf("Esami", "Orario").forEachIndexed { idx, lbl ->
                            val sel = (idx == 1) == showScheduleTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .then(if (idx == 1) Modifier.showcaseTarget(targets, "tab_orario") else Modifier)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = lbl,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (!showScheduleTab) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StageTinyTag("Solo FG1", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                            StageTinyTag("Cronologico", ext.tile, MaterialTheme.colorScheme.onBackground)
                            StageTinyTag("Filtri", ext.tile, MaterialTheme.colorScheme.onBackground)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(ext.tile)
                                .padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("14", fontFamily = ArchivoFonts.condensedNum, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = MaterialTheme.colorScheme.primary, lineHeight = 20.sp)
                                    Text("gen", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Reti e Progr. Distribuita", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Prof. M. Verdi · Appelli DIETI", fontFamily = ArchivoFonts.body, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(
                                    if (examSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    tint = if (examSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .showcaseTarget(targets, "ico_save_exam"),
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                MiniIconPill(
                                    Icons.Rounded.CalendarMonth,
                                    if (examSaved) "Esporta salvati (.ics)" else "14 gen · Calendario",
                                    MaterialTheme.colorScheme.surface,
                                    MaterialTheme.colorScheme.onBackground,
                                )
                                StageTinyTag("Verificare PDF", ext.warn.copy(alpha = 0.16f), ext.warn)
                            }
                        }
                        if (!compact) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ext.tile)
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("26", fontFamily = ArchivoFonts.condensedNum, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary, lineHeight = 19.sp)
                                    Text("gen", fontFamily = ArchivoFonts.body, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Analisi e Progett. Algoritmi", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Prof. L. Bianchi · FG1", fontFamily = ArchivoFonts.body, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StageTinyTag("Scritto", MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        // Orario settimanale Lun-Ven + badge aula -> mappa + export .ics
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Lun" to "3", "Mar" to "2", "Mer" to "3", "Gio" to "2", "Ven" to "0").forEachIndexed { idx, (d, cnt) ->
                                val sel = idx == 0
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (sel) MaterialTheme.colorScheme.primary else ext.tile)
                                        .padding(vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(d, fontFamily = ArchivoFonts.body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground)
                                    Text(if (cnt == "0") "lib." else "$cnt lez.", fontFamily = ArchivoFonts.body, fontSize = 10.sp, color = if (sel) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ext.tile)
                                .padding(11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("09:30", fontFamily = ArchivoFonts.condensedTime, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(Modifier.width(3.dp).height(30.dp).clip(RoundedCornerShape(2.dp)).background(CoursePalette.toneFor("Analisi e Progettazione di Algoritmi").fill))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Algoritmi", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onBackground)
                                Text("09:30–11:30 · MSA", fontFamily = ArchivoFonts.body, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            MiniIconPill(Icons.Rounded.Map, "T2", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        if (!compact) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ext.tile)
                                    .padding(11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("12:30", fontFamily = ArchivoFonts.condensedTime, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Box(Modifier.width(3.dp).height(30.dp).clip(RoundedCornerShape(2.dp)).background(CoursePalette.toneFor("Sistemi Operativi").fill))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Sistemi Operativi", fontFamily = ArchivoFonts.body, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onBackground)
                                    Text("12:30–14:30 · MSA", fontFamily = ArchivoFonts.body, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                MiniIconPill(Icons.Rounded.Map, "A5", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        MiniIconPill(Icons.Rounded.CalendarMonth, "Esporta orario (.ics)", ext.tile, MaterialTheme.colorScheme.onBackground)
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

@Composable
internal fun MiniIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bg: Color,
    fg: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
