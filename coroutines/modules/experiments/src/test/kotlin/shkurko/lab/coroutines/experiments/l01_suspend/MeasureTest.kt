package shkurko.lab.coroutines.experiments.l01_suspend

import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import shkurko.lab.coroutines.core.engine.trace.Tracer

/** Замер опыта «Потоки и корутины» — на настоящих потоках: виртуальное время их не ждёт. */
class MeasureTest {

    // короче, чем замер ждёт потоки сам: если он не увидит их конца и выйдет по своему пределу — тест упадёт
    @Test
    @Timeout(5, unit = TimeUnit.SECONDS)
    @Suppress("ForbiddenMethodCall") // суть теста — настоящие спящие потоки: замер должен их дождаться
    fun measureWaitsForThreadsAndCoroutinesStartedByBlockSoItsCodeNeedsNoJoin() = runTest {
        val tracer = Tracer()
        val finished = AtomicInteger()

        tracer.measureThreads("потоки") {
            repeat(TASKS) {
                thread {
                    Thread.sleep(WORK_MS)
                    finished.incrementAndGet()
                }
            }
        }
        assertEquals(TASKS, finished.get(), "замер вернулся раньше, чем закончились потоки")

        tracer.measureThreads("корутины") {
            repeat(TASKS) {
                launch {
                    delay(WORK_MS)
                    finished.incrementAndGet()
                }
            }
        }
        assertEquals(2 * TASKS, finished.get(), "замер вернулся раньше, чем закончились корутины")
    }

    private companion object {
        const val TASKS = 50
        const val WORK_MS = 300L
    }
}
