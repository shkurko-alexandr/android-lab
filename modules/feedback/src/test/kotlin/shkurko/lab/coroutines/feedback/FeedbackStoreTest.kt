package shkurko.lab.coroutines.feedback

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class FeedbackStoreTest {

    @TempDir
    lateinit var dir: File

    private fun feedback(comment: String = "", rating: Int = 4) = Feedback(
        timestamp = "2026-10-19T12:00:00Z",
        appVersion = "0.11.0",
        user = "Аня",
        installId = "abc",
        device = "Xiaomi 23049PCD8G",
        android = "15 (SDK 35)",
        part = "Основы",
        topic = "Корутины",
        cardId = "Job",
        rating = rating,
        comment = comment,
        cardText = "Job — задача\n\nРучка корутины, \"важно\", с запятой",
    )

    @Test
    fun `CSV переживает запятые, кавычки и переносы строк`() {
        val tricky = feedback(comment = "Непонятно, что \"Job\" значит;\nпример бы")
        assertEquals(listOf(tricky), FeedbackCsv.parse(FeedbackCsv.document(listOf(tricky))))
    }

    @Test
    fun `файл прошлой версии без cardText читается`() {
        val old = "timestamp,appVersion,user,installId,device,android,part,topic,cardId,rating,comment\n" +
            "2026-10-19T12:00:00Z,0.11.2,Аня,abc,Pixel,15,basics,intro,job,4,ок\n"
        val parsed = FeedbackCsv.parse(old).single()
        assertEquals("job", parsed.cardId)
        assertEquals("", parsed.cardText)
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
