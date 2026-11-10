package shkurko.lab.coroutines.experiments.l04_dispatchers

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.experiments.l04_dispatchers.DispatcherProvider
import shkurko.lab.coroutines.experiments.testutil.TestDispatchers

class DispatchersLessonTest {

    @Test
    fun reportGeneratorWithTestDispatcher() = runTest {
        // StandardTestDispatcher(testScheduler) — тот же «планировщик», что у runTest:
        // виртуальное время общее, всё выполняется в потоке теста — детерминированно.
        val generator = ReportGenerator(TestDispatchers(StandardTestDispatcher(testScheduler)))

        assertEquals("A | B", generator.generate { "a\n\n b" })
    }

    @Test
    fun reportGeneratorReadsFileOnIoThread() = runTest {
        val real = object : DispatcherProvider {
            override val main get() = error("не нужен")
            override val default = Dispatchers.Default
            override val io = Dispatchers.IO
        }
        var readThread = ""

        ReportGenerator(real).generate {
            readThread = Thread.currentThread().name
            "x"
        }

        assertTrue(readThread.startsWith("DefaultDispatcher-worker"), readThread)
    }

    // Тесты ниже — на настоящих диспетчерах и Thread.sleep: виртуальное время их не ускорит, runTest их дожидается.

    @Test
    fun limitedParallelismTwoRunsAtMostTwoTasks() = runTest {
        val max = measureMaxParallelism(Dispatchers.IO.limitedParallelism(2), tasks = 6, blockMs = 100)
        assertEquals(2, max)
    }

    @Test
    fun ioRunsBlockingTasksConcurrently() = runTest {
        val max = measureMaxParallelism(Dispatchers.IO, tasks = 10, blockMs = 300)
        assertEquals(10, max)
    }

    @Test
    fun defaultRunsNoMoreTasksThanCores() = runTest {
        val cores = Runtime.getRuntime().availableProcessors()
        val max = measureMaxParallelism(Dispatchers.Default, tasks = cores * 2, blockMs = 100)
        assertTrue(max <= maxOf(cores, 2), "max=$max, cores=$cores")
    }
}
