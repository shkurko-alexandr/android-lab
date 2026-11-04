package shkurko.lab.coroutines.experiments.l08_parallel

import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ParallelTest {

    @Test
    fun mapParallelRunsAllAtOnceAndKeepsOrder() = runTest {
        val result = listOf(300L, 100L, 200L).mapParallel { ms ->
            delay(ms)
            ms
        }

        assertEquals(listOf(300L, 100L, 200L), result)
        assertEquals(300, currentTime, "все сразу — время самой долгой")
    }

    @Test
    fun mapLimitedRunsNoMoreThanLimitAtOnce() = runTest {
        var running = 0
        var peak = 0

        (1..8).toList().mapLimited(3) {
            running++
            peak = maxOf(peak, running)
            delay(100)
            running--
        }

        assertEquals(3, peak)
        assertEquals(300, currentTime, "8 задач тройками по 100 мс — три захода")
    }

    @Test
    fun mapParallelCancelsOthersOnFirstError() = runTest {
        var slowFinished = false

        val error = runCatching {
            listOf(1, 2).mapParallel { n ->
                if (n == 1) {
                    delay(1000)
                    slowFinished = true
                } else {
                    delay(100)
                    throw IOException("файл $n")
                }
            }
        }.exceptionOrNull()

        assertTrue(error is IOException, "$error")
        assertFalse(slowFinished)
    }

    @Test
    fun mapSettledKeepsSuccessesNextToErrors() = runTest {
        val results = listOf(1, 2, 3).mapSettled { n ->
            delay(100)
            if (n == 2) throw IOException("файл $n")
            "файл $n"
        }

        assertEquals(listOf("файл 1", null, "файл 3"), results.map { it.getOrNull() })
    }

    @Test
    fun firstOfReturnsFastestAndCancelsTheRest() = runTest {
        var slowFinished = false
        val slow: suspend () -> String = {
            delay(1000)
            slowFinished = true
            "медленный"
        }
        val fast: suspend () -> String = {
            delay(200)
            "быстрый"
        }

        val winner = firstOf(listOf(slow, fast))

        assertEquals("быстрый", winner)
        assertEquals(200, currentTime)
        assertFalse(slowFinished)
    }
}
