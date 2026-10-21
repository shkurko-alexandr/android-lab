package shkurko.lab.kit.feedback

import java.io.File
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class FeedbackOutboxTest {

    @TempDir
    lateinit var dir: File

    private fun feedback(comment: String) = Feedback(
        "2026-10-19T12:00:00Z", "0.11.0", "Аня", "abc", "Pixel", "15", "Основы", "Корутины", "Job",
        PartRatings(
            text = 5,
        ),
        comment,
    )

    @Test
    fun `нет сети — отзыв остаётся в очереди, появилась — уходит`() = runTest {
        var online = false
        val sent = mutableListOf<Feedback>()
        val outbox = FeedbackOutbox(FeedbackStore(dir)) { f -> online.also { if (it) sent += f } }

        outbox.submit(feedback("a"))
        assertEquals(1, outbox.outbox.value.size)

        online = true
        outbox.flush()
        assertEquals(0, outbox.outbox.value.size)
        assertEquals(listOf("a"), sent.map { it.comment })
    }

    @Test
    fun `две отправки одновременно не дублируют отзыв`() = runTest {
        val sent = mutableListOf<Feedback>()
        val store = FeedbackStore(dir).apply { add(feedback("a")) }
        val outbox = FeedbackOutbox(store) { f ->
            kotlinx.coroutines.delay(100) // медленная сеть
            sent += f
            true
        }
        launch { outbox.flush() }
        launch { outbox.flush() }
        testScheduler.advanceUntilIdle()
        assertEquals(1, sent.size)
    }

    @Test
    fun `адрес не настроен — отзыв только сохраняется`() = runTest {
        val outbox = FeedbackOutbox(FeedbackStore(dir), sender = null)
        outbox.submit(feedback("a"))
        assertEquals(1, outbox.history.value.size)
        assertEquals(1, outbox.outbox.value.size)
    }
}
