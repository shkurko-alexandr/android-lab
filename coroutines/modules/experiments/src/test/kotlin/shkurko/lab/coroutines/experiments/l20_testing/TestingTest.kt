package shkurko.lab.coroutines.experiments.l20_testing

import app.cash.turbine.test
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TestingTest {

    @Test
    fun delayInsideRunTestIsVirtual() = runTest {
        assertEquals(5, slowSum(2, 3))
        assertEquals(10_000, currentTime)
    }

    @Test
    fun advanceTimeByRunsOnlyWhatIsDue() = runTest {
        val shown = mutableListOf<String>()
        reminders { shown += it }
        runCurrent()
        assertEquals(emptyList<String>(), shown)
        advanceTimeBy(1_500)
        assertEquals(listOf("напоминание 1 с"), shown)
        advanceUntilIdle()
        assertEquals(listOf("напоминание 1 с", "напоминание 2 с"), shown)
    }

    @Test
    fun standardQueuesLaunchUnconfinedStartsItAtOnce() {
        val standard = mutableListOf<String>()
        runTest {
            launch { standard += "в launch" }
            standard += "после launch"
        }
        val unconfined = mutableListOf<String>()
        runTest(UnconfinedTestDispatcher()) {
            launch { unconfined += "в launch" }
            unconfined += "после launch"
        }

        assertEquals(listOf("после launch", "в launch"), standard)
        assertEquals(listOf("в launch", "после launch"), unconfined)
    }

    @Test
    fun backgroundScopeIsCancelledAtTheEndSoInfiniteTickerDoesNotHang() = runTest {
        val ticks = mutableListOf<Int>()
        backgroundScope.launch { ticker().collect { ticks += it } }
        advanceTimeBy(3_500)

        assertEquals(listOf(1, 2, 3), ticks)
    }

    @Test
    fun turbineSeesEveryStateValue() = runTest {
        val counter = Counter()
        counter.count.test {
            assertEquals(0, awaitItem())
            counter.increment()
            assertEquals(1, awaitItem())
        }
    }

    @Test
    fun repositoryOnRealIoWaitsRealTimeEvenInsideRunTest() {
        var virtual = -1L
        val real = measureTimeMillis {
            runTest {
                ProfileRepository().load()
                virtual = currentTime
            }
        }

        assertTrue(real >= 1_000, "delay на настоящем IO ждёт по-настоящему: $real мс")
        assertEquals(0, virtual, "виртуальные часы не сдвинулись")
    }

    @Test
    fun repositoryWithTestDispatcherRunsInVirtualTime() = runTest {
        val repo = ProfileRepository(StandardTestDispatcher(testScheduler))

        assertEquals("профиль", repo.load())
        assertEquals(1_000, currentTime)
    }
}
