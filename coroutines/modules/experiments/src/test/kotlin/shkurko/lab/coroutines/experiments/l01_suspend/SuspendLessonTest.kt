package shkurko.lab.coroutines.experiments.l01_suspend

import java.io.IOException
import kotlin.concurrent.thread
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Первое знакомство с runTest:
 *  - корутины внутри runTest по умолчанию НЕ запускаются сразу, а встают в очередь;
 *  - runCurrent() — «выполни всё, что готово, без сдвига времени»;
 *  - delay пролетает мгновенно, а currentTime показывает виртуальное время.
 */
class SuspendLessonTest {

    /** Фейк вместо настоящего API: сохраняет колбэки, а тест сам решает, когда их вызвать. */
    private class FakeCloud : Cloud {
        var onDone: ((String) -> Unit)? = null
        var onError: ((Throwable) -> Unit)? = null
        var cancelled = false

        override fun load(id: String, onDone: (String) -> Unit, onError: (Throwable) -> Unit): Call {
            this.onDone = onDone
            this.onError = onError
            return Call { cancelled = true }
        }
    }

    @Test
    fun delayInTestDoesNotWaitRealTime() = runTest {
        delay(10_000)
        assertEquals(10_000, currentTime) // а реально тест шёл миллисекунды
    }

    @Test
    fun loadPhotoReturnsValueFromCallback() = runTest {
        val cloud = FakeCloud()
        val photo = async { loadPhoto(cloud, "IMG_01.jpg") }

        runCurrent() // async стартовал и приостановился в suspendCancellableCoroutine
        assertFalse(photo.isCompleted)

        cloud.onDone!!("IMG_01.jpg")
        assertEquals("IMG_01.jpg", photo.await())
    }

    @Test
    fun callbackErrorBecomesException() = runTest {
        val cloud = FakeCloud()
        var caught: Throwable? = null
        launch {
            try {
                loadPhoto(cloud, "IMG_07.jpg")
            } catch (e: IOException) {
                caught = e
            }
        }
        runCurrent()

        cloud.onError!!(IOException("IMG_07.jpg не найдено"))
        runCurrent() // корутина продолжилась и попала в catch

        assertEquals("IMG_07.jpg не найдено", caught?.message)
    }

    @Test
    fun cancellingCoroutineCancelsRequestViaInvokeOnCancellation() = runTest {
        val cloud = FakeCloud()
        val job = launch { loadPhoto(cloud, "IMG_01.jpg") }
        runCurrent()

        job.cancel()

        assertTrue(cloud.cancelled)
        assertTrue(job.isCancelled)
    }

    @Test
    fun suspendCoroutineBridgeIgnoresCancelUntilCallbackAndDoesNotCancelRequest() = runTest {
        val cloud = FakeCloud()
        var got: String? = null
        val job = launch { got = cloud.loadPhotoPlain("IMG_01.jpg") }
        runCurrent()

        job.cancel()
        runCurrent()
        assertFalse(job.isCompleted, "отмену не слышит — ждёт колбэк")
        assertFalse(cloud.cancelled, "запрос не прерван")

        cloud.onDone!!("IMG_01.jpg")
        runCurrent()
        assertEquals("IMG_01.jpg", got, "колбэк пришёл — код после приостановки выполнился, хоть корутина и отменена")
        assertTrue(job.isCancelled)
    }

    @Test
    fun doorbellCoroutineWaitsUntilResumed() = runTest {
        val doorbell = Doorbell()
        var guest: String? = null
        launch { guest = doorbell.awaitGuest() }

        runCurrent()
        assertNull(guest) // висит в приостановке

        assertTrue(doorbell.ring("Курьер"))
        runCurrent() // resume() поставил продолжение в очередь тестового диспетчера — выполняем
        assertEquals("Курьер", guest)

        assertFalse(doorbell.ring("Почтальон"), "никто больше не ждёт")
    }

    @Test
    fun saveDialogCoroutineWaitsForAnswer() = runTest {
        val dialog = SaveDialog()
        var answer: Boolean? = null
        launch { answer = dialog.ask() }

        runCurrent()
        assertNull(answer) // спит в suspendCoroutine, Continuation — в поле диалога

        dialog.answer(true)
        runCurrent()
        assertEquals(true, answer)
        dialog.answer(false) // никто не ждёт — ничего не происходит
    }

    @Test
    fun tenThousandCoroutinesWithDelayFinishInOneSecondWithoutThreads() = runTest {
        val threadsBefore = liveThreadCount()
        repeat(10_000) { launch { delay(1000) } }
        runCurrent()
        val threadsWhileWaiting = liveThreadCount()
        advanceUntilIdle()

        // все ждали ОДНОВРЕМЕННО: виртуальное время — 1s, а не 10000s
        assertEquals(1000, currentTime)
        // runTest работает на одном потоке теста — новых потоков не появилось
        assertEquals(threadsBefore, threadsWhileWaiting)
    }

    @Test
    @Suppress("ForbiddenMethodCall") // суть теста — настоящие потоки спят параллельно, меряем настоящее время
    fun eachThreadIsARealNewThreadInProcess() {
        val threadsBefore = liveThreadCount()
        val startedAt = System.nanoTime()
        val threads = List(50) { thread { Thread.sleep(300) } }
        val threadsWhileWaiting = liveThreadCount()
        threads.forEach { it.join() }
        val totalMs = (System.nanoTime() - startedAt) / 1_000_000

        assertTrue(threadsWhileWaiting > threadsBefore, "потоков стало больше: $threadsBefore → $threadsWhileWaiting")
        assertTrue(totalMs < 50 * 300, "ждали параллельно, а не 50 × 300ms: ${totalMs}ms")
    }
}
