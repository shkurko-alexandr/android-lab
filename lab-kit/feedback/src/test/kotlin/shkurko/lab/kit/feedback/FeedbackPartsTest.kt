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
    fun `неоценённая часть — пустая ячейка`() {
        val row = Feedback.COLUMNS.zip(feedback.values()).toMap()
        assertEquals(listOf("5", "", "3"), listOf(row["textRating"], row["analogyRating"], row["codeRating"]))
        assertEquals(Feedback.COLUMNS.size, feedback.values().size)
    }

    @Test
    fun `оценки частей переживают CSV`() {
        assertEquals(listOf(feedback), FeedbackCsv.parse(FeedbackCsv.document(listOf(feedback))))
    }
}
