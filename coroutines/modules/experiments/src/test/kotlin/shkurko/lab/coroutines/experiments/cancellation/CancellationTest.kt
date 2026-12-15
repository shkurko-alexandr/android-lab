package shkurko.lab.coroutines.experiments.cancellation

import kotlin.system.measureTimeMillis
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CancellationTest {

    @Test
    @Suppress("ForbiddenMethodCall") // CPU-цикл и замер настоящего времени: виртуальное время runTest их не видит
    fun crunchIgnoresCancelAndCodeAfterItStillRuns() = runBlocking {
        var after = false
        val started = CompletableDeferred<Unit>()
        val job = launch(Dispatchers.Default) {
            started.complete(Unit)
            crunch(300)
            after = true // строка после цикла выполнится: suspend-точек не было
        }
        started.await()

        val took = measureTimeMillis { job.cancelAndJoin() }

        assertTrue(took >= 200, "cancel не остановил цикл, ждали его конца: ${took}ms")
        assertTrue(after)
    }

    @Test
    @Suppress("ForbiddenMethodCall") // CPU-цикл и замер настоящего времени: виртуальное время runTest их не видит
    fun crunchCancellableStopsRightAfterCancel() = runBlocking {
        var after = false
        val started = CompletableDeferred<Unit>()
        val job = launch(Dispatchers.Default) {
            started.complete(Unit)
            crunchCancellable(WORK_MS)
            after = true
        }
        started.await()

        val took = measureTimeMillis { job.cancelAndJoin() }

        assertTrue(took < HALF_OF_WORK_MS, "ensureActive должен остановить цикл сразу: ${took}ms")
        assertFalse(after)
    }

    @Test
    @Suppress("ForbiddenMethodCall") // Thread.sleep и замер настоящего времени: виртуальное время runTest их не видит
    fun sleepInterruptibleStopsOnCancel() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val job = launch(Dispatchers.IO) {
            started.complete(Unit)
            sleepInterruptible(WORK_MS)
        }
        started.await()

        val took = measureTimeMillis { job.cancelAndJoin() }

        assertTrue(took < HALF_OF_WORK_MS, "runInterruptible прерывает Thread.sleep: ${took}ms")
    }

    @Test
    fun catchingKeepsOrdinaryErrorInResult() = runTest {
        val result = catching { error("сеть упала") }

        assertEquals("сеть упала", result.exceptionOrNull()?.message)
    }

    @Test
    fun catchingRethrowsCancellationSoCoroutineStops() = runTest {
        var after = false
        val job = launch {
            catching { delay(1000) }
            after = true
        }
        advanceTimeBy(100)

        job.cancel()
        advanceUntilIdle()

        assertFalse(after, "catching не должен глотать отмену")
        assertTrue(job.isCancelled)
    }

    // Тесты-исследования: правила библиотеки, а не наш код.

    @Test
    fun runCatchingSwallowsCancellationAndCoroutineGoesOn() = runTest {
        var after = false
        val job = launch {
            runCatching { delay(1000) }
            after = true // ловушка: runCatching поймал CancellationException
        }
        advanceTimeBy(100)

        job.cancel()
        advanceUntilIdle()

        assertTrue(after)
    }

    @Test
    fun suspendingCleanupInFinallyNeedsNonCancellable() = runTest {
        val saved = mutableListOf<String>()
        val plain = launch {
            try {
                delay(1000)
            } finally {
                delay(100) // отменённая корутина: delay сразу бросает CancellationException
                saved += "plain"
            }
        }
        val safe = launch {
            try {
                delay(1000)
            } finally {
                withContext(NonCancellable) {
                    delay(100)
                    saved += "safe"
                }
            }
        }
        advanceTimeBy(100)

        plain.cancel()
        safe.cancel()
        advanceUntilIdle()

        assertEquals(listOf("safe"), saved)
    }

    @Test
    @Suppress("ForbiddenMethodCall") // CPU-цикл и замер настоящего времени: виртуальное время runTest их не видит
    fun withTimeoutOverDeafLoopReturnsResultAsIfNoTimeout() = runBlocking(Dispatchers.Default) {
        var result: String? = null
        val took = measureTimeMillis {
            result = withTimeout(100) {
                repeat(3) { crunch(100) }
                "данные"
            }
        }

        assertEquals("данные", result, "блок досчитал — withTimeout вернул его результат")
        assertTrue(took >= 300, "цикл без проверок таймаут не прервал: ${took}ms")
    }

    @Test
    @Suppress("ForbiddenMethodCall") // CPU-цикл и замер настоящего времени: виртуальное время runTest их не видит
    fun withTimeoutStopsCooperativeLoopOnTime() = runBlocking(Dispatchers.Default) {
        val took = measureTimeMillis {
            runCatching { withTimeout(100) { crunchCancellable(WORK_MS) } }
        }

        assertTrue(took < HALF_OF_WORK_MS, "ensureActive слышит таймаут: ${took}ms")
    }

    @Test
    fun withTimeoutOrNullReturnsNullAndWithTimeoutThrows() = runTest {
        assertNull(withTimeoutOrNull(1000) { delay(3000) })
        val error = runCatching { withTimeout(1000) { delay(3000) } }.exceptionOrNull()
        assertTrue(error is TimeoutCancellationException, "$error")
    }

    private companion object {
        /** Работа, которую отмена должна прервать. */
        const val WORK_MS = 3000L

        /** Отмена «сразу» — раньше половины работы: запас на занятый CPU, а не порог скорости. */
        const val HALF_OF_WORK_MS = WORK_MS / 2
    }
}
