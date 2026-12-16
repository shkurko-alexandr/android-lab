package shkurko.lab.kit.feedback

import java.io.File
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class FeedbackOutboxTest {

    @TempDir
    lateinit var dir: File

    private fun feedback(comment: String) = Feedback(
        "2026-10-19T12:00:00Z", "0.11.0", "Аня", "abc", "Pixel", "15", "Основы", "Корутины", "Job",
        PartRatings(mapOf(RatedPart.Text to 5)),
        comment,
    )

    @Test
    fun offlineFeedbackStaysQueuedAndIsSentWhenOnline() = runTest {
        var online = false
        val sent = mutableListOf<Feedback>()
        val outbox = FeedbackOutbox(FeedbackStore(dir)) { batch -> online.also { if (it) sent += batch } }

        outbox.submit(feedback("a"))
        assertEquals(1, outbox.outbox.value.size)

        online = true
        outbox.flush()
        assertEquals(0, outbox.outbox.value.size)
        assertEquals(listOf("a"), sent.map { it.comment })
    }

    @Test
    fun twoConcurrentSendsDoNotDuplicateFeedback() = runTest {
        val sent = mutableListOf<Feedback>()
        val store = FeedbackStore(dir).apply { add(feedback("a")) }
        // IO — на часах теста: на настоящем IO advanceUntilIdle не ждёт файлов, и под нагрузкой проверка опережает отправку
        val outbox = FeedbackOutbox(store, StandardTestDispatcher(testScheduler)) { batch ->
            kotlinx.coroutines.delay(100) // медленная сеть
            sent += batch
            true
        }
        launch { outbox.flush() }
        launch { outbox.flush() }
        testScheduler.advanceUntilIdle()
        assertEquals(1, sent.size)
    }

    @Test
    fun failedSendIsVisibleUntilRetrySucceeds() = runTest {
        var online = false
        val outbox = FeedbackOutbox(FeedbackStore(dir)) { online }

        outbox.submit(feedback("a"))
        assertEquals(SendStatus.Failed, outbox.status.value)

        online = true
        outbox.flush()
        assertEquals(SendStatus.Idle, outbox.status.value)
        assertEquals(0, outbox.outbox.value.size)
    }

    @Test
    fun queueIsSentInBatchesInOrder() = runTest {
        val count = FeedbackOutbox.BATCH_SIZE + 1
        val batches = mutableListOf<List<String>>()
        val outbox = FeedbackOutbox(FeedbackStore(dir).apply { repeat(count) { add(feedback("$it")) } }) { batch ->
            batches += batch.map { it.comment }
            true
        }
        outbox.flush()
        assertEquals(listOf(FeedbackOutbox.BATCH_SIZE, 1), batches.map { it.size })
        assertEquals((0 until count).map { "$it" }, batches.flatten())
        assertEquals(0, outbox.outbox.value.size)
    }

    @Test
    fun failedBatchStopsSendingAndStaysQueued() = runTest {
        val count = FeedbackOutbox.BATCH_SIZE * 2 + 1
        var calls = 0
        val outbox = FeedbackOutbox(FeedbackStore(dir).apply { repeat(count) { add(feedback("$it")) } }) {
            ++calls <= 1
        }
        outbox.flush()
        assertEquals(2, calls) // третью пачку после неудачи не шлём
        assertEquals((FeedbackOutbox.BATCH_SIZE until count).map { "$it" }, outbox.outbox.value.map { it.comment })
        assertEquals(SendStatus.Failed, outbox.status.value)
    }

    @Test
    fun sendingStatusIsShownWhileQueueIsBeingSent() = runTest {
        // файлы — на диспетчере теста: иначе запись уйдёт на настоящий IO и «Отправляю» не застать
        val outbox =
            FeedbackOutbox(FeedbackStore(dir).apply { add(feedback("a")) }, StandardTestDispatcher(testScheduler)) {
                kotlinx.coroutines.delay(100)
                true
            }
        launch { outbox.flush() }
        kotlinx.coroutines.delay(50)
        assertEquals(SendStatus.Sending, outbox.status.value)
        testScheduler.advanceUntilIdle()
        assertEquals(SendStatus.Idle, outbox.status.value)
    }

    @Test
    fun emptyQueueSendsNothing() = runTest {
        var calls = 0
        val outbox = FeedbackOutbox(FeedbackStore(dir)) {
            calls++
            true
        }
        outbox.flush()
        assertEquals(0, calls)
        assertEquals(SendStatus.Idle, outbox.status.value)
    }

    @Test
    fun withoutUrlFeedbackIsOnlySaved() = runTest {
        val outbox = FeedbackOutbox(FeedbackStore(dir), sender = null)
        outbox.submit(feedback("a"))
        assertEquals(1, outbox.history.value.size)
        assertEquals(1, outbox.outbox.value.size)
    }
}
