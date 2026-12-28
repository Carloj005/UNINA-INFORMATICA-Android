package it.unina.informatica.app

import it.unina.informatica.app.ui.screens.FirstRunSpec
import it.unina.informatica.app.ui.screens.FirstRunStep
import it.unina.informatica.app.ui.screens.showcase.ShowcaseTimelineSpec
import it.unina.informatica.app.ui.screens.showcase.segmentProgress
import it.unina.informatica.app.ui.screens.showcase.tapPulse
import it.unina.informatica.app.ui.screens.showcase.typedPrefix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstRunFlowTest {

    @Test
    fun interactiveShowcaseCoversEverySingleInventoryFeatureIdWithoutGaps() {
        val chapters = ShowcaseTimelineSpec.chapters
        assertEquals(8, chapters.size)
        assertEquals(8, chapters.map { it.id }.distinct().size)

        // Verifica copertura 100% di tutti i 44 ID dell'inventario (F01..F44)
        assertEquals(44, ShowcaseTimelineSpec.allInventoryIds.size)
        assertTrue(
            "Every inventory ID F01..F44 must appear in at least one scene, missing: ${ShowcaseTimelineSpec.missingFeatureIds()}",
            ShowcaseTimelineSpec.missingFeatureIds().isEmpty(),
        )
        assertEquals(
            ShowcaseTimelineSpec.allInventoryIds.toSet(),
            ShowcaseTimelineSpec.coveredFeatureIds(),
        )

        // Verifica che ogni capitolo abbia durate valide, beat contigui 0..1 e didascalie non vuote
        chapters.forEachIndexed { idx, ch ->
            assertEquals(idx + 1, ch.number)
            assertTrue("Chapter ${ch.id} duration must be >= 5s", ch.durationMs >= 5_000L)
            assertTrue("Chapter ${ch.id} shortLabel must not be blank", ch.shortLabel.isNotBlank())
            assertTrue("Chapter ${ch.id} title must not be blank", ch.title.isNotBlank())
            assertTrue("Chapter ${ch.id} must have at least 2 beats", ch.beats.size >= 2)
            assertEquals(0f, ch.beats.first().startFraction, 0.001f)
            assertEquals(1f, ch.beats.last().endFraction, 0.001f)
            ch.beats.forEach { beat ->
                assertTrue("Beat ${beat.id} caption must not be blank", beat.caption.isNotBlank())
                assertTrue("Beat ${beat.id} must cover at least one feature ID", beat.featureIds.isNotEmpty())
                assertTrue("Beat ${beat.id} start < end", beat.startFraction < beat.endFraction)
            }
        }

        // Verifica esplicita menzione Flashcard in sviluppo (F32)
        val flashcardsBeat = chapters.flatMap { it.beats }.firstOrNull { "F32" in it.featureIds }
        assertTrue(
            "Flashcards beat (F32) must explicitly note 'in via di sviluppo' / 'in sviluppo'",
            flashcardsBeat != null &&
                flashcardsBeat.caption.contains("sviluppo", ignoreCase = true),
        )
    }

    @Test
    fun timelineNavigationAndAnimationHelpersRespectBoundsAndReducedMotion() {
        val ch1 = ShowcaseTimelineSpec.chapters.first()
        assertEquals(0, ShowcaseTimelineSpec.activeBeatIndex(ch1, 0.0f))
        assertEquals(0, ShowcaseTimelineSpec.activeBeatIndex(ch1, 0.40f))
        assertEquals(1, ShowcaseTimelineSpec.activeBeatIndex(ch1, 0.50f))
        assertEquals(1, ShowcaseTimelineSpec.activeBeatIndex(ch1, 1.0f))

        assertNull(ShowcaseTimelineSpec.prevChapterIndex(0))
        assertEquals(0, ShowcaseTimelineSpec.prevChapterIndex(1))
        assertEquals(1, ShowcaseTimelineSpec.nextChapterIndex(0))
        assertNull(ShowcaseTimelineSpec.nextChapterIndex(ShowcaseTimelineSpec.chapters.lastIndex))

        // Typewriter & smoothstep helpers
        assertEquals("", typedPrefix("Bayes", 0.02f, 0.05f, 0.25f, reducedMotion = false))
        assertEquals("Bayes", typedPrefix("Bayes", 0.30f, 0.05f, 0.25f, reducedMotion = false))
        assertEquals("Bayes", typedPrefix("Bayes", 0.06f, 0.05f, 0.25f, reducedMotion = true))

        assertEquals(0f, segmentProgress(0.0f, 0.2f, 0.5f, reducedMotion = false), 0.001f)
        assertEquals(1f, segmentProgress(0.6f, 0.2f, 0.5f, reducedMotion = false), 0.001f)
        assertEquals(1f, segmentProgress(0.21f, 0.2f, 0.5f, reducedMotion = true), 0.001f)

        assertEquals(0f, tapPulse(0.25f, 0.2f, 0.3f, reducedMotion = true), 0.001f)
        assertTrue(tapPulse(0.25f, 0.2f, 0.3f, reducedMotion = false) > 0.9f)
    }

    @Test
    fun resolvesInitialAndPreviousFirstRunStepsCleanly() {
        assertEquals(FirstRunStep.INTRO, FirstRunSpec.initialStep(introSeen = false))
        assertEquals(FirstRunStep.ACCOUNT, FirstRunSpec.initialStep(introSeen = true))

        assertNull(FirstRunSpec.previousStep(FirstRunStep.INTRO))
        assertEquals(FirstRunStep.INTRO, FirstRunSpec.previousStep(FirstRunStep.ACCOUNT))
        assertEquals(FirstRunStep.ACCOUNT, FirstRunSpec.previousStep(FirstRunStep.ACADEMIC))
    }
}
