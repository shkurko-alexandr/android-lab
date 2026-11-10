package shkurko.lab.coroutines.experiments.l01_suspend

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
    private class FakeWeatherApi : LegacyWeatherApi {
        var onSuccess: ((String) -> Unit)? = null
        var onError: ((Throwable) -> Unit)? = null
        var cancelled = false

        override fun load(city: String, onSuccess: (String) -> Unit, onError: (Throwable) -> Unit): Call {
            this.onSuccess = onSuccess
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
    fun loadAwaitReturnsValueFromCallback() = runTest {
        val api = FakeWeatherApi()
        val weather = async { api.loadAwait("Томск") }

        runCurrent() // async стартовал и приостановился в suspendCancellableCoroutine
        assertFalse(weather.isCompleted)

        api.onSuccess!!("+18")
        assertEquals("+18", weather.await())
    }

    @Test
    fun callbackErrorBecomesException() = runTest {
        val api = FakeWeatherApi()
        var caught: Throwable? = null
        launch {
            try {
                api.loadAwait("")
            } catch (e: IllegalArgumentException) {
                caught = e
            }
        }
        runCurrent()

        api.onError!!(IllegalArgumentException("пустой город"))
        runCurrent() // корутина продолжилась и попала в catch

        assertEquals("пустой город", caught?.message)
    }

    @Test
    fun cancellingCoroutineCancelsRequestViaInvokeOnCancellation() = runTest {
        val api = FakeWeatherApi()
        val job = launch { api.loadAwait("Томск") }
        runCurrent()

        job.cancel()

        assertTrue(api.cancelled)
        assertTrue(job.isCancelled)
    }

    @Test
    fun suspendCoroutineBridgeIgnoresCancelUntilCallbackAndDoesNotCancelRequest() = runTest {
        val api = FakeWeatherApi()
        var got: String? = null
        val job = launch { got = api.loadPlain("Томск") }
        runCurrent()

        job.cancel()
        runCurrent()
        assertFalse(job.isCompleted, "отмену не слышит — ждёт колбэк")
        assertFalse(api.cancelled, "запрос не прерван")

        api.onSuccess!!("+18")
        runCurrent()
        assertEquals("+18", got, "колбэк пришёл — код после приостановки выполнился, хоть корутина и отменена")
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
    fun tenThousandCoroutinesWithDelayFinishInOneSecondWithoutThreads() = runTest {
        val threadsBefore = liveThreadCount()
        repeat(10_000) { launch { delay(1000) } }
        runCurrent()
        val threadsWhileWaiting = liveThreadCount()
        advanceUntilIdle()

        // все ждали ОДНОВРЕМЕННО: виртуальное время — 1 с, а не 10 000 с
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
        assertTrue(totalMs < 50 * 300, "ждали параллельно, а не 50 × 300 мс: $totalMs мс")
    }
}
