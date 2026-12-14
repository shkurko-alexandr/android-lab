package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Когда доступен «Сбросить прогресс»: есть прочитанное или оценки — именно в этой теме, разделе или теории. */
class RatedFeedbackTest {

    private val a1 = testTheory.topics[0]
    private val a2 = testTheory.topics[1]

    private fun rated(vararg keys: String) = RatedFeedback(keys.toSet(), forget = {})

    @Test
    fun nothingToResetWithoutReadCardsAndRatings() {
        assertFalse(rated().canReset(read = 0, a1.feedbackKeys))
    }

    @Test
    fun readCardsCanBeReset() {
        assertTrue(rated().canReset(read = 1, a1.feedbackKeys))
    }

    @Test
    fun ratingAloneCanBeResetOnlyWhereItBelongs() {
        val rated = rated(a1.introCardId)
        assertTrue(rated.canReset(read = 0, a1.feedbackKeys))
        assertTrue(rated.canReset(read = 0, testTheory.parts[0].feedbackKeys))
        assertTrue(rated.canReset(read = 0, testTheory.feedbackKeys))
        assertFalse(rated.canReset(read = 0, a2.feedbackKeys))
    }
}
