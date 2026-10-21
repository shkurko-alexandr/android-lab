package shkurko.lab.coroutines.lessons.l01_suspend

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    fun `delay в тесте не ждёт реальное время`() = runTest {
        delay(10_000)
        assertEquals(10_000, currentTime) // а реально тест шёл миллисекунды
    }

    @Test
    fun `loadAwait возвращает значение из колбэка`() = runTest {
        val api = FakeWeatherApi()
        val weather = async { api.loadAwait("Томск") }

        runCurrent() // async стартовал и приостановился в suspendCancellableCoroutine
        assertFalse(weather.isCompleted)

        api.onSuccess!!("+18")
        assertEquals("+18", weather.await())
    }

    @Test
    fun `ошибка из колбэка становится исключением`() = runTest {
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
    fun `отмена корутины отменяет запрос через invokeOnCancellation`() = runTest {
        val api = FakeWeatherApi()
        val job = launch { api.loadAwait("Томск") }
        runCurrent()

        job.cancel()

        assertTrue(api.cancelled)
        assertTrue(job.isCancelled)
    }

    @Test
    fun `Doorbell - корутина ждёт, пока её не разбудят`() = runTest {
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
    fun `10 000 корутин с delay(1000) заканчиваются за 1 секунду и не создают потоков`() = runTest {
        val report = spawnCoroutines(count = 10_000, waitMs = 1000)

        assertEquals(10_000, report.count)
        // все ждали ОДНОВРЕМЕННО: виртуальное время — 1 с, а не 10 000 с
        assertEquals(1000, currentTime)
        // runTest работает на одном потоке теста — новых потоков не появилось
        assertEquals(report.threadsBefore, report.threadsPeak)
    }

    @Test
    fun `каждый поток — это настоящий новый поток в процессе`() {
        // Обычный тест без runTest: тут реальные потоки и реальное время.
        val report = spawnThreads(count = 50, waitMs = 300)

        assertTrue(report.threadsPeak > report.threadsBefore, "потоков стало больше: $report")
        assertTrue(report.totalMs < 50 * 300, "ждали параллельно, а не 50 × 300 мс: $report")
    }
}
