package shkurko.lab.kit.feedback

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Оценки частей карточки: пустые ячейки и CSV. */
class FeedbackPartsTest {

    private val feedback = Feedback(
        timestamp = "2026-10-21T12:00:00Z",
        appVersion = "0.14.0",
        user = "Аня",
        installId = "abc",
        device = "Pixel",
        android = "15",
        part = "coroutines",
        topic = "cancellation",
        cardId = "cancellation",
        comment = "",
        parts = PartRatings(mapOf(RatedPart.Text to 5, RatedPart.Code to 3)),
    )

    @Test
    fun unratedPartIsEmptyCell() {
        val row = Feedback.COLUMNS.zip(feedback.values()).toMap()
        assertEquals(listOf("5", "", "3"), listOf(row["textRating"], row["analogyRating"], row["codeRating"]))
        assertEquals(Feedback.COLUMNS.size, feedback.values().size)
    }

    @Test
    fun partRatingsSurviveCsv() {
        assertEquals(listOf(feedback), FeedbackCsv.parse(FeedbackCsv.document(listOf(feedback))))
    }

    @Test
    fun lessonExperimentKeepsKindTraceAndNumberInRow() {
        val experiment = feedback.copy(
            appVersion = "0.18.2",
            kind = FeedbackKind.Lessons,
            part = "lessons",
            topic = "why-freeze",
            cardId = "doorbell",
            parts = PartRatings(mapOf(RatedPart.Text to 5, RatedPart.Code to 3, RatedPart.Trace to 4)),
            number = "Т.1.3",
        )

        assertEquals("lessons:why-freeze/doorbell", experiment.key)
        assertEquals("cancellation", feedback.key)
        val row = Feedback.COLUMNS.zip(experiment.values()).toMap()
        assertEquals("lessons", row["kind"])
        assertEquals("4", row["traceRating"])
        assertEquals("Т.1.3", row["number"])
        assertEquals(listOf(experiment), FeedbackCsv.parse(FeedbackCsv.document(listOf(experiment))))
    }
}
