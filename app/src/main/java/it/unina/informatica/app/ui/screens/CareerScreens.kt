package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.data.local.ExamRecordEntity
import it.unina.informatica.app.data.model.CalendarPayload
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.ExamCalendarEntryDto
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.model.GraduationRulesPayload
import it.unina.informatica.app.data.model.GraduationTimeline
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.CareerCalculator
import it.unina.informatica.app.data.repository.CoursePrerequisiteNode
import it.unina.informatica.app.data.repository.CourseUnlockState
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.components.CourseCfuBadge
import it.unina.informatica.app.ui.components.HeroTranslucentButton
import it.unina.informatica.app.ui.components.PillSegmentedControl
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSectionHeader
import it.unina.informatica.app.ui.components.UninaSubBar
import it.unina.informatica.app.ui.components.monthFullIt
import it.unina.informatica.app.ui.components.monthShortIt
import it.unina.informatica.app.ui.components.semesterLabelIt
import it.unina.informatica.app.ui.components.yearShortIt
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.CoursePalette
import it.unina.informatica.app.ui.theme.CourseTone
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme
import java.time.LocalDate
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

private fun fmt1(v: Double): String = String.format(Locale.ITALIAN, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.ITALIAN, "%.2f", v)

private data class NextExamInfo(
    val iso: String,
    val dayOfMonth: Int,
    val month1To12: Int,
    val daysUntil: Long,
    val prof: String,
    val entryId: String,
)

private fun findNextExamForCourse(
    course: CourseDto,
    calendar: CalendarPayload,
    channel: String,
): NextExamInfo? {
    val match = ContentHelpers.findNextExamForCourse(
        courseName = course.name,
        entries = calendar.entries,
        channel = channel,
    ) ?: return null
    val (entry, date, days) = match
    val parsed = runCatching { LocalDate.parse(date.iso) }.getOrNull() ?: return null
    return NextExamInfo(
        iso = date.iso,
        dayOfMonth = parsed.dayOfMonth,
        month1To12 = parsed.monthValue,
        daysUntil = days,
        prof = entry.prof,
        entryId = entry.id,
    )
}

@Composable
fun CareerScreen(
    courses: List<CourseDto>,
    examRecords: List<ExamRecordEntity>,
    rules: GraduationRulesPayload,
    calendar: CalendarPayload,
    profile: UserProfile,
    initialTab: Int = 0, // 0=Libretto, 1=Voto di laurea, 2=Propedeuticità
    onSaveExam: (courseName: String, cfu: Int, grade: Int, dateIso: String, isElective: Boolean) -> Unit,
    onDeleteExam: (courseName: String) -> Unit,
    onToggleSaveExam: (String) -> Unit,
    onOpenCourse: (CourseDto) -> Unit,
    onOpenExamPath: (CourseDto) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var tabIdx by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    var timelineName by rememberSaveable { mutableStateOf(GraduationTimeline.WITHIN_3_YEARS.name) }
    val timeline = remember(timelineName) {
        GraduationTimeline.entries.firstOrNull { it.name == timelineName } ?: GraduationTimeline.WITHIN_3_YEARS
    }
    var commissionPts by rememberSaveable { mutableIntStateOf(4) }

    // Stato modale Registra/Modifica voto (sheet)
    var sheetCourse by remember { mutableStateOf<CourseDto?>(null) }
    var sheetAllowElectivePicker by remember { mutableStateOf(false) }

    val backups = remember(examRecords) {
        examRecords.map { ExamRecordBackup(it.courseName, it.cfu, it.grade, it.dateIso, it.isElective) }
    }
    val careerShareSummary = remember(backups, rules, timeline, commissionPts) {
        CareerCalculator.calculate(backups, rules, timeline, commissionPts)
    }
    val recordsByNorm = remember(examRecords) {
        examRecords.associateBy { CareerCalculator.normalizeName(it.courseName) }
    }
    val passedNames = remember(examRecords) { examRecords.map { it.courseName }.toSet() }
    val nodes = remember(courses, passedNames) {
        CareerCalculator.buildPrerequisiteGraph(courses, passedNames)
    }
    val nodesByNorm = remember(nodes) {
        nodes.associateBy { CareerCalculator.normalizeName(it.course.name) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UninaSubBar(
            title = "Carriera",
            onBack = onBack,
            actions = {
                if (examRecords.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            val summaryText = CareerCalculator.buildCareerSummaryText(
                                exams = backups,
                                summary = careerShareSummary,
                                rules = rules,
                                timeline = timeline,
                            )
                            if (summaryText.isNotBlank()) {
                                SystemIntents.shareText(context, "Libretto UNINA Informatica", summaryText)
                            }
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Condividi riepilogo libretto",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )

        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            PillSegmentedControl(
                options = listOf("Libretto", "Voto di laurea", "Propedeuticità"),
                selectedIndex = tabIdx,
                onSelect = { tabIdx = it },
                compact = true,
            )
        }
        Spacer(Modifier.height(6.dp))

        when (tabIdx) {
            0 -> LibrettoTab(
                courses = courses,
                nodes = nodes,
                examRecords = examRecords,
                recordsByNorm = recordsByNorm,
                backups = backups,
                rules = rules,
                timeline = timeline,
                commissionPts = commissionPts,
                onTapCourse = { c ->
                    sheetAllowElectivePicker = c.yearGroup == "Esami a Scelta"
                    sheetCourse = c
                },
                onTapAddElective = {
                    val firstAvail = courses.firstOrNull { c ->
                        c.yearGroup == "Esami a Scelta" &&
                            CareerCalculator.normalizeName(c.name) !in recordsByNorm
                    } ?: courses.firstOrNull { it.yearGroup == "Esami a Scelta" }
                    if (firstAvail != null) {
                        sheetAllowElectivePicker = true
                        sheetCourse = firstAvail
                    }
                },
            )

            1 -> GraduationTab(
                courses = courses,
                nodes = nodes,
                backups = backups,
                rules = rules,
                timeline = timeline,
                commissionPts = commissionPts,
                onTimelineChange = { timelineName = it.name },
                onCommissionChange = { commissionPts = it },
            )

            else -> PrerequisitesTab(
                courses = courses,
                nodes = nodes,
                nodesByNorm = nodesByNorm,
                recordsByNorm = recordsByNorm,
                calendar = calendar,
                profile = profile,
                rules = rules,
                onToggleSaveExam = onToggleSaveExam,
                onOpenCourse = onOpenCourse,
                onOpenExamPath = onOpenExamPath,
            )
        }
    }

    val activeSheetCourse = sheetCourse
    if (activeSheetCourse != null) {
        RegistraEsameBottomSheet(
            initialCourse = activeSheetCourse,
            allowElectivePicker = sheetAllowElectivePicker,
            courses = courses,
            nodesByNorm = nodesByNorm,
            examRecords = examRecords,
            rules = rules,
            timeline = timeline,
            commissionPts = commissionPts,
            onSave = { courseName, cfu, grade, dateIso, isElective ->
                onSaveExam(courseName, cfu, grade, dateIso, isElective)
                sheetCourse = null
            },
            onDelete = { courseName ->
                onDeleteExam(courseName)
                sheetCourse = null
            },
            onDismiss = { sheetCourse = null },
        )
    }
}

// =========================================================================
// TAB 0: LIBRETTO (griglia 2 colonne a tessere uniformi 116dp)
// =========================================================================

@Composable
private fun LibrettoTab(
    courses: List<CourseDto>,
    nodes: List<CoursePrerequisiteNode>,
    examRecords: List<ExamRecordEntity>,
    recordsByNorm: Map<String, ExamRecordEntity>,
    backups: List<ExamRecordBackup>,
    rules: GraduationRulesPayload,
    timeline: GraduationTimeline,
    commissionPts: Int,
    onTapCourse: (CourseDto) -> Unit,
    onTapAddElective: () -> Unit,
) {
    val summary = remember(backups, rules, timeline, commissionPts) {
        CareerCalculator.calculate(backups, rules, timeline, commissionPts)
    }
    val years = listOf(
        "Primo Anno" to "1° anno",
        "Secondo Anno" to "2° anno",
        "Terzo Anno" to "3° anno",
    )
    val passedElectiveNodes = remember(nodes, recordsByNorm) {
        nodes.filter {
            it.course.yearGroup == "Esami a Scelta" &&
                CareerCalculator.normalizeName(it.course.name) in recordsByNorm
        }
    }
    val passedElectiveCfu = passedElectiveNodes.sumOf {
        recordsByNorm[CareerCalculator.normalizeName(it.course.name)]?.cfu ?: it.cfu
    }
    val remainingElectiveSlots = max(0, ceil((rules.electiveCfuRequired - passedElectiveCfu) / 6.0).toInt())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 44.dp),
    ) {
        // Cifre grandi o stato vuoto elegante
        item {
            if (summary.totalPassedCfu > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    BigCareerMetric(
                        value = summary.totalPassedCfu.toString(),
                        label = "CFU su ${rules.totalCfuRequired}",
                        modifier = Modifier.weight(1f),
                    )
                    BigCareerMetric(
                        value = fmt2(summary.weightedAverage30),
                        label = "media ponderata",
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)) {
                    Text(
                        text = "Il tuo libretto è vuoto",
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 29.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tocca un esame quando lo superi: media e voto di laurea si calcolano da soli.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Sezioni per anno (1°, 2°, 3°)
        years.forEach { (yearKey, yearLabel) ->
            val yearNodes = nodes.filter { it.course.yearGroup == yearKey }
            if (yearNodes.isNotEmpty()) {
                val totalYrCfu = yearNodes.sumOf { it.cfu }
                val passedYrCfu = yearNodes.sumOf { n ->
                    val rec = recordsByNorm[CareerCalculator.normalizeName(n.course.name)]
                    if (rec != null) rec.cfu else 0
                }
                item(key = "hdr_$yearKey") {
                    Spacer(Modifier.height(26.dp))
                    UninaSectionHeader(
                        title = yearLabel,
                        trailing = {
                            Text(
                                text = "$passedYrCfu su $totalYrCfu CFU",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                }
                val rows = yearNodes.chunked(2)
                items(rows.size, key = { idx -> "row_${yearKey}_$idx" }) { rIdx ->
                    val pair = rows[rIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { node ->
                            val rec = recordsByNorm[CareerCalculator.normalizeName(node.course.name)]
                            CourseExamTile(
                                title = CoursePalette.compactTileName(node.course.name),
                                cfu = rec?.cfu ?: node.cfu,
                                tone = CoursePalette.toneFor(node.course.name),
                                state = node.unlockState,
                                grade = rec?.grade,
                                onClick = { onTapCourse(node.course) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Sezione Esami a Scelta
        item(key = "hdr_scelta") {
            Spacer(Modifier.height(26.dp))
            UninaSectionHeader(
                title = "A scelta",
                trailing = {
                    Text(
                        text = "$passedElectiveCfu su ${rules.electiveCfuRequired} CFU",
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                },
            )
            Spacer(Modifier.height(8.dp))
        }

        item(key = "grid_scelta") {
            val itemsList = mutableListOf<CoursePrerequisiteNode?>()
            itemsList.addAll(passedElectiveNodes)
            repeat(remainingElectiveSlots) { itemsList.add(null) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsList.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { node ->
                            if (node != null) {
                                val rec = recordsByNorm[CareerCalculator.normalizeName(node.course.name)]
                                CourseExamTile(
                                    title = CoursePalette.compactTileName(node.course.name),
                                    cfu = rec?.cfu ?: node.cfu,
                                    tone = CoursePalette.toneFor(node.course.name),
                                    state = CourseUnlockState.PASSED,
                                    grade = rec?.grade,
                                    onClick = { onTapCourse(node.course) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                CourseExamTile(
                                    title = "Esame a scelta",
                                    cfu = 6,
                                    tone = CoursePalette.palette[0],
                                    state = CourseUnlockState.UNLOCKED,
                                    grade = null,
                                    onClick = onTapAddElective,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Nei ${rules.totalCfuRequired} CFU rientrano anche inglese (${rules.englishCfu}), tirocinio (${rules.internshipCfu}) e prova finale (${rules.finalExamCfu}).",
                fontFamily = ArchivoFonts.body,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CourseExamTile(
    title: String,
    cfu: Int,
    tone: CourseTone,
    state: CourseUnlockState,
    grade: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalDesignColors.current
    val shape = RoundedCornerShape(22.dp)
    val bg = when (state) {
        CourseUnlockState.PASSED -> tone.fill
        CourseUnlockState.UNLOCKED -> ext.tile
        CourseUnlockState.LOCKED -> Color.Transparent
    }
    val titleColor = when (state) {
        CourseUnlockState.PASSED -> tone.onFill
        CourseUnlockState.UNLOCKED -> MaterialTheme.colorScheme.onBackground
        CourseUnlockState.LOCKED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val subColor = when (state) {
        CourseUnlockState.PASSED -> tone.onFill.copy(alpha = 0.88f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .height(116.dp)
            .clip(shape)
            .background(bg)
            .then(
                if (state == CourseUnlockState.LOCKED) Modifier.border(1.5.dp, ext.line, shape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(start = 15.dp, end = 15.dp, top = 14.dp, bottom = 13.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 18.5.sp,
            color = titleColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = "$cfu CFU",
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                color = subColor,
            )
            when (state) {
                CourseUnlockState.PASSED -> {
                    Text(
                        text = CareerCalculator.formatGradeShort(grade ?: 30),
                        fontFamily = ArchivoFonts.condensedNum,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 35.sp,
                        lineHeight = 30.sp,
                        color = tone.onFill,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                CourseUnlockState.UNLOCKED -> {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Registra",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                CourseUnlockState.LOCKED -> {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = "Bloccato",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BigCareerMetric(
    value: String,
    label: String,
    compactSize: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            fontFamily = ArchivoFonts.ultraCondensedNum,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (compactSize) 52.sp else 64.sp,
            lineHeight = if (compactSize) 50.sp else 60.sp,
            color = MaterialTheme.colorScheme.onBackground,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontSize = 14.5.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// =========================================================================
// TAB 1: VOTO DI LAUREA (Colonna a strati + Stepper + What-If 7 colonne)
// =========================================================================

@Composable
private fun GraduationTab(
    courses: List<CourseDto>,
    nodes: List<CoursePrerequisiteNode>,
    backups: List<ExamRecordBackup>,
    rules: GraduationRulesPayload,
    timeline: GraduationTimeline,
    commissionPts: Int,
    onTimelineChange: (GraduationTimeline) -> Unit,
    onCommissionChange: (Int) -> Unit,
) {
    val ext = LocalDesignColors.current
    val isDark = LocalIsDarkTheme.current
    val totalGradedCfu = remember(courses) { CareerCalculator.totalGradedCfu(courses) }
    val summary = remember(backups, rules, timeline, commissionPts) {
        CareerCalculator.calculate(backups, rules, timeline, commissionPts)
    }
    val pochi = backups.size < CareerCalculator.MIN_EXAMS_FOR_PROJECTION
    val minAvg110 = remember(rules, timeline, commissionPts) {
        CareerCalculator.minAverageFor110(rules, timeline, commissionPts)
    }
    val needed110 = remember(backups, minAvg110, totalGradedCfu) {
        CareerCalculator.requiredAverageForRemaining(backups, minAvg110, totalGradedCfu)
    }
    val targetReachable = needed110 != null && needed110 <= 30.0

    val displayedSummary = remember(pochi, targetReachable, minAvg110, summary, totalGradedCfu, rules, timeline, commissionPts) {
        if (!pochi) {
            summary
        } else {
            val targetAvg = if (targetReachable) {
                minAvg110
            } else {
                val remCfu = (totalGradedCfu - summary.totalPassedCfu).coerceAtLeast(0)
                if (totalGradedCfu > 0) {
                    (summary.weightedAverage30 * summary.totalPassedCfu + 30.0 * remCfu) / totalGradedCfu.toDouble()
                } else 30.0
            }
            CareerCalculator.calculateFromContinuousAverage(targetAvg, rules, timeline, commissionPts)
        }
    }

    val unlockedMandatory = remember(nodes) {
        nodes.filter { it.unlockState == CourseUnlockState.UNLOCKED && it.course.yearGroup != "Esami a Scelta" }
            .ifEmpty { nodes.filter { it.unlockState != CourseUnlockState.PASSED } }
    }
    var selectedWhatIfCourseName by rememberSaveable { mutableStateOf("") }
    val whatIfNode = remember(unlockedMandatory, selectedWhatIfCourseName) {
        unlockedMandatory.firstOrNull { it.course.name == selectedWhatIfCourseName }
            ?: unlockedMandatory.firstOrNull()
    }
    var whatIfGrade by rememberSaveable { mutableIntStateOf(28) }

    val timelineIndex = when (timeline) {
        GraduationTimeline.WITHIN_3_YEARS -> 0
        GraduationTimeline.WITHIN_4_YEARS -> 1
        GraduationTimeline.BEYOND_4_YEARS -> 2
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 44.dp),
    ) {
        // Hero voto finale / obiettivo
        item {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = if (pochi) 32.dp else 24.dp),
            ) {
                val narrow = maxWidth < 340.dp
                val bigNumber = when {
                    !pochi -> summary.projectedFinalScore.toString()
                    targetReachable -> fmt1(needed110!!)
                    else -> displayedSummary.projectedFinalScore.toString()
                }
                val bigDesc = when {
                    !pochi -> "su 110, se tieni\nla media di oggi"
                    targetReachable && backups.isNotEmpty() -> "di media da qui\nin poi, per il 110"
                    targetReachable -> "di media per\narrivare a 110"
                    else -> "su 110, il massimo\ncon questi bonus"
                }
                val numSize = when {
                    narrow && bigNumber.length >= 4 -> 92.sp
                    narrow -> 108.sp
                    bigNumber.length >= 4 -> 114.sp
                    else -> 134.sp
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = bigNumber,
                        fontFamily = ArchivoFonts.ultraCondensedNum,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = numSize,
                        lineHeight = numSize * 0.82f,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = bigDesc,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (narrow) 14.5.sp else 15.5.sp,
                        lineHeight = if (narrow) 19.sp else 21.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }

        // Torre a strati (104dp × 396dp) + Controlli a destra
        item {
            val missingPts = (110.0 - displayedSummary.projectedRawScore).coerceAtLeast(0.0)
            val missingGap = 109.5 - displayedSummary.projectedRawScore
            val scale = min(15f, 274f / max(1f, (110.0 - displayedSummary.base110).toFloat()))
            val showTopMissing = missingGap > 0.0 && missingPts * scale > 1f
            val h0 = (missingPts * scale).dp
            val h1 = (displayedSummary.commissionPoints * scale).dp
            val h2 = (displayedSummary.speedBonus * scale).dp
            val h3 = (displayedSummary.averageBonus * scale).dp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(396.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Colonna sinistra: Torre
                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (showTopMissing) {
                        val dashColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(h0.coerceAtLeast(10.dp))
                                .drawWithContent {
                                    drawContent()
                                    val path = Path().apply {
                                        addRoundRect(
                                            androidx.compose.ui.geometry.RoundRect(
                                                rect = Rect(Offset(1.dp.toPx(), 1.dp.toPx()), Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx())),
                                                topLeft = CornerRadius(18.dp.toPx()),
                                                topRight = CornerRadius(18.dp.toPx()),
                                                bottomLeft = CornerRadius(4.dp.toPx()),
                                                bottomRight = CornerRadius(4.dp.toPx()),
                                            )
                                        )
                                    }
                                    drawPath(
                                        path = path,
                                        color = dashColor,
                                        style = Stroke(
                                            width = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                                        ),
                                    )
                                },
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            if (h0 >= 24.dp) {
                                Text(
                                    text = "110",
                                    fontFamily = ArchivoFonts.condensedNum,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                    }

                    if (displayedSummary.commissionPoints > 0) {
                        TowerSlice(
                            height = h1,
                            bg = ext.tower1,
                            fg = ext.onTower1,
                            label = "+${displayedSummary.commissionPoints}",
                            isTopRounded = !showTopMissing,
                        )
                    }
                    if (displayedSummary.speedBonus > 0) {
                        TowerSlice(
                            height = h2,
                            bg = ext.tower2,
                            fg = ext.onTower2,
                            label = "+${displayedSummary.speedBonus}",
                            isTopRounded = !showTopMissing && displayedSummary.commissionPoints <= 0,
                        )
                    }
                    if (displayedSummary.averageBonus > 0.005) {
                        TowerSlice(
                            height = h3,
                            bg = ext.tower3,
                            fg = ext.onTower3,
                            label = "+${fmt2(displayedSummary.averageBonus)}",
                            isTopRounded = false,
                        )
                    }

                    // Base t4 con fade morbido verso il basso (zero artefatti 1px in fondo)
                    val primaryCol = MaterialTheme.colorScheme.primary
                    if (!pochi) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to ext.tower4,
                                        0.30f to ext.tower4,
                                        0.62f to ext.tower4.copy(alpha = 0.50f),
                                        0.92f to Color.Transparent,
                                        1.0f to Color.Transparent,
                                    )
                                ),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Text(
                                text = fmt2(displayedSummary.base110),
                                fontFamily = ArchivoFonts.condensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                                color = Color.White,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(top = 16.dp),
                            )
                        }
                    } else {
                        val baseBg = primaryCol.copy(alpha = if (isDark) 0.18f else 0.13f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Black,
                                            0.30f to Color.Black,
                                            0.62f to Color.Black.copy(alpha = 0.5f),
                                            0.90f to Color.Transparent,
                                            1.0f to Color.Transparent,
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(baseBg)
                                    .drawWithContent {
                                        drawContent()
                                        val stroke = Stroke(
                                            width = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                                        )
                                        val p = Path().apply {
                                            moveTo(1.dp.toPx(), size.height)
                                            lineTo(1.dp.toPx(), 4.dp.toPx())
                                            lineTo(size.width - 1.dp.toPx(), 4.dp.toPx())
                                            lineTo(size.width - 1.dp.toPx(), size.height)
                                        }
                                        drawPath(p, color = primaryCol.copy(alpha = 0.75f), style = stroke)
                                    },
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Text(
                                    text = fmt2(displayedSummary.base110),
                                    fontFamily = ArchivoFonts.condensedNum,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(top = 16.dp),
                                )
                            }
                        }
                    }
                }

                // Colonna destra: Legenda + Stepper Commissione + Velocità
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(top = 4.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Voce 0: Stato verso 110
                    val statusHeading = when {
                        pochi && targetReachable -> "Così arrivi a 110"
                        pochi -> "Mancano ${fmt1(110.0 - displayedSummary.projectedRawScore)} punti"
                        missingGap > 0.0 -> "Mancano ${fmt1(110.0 - summary.projectedRawScore)} punti"
                        summary.weightedAverage30 >= rules.lode.minWeightedAverage30 -> "Puoi chiedere la lode"
                        else -> "Sei a 110"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val achieved110 = (pochi && targetReachable) || (!pochi && missingGap <= 0.0)
                        if (achieved110) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ext.ok,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            DashedSwatch(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                        }
                        Text(
                            text = statusHeading,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    // Voce 1: Commissione stepper (- 4 +)
                    Column {
                        TowerLegendRow(swatchColor = ext.tower1, title = "Commissione")
                        Spacer(Modifier.height(8.dp))
                        val minComm = rules.commissionMinPoints.coerceAtLeast(1)
                        val maxComm = rules.commissionMaxPoints.coerceAtLeast(minComm + 1)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(ext.tile)
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onCommissionChange((commissionPts - 1).coerceAtLeast(minComm)) },
                                enabled = commissionPts > minComm,
                                modifier = Modifier.size(46.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Remove,
                                    contentDescription = "Un punto in meno",
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = if (commissionPts > minComm) 1f else 0.35f),
                                )
                            }
                            Text(
                                text = commissionPts.toString(),
                                fontFamily = ArchivoFonts.condensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 25.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            IconButton(
                                onClick = { onCommissionChange((commissionPts + 1).coerceAtMost(maxComm)) },
                                enabled = commissionPts < maxComm,
                                modifier = Modifier.size(46.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "Un punto in più",
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = if (commissionPts < maxComm) 1f else 0.35f),
                                )
                            }
                        }
                    }

                    // Voce 2: Velocità (3 anni | 4 anni | Di più)
                    Column {
                        TowerLegendRow(swatchColor = ext.tower2, title = "Ti laurei in")
                        Spacer(Modifier.height(8.dp))
                        PillSegmentedControl(
                            options = listOf("3 anni", "4 anni", "Di più"),
                            selectedIndex = timelineIndex,
                            onSelect = { idx ->
                                onTimelineChange(
                                    when (idx) {
                                        0 -> GraduationTimeline.WITHIN_3_YEARS
                                        1 -> GraduationTimeline.WITHIN_4_YEARS
                                        else -> GraduationTimeline.BEYOND_4_YEARS
                                    }
                                )
                            },
                            compact = true,
                        )
                    }

                    // Voce 3: Bonus per la media
                    Column {
                        TowerLegendRow(swatchColor = ext.tower3, title = "Bonus per la media")
                        if (displayedSummary.averageBonus <= 0.005) {
                            Text(
                                text = "scatta dal 22,1",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 26.dp, top = 2.dp),
                            )
                        }
                    }

                    // Voce 4: Base media
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (pochi) {
                                DashedSwatch(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                                    fill = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(ext.tower4),
                                )
                            }
                            Text(
                                text = "Media ${fmt2(displayedSummary.weightedAverage30)}",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Text(
                            text = when {
                                pochi && targetReachable -> "quella finale, da costruire"
                                pochi -> "con tutti 30 da qui in poi"
                                else -> "riportata a 110"
                            },
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 26.dp, top = 2.dp),
                        )
                    }
                }
            }
        }

        // Sezione intermedia: "Quanto pesano N voti" (se <3 esami) oppure "La media che ti serve"
        item {
            val lodeTarget = max(rules.lode.minWeightedAverage30, minAvg110)
            val neededLode = CareerCalculator.requiredAverageForRemaining(backups, lodeTarget, totalGradedCfu)
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            if (pochi) {
                Spacer(Modifier.height(28.dp))
                val heading = when (backups.size) {
                    0 -> "Hai tutto davanti"
                    1 -> "Quanto pesa il tuo ${CareerCalculator.formatGradeShort(backups[0].grade)}"
                    else -> "Quanto pesano ${backups.size} voti"
                }
                UninaSectionHeader(title = heading)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    BigCareerMetric(
                        value = if (backups.isNotEmpty()) summary.totalPassedCfu.toString() else totalGradedCfu.toString(),
                        label = if (backups.isNotEmpty()) "CFU su $totalGradedCfu: il resto è ancora da decidere"
                        else "CFU con voto, tutti da decidere",
                        compactSize = true,
                        modifier = Modifier.weight(1f),
                    )
                    if (neededLode != null) {
                        val over = lodeTarget > 30.0 || neededLode > 30.0
                        BigCareerMetric(
                            value = if (over) "Oltre 30" else fmt1(neededLode),
                            label = if (over) "per la lode: fuori portata" else "la media per poter chiedere la lode",
                            compactSize = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = when (backups.size) {
                        0 -> "Dal terzo esame qui vedrai anche con quanto ti laureeresti."
                        1 -> "Un voto solo è poco per dirti con quanto ti laurei. Lo vedrai qui dal terzo esame."
                        else -> "Due voti sono pochi per dirti con quanto ti laurei. Lo vedrai qui dal terzo esame."
                    },
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (summary.totalPassedCfu < totalGradedCfu) {
                Spacer(Modifier.height(28.dp))
                UninaSectionHeader(title = "La media che ti serve")
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    if (needed110 != null) {
                        val over110 = minAvg110 > 30.0 || needed110 > 30.0
                        BigCareerMetric(
                            value = if (over110) "Oltre 30" else fmt1(needed110),
                            label = if (over110) "per il 110: con questi bonus non basta" else "negli esami che restano, per il 110",
                            compactSize = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (neededLode != null) {
                        val overLode = lodeTarget > 30.0 || neededLode > 30.0
                        BigCareerMetric(
                            value = if (overLode) "Oltre 30" else fmt1(neededLode),
                            label = if (overLode) "per la lode: fuori portata" else "per poter chiedere la lode",
                            compactSize = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            }
        }

        // Simulatore What-If con tastierino 7 colonne
        if (whatIfNode != null) {
            item {
                val tone = CoursePalette.toneFor(whatIfNode.course.name)
                Spacer(Modifier.height(30.dp))
                UninaSectionHeader(
                    title = if (backups.isNotEmpty()) "E con il prossimo esame?" else "E con il primo esame?",
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(6.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(unlockedMandatory, key = { it.course.name }) { node ->
                        UninaFilterChip(
                            label = CoursePalette.shortName(node.course.name),
                            selected = node.course.name == whatIfNode.course.name,
                            onClick = { selectedWhatIfCourseName = node.course.name },
                        )
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (pochi) "Sotto ogni voto trovi la media che ti servirà dopo."
                    else "Sotto ogni voto trovi la laurea che ne esce.",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))

                GradeKeypadGrid(
                    selectedGrade = whatIfGrade,
                    selectedTone = tone,
                    subLabelForGrade = { g ->
                        val simList = backups + ExamRecordBackup(whatIfNode.course.name, whatIfNode.cfu, g)
                        if (pochi) {
                            val req = CareerCalculator.requiredAverageForRemaining(simList, minAvg110, totalGradedCfu)
                            if (req == null || req > 30.0) "oltre" else fmt1(req)
                        } else {
                            CareerCalculator.calculate(simList, rules, timeline, commissionPts).projectedFinalScore.toString()
                        }
                    },
                    onSelectGrade = { whatIfGrade = it },
                )

                Spacer(Modifier.height(16.dp))
                val simList = backups + ExamRecordBackup(whatIfNode.course.name, whatIfNode.cfu, whatIfGrade)
                val simAfter = CareerCalculator.calculate(simList, rules, timeline, commissionPts)
                val gradeLabel = CareerCalculator.formatGradeLong(whatIfGrade)

                val outcomeText = buildAnnotatedString {
                    if (pochi) {
                        val req = CareerCalculator.requiredAverageForRemaining(simList, minAvg110, totalGradedCfu)
                        if (req == null || req > 30.0) {
                            append("Con $gradeLabel il 110 non è più raggiungibile con questi bonus.")
                        } else {
                            append("Dopo un $gradeLabel, per il 110 ti serve ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)) {
                                append(fmt1(req))
                            }
                            append(" di media negli altri esami.")
                        }
                    } else {
                        append("Con $gradeLabel la media passa da ${fmt2(summary.weightedAverage30)} a ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)) {
                            append(fmt2(simAfter.weightedAverage30))
                        }
                        append(" e la laurea ")
                        if (simAfter.projectedFinalScore == summary.projectedFinalScore) {
                            append("resta ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)) {
                                append(summary.projectedFinalScore.toString())
                            }
                        } else {
                            append("da ${summary.projectedFinalScore} a ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)) {
                                append(simAfter.projectedFinalScore.toString())
                            }
                        }
                        append(".")
                    }
                }
                Text(
                    text = outcomeText,
                    fontFamily = ArchivoFonts.body,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                }
            }
        }
    }
}

@Composable
private fun TowerSlice(
    height: androidx.compose.ui.unit.Dp,
    bg: Color,
    fg: Color,
    label: String,
    isTopRounded: Boolean,
) {
    val shape = if (isTopRounded) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(4.dp)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height.coerceAtLeast(4.dp))
            .clip(shape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        if (height >= 18.dp) {
            Text(
                text = label,
                fontFamily = ArchivoFonts.condensedNum,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 16.sp,
                color = fg,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TowerLegendRow(swatchColor: Color, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(swatchColor),
        )
        Text(
            text = title,
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.5.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun DashedSwatch(color: Color, fill: Color = Color.Transparent) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(fill)
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    color = color,
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())),
                    ),
                )
            },
    )
}

// =========================================================================
// TAB 2: PROPEDEUTICITÀ (Alberi L-curve + Primo appello + Dorsi libro)
// =========================================================================

@Composable
private fun PrerequisitesTab(
    courses: List<CourseDto>,
    nodes: List<CoursePrerequisiteNode>,
    nodesByNorm: Map<String, CoursePrerequisiteNode>,
    recordsByNorm: Map<String, ExamRecordEntity>,
    calendar: CalendarPayload,
    profile: UserProfile,
    rules: GraduationRulesPayload,
    onToggleSaveExam: (String) -> Unit,
    onOpenCourse: (CourseDto) -> Unit,
    onOpenExamPath: (CourseDto) -> Unit,
) {
    val ext = LocalDesignColors.current
    var showAllElectives by rememberSaveable { mutableStateOf(false) }

    val dependentsByNorm = remember(nodes) {
        val map = mutableMapOf<String, MutableList<CoursePrerequisiteNode>>()
        nodes.forEach { n ->
            n.prerequisites.forEach { preName ->
                map.getOrPut(CareerCalculator.normalizeName(preName)) { mutableListOf() }.add(n)
            }
        }
        map
    }

    val nextExamMap = remember(nodes, calendar, profile.channel) {
        nodes.associate { n ->
            n.course.name to findNextExamForCourse(n.course, calendar, profile.channel)
        }
    }

    val unlockedNodes = remember(nodes) { nodes.filter { it.unlockState == CourseUnlockState.UNLOCKED } }
    val lockedNodes = remember(nodes) { nodes.filter { it.unlockState == CourseUnlockState.LOCKED } }
    val passedNodes = remember(nodes) { nodes.filter { it.unlockState == CourseUnlockState.PASSED } }

    // Corsi sbloccati che ne sbloccano altri bloccati
    val keyUnlockers = remember(unlockedNodes, dependentsByNorm) {
        unlockedNodes.mapNotNull { root ->
            val lockedDeps = dependentsByNorm[CareerCalculator.normalizeName(root.course.name)]
                .orEmpty()
                .filter { it.unlockState == CourseUnlockState.LOCKED }
                .sortedBy { it.missingPrerequisites.size }
            if (lockedDeps.isEmpty()) null else root to lockedDeps
        }.sortedWith(
            compareByDescending<Pair<CoursePrerequisiteNode, List<CoursePrerequisiteNode>>> { pair ->
                pair.second.count { it.missingPrerequisites.size == 1 }
            }.thenByDescending { it.second.size }
        )
    }

    val coveredLocked = remember(keyUnlockers) {
        keyUnlockers.flatMap { it.second }.map { it.course.name }.toSet()
    }
    val deeperLocked = remember(lockedNodes, coveredLocked) {
        lockedNodes.filter { it.course.name !in coveredLocked }
    }

    val unlockedSortedByDate = remember(unlockedNodes, nextExamMap) {
        unlockedNodes.sortedWith(
            compareBy<CoursePrerequisiteNode> { nextExamMap[it.course.name]?.iso ?: "9999-99-99" }
                .thenBy { it.course.yearGroup }
        )
    }
    val firstUseful = remember(unlockedSortedByDate, nextExamMap) {
        unlockedSortedByDate.firstOrNull { nextExamMap[it.course.name] != null }
    }
    val keyUnlockerNames = remember(keyUnlockers) { keyUnlockers.map { it.first.course.name }.toSet() }
    val otherUnlocked = remember(unlockedSortedByDate, keyUnlockerNames, firstUseful) {
        unlockedSortedByDate.filter { it.course.name !in keyUnlockerNames && it.course.name != firstUseful?.course?.name }
    }
    val otherMandatory = remember(otherUnlocked) { otherUnlocked.filter { it.course.yearGroup != "Esami a Scelta" } }
    val otherElectives = remember(otherUnlocked) { otherUnlocked.filter { it.course.yearGroup == "Esami a Scelta" } }

    val passedElectiveCfu = passedNodes
        .filter { it.course.yearGroup == "Esami a Scelta" }
        .sumOf { recordsByNorm[CareerCalculator.normalizeName(it.course.name)]?.cfu ?: it.cfu }
    val electivesNeeded = ceil(max(0, rules.electiveCfuRequired - passedElectiveCfu) / 6.0).toInt()

    val passedSorted = remember(passedNodes, dependentsByNorm) {
        passedNodes.sortedByDescending {
            dependentsByNorm[CareerCalculator.normalizeName(it.course.name)]?.size ?: 0
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 44.dp),
    ) {
        // Cifre sbloccati / bloccati
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                BigCareerMetric(
                    value = unlockedNodes.size.toString(),
                    label = "puoi darli adesso",
                    modifier = Modifier.weight(1f),
                )
                BigCareerMetric(
                    value = lockedNodes.size.toString(),
                    label = "ancora bloccati",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Alberi "Ne sbloccano altri"
        if (keyUnlockers.isNotEmpty()) {
            item {
                Spacer(Modifier.height(24.dp))
                UninaSectionHeader(title = "Ne sbloccano altri")
                Spacer(Modifier.height(8.dp))
            }
            items(keyUnlockers, key = { "tree_${it.first.course.name}" }) { (root, deps) ->
                PrerequisiteTreeBranch(
                    root = root,
                    dependents = deps,
                    onTapNode = { onOpenExamPath(it.course) },
                )
                Spacer(Modifier.height(22.dp))
            }
        }

        // "Più avanti"
        if (deeperLocked.isNotEmpty()) {
            item {
                Spacer(Modifier.height(10.dp))
                UninaSectionHeader(title = "Più avanti")
            }
            items(deeperLocked.size, key = { idx -> "deep_${deeperLocked[idx].course.name}" }) { idx ->
                val node = deeperLocked[idx]
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (idx > 0) UninaDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenExamPath(node.course) }
                            .padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = node.course.name,
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Serve prima ${node.missingPrerequisites.joinToString(", ") { CoursePalette.shortName(it) }}",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // "Il primo appello utile" hero card colorata
        if (firstUseful != null) {
            val nextInfo = nextExamMap[firstUseful.course.name]!!
            val tone = CoursePalette.toneFor(firstUseful.course.name)
            val isSaved = nextInfo.entryId in profile.savedExamIds
            item {
                Spacer(Modifier.height(26.dp))
                UninaSectionHeader(title = "Il primo appello utile")
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(tone.fill)
                        .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenExamPath(firstUseful.course) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                            Text(
                                text = firstUseful.course.name,
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                lineHeight = 27.sp,
                                color = tone.onFill,
                            )
                            if (nextInfo.prof.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = nextInfo.prof,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = tone.onFill.copy(alpha = 0.9f),
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = nextInfo.dayOfMonth.toString(),
                                fontFamily = ArchivoFonts.ultraCondensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 84.sp,
                                lineHeight = 72.sp,
                                color = tone.onFill,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            Text(
                                text = monthFullIt(nextInfo.month1To12),
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = tone.onFill.copy(alpha = 0.92f),
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = when {
                                nextInfo.daysUntil <= 0L -> "Oggi"
                                nextInfo.daysUntil == 1L -> "Domani"
                                else -> "Tra ${nextInfo.daysUntil} giorni"
                            },
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = tone.onFill,
                        )
                        Text(
                            text = "${firstUseful.cfu} CFU, ${yearShortIt(firstUseful.course.yearGroup)}",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = tone.onFill,
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HeroTranslucentButton(
                            text = if (isSaved) "Data salvata" else "Salva la data",
                            icon = if (isSaved) Icons.Rounded.Check else Icons.Rounded.EventAvailable,
                            onFill = tone.onFill,
                            onClick = { onToggleSaveExam(nextInfo.entryId) },
                            modifier = Modifier.weight(1f),
                        )
                        HeroTranslucentButton(
                            text = "Apri il corso",
                            icon = Icons.Rounded.School,
                            onFill = tone.onFill,
                            onClick = { onOpenCourse(firstUseful.course) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // "Gli altri, in ordine di data"
        if (otherMandatory.isNotEmpty()) {
            item {
                Spacer(Modifier.height(28.dp))
                UninaSectionHeader(title = "Gli altri, in ordine di data")
                Spacer(Modifier.height(8.dp))
            }
            val rows = otherMandatory.chunked(2)
            items(rows.size, key = { idx -> "unlm_$idx" }) { rIdx ->
                val pair = rows[rIdx]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { n ->
                        UnlockedDateTile(
                            node = n,
                            nextExam = nextExamMap[n.course.name],
                            onClick = { onOpenExamPath(n.course) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // "A scelta"
        if (otherElectives.isNotEmpty()) {
            val visibleElectives = if (showAllElectives || otherElectives.size <= 4) otherElectives else otherElectives.take(4)
            item {
                Spacer(Modifier.height(26.dp))
                UninaSectionHeader(
                    title = "A scelta",
                    trailing = {
                        Text(
                            text = if (electivesNeeded > 0) {
                                "te ne ${if (electivesNeeded > 1) "servono" else "serve"} $electivesNeeded"
                            } else "già completi",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
            val rows = visibleElectives.chunked(2)
            items(rows.size, key = { idx -> "unle_$idx" }) { rIdx ->
                val pair = rows[rIdx]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { n ->
                        UnlockedDateTile(
                            node = n,
                            nextExam = nextExamMap[n.course.name],
                            onClick = { onOpenExamPath(n.course) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (otherElectives.size > 4) {
                item {
                    UninaPillButton(
                        text = if (showAllElectives) "Mostrane meno" else "Mostra gli altri ${otherElectives.size - 4}",
                        onClick = { showAllElectives = !showAllElectives },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // "Già alle spalle" — pila di dorsi di libro colorati (.dorsi)
        if (passedSorted.isNotEmpty()) {
            item {
                Spacer(Modifier.height(28.dp))
                UninaSectionHeader(
                    title = "Già alle spalle",
                    trailing = {
                        Text(
                            text = "${passedSorted.size} ${if (passedSorted.size == 1) "esame" else "esami"}",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    },
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    passedSorted.forEach { n ->
                        val rec = recordsByNorm[CareerCalculator.normalizeName(n.course.name)]
                        val tone = CoursePalette.toneFor(n.course.name)
                        val opensCount = dependentsByNorm[CareerCalculator.normalizeName(n.course.name)]?.size ?: 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(tone.fill)
                                .clickable { onOpenExamPath(n.course) }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = CareerCalculator.formatGradeShort(rec?.grade ?: 30),
                                fontFamily = ArchivoFonts.condensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp,
                                lineHeight = 30.sp,
                                color = tone.onFill,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.width(44.dp),
                            )
                            Text(
                                text = CoursePalette.compactTileName(n.course.name),
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                lineHeight = 19.sp,
                                color = tone.onFill,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (opensCount > 0) {
                                Text(
                                    text = "ne apre $opensCount",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    color = tone.onFill.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrerequisiteTreeBranch(
    root: CoursePrerequisiteNode,
    dependents: List<CoursePrerequisiteNode>,
    onTapNode: (CoursePrerequisiteNode) -> Unit,
) {
    val ext = LocalDesignColors.current
    val primaryCol = MaterialTheme.colorScheme.primary
    val mutedCol = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = Modifier.fillMaxWidth()) {
        // Nodo radice (.nd.si)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 74.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ext.tile)
                .clickable { onTapNode(root) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = root.course.name,
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${root.cfu} CFU, ${yearShortIt(root.course.yearGroup)}",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = primaryCol,
                modifier = Modifier.size(22.dp),
            )
        }

        // Figli con connettori ad L curvi
        val normRoot = CareerCalculator.normalizeName(root.course.name)
        dependents.forEachIndexed { idx, child ->
            val otherMissing = child.missingPrerequisites.filter { CareerCalculator.normalizeName(it) != normRoot }
            val isDirect = otherMissing.isEmpty()
            val isLast = idx == dependents.lastIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp)
                    .clickable { onTapNode(child) }
                    .drawWithContent {
                        val strokeW = 2.dp.toPx()
                        val x = 2.dp.toPx()
                        val curveY = 26.dp.toPx().coerceAtMost(size.height * 0.65f)
                        val curveR = 14.dp.toPx()
                        val branchEndX = x + 20.dp.toPx()
                        val elbowStartY = (curveY - curveR).coerceAtLeast(0f)

                        if (!isLast) {
                            // Tronco verticale continuo in blu pieno senza sovrapposizioni
                            drawLine(
                                color = primaryCol,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = strokeW,
                            )
                        } else {
                            // Segmento verticale fino all'inizio curva per l'ultimo nodo
                            drawLine(
                                color = if (isDirect) primaryCol else mutedCol,
                                start = Offset(x, 0f),
                                end = Offset(x, elbowStartY),
                                strokeWidth = strokeW,
                                pathEffect = if (isDirect) null else PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                            )
                        }

                        // Curva ad L pulita che parte esattamente dal giunto (elbowStartY)
                        val lPath = Path().apply {
                            moveTo(x, elbowStartY)
                            quadraticTo(x, curveY, x + curveR, curveY)
                            lineTo(branchEndX, curveY)
                        }
                        drawPath(
                            path = lPath,
                            color = if (isDirect) primaryCol else mutedCol,
                            style = Stroke(
                                width = strokeW,
                                pathEffect = if (isDirect) null else PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                            ),
                        )
                        drawContent()
                    }
                    .padding(start = 32.dp, top = 16.dp, bottom = 6.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = child.course.name,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (isDirect) "Si sblocca subito"
                        else "Serve anche ${otherMissing.joinToString(", ") { CoursePalette.shortName(it) }}",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnlockedDateTile(
    node: CoursePrerequisiteNode,
    nextExam: NextExamInfo?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalDesignColors.current
    Column(
        modifier = modifier
            .height(116.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ext.tile)
            .clickable(onClick = onClick)
            .padding(start = 15.dp, end = 15.dp, top = 14.dp, bottom = 13.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = CoursePalette.compactTileName(node.course.name),
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 18.5.sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = "${node.cfu} CFU",
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (nextExam != null) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = nextExam.dayOfMonth.toString(),
                        fontFamily = ArchivoFonts.condensedNum,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 33.sp,
                        lineHeight = 28.sp,
                        color = MaterialTheme.colorScheme.primary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = monthShortIt(nextExam.month1To12),
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 1.dp),
                    )
                }
            } else {
                Text(
                    text = "Senza data",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// =========================================================================
// SCHERMATA OVERLAY: PERCORSO DI UN ESAME (.perno + .fil + .nd)
// =========================================================================

@Composable
fun ExamPathScreen(
    course: CourseDto,
    courses: List<CourseDto>,
    examRecords: List<ExamRecordEntity>,
    rules: GraduationRulesPayload,
    onSaveExam: (courseName: String, cfu: Int, grade: Int, dateIso: String, isElective: Boolean) -> Unit,
    onDeleteExam: (courseName: String) -> Unit,
    onOpenCourse: (CourseDto) -> Unit,
    onOpenExamPath: (CourseDto) -> Unit,
    onBack: () -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }

    val recordsByNorm = remember(examRecords) {
        examRecords.associateBy { CareerCalculator.normalizeName(it.courseName) }
    }
    val passedNames = remember(examRecords) { examRecords.map { it.courseName }.toSet() }
    val nodes = remember(courses, passedNames) { CareerCalculator.buildPrerequisiteGraph(courses, passedNames) }
    val nodesByNorm = remember(nodes) { nodes.associateBy { CareerCalculator.normalizeName(it.course.name) } }

    val normSelf = CareerCalculator.normalizeName(course.name)
    val selfNode = nodesByNorm[normSelf] ?: CoursePrerequisiteNode(
        course = course,
        cfu = CareerCalculator.parseCfu(course.cfu),
        prerequisites = emptyList(),
        missingPrerequisites = emptyList(),
        unlockState = if (normSelf in recordsByNorm) CourseUnlockState.PASSED else CourseUnlockState.UNLOCKED,
    )
    val selfRec = recordsByNorm[normSelf]
    val prereqNodes = selfNode.prerequisites.mapNotNull { nodesByNorm[CareerCalculator.normalizeName(it)] }
    val unlocksNodes = remember(nodes, normSelf) {
        nodes.filter { n -> n.prerequisites.any { CareerCalculator.normalizeName(it) == normSelf } }
    }
    val tone = CoursePalette.toneFor(course.name)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UninaSubBar(title = "Percorso", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 44.dp),
        ) {
            if (prereqNodes.isNotEmpty()) {
                itemsIndexed(prereqNodes, key = { _, n -> "pre_${n.course.name}" }) { idx, preNode ->
                    val preRec = recordsByNorm[CareerCalculator.normalizeName(preNode.course.name)]
                    val subtitle = when (preNode.unlockState) {
                        CourseUnlockState.PASSED -> "Superato"
                        CourseUnlockState.UNLOCKED -> "Puoi darlo adesso"
                        CourseUnlockState.LOCKED -> "Serve prima ${preNode.missingPrerequisites.joinToString(", ") { CoursePalette.shortName(it) }}"
                    }
                    PathNodeCard(
                        node = preNode,
                        grade = preRec?.grade,
                        subtitle = subtitle,
                        onClick = { onOpenExamPath(preNode.course) },
                    )
                    if (idx < prereqNodes.lastIndex) {
                        Spacer(Modifier.height(8.dp))
                    }
                }
                item {
                    PathConnectorRail(label = if (prereqNodes.size > 1) "servono per" else "serve per")
                }
            }

            // Perno (Hero Card colorata)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(tone.fill)
                        .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
                ) {
                    Text(
                        text = course.name,
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        lineHeight = 30.sp,
                        color = tone.onFill,
                    )
                    Spacer(Modifier.height(8.dp))
                    val meta = listOfNotNull(
                        "${selfNode.cfu} CFU",
                        yearShortIt(course.yearGroup),
                        semesterLabelIt(course.semester).takeIf { it.isNotBlank() },
                    ).joinToString(", ")
                    Text(
                        text = meta,
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        color = tone.onFill.copy(alpha = 0.9f),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = when {
                            selfRec != null -> "Superato con ${CareerCalculator.formatGradeLong(selfRec.grade)}"
                            selfNode.unlockState == CourseUnlockState.UNLOCKED -> "Puoi darlo adesso"
                            else -> "Ti manca ${selfNode.missingPrerequisites.joinToString(", ") { CoursePalette.shortName(it) }}"
                        },
                        fontFamily = ArchivoFonts.body,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = tone.onFill,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HeroTranslucentButton(
                            text = if (selfRec != null) "Modifica voto" else "Registra voto",
                            onFill = tone.onFill,
                            onClick = { showSheet = true },
                            modifier = Modifier.weight(1f),
                        )
                        HeroTranslucentButton(
                            text = "Apri il corso",
                            onFill = tone.onFill,
                            onClick = { onOpenCourse(course) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (unlocksNodes.isNotEmpty()) {
                item {
                    PathConnectorRail(label = "apre")
                }
                items(unlocksNodes, key = { "post_${it.course.name}" }) { postNode ->
                    val postRec = recordsByNorm[CareerCalculator.normalizeName(postNode.course.name)]
                    val otherMissing = postNode.missingPrerequisites.filter { CareerCalculator.normalizeName(it) != normSelf }
                    val subtitle = when {
                        postNode.unlockState == CourseUnlockState.PASSED -> "Superato"
                        postNode.unlockState == CourseUnlockState.UNLOCKED -> "Puoi darlo adesso"
                        selfRec != null -> "Serve prima ${postNode.missingPrerequisites.joinToString(", ") { CoursePalette.shortName(it) }}"
                        otherMissing.isNotEmpty() -> "Serve anche ${otherMissing.joinToString(", ") { CoursePalette.shortName(it) }}"
                        else -> "Si sblocca subito"
                    }
                    PathNodeCard(
                        node = postNode,
                        grade = postRec?.grade,
                        subtitle = subtitle,
                        onClick = { onOpenExamPath(postNode.course) },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (prereqNodes.isEmpty() || unlocksNodes.isEmpty()) {
                item {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = when {
                            prereqNodes.isNotEmpty() -> "Non serve per altri esami."
                            unlocksNodes.isNotEmpty() -> "Non richiede altri esami prima."
                            else -> "Non richiede altri esami e non ne apre altri."
                        },
                        fontFamily = ArchivoFonts.body,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showSheet) {
        RegistraEsameBottomSheet(
            initialCourse = course,
            allowElectivePicker = false,
            courses = courses,
            nodesByNorm = nodesByNorm,
            examRecords = examRecords,
            rules = rules,
            timeline = GraduationTimeline.WITHIN_3_YEARS,
            commissionPts = 4,
            onSave = { courseName, cfu, grade, dateIso, isElective ->
                onSaveExam(courseName, cfu, grade, dateIso, isElective)
                showSheet = false
            },
            onDelete = { courseName ->
                onDeleteExam(courseName)
                showSheet = false
            },
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun PathNodeCard(
    node: CoursePrerequisiteNode,
    grade: Int?,
    subtitle: String,
    onClick: () -> Unit,
) {
    val ext = LocalDesignColors.current
    val tone = CoursePalette.toneFor(node.course.name)
    val shape = RoundedCornerShape(22.dp)
    val bg = when (node.unlockState) {
        CourseUnlockState.PASSED -> tone.fill
        CourseUnlockState.UNLOCKED -> ext.tile
        CourseUnlockState.LOCKED -> Color.Transparent
    }
    val fg = when (node.unlockState) {
        CourseUnlockState.PASSED -> tone.onFill
        CourseUnlockState.UNLOCKED -> MaterialTheme.colorScheme.onBackground
        CourseUnlockState.LOCKED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val subFg = when (node.unlockState) {
        CourseUnlockState.PASSED -> tone.onFill.copy(alpha = 0.88f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 74.dp)
            .clip(shape)
            .background(bg)
            .then(if (node.unlockState == CourseUnlockState.LOCKED) Modifier.border(1.5.dp, ext.line, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = node.course.name,
                fontFamily = ArchivoFonts.body,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = fg,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontFamily = ArchivoFonts.body,
                fontSize = 14.sp,
                color = subFg,
            )
        }
        when {
            grade != null -> {
                Text(
                    text = CareerCalculator.formatGradeShort(grade),
                    fontFamily = ArchivoFonts.condensedNum,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 35.sp,
                    lineHeight = 32.sp,
                    color = tone.onFill,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            node.unlockState == CourseUnlockState.UNLOCKED -> {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            else -> {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PathConnectorRail(label: String) {
    val railColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                val x = 30.dp.toPx()
                drawLine(
                    color = railColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2.dp.toPx(),
                )
                drawContent()
            }
            .padding(start = 48.dp, top = 14.dp, bottom = 14.dp),
    ) {
        Text(
            text = label,
            fontFamily = ArchivoFonts.body,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// =========================================================================
// BOTTOM SHEET REGISTRA / MODIFICA ESAME CON TASTIERINO 7 COLONNE (18..30L)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistraEsameBottomSheet(
    initialCourse: CourseDto,
    allowElectivePicker: Boolean,
    courses: List<CourseDto>,
    nodesByNorm: Map<String, CoursePrerequisiteNode>,
    examRecords: List<ExamRecordEntity>,
    rules: GraduationRulesPayload,
    timeline: GraduationTimeline,
    commissionPts: Int,
    onSave: (courseName: String, cfu: Int, grade: Int, dateIso: String, isElective: Boolean) -> Unit,
    onDelete: (courseName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recordsByNorm = remember(examRecords) {
        examRecords.associateBy { CareerCalculator.normalizeName(it.courseName) }
    }
    var activeCourse by remember(initialCourse) { mutableStateOf(initialCourse) }
    val existingRecord = recordsByNorm[CareerCalculator.normalizeName(activeCourse.name)]
    var selectedGrade by remember(activeCourse.name) {
        mutableIntStateOf(existingRecord?.grade ?: 0)
    }
    val cfu = existingRecord?.cfu ?: CareerCalculator.parseCfu(activeCourse.cfu)
    val tone = CoursePalette.toneFor(activeCourse.name)
    val missingPrereqs = nodesByNorm[CareerCalculator.normalizeName(activeCourse.name)]?.missingPrerequisites.orEmpty()

    val availableElectives = remember(courses, recordsByNorm, activeCourse.name) {
        courses.filter { c ->
            c.yearGroup == "Esami a Scelta" &&
                (c.name == activeCourse.name || CareerCalculator.normalizeName(c.name) !in recordsByNorm)
        }
    }

    val backups = remember(examRecords) {
        examRecords.map { ExamRecordBackup(it.courseName, it.cfu, it.grade, it.dateIso, it.isElective) }
    }
    val beforeSummary = remember(backups, rules, timeline, commissionPts) {
        CareerCalculator.calculate(backups, rules, timeline, commissionPts)
    }
    val totalGradedCfu = remember(courses) { CareerCalculator.totalGradedCfu(courses) }
    val minAvg110 = remember(rules, timeline, commissionPts) {
        CareerCalculator.minAverageFor110(rules, timeline, commissionPts)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 36.dp),
        ) {
            if (allowElectivePicker && activeCourse.yearGroup == "Esami a Scelta" && availableElectives.size > 1) {
                Text(
                    text = "Quale esame a scelta?",
                    fontFamily = ArchivoFonts.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(availableElectives, key = { it.name }) { el ->
                        UninaFilterChip(
                            label = CoursePalette.shortName(el.name),
                            selected = el.name == activeCourse.name,
                            onClick = { activeCourse = el },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            // Header .chi
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CourseCfuBadge(cfu = cfu, tone = tone)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeCourse.name,
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 23.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (missingPrereqs.isNotEmpty() && existingRecord == null) {
                            "Ti manca ${missingPrereqs.joinToString(", ") { CoursePalette.shortName(it) }}"
                        } else {
                            "$cfu CFU, ${yearShortIt(activeCourse.yearGroup)}"
                        },
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (existingRecord != null) {
                    IconButton(
                        onClick = { onDelete(existingRecord.courseName) },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Elimina il voto",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Tastierino voti 7 colonne (18..30L)
            GradeKeypadGrid(
                selectedGrade = selectedGrade,
                selectedTone = tone,
                subLabelForGrade = null,
                onSelectGrade = { selectedGrade = it },
            )

            Spacer(Modifier.height(16.dp))

            // Esito live del voto selezionato
            val impactText = buildAnnotatedString {
                val others = backups.filterNot {
                    CareerCalculator.normalizeName(it.courseName) == CareerCalculator.normalizeName(activeCourse.name)
                }
                when {
                    selectedGrade < 18 -> append("Tocca il voto che hai preso.")
                    existingRecord != null && existingRecord.grade == selectedGrade ->
                        append("È il voto che hai già registrato.")
                    else -> {
                        val updatedList = others + ExamRecordBackup(
                            courseName = activeCourse.name,
                            cfu = cfu,
                            grade = selectedGrade,
                            isElective = activeCourse.yearGroup == "Esami a Scelta",
                        )
                        val afterSummary = CareerCalculator.calculate(updatedList, rules, timeline, commissionPts)
                        if (updatedList.size < CareerCalculator.MIN_EXAMS_FOR_PROJECTION) {
                            if (beforeSummary.totalPassedCfu > 0 && !(existingRecord != null && backups.size == 1)) {
                                append("La media passa da ${fmt2(beforeSummary.weightedAverage30)} a ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(fmt2(afterSummary.weightedAverage30)) }
                                append(". ")
                            } else {
                                append("È il tuo primo voto. ")
                            }
                            val req = CareerCalculator.requiredAverageForRemaining(updatedList, minAvg110, totalGradedCfu)
                            append("Per il 110 poi servirà ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(if (req == null || req > 30.0) "oltre 30" else fmt1(req))
                            }
                            append(" di media.")
                        } else {
                            append("La media passa da ${fmt2(beforeSummary.weightedAverage30)} a ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(fmt2(afterSummary.weightedAverage30)) }
                            append(", la laurea ")
                            if (afterSummary.projectedFinalScore == beforeSummary.projectedFinalScore) {
                                append("resta ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(beforeSummary.projectedFinalScore.toString()) }
                            } else {
                                append("da ${beforeSummary.projectedFinalScore} a ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(afterSummary.projectedFinalScore.toString()) }
                            }
                            append(".")
                        }
                    }
                }
            }
            Text(
                text = impactText,
                fontFamily = ArchivoFonts.body,
                fontSize = 15.5.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UninaPillButton(
                    text = "Annulla",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                UninaPillButton(
                    text = "Salva",
                    primary = true,
                    enabled = selectedGrade in 18..31,
                    onClick = {
                        onSave(
                            activeCourse.name,
                            cfu,
                            selectedGrade,
                            existingRecord?.dateIso?.ifBlank { LocalDate.now().toString() } ?: LocalDate.now().toString(),
                            activeCourse.yearGroup == "Esami a Scelta",
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            }
        }
    }
}

@Composable
private fun GradeKeypadGrid(
    selectedGrade: Int,
    selectedTone: CourseTone,
    subLabelForGrade: ((Int) -> String)?,
    onSelectGrade: (Int) -> Unit,
) {
    val ext = LocalDesignColors.current
    val rows = remember { listOf((18..24).toList(), (25..31).toList()) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowGrades ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowGrades.forEach { g ->
                    val isSelected = g == selectedGrade
                    val bg = if (isSelected) selectedTone.fill else ext.tile
                    val fg = if (isSelected) selectedTone.onFill else MaterialTheme.colorScheme.onBackground
                    val subFg = if (isSelected) selectedTone.onFill.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .clickable { onSelectGrade(g) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = CareerCalculator.formatGradeShort(g),
                            fontFamily = ArchivoFonts.condensedNum,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (g > 30) 22.sp else 24.sp,
                            lineHeight = 24.sp,
                            color = fg,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                        )
                        if (subLabelForGrade != null) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = subLabelForGrade(g),
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                lineHeight = 12.sp,
                                color = subFg,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
