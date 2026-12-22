package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CommunityPayload
import it.unina.informatica.app.data.model.DietiStatusPayload
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.CareerSummary
import it.unina.informatica.app.ui.components.BetaBadge
import it.unina.informatica.app.ui.components.SectionHeader
import it.unina.informatica.app.ui.components.StatusPill
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.cardBorderStroke
import it.unina.informatica.app.ui.components.pluralIt
import java.util.Locale

@Composable
fun HubScreen(
    profile: UserProfile,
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Carriera, Campus & Strumenti",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (BuildConfig.IS_BETA) BetaBadge()
            }
        }

        item { SectionHeader(title = "Carriera & Studio") }

        item {
            HubRowCard(
                icon = Icons.Rounded.School,
                title = "Libretto & Simulatore Voto di Laurea",
                subtitle = if (careerSummary.passedExamsCount == 0) {
                    "Registra gli esami e simula la formula Federico II (Sez. 11)"
                } else {
                    "Media ${String.format(Locale.ITALIAN, "%.2f", careerSummary.weightedAverage30)} • ${careerSummary.totalPassedCfu}/180 CFU • Proiezione ${careerSummary.projectedFinalScore}/110"
                },
                onClick = { onOpenCareer(0) },
            )
        }

        item {
            HubRowCard(
                icon = Icons.Rounded.AccountTree,
                title = "Grafo Propedeuticità & CFU",
                subtitle = "Vedi quali corsi del CdL hai sbloccato in base agli esami superati",
                onClick = { onOpenCareer(1) },
            )
        }

        item {
            HubRowCard(
                icon = Icons.Rounded.Timer,
                title = "Timer Pomodoro & Statistiche Studio",
                subtitle = "Sessioni cronometrate collegate ai tuoi corsi",
                onClick = onOpenPomodoro,
            )
        }

        if (oralFiles.isNotEmpty()) {
            item {
                val coursesLabel = oralFiles.map { it.course }.distinct().take(3).joinToString(", ")
                HubRowCard(
                    icon = Icons.Rounded.Quiz,
                    title = "Modalità Flashcard / Quiz Orale",
                    subtitle = "${pluralIt(oralFiles.size, "raccolta disponibile", "raccolte disponibili")} ($coursesLabel)",
                    onClick = { onOpenFlashcards(oralFiles.first()) },
                )
            }
        }

        item { SectionHeader(title = "Campus & Servizi UNINA") }

        item {
            HubRowCard(
                icon = Icons.Rounded.Map,
                title = "Mappe MSA / Via Claudio & Cerca Aule",
                subtitle = "Zoom mappe campus, ricerca aule/mensa/bus e navigazione Google Maps",
                onClick = onOpenMaps,
            )
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenStatus),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorderStroke(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Dns, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Stato Servizi UNINA", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("DIETI, Calendario, Segrepass e Portale Docenti", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(status = dietiStatus.status, label = dietiStatus.label)
                }
            }
        }

        if (BuildConfig.IS_BETA) {
            item {
                HubRowCard(
                    icon = Icons.Rounded.BugReport,
                    title = "Programma Beta — Segnala Bug o Idee",
                    subtitle = "Senza account GitHub • Allega screenshot o video (v${BuildConfig.VERSION_NAME})",
                    onClick = onOpenBetaFeedback,
                )
            }
        }

        item {
            HubRowCard(
                icon = Icons.Rounded.Campaign,
                title = "Community, Materiali & Segnalazioni",
                subtitle = "${pluralIt(community.issues.size, "richiesta aperta", "richieste aperte")} • Invia file, appunti o codici Teams senza GitHub",
                onClick = onOpenCommunity,
            )
        }

        item {
            HubRowCard(
                icon = Icons.Rounded.Settings,
                title = "Impostazioni, Backup, GitHub & Aggiornamenti",
                subtitle = if (profile.githubUsername.isNotBlank()) "Connesso GitHub @${profile.githubUsername} • Tema, Notifiche, APK"
                else "Tema, Material You, AMOLED, Backup JSON/Gist, Auto-Updater",
                onClick = onOpenSettings,
            )
        }

        item { SectionHeader(title = "Link Ufficiali Rapidi") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Segrepass UNINA (Prenotazione Esami)" to "https://www.segrepass1.unina.it/Welcome.do",
                    "Portale CdL Informatica DIETI" to "https://informatica.dieti.unina.it/index.php/it/",
                    "Portale Docenti UNINA" to "https://www.docenti.unina.it/",
                    "Guida GitHub Student Pack" to "https://github.com/Carloj005/UNINA-INFORMATICA/blob/master/info-generali/guida-github-education.md",
                    "Portale Web UNINA-INFORMATICA" to "https://carloj005.github.io/UNINA-INFORMATICA/",
                ).forEach { (label, url) ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { SystemIntents.openCustomTab(context, url) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = cardBorderStroke(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = cardBorderStroke(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
