package it.unina.informatica.app

import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.ExamRecordBackup
import it.unina.informatica.app.data.model.GraduationRulesPayload
import it.unina.informatica.app.data.model.GraduationTimeline
import it.unina.informatica.app.data.repository.CareerCalculator
import it.unina.informatica.app.data.repository.CourseUnlockState
import it.unina.informatica.app.ui.theme.CoursePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerCalculatorTest {

    @Test
    fun calculatesFedericoIISection11FormulaAccurately() {
        val rules = GraduationRulesPayload()
        val exams = listOf(
            ExamRecordBackup("Programmazione 1", cfu = 12, grade = 30),
            ExamRecordBackup("Analisi Matematica 1", cfu = 9, grade = 27),
            ExamRecordBackup("Architettura degli Elaboratori", cfu = 9, grade = 29),
        )
        // Weighted avg = (12*30 + 9*27 + 9*29) / 30 = 864 / 30 = 28.8
        // Base 110 = 28.8 * 110 / 30 = 105.6
        // Average bonus = 105.6 * 3 / 22 - 11 = 14.4 - 11 = 3.4
        // Speed bonus (3 years) = 5, Commission = 4 -> raw = 118.0 -> capped at 110, lode eligible (28.8 >= 28)
        val res = CareerCalculator.calculate(exams, rules, GraduationTimeline.WITHIN_3_YEARS, commissionPoints = 4)
        assertEquals(30, res.totalPassedCfu)
        assertEquals(28.8, res.weightedAverage30, 0.01)
        assertEquals(105.6, res.base110, 0.01)
        assertEquals(3.4, res.averageBonus, 0.01)
        assertEquals(5, res.speedBonus)
        assertEquals(110, res.projectedFinalScore)
        assertTrue(res.lodeEligible)
    }

    @Test
    fun averageBonusIsZeroBelowBase81AndNoLodeBelow28() {
        val exams = listOf(ExamRecordBackup("Algebra", cfu = 6, grade = 21))
        // Base 110 = 21 * 110 / 30 = 77.0 (< 81 -> avg bonus 0)
        val res = CareerCalculator.calculate(exams, GraduationRulesPayload(), GraduationTimeline.BEYOND_4_YEARS, commissionPoints = 3)
        assertEquals(77.0, res.base110, 0.01)
        assertEquals(0.0, res.averageBonus, 0.001)
        assertEquals(0, res.speedBonus)
        assertEquals(80, res.projectedFinalScore)
        assertFalse(res.lodeEligible)
    }

    @Test
    fun whatIfSimulationShowsDelta() {
        val current = listOf(ExamRecordBackup("Programmazione 1", cfu = 12, grade = 24))
        val (before, after) = CareerCalculator.simulateWhatIf(
            current,
            ExamRecordBackup("Reti", cfu = 9, grade = 30),
        )
        assertTrue(after.weightedAverage30 > before.weightedAverage30)
        assertEquals(21, after.totalPassedCfu)
    }

    @Test
    fun prerequisiteGraphResolvesPassedUnlockedAndLockedCourses() {
        val courses = listOf(
            CourseDto(name = "Programmazione 1", cfu = "12", propedeuticita = "Nessuna"),
            CourseDto(name = "Analisi e Progettazione di Strutture Dati", cfu = "9", propedeuticita = "Programmazione 1"),
            CourseDto(name = "Analisi e Progettazione di Algoritmi", cfu = "9", propedeuticita = "Analisi e Progettazione di Strutture Dati"),
        )
        val graph = CareerCalculator.buildPrerequisiteGraph(courses, passedCourseNames = setOf("Programmazione 1"))
        val byName = graph.associateBy { it.course.name }

        assertEquals(CourseUnlockState.PASSED, byName.getValue("Programmazione 1").unlockState)
        assertEquals(CourseUnlockState.UNLOCKED, byName.getValue("Analisi e Progettazione di Strutture Dati").unlockState)
        assertEquals(CourseUnlockState.LOCKED, byName.getValue("Analisi e Progettazione di Algoritmi").unlockState)
        assertEquals(
            listOf("Analisi e Progettazione di Strutture Dati"),
            byName.getValue("Analisi e Progettazione di Algoritmi").missingPrerequisites,
        )
    }

    @Test
    fun prerequisiteGraphOrdersCoursesByAcademicYearAndSemester() {
        val courses = listOf(
            CourseDto(name = "Reti e Programmazione Distribuita", yearGroup = "Terzo Anno", semester = "Primo Semestre"),
            CourseDto(name = "Programmazione 1", yearGroup = "Primo Anno", semester = "Primo Semestre"),
            CourseDto(name = "Basi di Dati", yearGroup = "Secondo Anno", semester = "Primo Semestre"),
            CourseDto(name = "Programmazione Object Oriented", yearGroup = "Primo Anno", semester = "Secondo Semestre"),
        )
        val orderedNames = CareerCalculator.buildPrerequisiteGraph(courses, emptySet()).map { it.course.name }
        assertEquals(
            listOf(
                "Programmazione 1",
                "Programmazione Object Oriented",
                "Basi di Dati",
                "Reti e Programmazione Distribuita",
            ),
            orderedNames,
        )
    }

    @Test
    fun calculatesMinAverageFor110AndRequiredRemainingAverage() {
        val rules = GraduationRulesPayload()
        val minAvg = CareerCalculator.minAverageFor110(rules, GraduationTimeline.WITHIN_3_YEARS, commissionPoints = 4)
        // With 3-year speed bonus (+5) and commission (+4), ~26.4 avg reaches >= 109.5 -> 110
        assertTrue("Expected minAvg around 26.2..26.8, got $minAvg", minAvg in 26.0..27.0)
        val atMin = CareerCalculator.calculateFromContinuousAverage(minAvg, rules, GraduationTimeline.WITHIN_3_YEARS, 4)
        assertEquals(110, atMin.projectedFinalScore)

        // If 18 CFU passed with low 20, remaining 150 CFU need higher avg than minAvg
        val lowStart = listOf(
            ExamRecordBackup("Analisi Matematica 1", cfu = 9, grade = 20),
            ExamRecordBackup("Architettura degli Elaboratori", cfu = 9, grade = 20),
        )
        val needed = CareerCalculator.requiredAverageForRemaining(lowStart, minAvg, totalGradedCfu = 168)
        assertNotNull(needed)
        assertTrue("Expected required average > minAvg, got $needed", needed!! > minAvg)

        // When all graded CFU are already completed, requiredAverageForRemaining returns null
        val full = listOf(ExamRecordBackup("Tutti", cfu = 168, grade = 28))
        assertNull(CareerCalculator.requiredAverageForRemaining(full, minAvg, totalGradedCfu = 168))
    }

    @Test
    fun coursePaletteNormalizesParentheticalSuffixesAndAliases() {
        assertEquals(
            CoursePalette.toneFor("Metodi Statistici per l'Informazione"),
            CoursePalette.toneFor("Metodi Statistici per l'Informazione (AA 25-26)"),
        )
        assertEquals(
            CoursePalette.toneFor("Programmazione Object Oriented"),
            CoursePalette.toneFor("Object Orientation"),
        )
        assertEquals(
            CoursePalette.toneFor("Analisi e Progettazione di Algoritmi"),
            CoursePalette.toneFor("Algoritmi I"),
        )
    }

    @Test
    fun prerequisiteResolutionAvoidsSubstringFalsePositivesAndSupportsExactAliases() {
        val courses = listOf(
            CourseDto(name = "Programmazione 1", yearGroup = "Primo Anno", propedeuticita = "Nessuna"),
            CourseDto(name = "Algebra", yearGroup = "Primo Anno", propedeuticita = "Nessuna"),
            CourseDto(name = "Analisi Matematica 1", yearGroup = "Primo Anno", propedeuticita = "Nessuna"),
            CourseDto(name = "Fisica Generale 1", yearGroup = "Primo Anno", propedeuticita = "Nessuna"),
            CourseDto(name = "Programmazione Object Oriented", yearGroup = "Primo Anno", propedeuticita = "Nessuna"),
            CourseDto(
                name = "Linguaggi di Programmazione 1",
                yearGroup = "Secondo Anno",
                propedeuticita = "Programmazione 1, Programmazione Object Oriented",
            ),
            CourseDto(
                name = "Tecniche di Programmazione Avanzata",
                yearGroup = "Esami a Scelta",
                propedeuticita = "Linguaggi di Programmazione 1, Programmazione Object Oriented, Algebra",
            ),
            CourseDto(
                name = "Corso Alias Test",
                yearGroup = "Esami a Scelta",
                propedeuticita = "Analisi 1; Programmazione I / Fisica",
            ),
        )

        val graph = CareerCalculator.buildPrerequisiteGraph(courses, passedCourseNames = emptySet())
        val byName = graph.associateBy { it.course.name }

        // TPA NON deve includere Programmazione 1 (falso positivo substring dentro "Linguaggi di Programmazione 1")
        assertEquals(
            listOf(
                "Linguaggi di Programmazione 1",
                "Programmazione Object Oriented",
                "Algebra",
            ),
            byName.getValue("Tecniche di Programmazione Avanzata").prerequisites,
        )

        // Alias esatti sui singoli token preservando l'ordine
        assertEquals(
            listOf("Analisi Matematica 1", "Programmazione 1", "Fisica Generale 1"),
            byName.getValue("Corso Alias Test").prerequisites,
        )
    }

    @Test
    fun buildsCareerSummaryTextForFewAndProjectedExamsWithLaude() {
        val rules = GraduationRulesPayload()
        assertEquals("", CareerCalculator.buildCareerSummaryText(emptyList(), CareerCalculator.calculate(emptyList(), rules), rules))

        // < 3 esami: nessuna stima voto di laurea
        val twoExams = listOf(
            ExamRecordBackup("Programmazione 1", cfu = 12, grade = 28, dateIso = "2026-02-10"),
            ExamRecordBackup("Algebra", cfu = 6, grade = 27),
        )
        val sumTwo = CareerCalculator.calculate(twoExams, rules)
        val txtTwo = CareerCalculator.buildCareerSummaryText(twoExams, sumTwo, rules)
        assertTrue(txtTwo.contains("Esami superati: 2"))
        assertTrue(txtTwo.contains("CFU: 18 / 180"))
        assertFalse(txtTwo.contains("Stima voto di laurea"))
        assertTrue(txtTwo.contains("- Algebra (6 CFU): 27"))
        assertTrue(txtTwo.contains("- Programmazione 1 (12 CFU): 28 [2026-02-10]"))

        // >= 3 esami con lode: include Lodi e proiezione 110/110 e lode
        val threeExams = listOf(
            ExamRecordBackup("Programmazione 1", cfu = 12, grade = 31),
            ExamRecordBackup("Analisi Matematica 1", cfu = 9, grade = 30),
            ExamRecordBackup("Architettura degli Elaboratori", cfu = 9, grade = 29),
        )
        val sumThree = CareerCalculator.calculate(threeExams, rules, GraduationTimeline.WITHIN_3_YEARS, commissionPoints = 4)
        val txtThree = CareerCalculator.buildCareerSummaryText(threeExams, sumThree, rules, GraduationTimeline.WITHIN_3_YEARS)
        assertTrue(txtThree.contains("Esami superati: 3"))
        assertTrue(txtThree.contains("Lodi: 1"))
        assertTrue(txtThree.contains("Stima voto di laurea (in 3 anni, comm. +4): 110/110 e lode"))
        assertTrue(txtThree.contains("- Programmazione 1 (12 CFU): 30L"))
    }
}
