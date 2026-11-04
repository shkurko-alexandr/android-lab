package shkurko.lab.coroutines.experiments.l14_flow_errors

import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FlowErrorsTest {

    /** Источник, который падает первые [failures] раз. */
    private fun flaky(
        failures: Int,
        error: () -> Exception = { IOException("сеть") },
    ): kotlinx.coroutines.flow.Flow<String> {
        var attempts = 0
        return flow {
            attempts++
            if (attempts <= failures) throw error()
            emit("данные с попытки $attempts")
        }
    }

    @Test
    fun retryWithBackoffRetriesNetworkErrorsWithGrowingPause() = runTest {
        val result = flaky(2).retryWithBackoff(times = 3, baseMs = 100).toList()

        assertEquals(listOf("данные с попытки 3"), result)
        assertEquals(100 + 200, currentTime, "паузы 100 и 200 мс")
    }

    @Test
    fun retryWithBackoffGivesUpAfterLimit() = runTest {
        val error = runCatching { flaky(5).retryWithBackoff(times = 2, baseMs = 100).toList() }.exceptionOrNull()

        assertTrue(error is IOException, "$error")
    }

    @Test
    fun retryWithBackoffDoesNotRetryOtherErrors() = runTest {
        val error = runCatching {
            flaky(1) { IllegalStateException("баг") }.retryWithBackoff(times = 3, baseMs = 100).toList()
        }.exceptionOrNull()

        assertTrue(error is IllegalStateException, "$error")
        assertEquals(0, currentTime)
    }

    @Test
    fun orDefaultReplacesSourceErrorWithDefault() = runTest {
        val source = flow {
            emit(1)
            throw IOException("сеть")
        }

        assertEquals(listOf(1, -1), source.orDefault(-1).toList())
    }

    // Тесты-исследования: catch, transparency, onCompletion.

    @Test
    fun catchDoesNotSeeErrorsBelowIt() = runTest {
        val error = runCatching {
            flow { emit(1) }
                .catch { emit(-1) }
                .collect { throw IOException("в коллекторе") }
        }.exceptionOrNull()

        assertTrue(error is IOException, "catch выше коллектора не ловит его ошибку: $error")
    }

    @Test
    fun tryAroundEmitViolatesExceptionTransparency() = runTest {
        val broken = flow {
            try {
                emit(1)
            } catch (e: IOException) {
                emit(-1)
            }
        }

        val error = runCatching { broken.collect { throw IOException("в коллекторе") } }.exceptionOrNull()

        assertTrue(error is IllegalStateException, "$error")
    }

    @Test
    fun onCompletionSeesCauseOrNull() = runTest {
        val causes = mutableListOf<String>()
        flow { emit(1) }.onCompletion { causes += "${it?.message}" }.toList()
        runCatching { flow<Int> { throw IOException("сеть") }.onCompletion { causes += "${it?.message}" }.toList() }

        assertEquals(listOf("null", "сеть"), causes)
    }
}
