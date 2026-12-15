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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.CatalogFile
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.components.EmptyStateCard
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.SectionHeader
import it.unina.informatica.app.ui.components.SystemIntents

@Composable
fun CoursesScreen(
    courses: List<CourseDto>,
    pinnedCourses: Set<String>,
    onTogglePin: (String) -> Unit,
    onOpenCourse: (CourseDto) -> Unit,
) {
    var selectedYear by remember { mutableStateOf("Tutti") }
    val yearFilters = listOf("Tutti", "Fissati", "Primo Anno", "Secondo Anno", "Terzo Anno", "Esami a Scelta")

    val filtered = remember(courses, pinnedCourses, selectedYear) {
        val base = when (selectedYear) {
            "Tutti" -> courses
            "Fissati" -> courses.filter { it.name in pinnedCourses }
            else -> courses.filter { it.yearGroup == selectedYear }
        }
        base.sortedWith(compareByDescending<CourseDto> { it.name in pinnedCourses }.thenBy { it.name })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Insegnamenti & Codici Teams", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(yearFilters) { label ->
                FilterChip(
                    selected = selectedYear == label,
                    onClick = { selectedYear = label },
                    label = { Text(label) },
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.School,
                title = "Nessun corso in questa vista",
                subtitle = "Fissa i corsi del tuo semestre toccando l'icona pin.",
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(filtered, key = { it.name }) { course ->
                    val isPinned = course.name in pinnedCourses
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCourse(course) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    course.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onTogglePin(course.name) }) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = "Fissa corso",
                                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InfoBadge(text = "${course.yearGroup} • ${course.semester}")
                                InfoBadge(text = "${course.cfu} CFU")
                                InfoBadge(
                                    text = "${course.fileCount} file",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            val teamsCount = course.profs.count { it.teamsCode.isNotBlank() || it.teamsUrl.isNotBlank() }
                            Text(
                                "${course.profs.size} docenti • $teamsCount codici Teams • Propedeuticità: ${course.propedeuticita.ifBlank { "Nessuna" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    course: CourseDto,
    files: List<CatalogFile>,
    calendar: CalendarPayload,
    isPinned: Boolean,
    completedChecklist: Set<String>,
    offlinePaths: Set<String>,
    onBack: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onOpenFile: (CatalogFile) -> Unit,
    onOpenFlashcards: (CatalogFile) -> Unit,
    onStartPomodoroForCourse: (String) -> Unit,
    onOpenReportIssue: (title: String, body: String) -> Unit,
) {
    val context = LocalContext.current
    var selectedCat by remember { mutableStateOf("Tutti") }

    val categories = remember(files) { listOf("Tutti") + files.map { it.cat }.distinct().sorted() }
    val filteredFiles = remember(files, selectedCat) {
        if (selectedCat == "Tutti") files else files.filter { it.cat == selectedCat }
    }
    val oralMdFiles = remember(files) {
        files.filter { it.isMarkdown && it.cat.contains("orale", ignoreCase = true) }
    }
    val studyableFiles = remember(files) { files.filter { it.cat in setOf("slides", "appunti", "esercizi") } }
    val studiedCount = remember(studyableFiles, completedChecklist) {
        studyableFiles.count { it.urlPath in completedChecklist }
    }
    val progressRatio = if (studyableFiles.isNotEmpty()) studiedCount.toFloat() / studyableFiles.size else 0f

    val profEmailMap = remember(calendar, course.name) {
        calendar.entries
            .filter { it.repoCourse.equals(course.name, ignoreCase = true) && it.email.isNotBlank() }
            .associate { it.prof.lowercase() to it.email }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(course.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
                actions = {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Fissa corso",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            onOpenReportIssue(
                                "[Segnalazione] ${course.name}",
                                "Corso: ${course.name}\nAnno: ${course.yearGroup}\n\nDescrivi materiale mancante, codice Teams o errore rilevato:\n"
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Flag, "Segnala o invia materiale")
                    }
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
            // Scheda info + progresso studio
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            InfoBadge(text = "${course.cfu} CFU")
                            if (course.ssd.isNotBlank()) InfoBadge(text = course.ssd)
                            InfoBadge(text = "${course.yearGroup} • ${course.semester}")
                        }
                        if (course.propedeuticita.isNotBlank()) {
                            Text("Propedeuticità: ${course.propedeuticita}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (course.modalita.isNotBlank()) {
                            Text("Modalità esame: ${course.modalita}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        if (studyableFiles.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Progresso studio: $studiedCount / ${studyableFiles.size} lezioni completate (${(progressRatio * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            LinearProgressIndicator(progress = { progressRatio }, modifier = Modifier.fillMaxWidth())
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = { onStartPomodoroForCourse(course.name) },
                                leadingIcon = { Icon(Icons.Rounded.Timer, null, Modifier.size(16.dp)) },
                                label = { Text("Studia (Pomodoro)") },
                            )
                            if (oralMdFiles.isNotEmpty()) {
                                AssistChip(
                                    onClick = { onOpenFlashcards(oralMdFiles.first()) },
                                    leadingIcon = { Icon(Icons.Rounded.Quiz, null, Modifier.size(16.dp)) },
                                    label = { Text("Quiz Orale") },
                                )
                            }
                        }
                    }
                }
            }

            // Docenti, Codici Teams & Hub Contatti
            item {
                SectionHeader(title = "Docenti, Teams & Contatti", subtitle = "Copia codice, scrivi email o apri Docenti UNINA")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    course.profs.forEach { prof ->
                        val matchedEmail = profEmailMap.entries.firstOrNull { (k, _) ->
                            val lastName = prof.display.split(" ").lastOrNull()?.lowercase().orEmpty()
                            lastName.length >= 3 && k.contains(lastName)
                        }?.value.orEmpty()

                        Card {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(prof.display, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    InfoBadge(text = "${prof.fileCount} file")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (prof.teamsCode.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                SystemIntents.copyToClipboard(
                                                    context,
                                                    "Codice Teams",
                                                    prof.teamsCode,
                                                    "Codice Teams copiato: ${prof.teamsCode}"
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Teams: ${prof.teamsCode}")
                                        }
                                    } else if (prof.teamsUrl.startsWith("https://")) {
                                        OutlinedButton(onClick = { SystemIntents.openCustomTab(context, prof.teamsUrl) }) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Apri Teams")
                                        }
                                    }
                                    if (matchedEmail.isNotBlank()) {
                                        IconButton(onClick = { SystemIntents.openEmail(context, matchedEmail, course.name, prof.display) }) {
                                            Icon(Icons.Rounded.Email, "Email docente")
                                        }
                                    }
                                    IconButton(onClick = { SystemIntents.openDocentiUnina(context, prof.display) }) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Pagina Docenti UNINA")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // File del corso con checklist studio
            item {
                SectionHeader(title = "Materiali (${filteredFiles.size})", subtitle = "Spunta la casella per tracciare lo studio")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat) },
                        )
                    }
                }
            }

            items(filteredFiles, key = { it.urlPath }) { file ->
                val checked = file.urlPath in completedChecklist
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenFile(file) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleChecklist(file.urlPath) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${file.prof} • ${file.cat} • ${ContentHelpers.formatBytes(file.size)}" +
                                    if (file.urlPath in offlinePaths) " • Offline" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (file.isMarkdown && file.cat.contains("orale", ignoreCase = true)) {
                            IconButton(onClick = { onOpenFlashcards(file) }) {
                                Icon(Icons.Rounded.Quiz, "Apri come Flashcard", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
