package it.unina.informatica.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.repository.CareerCalculator
import it.unina.informatica.app.ui.components.CourseCfuBadge
import it.unina.informatica.app.ui.components.StatusBarLightIconsEffect
import it.unina.informatica.app.ui.components.UninaActionPill
import it.unina.informatica.app.ui.components.UninaCheckbox
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme

@Composable
fun OnboardingScreen(
    courses: List<CourseDto>,
    isSyncing: Boolean = false,
    onRetrySync: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onFinish: (year: Int, channel: String, pinned: Set<String>) -> Unit,
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val ext = LocalDesignColors.current
    val isDark = LocalIsDarkTheme.current
    val scrollState = rememberScrollState()
    var heroHeightPx by remember { mutableIntStateOf(0) }
    val statusBarHeightPx = WindowInsets.statusBars.getTop(LocalDensity.current)
    val overHero by remember(statusBarHeightPx) {
        derivedStateOf {
            heroHeightPx == 0 || (heroHeightPx - scrollState.value) > (statusBarHeightPx / 2).coerceAtLeast(1)
        }
    }
    StatusBarLightIconsEffect(lightIcons = if (overHero) true else isDark)
    var selectedYear by rememberSaveable { mutableIntStateOf(1) }
    var selectedChannel by rememberSaveable { mutableStateOf("FG1") }
    var pinned by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() },
        ),
    ) { mutableStateOf(emptySet()) }

    val yearLabel = when (selectedYear) {
        1 -> "Primo Anno"
        2 -> "Secondo Anno"
        else -> "Terzo Anno"
    }
    val suggestedCourses = remember(courses, selectedYear) {
        courses.filter { it.yearGroup == yearLabel }
    }
    val channels = if (selectedYear == 1) listOf("FG1", "FG2", "FG3") else listOf("FG1", "FG2")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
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
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UninaPillButton(
                        text = "Salta",
                        primary = false,
                        onClick = { onFinish(selectedYear, selectedChannel, emptySet()) },
                        modifier = Modifier.weight(1f),
                    )
                    UninaPillButton(
                        text = "Inizia",
                        primary = true,
                        onClick = { onFinish(selectedYear, selectedChannel, pinned) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(scrollState),
        ) {
            // Hero full-bleed blu UNINA profondo con angoli inferiori 32dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { heroHeightPx = it.height }
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(ext.deep)
                    .statusBarsPadding()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = if (onBack != null) 12.dp else 28.dp,
                        bottom = 30.dp,
                    ),
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Indietro",
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }
                Text(
                    text = "UNINA Informatica",
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = 29.sp,
                    lineHeight = 34.sp,
                    color = Color.White,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Tre risposte e trovi già pronti il tuo orario e i tuoi appelli. Puoi cambiarli quando vuoi.",
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    color = Color.White.copy(alpha = 0.92f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                // 1. Anno
                Text(
                    text = "A che anno sei iscritto?",
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(1, 2, 3).forEach { y ->
                        val active = selectedYear == y
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(92.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else ext.tile)
                                .clickable {
                                    selectedYear = y
                                    if (y > 1 && selectedChannel == "FG3") selectedChannel = "FG1"
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${y}°",
                                fontFamily = ArchivoFonts.condensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 44.sp,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }

                // 2. Canale
                Spacer(Modifier.height(30.dp))
                Text(
                    text = "Qual è il tuo canale?",
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    channels.forEach { ch ->
                        val active = selectedChannel == ch
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else ext.tile)
                                .clickable { selectedChannel = ch },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ch,
                                fontFamily = ArchivoFonts.condensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }

                // 3. Corsi opzionali con badge CFU colorato + checkbox quadrata (con stato caricamento/offline)
                Spacer(Modifier.height(30.dp))
                Text(
                    text = "Quali corsi segui adesso?",
                    fontFamily = ArchivoFonts.displayWide,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Facoltativo, puoi cambiarli quando vuoi.",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))

                if (suggestedCourses.isEmpty()) {
                    if (isSyncing) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(ext.tile)
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Carico l'elenco dei corsi...",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 14.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(ext.tile)
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Elenco corsi non ancora disponibile offline. Puoi riprovare oppure iniziare subito e fissarli più tardi.",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            UninaActionPill(
                                text = "Riprova",
                                icon = Icons.Rounded.Refresh,
                                onClick = onRetrySync,
                            )
                        }
                    }
                } else {
                    suggestedCourses.forEachIndexed { idx, c ->
                        val checked = c.name in pinned
                        val cfu = CareerCalculator.parseCfu(c.cfu)
                        val tone = CoursePalette.toneFor(c.name)
                        if (idx > 0) UninaDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    pinned = if (checked) pinned - c.name else pinned + c.name
                                }
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            CourseCfuBadge(cfu = cfu, tone = tone)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = c.name,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.5.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$cfu CFU",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            UninaCheckbox(
                                checked = checked,
                                onToggle = { pinned = if (checked) pinned - c.name else pinned + c.name },
                            )
                        }
                    }
                }
            }
        }
    }
}
