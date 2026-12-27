package it.unina.informatica.app

import it.unina.informatica.app.ui.screens.FirstRunSpec
import it.unina.informatica.app.ui.screens.FirstRunStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstRunFlowTest {

    @Test
    fun definesFiveWellFormedShowcaseSlidesWithFlashcardsInSviluppoNotice() {
        val slides = FirstRunSpec.slides
        assertEquals(5, slides.size)
        assertEquals(5, slides.map { it.id }.distinct().size)

        slides.forEach { slide ->
            assertTrue("Slide ${slide.id} eyebrow must not be blank", slide.eyebrow.isNotBlank())
            assertTrue("Slide ${slide.id} title must not be blank", slide.title.isNotBlank())
            assertTrue("Slide ${slide.id} subtitle must not be blank", slide.subtitle.isNotBlank())
            assertTrue("Slide ${slide.id} must have highlights", slide.highlights.isNotEmpty())
        }

        val flashcardsBadge = slides.mapNotNull { it.betaBadge }.firstOrNull()
        assertTrue(
            "Showcase must explicitly mark Flashcards as 'In sviluppo'",
            flashcardsBadge != null &&
                flashcardsBadge.contains("Flashcard", ignoreCase = true) &&
                flashcardsBadge.contains("In sviluppo", ignoreCase = true),
        )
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
