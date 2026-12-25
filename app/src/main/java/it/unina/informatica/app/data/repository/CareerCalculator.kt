package it.unina.informatica.app.data.repository

import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.model.GraduationRulesPayload
import it.unina.informatica.app.data.model.GraduationTimeline
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CareerSummary(
    val passedExamsCount: Int,
    val totalPassedCfu: Int,
    val electivePassedCfu: Int,
    val arithmeticAverage30: Double,
    val weightedAverage30: Double,
    val base110: Double,
    val speedBonus: Int,
    val averageBonus: Double,
    val commissionPoints: Int,
    val projectedRawScore: Double,
    val projectedFinalScore: Int,
    val lodeEligible: Boolean,
    val laudeCount: Int,
)

enum class CourseUnlockState {
    PASSED,
    UNLOCKED,
    LOCKED,
}

data class CoursePrerequisiteNode(
    val course: CourseDto,
    val cfu: Int,
    val prerequisites: List<String>,
    val missingPrerequisites: List<String>,
    val unlockState: CourseUnlockState,
)

/**
 * Motore puro di calcolo carriera e propedeuticità conforme alla
 * Guida dello Studente Informatica Federico II A.A. 2026/2027 (Sezione 11).
 */
object CareerCalculator {

    const val MIN_EXAMS_FOR_PROJECTION: Int = 3
    const val DEFAULT_GRADED_CFU: Int = 168

    fun formatGradeShort(grade: Int): String = if (grade > 30) "30L" else grade.toString()

    fun formatGradeLong(grade: Int): String = if (grade > 30) "30 e lode" else grade.toString()

    fun totalGradedCfu(courses: List<CourseDto>): Int {
        val mandatory = courses
            .filter { it.yearGroup != "Esami a Scelta" }
            .sumOf { parseCfu(it.cfu) }
        return if (mandatory > 0) mandatory + 12 else DEFAULT_GRADED_CFU
    }

    /**
     * Calcola proiezione laurea partendo da una media ponderata continua su 30 (usato per obiettivo < 3 esami).
     */
    fun calculateFromContinuousAverage(
        weightedAvg30: Double,
        rules: GraduationRulesPayload = GraduationRulesPayload(),
        timeline: GraduationTimeline = GraduationTimeline.WITHIN_3_YEARS,
        commissionPoints: Int = 4,
    ): CareerSummary {
        val avg = weightedAvg30.coerceIn(18.0, 30.0)
        val base110 = (avg * 110.0) / 30.0
        val speedBonus = speedBonusFor(timeline, rules)
        val avgBonus = if (base110 >= rules.averageBonus.minBase110) {
            val rawBonus = (base110 * rules.averageBonus.slopeNumerator / rules.averageBonus.slopeDenominator) -
                rules.averageBonus.offset
            rawBonus.coerceIn(0.0, rules.averageBonus.maxPoints)
        } else {
            0.0
        }
        val clampedCommission = commissionPoints.coerceIn(rules.commissionMinPoints, rules.commissionMaxPoints)
        val rawTotal = base110 + clampedCommission + speedBonus + avgBonus
        val finalScore = min(110, rawTotal.roundToInt())
        val lodeEligible = avg >= rules.lode.minWeightedAverage30 &&
            rawTotal.roundToInt() >= rules.lode.minFinalScore
        return CareerSummary(
            passedExamsCount = 0,
            totalPassedCfu = 0,
            electivePassedCfu = 0,
            arithmeticAverage30 = avg,
            weightedAverage30 = avg,
            base110 = base110,
            speedBonus = speedBonus,
            averageBonus = avgBonus,
            commissionPoints = clampedCommission,
            projectedRawScore = rawTotal,
            projectedFinalScore = finalScore,
            lodeEligible = lodeEligible,
            laudeCount = 0,
        )
    }

    /**
     * Media minima su 30 necessaria per raggiungere almeno 110 con i parametri scelti.
     */
    fun minAverageFor110(
        rules: GraduationRulesPayload = GraduationRulesPayload(),
        timeline: GraduationTimeline = GraduationTimeline.WITHIN_3_YEARS,
        commissionPoints: Int = 4,
    ): Double {
        var m = 18.0
        while (m <= 30.001) {
            val res = calculateFromContinuousAverage(m, rules, timeline, commissionPoints)
            if (res.projectedFinalScore >= 110) return m
            m += 0.01
        }
        return 30.1
    }

    /**
     * Media ponderata necessaria negli esami rimanenti (su `totalGradedCfu`) per chiudere con `targetAvg`,
     * arrotondata per eccesso al decimo (identico al prototipo di Michela).
     */
    fun requiredAverageForRemaining(
        exams: List<ExamRecordBackup>,
        targetAvg: Double,
        totalGradedCfu: Int = DEFAULT_GRADED_CFU,
    ): Double? {
        val passedCfu = exams.sumOf { it.cfu.coerceAtLeast(0) }
        val remaining = totalGradedCfu - passedCfu
        if (remaining <= 0) return null
        val currentWeighted = exams.sumOf { it.cfu.coerceAtLeast(0).toDouble() * it.grade.coerceIn(18, 30) }
        val needed = (targetAvg * totalGradedCfu - currentWeighted) / remaining.toDouble()
        val roundedUp = ceil(needed * 10.0 - 1e-6) / 10.0
        return max(18.0, roundedUp)
    }

    fun parseCfu(raw: String): Int {
        val m = Regex("""(\d+)""").find(raw)
        return m?.groupValues?.get(1)?.toIntOrNull() ?: 6
    }

    fun calculate(
        exams: List<ExamRecordBackup>,
        rules: GraduationRulesPayload = GraduationRulesPayload(),
        timeline: GraduationTimeline = GraduationTimeline.WITHIN_3_YEARS,
        commissionPoints: Int = 4,
    ): CareerSummary {
        if (exams.isEmpty()) {
            return CareerSummary(
                passedExamsCount = 0,
                totalPassedCfu = 0,
                electivePassedCfu = 0,
                arithmeticAverage30 = 0.0,
                weightedAverage30 = 0.0,
                base110 = 0.0,
                speedBonus = speedBonusFor(timeline, rules),
                averageBonus = 0.0,
                commissionPoints = commissionPoints.coerceIn(rules.commissionMinPoints, rules.commissionMaxPoints),
                projectedRawScore = 0.0,
                projectedFinalScore = 0,
                lodeEligible = false,
                laudeCount = 0,
            )
        }

        val totalCfu = exams.sumOf { it.cfu.coerceAtLeast(0) }
        val electiveCfu = exams.filter { it.isElective }.sumOf { it.cfu.coerceAtLeast(0) }
        val laudeCount = exams.count { it.grade >= 31 }
        // In UNINA la lode non altera il 30 nella media ponderata di base
        val normalizedGrades = exams.map { it.grade.coerceIn(18, 30) }
        val arithmeticAvg = normalizedGrades.average()
        val weightedSum = exams.zip(normalizedGrades).sumOf { (exam, grade) -> grade.toDouble() * exam.cfu }
        val weightedAvg = if (totalCfu > 0) weightedSum / totalCfu else arithmeticAvg

        val base110 = (weightedAvg * 110.0) / 30.0
        val speedBonus = speedBonusFor(timeline, rules)
        val avgBonus = if (base110 >= rules.averageBonus.minBase110) {
            val rawBonus = (base110 * rules.averageBonus.slopeNumerator / rules.averageBonus.slopeDenominator) -
                rules.averageBonus.offset
            rawBonus.coerceIn(0.0, rules.averageBonus.maxPoints)
        } else {
            0.0
        }
        val clampedCommission = commissionPoints.coerceIn(rules.commissionMinPoints, rules.commissionMaxPoints)
        val rawTotal = base110 + clampedCommission + speedBonus + avgBonus
        val finalScore = min(110, rawTotal.roundToInt())
        val lodeEligible = weightedAvg >= rules.lode.minWeightedAverage30 &&
            rawTotal.roundToInt() >= rules.lode.minFinalScore

        return CareerSummary(
            passedExamsCount = exams.size,
            totalPassedCfu = totalCfu,
            electivePassedCfu = electiveCfu,
            arithmeticAverage30 = arithmeticAvg,
            weightedAverage30 = weightedAvg,
            base110 = base110,
            speedBonus = speedBonus,
            averageBonus = avgBonus,
            commissionPoints = clampedCommission,
            projectedRawScore = rawTotal,
            projectedFinalScore = finalScore,
            lodeEligible = lodeEligible,
            laudeCount = laudeCount,
        )
    }

    fun simulateWhatIf(
        currentExams: List<ExamRecordBackup>,
        hypotheticalExam: ExamRecordBackup,
        rules: GraduationRulesPayload = GraduationRulesPayload(),
        timeline: GraduationTimeline = GraduationTimeline.WITHIN_3_YEARS,
        commissionPoints: Int = 4,
    ): Pair<CareerSummary, CareerSummary> {
        val before = calculate(currentExams, rules, timeline, commissionPoints)
        val updated = currentExams.filterNot {
            it.courseName.equals(hypotheticalExam.courseName, ignoreCase = true)
        } + hypotheticalExam
        val after = calculate(updated, rules, timeline, commissionPoints)
        return before to after
    }

    fun buildPrerequisiteGraph(
        courses: List<CourseDto>,
        passedCourseNames: Set<String>,
    ): List<CoursePrerequisiteNode> {
        val normalizedPassed = passedCourseNames.map { normalizeName(it) }.toSet()
        val knownCoursesByNorm = courses.associateBy { normalizeName(it.name) }
        val yearOrder = mapOf(
            "Primo Anno" to 1,
            "Secondo Anno" to 2,
            "Terzo Anno" to 3,
            "Esami a Scelta" to 4,
        )

        return courses
            .sortedWith(compareBy<CourseDto> { yearOrder[it.yearGroup] ?: 9 }.thenBy { it.semester }.thenBy { it.name })
            .map { course ->
                val parsedPrereqs = resolvePrerequisites(course.propedeuticita, knownCoursesByNorm, course.name)
                val missing = parsedPrereqs.filter { normalizeName(it) !in normalizedPassed }
                val state = when {
                    normalizeName(course.name) in normalizedPassed -> CourseUnlockState.PASSED
                    missing.isEmpty() -> CourseUnlockState.UNLOCKED
                    else -> CourseUnlockState.LOCKED
                }
                CoursePrerequisiteNode(
                    course = course,
                    cfu = parseCfu(course.cfu),
                    prerequisites = parsedPrereqs,
                    missingPrerequisites = missing,
                    unlockState = state,
                )
            }
    }

    private fun resolvePrerequisites(
        rawProp: String,
        knownByNorm: Map<String, CourseDto>,
        selfName: String,
    ): List<String> {
        val cleaned = rawProp.trim()
        if (cleaned.isBlank()) return emptyList()
        val low = cleaned.lowercase()
        if (low.startsWith("nessun") || low == "-" || low == "n/a") return emptyList()

        val found = linkedSetOf<String>()
        val normSelf = normalizeName(selfName)
        val parts = cleaned
            .split(',', ';', '/')
            .map { normalizeName(it.replace(Regex("""\([^)]*\)"""), " ")) }
            .filter { it.length >= 4 }

        for (part in parts) {
            if (part == normSelf) continue
            val resolved = knownByNorm[part] ?: when (part) {
                "analisi 1", "analisi matematica i" -> knownByNorm["analisi matematica 1"]
                "programmazione 1", "programmazione i" -> knownByNorm["programmazione 1"]
                "fisica", "fisica 1", "fisica generale 1", "fisica generale i", "fisica i" ->
                    knownByNorm["fisica generale 1"] ?: knownByNorm["fisica 1"]
                else -> null
            }
            if (resolved != null && normalizeName(resolved.name) != normSelf) {
                found += resolved.name
            }
        }
        return found.toList()
    }

    private fun speedBonusFor(timeline: GraduationTimeline, rules: GraduationRulesPayload): Int =
        when (timeline) {
            GraduationTimeline.WITHIN_3_YEARS -> rules.speedBonus.within3Years
            GraduationTimeline.WITHIN_4_YEARS -> rules.speedBonus.within4Years
            GraduationTimeline.BEYOND_4_YEARS -> rules.speedBonus.beyond4Years
        }

    /**
     * Genera un prospetto testuale ordinato del libretto pronto per la condivisione/copia.
     * Restituisce stringa vuota se non ci sono esami registrati.
     */
    fun buildCareerSummaryText(
        exams: List<ExamRecordBackup>,
        summary: CareerSummary,
        rules: GraduationRulesPayload = GraduationRulesPayload(),
        timeline: GraduationTimeline = GraduationTimeline.WITHIN_3_YEARS,
    ): String {
        if (exams.isEmpty()) return ""
        val fmt2: (Double) -> String = { String.format(Locale.ITALIAN, "%.2f", it) }
        val timelineLabel = when (timeline) {
            GraduationTimeline.WITHIN_3_YEARS -> "in 3 anni"
            GraduationTimeline.WITHIN_4_YEARS -> "in 4 anni"
            GraduationTimeline.BEYOND_4_YEARS -> "oltre 4 anni"
        }
        return buildString {
            appendLine("Libretto UNINA Informatica")
            appendLine("Esami superati: ${summary.passedExamsCount}")
            appendLine("CFU: ${summary.totalPassedCfu} / ${rules.totalCfuRequired}")
            appendLine("Media ponderata: ${fmt2(summary.weightedAverage30)} / 30 (aritmetica: ${fmt2(summary.arithmeticAverage30)})")
            if (summary.laudeCount > 0) {
                appendLine("Lodi: ${summary.laudeCount}")
            }
            if (exams.size >= MIN_EXAMS_FOR_PROJECTION) {
                val lodeSuffix = if (summary.lodeEligible) " e lode" else ""
                appendLine("Stima voto di laurea ($timelineLabel, comm. +${summary.commissionPoints}): ${summary.projectedFinalScore}/110$lodeSuffix")
            }
            appendLine()
            appendLine("Elenco esami:")
            exams.sortedBy { it.courseName.lowercase(Locale.ITALIAN) }.forEach { ex ->
                val datePart = ex.dateIso.trim().takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()
                appendLine("- ${ex.courseName} (${ex.cfu} CFU): ${formatGradeShort(ex.grade)}$datePart")
            }
        }.trimEnd()
    }

    internal fun normalizeName(s: String): String = s.lowercase()
        .replace("à", "a").replace("è", "e").replace("é", "e")
        .replace("ì", "i").replace("ò", "o").replace("ù", "u")
        .replace(Regex("""[^a-z0-9]+"""), " ")
        .trim()
}
