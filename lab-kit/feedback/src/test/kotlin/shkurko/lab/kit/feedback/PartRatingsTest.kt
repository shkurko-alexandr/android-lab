package shkurko.lab.kit.feedback

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Что из шкал шторки попадает в отзыв. */
class PartRatingsTest {

    @Test
    fun stepOfScaleIsRatingOfItsPart() {
        val ratings = PartRatings().withStep(RatedPart.Code, 3).withStep(RatedPart.Trace, 5)

        assertEquals(PartRatings(mapOf(RatedPart.Code to 3, RatedPart.Trace to 5)), ratings)
        assertNull(ratings[RatedPart.Text], "к шкале текста не прикасались")
    }

    @Test
    fun zeroStepRemovesRatingSoUntouchedAndClearedAreTheSame() {
        val cleared = PartRatings(mapOf(RatedPart.Text to 4)).withStep(RatedPart.Text, 0)

        assertEquals(PartRatings(), cleared)
        assertTrue(cleared.isEmpty)
    }

    @Test
    fun ratingOfPartThatSheetDidNotShowIsDropped() {
        val ratings = PartRatings(mapOf(RatedPart.Text to 4, RatedPart.Analogy to 2))

        assertEquals(PartRatings(mapOf(RatedPart.Text to 4)), ratings.only(setOf(RatedPart.Text, RatedPart.Code)))
    }
}
