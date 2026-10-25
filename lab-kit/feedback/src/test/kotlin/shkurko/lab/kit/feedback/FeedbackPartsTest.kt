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
        parts = PartRatings(text = 5, analogy = null, code = 3),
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
    fun experimentGoesToItsOwnSheetAndKeepsKindInQueue() {
        val experiment = feedback.copy(
            appVersion = "0.18.2",
            kind = FeedbackKind.Experiments,
            part = "experiments",
            topic = "1",
            cardId = "doorbell",
            parts = PartRatings(text = 5, code = 3, trace = 4),
        )

        assertEquals("theory-0.14.X", feedback.sheet())
        assertEquals("experiments-0.18.X", experiment.sheet())
        assertEquals("experiments:1/doorbell", experiment.key)
        assertEquals("cancellation", feedback.key)
        assertEquals("4", Feedback.COLUMNS.zip(experiment.values()).toMap()["traceRating"])
        assertEquals(listOf(experiment), FeedbackCsv.parse(FeedbackCsv.document(listOf(experiment))))
    }
}
