package it.unina.informatica.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.data.local.ExamRecordEntity
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CommunityPayload
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.model.GraduationRulesPayload
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.CareerCalculator
import it.unina.informatica.app.data.repository.CareerSummary
import it.unina.informatica.app.ui.components.HeroTranslucentButton
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaSectionHeader
import it.unina.informatica.app.ui.components.UninaTopBar
import it.unina.informatica.app.ui.components.pluralIt
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.LocalDesignColors
import java.util.Locale

private val OFFICIAL_LINKS = listOf(
    "Segrepass" to "https://www.segrepass1.unina.it/Welcome.do",
    "Portale del corso di laurea" to "https://informatica.dieti.unina.it/index.php/it/",
    "Portale docenti" to "https://www.docenti.unina.it/",
    "GitHub Student Pack" to "https://github.com/Carloj005/UNINA-INFORMATICA/blob/master/info-generali/guida-github-education.md",
    "Portale web UNINA-INFORMATICA" to "https://carloj005.github.io/UNINA-INFORMATICA/",
)

@Composable
fun HubScreen(
    profile: UserProfile,
    courses: List<CourseDto>,
    examRecords: List<ExamRecordEntity>,
    graduationRules: GraduationRulesPayload,
    careerSummary: CareerSummary,
    dietiStatus: DietiStatusPayload,
    community: CommunityPayload,
    oralFiles: List<CatalogFile>,
    onOpenCareer: (initialTab: Int) -> Unit,
    onOpenMaps: () -> Unit,
    onOpenPomodoro: () -> Unit,
    onOpenFlashcards: (CatalogFile) -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenBetaFeedback: () -> Unit,
    onOpenStatus: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current

    val totalGradedCfu = remember(courses) { CareerCalculator.totalGradedCfu(courses) }
    val minAvg110 = remember(graduationRules) { CareerCalculator.minAverageFor110(graduationRules) }
    val backups = remember(examRecords) {
        examRecords.map { ExamRecordBackup(it.courseName, it.cfu, it.grade, it.dateIso, it.isElective) }
    }
    val orderedExamRecords = remember(examRecords, courses) {
        val yearOrderByNorm = courses.associate { c ->
            CareerCalculator.normalizeName(c.name) to when (c.yearGroup) {
                "Primo Anno" -> 1
                "Secondo Anno" -> 2
                "Terzo Anno" -> 3
                "Esami a Scelta" -> 4
                else -> 5
            }
        }
        examRecords.sortedWith(
            compareBy<ExamRecordEntity> { ex ->
                yearOrderByNorm[CareerCalculator.normalizeName(ex.courseName)]
                    ?: if (ex.isElective) 4 else 5
            }.thenBy { it.courseName }
        )
    }
    val neededFor110 = remember(backups, minAvg110, totalGradedCfu) {
        CareerCalculator.requiredAverageForRemaining(backups, minAvg110, totalGradedCfu)
    }

    val dietiShort = when (dietiStatus.status.lowercase()) {
        "online" -> "DIETI online"
        "degraded" -> "DIETI lento"
        "maintenance" -> "Manutenzione"
        "down" -> "DIETI offline"
        else -> "Stato servizi"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
    ) {
        // Barra superiore Hub + Segnala bug + Impostazioni
        item {
            UninaTopBar(
                title = "Hub",
                actions = {
                    IconButton(onClick = onOpenBetaFeedback, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.BugReport,
                            contentDescription = "Segnala un bug",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Impostazioni",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }

        // Card Hero Carriera (blu UNINA profondo, barra CFU multicolore, pulsanti Libretto / Voto di laurea)
        item {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ext.deep)
                    .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = careerSummary.totalPassedCfu.toString(),
                        fontFamily = ArchivoFonts.condensedNum,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 56.sp,
                        lineHeight = 50.sp,
                        color = Color.White,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = "CFU su 180",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }

                // Barra segmentata multicolore per ogni esame superato
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    if (orderedExamRecords.isNotEmpty()) {
                        val passedTotal = orderedExamRecords.sumOf { it.cfu.coerceAtLeast(1) }.coerceAtLeast(1)
                        val filledFraction = (passedTotal.toFloat() / 180f).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth(filledFraction)
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            orderedExamRecords.forEach { ex ->
                                val tone = CoursePalette.toneFor(ex.courseName)
                                Box(
                                    modifier = Modifier
                                        .weight(ex.cfu.coerceAtLeast(1).toFloat())
                                        .fillMaxHeight()
                                        .background(tone.inkDark),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("1° anno", "2° anno", "3° anno").forEach { yr ->
                        Text(
                            text = yr,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = Color(0xFFC9DAF5),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackStats = maxWidth < 310.dp
                    val secondLabel = if (examRecords.size < CareerCalculator.MIN_EXAMS_FOR_PROJECTION) {
                        "Per il 110 serve"
                    } else {
                        "Proiezione"
                    }
                    val secondValue = if (examRecords.size < CareerCalculator.MIN_EXAMS_FOR_PROJECTION) {
                        when {
                            neededFor110 == null -> "—"
                            neededFor110 > 30.0 -> "oltre 30"
                            else -> String.format(Locale.ITALIAN, "%.1f", neededFor110)
                        }
                    } else {
                        "${careerSummary.projectedFinalScore}/110"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (stackStats) 20.dp else 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (careerSummary.totalPassedCfu > 0) {
                            CareerHeroStat(
                                label = "Media",
                                value = String.format(Locale.ITALIAN, "%.2f", careerSummary.weightedAverage30),
                                stacked = stackStats,
                            )
                        }
                        CareerHeroStat(
                            label = secondLabel,
                            value = secondValue,
                            stacked = stackStats,
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeroTranslucentButton(
                        text = "Libretto",
                        onFill = Color.White,
                        solidWhite = true,
                        onClick = { onOpenCareer(0) },
                        modifier = Modifier.weight(1f),
                    )
                    HeroTranslucentButton(
                        text = "Voto di laurea",
                        onFill = Color.White,
                        solidWhite = false,
                        onClick = { onOpenCareer(1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Griglia 2×3 strumenti (tile 24dp arrotondati)
        item {
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTile(
                        icon = Icons.Rounded.AccountTree,
                        title = "Propedeuticità",
                        subtitle = "Cosa sblocca cosa",
                        onClick = { onOpenCareer(2) },
                        modifier = Modifier.weight(1f),
                    )
                    HubTile(
                        icon = Icons.Rounded.Timer,
                        title = "Pomodoro",
                        subtitle = "Timer e statistiche",
                        onClick = onOpenPomodoro,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTile(
                        icon = Icons.Rounded.Quiz,
                        title = "Flashcard",
                        subtitle = "Ripasso per l'orale",
                        onClick = {
                            if (oralFiles.isNotEmpty()) {
                                onOpenFlashcards(oralFiles.first())
                            } else {
                                Toast.makeText(
                                    context,
                                    "Nessun mazzo orale disponibile: aggiorna da Oggi",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    HubTile(
                        icon = Icons.Rounded.Map,
                        title = "Mappe e aule",
                        subtitle = "MSA, Via Claudio",
                        onClick = onOpenMaps,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTile(
                        icon = Icons.Rounded.Dns,
                        title = "Stato servizi",
                        subtitle = dietiShort,
                        onClick = onOpenStatus,
                        modifier = Modifier.weight(1f),
                    )
                    HubTile(
                        icon = Icons.Rounded.Campaign,
                        title = "Community",
                        subtitle = pluralIt(community.issues.size, "richiesta aperta", "richieste aperte"),
                        onClick = onOpenCommunity,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Link ufficiali senza card pesanti (righe pulite con divisore)
        item {
            Spacer(Modifier.height(32.dp))
            UninaSectionHeader(title = "Link ufficiali")
        }
        itemsIndexed(OFFICIAL_LINKS) { idx, (label, url) ->
            Column(modifier = Modifier.fillMaxWidth()) {
                if (idx > 0) UninaDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable { SystemIntents.openCustomTab(context, url) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = label,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CareerHeroStat(
    label: String,
    value: String,
    stacked: Boolean,
) {
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, fontFamily = ArchivoFonts.body, fontSize = 14.sp, color = Color(0xFFC9DAF5), maxLines = 1)
            Text(
                text = value,
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
        }
    } else {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, fontFamily = ArchivoFonts.body, fontSize = 14.5.sp, color = Color(0xFFC9DAF5), maxLines = 1)
            Text(
                text = value,
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HubTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(LocalDesignColors.current.tile)
            .clickable(onClick = onClick),
    ) {
        val compactStack = maxWidth < 162.dp
        if (compactStack) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 15.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        fontFamily = ArchivoFonts.body,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
