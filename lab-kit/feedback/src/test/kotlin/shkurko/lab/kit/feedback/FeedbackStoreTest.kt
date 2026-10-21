package shkurko.lab.kit.feedback

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class FeedbackStoreTest {

    @TempDir
    lateinit var dir: File

    private fun feedback(comment: String = "", text: Int? = 4) = Feedback(
        timestamp = "2026-10-19T12:00:00Z",
        appVersion = "0.11.0",
        user = "Аня",
        installId = "abc",
        device = "Xiaomi 23049PCD8G",
        android = "15 (SDK 35)",
        part = "Основы",
        topic = "Корутины",
        cardId = "Job",
        parts = PartRatings(text = text, analogy = 5),
        comment = comment,
        cardText = "Job — задача\n\nРучка корутины, \"важно\", с запятой",
    )

    @Test
    fun `CSV переживает запятые, кавычки и переносы строк`() {
        val tricky = feedback(comment = "Непонятно, что \"Job\" значит;\nпример бы")
        assertEquals(listOf(tricky), FeedbackCsv.parse(FeedbackCsv.document(listOf(tricky))))
    }

    @Test
    fun `заголовок CSV — имена колонок`() {
        assertEquals(Feedback.COLUMNS.joinToString(","), FeedbackCsv.header())
    }

    @Test
    fun `очередь и история переживают перезапуск`() {
        val a = feedback(comment = "a")
        val b = feedback(comment = "b")
        FeedbackStore(dir).apply {
            add(a)
            add(b)
            markSent(a)
        }
        val restarted = FeedbackStore(dir)
        assertEquals(listOf(a, b), restarted.history.value)
        assertEquals(listOf(b), restarted.outbox.value)
    }
}
