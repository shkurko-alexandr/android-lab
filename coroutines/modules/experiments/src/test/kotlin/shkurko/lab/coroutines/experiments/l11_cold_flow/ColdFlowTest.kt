package shkurko.lab.coroutines.experiments.l11_cold_flow

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ColdFlowTest {

    @Test
    fun ticksDoNothingUntilCollectedAndRestartForEveryCollect() = runTest {
        var starts = 0
        val flow = ticks(3, 100).onEach { if (it == 1) starts++ }
        assertEquals(0, starts, "flow создан, но не запущен")

        assertEquals(listOf(1, 2, 3), flow.toList())
        assertEquals(listOf(1, 2, 3), flow.toList())

        assertEquals(2, starts)
        assertEquals(600, currentTime)
    }

    @Test
    fun firstStopsSourceAfterFirstValue() = runTest {
        var emitted = 0
        val source = flow {
            repeat(5) {
                emitted++
                emit(it)
            }
        }

        assertEquals(0, source.first())
        assertEquals(1, emitted)
    }

    @Test
    fun readLinesRunsSourceOnGivenDispatcher() = runTest {
        val io = StandardTestDispatcher(testScheduler, name = "io")

        assertEquals(listOf("A", "B"), readLines(listOf("a", "b"), io).map { it.uppercase() }.toList())
    }

    // Тест-исследование: context preservation.

    @Test
    fun emitFromWithContextBreaksFlowInvariant() = runTest {
        val broken = flow { withContext(Dispatchers.Default) { emit(1) } }

        val error = runCatching { broken.toList() }.exceptionOrNull()

        assertTrue(error is IllegalStateException, "$error")
        assertTrue("Flow invariant is violated" in error?.message.orEmpty(), error?.message)
    }
}
