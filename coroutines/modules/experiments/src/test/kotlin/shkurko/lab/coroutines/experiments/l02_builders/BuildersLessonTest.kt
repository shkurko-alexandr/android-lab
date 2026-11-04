package shkurko.lab.coroutines.experiments.l02_builders

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.trace.Tracer

class BuildersLessonTest {

    private val api = FakeShopApi(Tracer(), latencyMs = 1000)

    @Test
    fun sequentialLoadTakesSumOfTimes() = runTest {
        val dashboard = loadDashboardSequential(api)

        assertEquals("Алиса", dashboard.user)
        assertEquals(2000, currentTime) // виртуальное время: 1000 + 1000
    }

    @Test
    fun parallelLoadTakesMaxOfTimes() = runTest {
        loadDashboardParallel(api)

        assertEquals(1000, currentTime) // max(1000, 1000)
    }

    @Test
    fun launchDoesNotRunBodyImmediatelyButQueuesCoroutine() = runTest {
        val events = mutableListOf<String>()

        launch { events += "child" }
        events += "parent"
        runCurrent()

        assertEquals(listOf("parent", "child"), events)
    }

    @Test
    fun lazyAsyncStartsOnlyOnAwait() = runTest {
        var started = false
        val deferred = async(start = CoroutineStart.LAZY) {
            started = true
            42
        }

        runCurrent()
        assertFalse(started)

        assertEquals(42, deferred.await())
        assertTrue(started)
    }

    @Test
    fun coroutineScopeReturnsOnlyAfterAllChildren() = runTest {
        coroutineScope {
            launch { delay(1500) }
            launch { delay(1000) }
        }

        assertEquals(1500, currentTime)
    }
}
