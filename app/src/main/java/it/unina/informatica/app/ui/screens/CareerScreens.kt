package it.unina.informatica.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import it.unina.informatica.app.data.local.ExamRecordEntity
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.model.GraduationRulesPayload
import it.unina.informatica.app.data.model.GraduationTimeline
import it.unina.informatica.app.data.repository.CareerCalculator
import it.unina.informatica.app.data.repository.CourseUnlockState
import it.unina.informatica.app.ui.components.EmptyStateCard
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.theme.StatusOnlineGreen
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareerScreen(
    courses: List<CourseDto>,
    examRecords: List<ExamRecordEntity>,
    rules: GraduationRulesPayload,
    initialTab: Int = 0, // 0=Libretto+WhatIf, 1=Grafo Propedeuticita
    onSaveExam: (courseName: String, cfu: Int, grade: Int, dateIso: String, isElective: Boolean) -> Unit,
    onDeleteExam: (courseName: String) -> Unit,
    onBack: () -> Unit,
) {
    var tabIdx by remember(initialTab) { mutableIntStateOf(initialTab) }
    var timeline by remember { mutableStateOf(GraduationTimeline.WITHIN_3_YEARS) }
    var commissionPts by remember { mutableIntStateOf(4) }
    var showAddDialog by remember { mutableStateOf(false) }

    // Stato simulatore What-If
    var whatIfCfu by remember { mutableIntStateOf(9) }
    var whatIfGrade by remember { mutableIntStateOf(27) }

    val backups = remember(examRecords) {
        examRecords.map { ExamRecordBackup(it.courseName, it.cfu, it.grade, it.dateIso, it.isElective) }
    }
    val summary = remember(backups, rules, timeline, commissionPts) {
        CareerCalculator.calculate(backups, rules, timeline, commissionPts)
    }
    val whatIfPair = remember(backups, rules, timeline, commissionPts, whatIfCfu, whatIfGrade) {
        CareerCalculator.simulateWhatIf(
            backups,
            ExamRecordBackup("Esame simulato", whatIfCfu, whatIfGrade),
            rules,
            timeline,
            commissionPts,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Carriera & Laurea UNINA") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
            )
        },
        floatingActionButton = {
            if (tabIdx == 0) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, "Registra esame")
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Libretto & What-If", "Propedeuticità").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tabIdx == idx,
                        onClick = { tabIdx = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                        label = { Text(label) },
                    )
                }
            }

            if (tabIdx == 0) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                ) {
                    // Dashboard media & CFU
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text("Media Ponderata", style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            String.format(Locale.ITALIAN, "%.2f / 30", summary.weightedAverage30),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Proiezione Laurea", style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            if (summary.passedExamsCount == 0) "—"
                                            else "${summary.projectedFinalScore}/110" + if (summary.lodeEligible) " e Lode" else "",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Text(
                                    "Base 110: ${String.format(Locale.ITALIAN, "%.2f", summary.base110)} • " +
                                        "Bonus velocità: +${summary.speedBonus} • " +
                                        "Bonus media: +${String.format(Locale.ITALIAN, "%.2f", summary.averageBonus)} • " +
                                        "Commissione: +${summary.commissionPoints}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                val cfuRatio = summary.totalPassedCfu.toFloat() / rules.totalCfuRequired.coerceAtLeast(1)
                                LinearProgressIndicator(progress = { cfuRatio.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                Text(
                                    "CFU acquisiti: ${summary.totalPassedCfu} / ${rules.totalCfuRequired} (Scelta libera: ${summary.electivePassedCfu}/${rules.electiveCfuRequired} CFU • ${summary.laudeCount} lodi)",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }

                    // Parametri formula ufficiale Federico II
                    item {
                        Card {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Parametri Regolamento Federico II (Sez. 11)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = timeline == GraduationTimeline.WITHIN_3_YEARS,
                                        onClick = { timeline = GraduationTimeline.WITHIN_3_YEARS },
                                        label = { Text("In corso (+${rules.speedBonus.within3Years})") },
                                    )
                                    FilterChip(
                                        selected = timeline == GraduationTimeline.WITHIN_4_YEARS,
                                        onClick = { timeline = GraduationTimeline.WITHIN_4_YEARS },
                                        label = { Text("4° anno (+${rules.speedBonus.within4Years})") },
                                    )
                                    FilterChip(
                                        selected = timeline == GraduationTimeline.BEYOND_4_YEARS,
                                        onClick = { timeline = GraduationTimeline.BEYOND_4_YEARS },
                                        label = { Text("Oltre (+0)") },
                                    )
                                }
                                val minComm = rules.commissionMinPoints.coerceAtLeast(0)
                                val maxComm = rules.commissionMaxPoints.coerceAtLeast(minComm + 1)
                                Text("Punti Commissione stimati: $commissionPts (range $minComm–$maxComm)", style = MaterialTheme.typography.bodySmall)
                                Slider(
                                    value = commissionPts.coerceIn(minComm, maxComm).toFloat(),
                                    onValueChange = { commissionPts = it.toInt() },
                                    valueRange = minComm.toFloat()..maxComm.toFloat(),
                                    steps = (maxComm - minComm - 1).coerceAtLeast(0),
                                )
                            }
                        }
                    }

                    // Simulatore What-If
                    item {
                        Card {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Simulatore \"What-If\" Prossimo Esame", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(6, 9, 12).forEach { c ->
                                        FilterChip(
                                            selected = whatIfCfu == c,
                                            onClick = { whatIfCfu = c },
                                            label = { Text("$c CFU") },
                                        )
                                    }
                                }
                                Text("Voto ipotetico: ${if (whatIfGrade == 31) "30L" else whatIfGrade}", style = MaterialTheme.typography.bodySmall)
                                Slider(
                                    value = whatIfGrade.toFloat(),
                                    onValueChange = { whatIfGrade = it.toInt() },
                                    valueRange = 18f..31f,
                                    steps = 12,
                                )
                                val deltaAvg = whatIfPair.second.weightedAverage30 - whatIfPair.first.weightedAverage30
                                val deltaScore = whatIfPair.second.projectedRawScore - whatIfPair.first.projectedRawScore
                                Text(
                                    "Nuova media: ${String.format(Locale.ITALIAN, "%.2f", whatIfPair.second.weightedAverage30)} " +
                                        "(${if (deltaAvg >= 0) "+" else ""}${String.format(Locale.ITALIAN, "%.2f", deltaAvg)}) • " +
                                        "Voto laurea: ${whatIfPair.second.projectedFinalScore}/110 " +
                                        "(${if (deltaScore >= 0) "+" else ""}${String.format(Locale.ITALIAN, "%.2f", deltaScore)} pt)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    if (examRecords.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.School,
                                title = "Nessun esame registrato",
                                subtitle = "Premi + per aggiungere i voti del tuo libretto (salvati solo in locale).",
                            )
                        }
                    } else {
                        items(examRecords, key = { it.courseName }) { rec ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.courseName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${rec.cfu} CFU" + (if (rec.isElective) " • A scelta" else "") + (if (rec.dateIso.isNotBlank()) " • ${rec.dateIso}" else ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    InfoBadge(
                                        text = if (rec.grade >= 31) "30L" else "${rec.grade}/30",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    IconButton(onClick = { onDeleteExam(rec.courseName) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Elimina voto")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Grafo Propedeuticità & Stato Sblocco
                val passedNames = remember(examRecords) { examRecords.map { it.courseName }.toSet() }
                val nodes = remember(courses, passedNames) {
                    CareerCalculator.buildPrerequisiteGraph(courses, passedNames)
                }
                val passedCnt = nodes.count { it.unlockState == CourseUnlockState.PASSED }
                val unlockedCnt = nodes.count { it.unlockState == CourseUnlockState.UNLOCKED }
                val lockedCnt = nodes.count { it.unlockState == CourseUnlockState.LOCKED }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InfoBadge("Superati: $passedCnt", StatusOnlineGreen.copy(alpha = 0.16f), StatusOnlineGreen)
                            InfoBadge("Sbloccati: $unlockedCnt", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            InfoBadge("Bloccati: $lockedCnt", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    items(nodes, key = { it.course.name }) { node ->
                        val (icon, tint, statusLabel) = when (node.unlockState) {
                            CourseUnlockState.PASSED -> Triple(Icons.Rounded.CheckCircle, StatusOnlineGreen, "Superato")
                            CourseUnlockState.UNLOCKED -> Triple(Icons.Rounded.LockOpen, MaterialTheme.colorScheme.primary, "Sbloccato")
                            CourseUnlockState.LOCKED -> Triple(Icons.Rounded.Lock, MaterialTheme.colorScheme.error, "Bloccato")
                        }
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(node.course.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${node.course.yearGroup} • ${node.cfu} CFU",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (node.missingPrerequisites.isNotEmpty()) {
                                        Text(
                                            "Richiede prima: ${node.missingPrerequisites.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    } else if (node.prerequisites.isNotEmpty()) {
                                        Text(
                                            "Propedeuticità soddisfatte: ${node.prerequisites.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusOnlineGreen,
                                        )
                                    }
                                }
                                InfoBadge(text = statusLabel, containerColor = tint.copy(alpha = 0.14f), contentColor = tint)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddExamGradeDialog(
            courses = courses,
            alreadyPassed = examRecords.map { it.courseName }.toSet(),
            onDismiss = { showAddDialog = false },
            onConfirm = { name, cfu, grade, isElective ->
                onSaveExam(name, cfu, grade, LocalDate.now().toString(), isElective)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddExamGradeDialog(
    courses: List<CourseDto>,
    alreadyPassed: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, cfu: Int, grade: Int, isElective: Boolean) -> Unit,
) {
    val available = remember(courses, alreadyPassed) {
        courses.filter { it.name !in alreadyPassed }
    }
    var selectedCourse by remember { mutableStateOf(available.firstOrNull()) }
    var customName by remember { mutableStateOf(selectedCourse?.name ?: "") }
    var cfu by remember { mutableIntStateOf(selectedCourse?.let { CareerCalculator.parseCfu(it.cfu) } ?: 6) }
    var grade by remember { mutableIntStateOf(27) }
    var isElective by remember { mutableStateOf(selectedCourse?.yearGroup == "Esami a Scelta") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registra esame superato") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Insegnamento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (available.isNotEmpty()) {
                    Text("Suggeriti dal CdL:", style = MaterialTheme.typography.labelSmall)
                    LazyColumn(modifier = Modifier.height(110.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(available.take(15), key = { it.name }) { c ->
                            OutlinedButton(
                                onClick = {
                                    selectedCourse = c
                                    customName = c.name
                                    cfu = CareerCalculator.parseCfu(c.cfu)
                                    isElective = c.yearGroup == "Esami a Scelta"
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("${c.name} (${c.cfu} CFU)", maxLines = 1)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 6, 9, 12).forEach { v ->
                        FilterChip(selected = cfu == v, onClick = { cfu = v }, label = { Text("$v CFU") })
                    }
                }
                Text("Voto: ${if (grade == 31) "30 e Lode" else "$grade / 30"}", fontWeight = FontWeight.SemiBold)
                Slider(value = grade.toFloat(), onValueChange = { grade = it.toInt() }, valueRange = 18f..31f, steps = 12)
                FilterChip(
                    selected = isElective,
                    onClick = { isElective = !isElective },
                    label = { Text("Esame a scelta libera (12 CFU)") },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (customName.isNotBlank()) onConfirm(customName.trim(), cfu, grade, isElective) },
                enabled = customName.isNotBlank(),
            ) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}
