package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.ui.components.BetaBadge
import it.unina.informatica.app.ui.components.cardBorderStroke

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    courses: List<CourseDto>,
    onFinish: (year: Int, channel: String, pinned: Set<String>) -> Unit,
) {
    var selectedYear by remember { mutableIntStateOf(1) }
    var selectedChannel by remember { mutableStateOf("FG1") }
    var pinned by remember { mutableStateOf<Set<String>>(emptySet()) }

    val yearLabel = when (selectedYear) {
        1 -> "Primo Anno"
        2 -> "Secondo Anno"
        else -> "Terzo Anno"
    }
    val suggestedCourses = remember(courses, selectedYear) {
        courses.filter { it.yearGroup == yearLabel }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onFinish(selectedYear, selectedChannel, emptySet()) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Salta")
                        }
                        Button(
                            onClick = { onFinish(selectedYear, selectedChannel, pinned) },
                            modifier = Modifier.weight(1.6f),
                        ) {
                            Text("Inizia", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    Icons.Rounded.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("UNINA Informatica", style = MaterialTheme.typography.headlineSmall)
                        if (BuildConfig.IS_BETA) BetaBadge()
                    }
                    Text(
                        if (BuildConfig.IS_BETA) {
                            "Versione Beta pubblica (v${BuildConfig.VERSION_NAME}) • Personalizza orario e appelli. Aiutaci a migliorarla segnalando eventuali bug."
                        } else {
                            "Personalizza in 10 secondi orario, appelli e notifiche. Tutto resta sul tuo dispositivo."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorderStroke(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. A che anno sei iscritto?", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to "1° Anno", 2 to "2° Anno", 3 to "3° Anno").forEach { (y, lbl) ->
                            FilterChip(
                                selected = selectedYear == y,
                                onClick = {
                                    selectedYear = y
                                    if (y > 1 && selectedChannel == "FG3") selectedChannel = "FG1"
                                },
                                label = { Text(lbl) },
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorderStroke(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Qual è il tuo canale / matricola?", style = MaterialTheme.typography.titleMedium)
                    val channels = if (selectedYear == 1) listOf("FG1", "FG2", "FG3") else listOf("FG1", "FG2")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        channels.forEach { ch ->
                            FilterChip(
                                selected = selectedChannel == ch,
                                onClick = { selectedChannel = ch },
                                label = { Text(ch) },
                            )
                        }
                    }
                    Text(
                        "Usato per filtrare automaticamente Orario Lezioni e Calendario Esami DIETI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (suggestedCourses.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorderStroke(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("3. Fissa i corsi del semestre (opzionale)", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            suggestedCourses.forEach { c ->
                                val active = c.name in pinned
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        pinned = if (active) pinned - c.name else pinned + c.name
                                    },
                                    leadingIcon = if (active) {
                                        { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                                    } else null,
                                    label = { Text(c.name) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
