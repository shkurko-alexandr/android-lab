package shkurko.lab.coroutines.core.engine.trace

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.run.prepareFor

class TracerAxisTest {

    private var clock = 0L
    private val tracer = Tracer { clock }

    private fun starts() = tracer.snapshot.value.lanes.map { it.segments.first().startMs }

    @Test
    fun axisStartsAtFirstCoroutineNotAtButtonPressSoLaunchCostDoesNotStretchScale() = runTest {
        clock = 1_000
        tracer.reset()
        clock = 1_045 // запуск корутин занял 45 мс
        launch { tracer.watch() }.join()
        clock = 1_300
        launch { tracer.watch() }.join()

        assertEquals(listOf(0L, 255L), starts())
    }

    @Test
    fun coroutineOfPreviousRunDoesNotWriteIntoNewRunAfterReset() = runTest {
        val goOn = CompletableDeferred<Unit>()
        launch {
            tracer.watch()
            goOn.await()
            tracer.log("я из прошлого запуска")
            launch { tracer.watch() }
        }
        testScheduler.runCurrent()

        tracer.reset() // повторное нажатие: новый запуск, а корутина прошлого ещё жива
        goOn.complete(Unit)
        testScheduler.advanceUntilIdle()

        assertTrue(tracer.snapshot.value.log.isEmpty(), "строки прошлого запуска: ${tracer.snapshot.value.log}")
        assertEquals(emptyList<Long>(), starts(), "и дорожки её детей")
    }

    @Test
    fun separateModeClearsTimelineOnEveryAction() = runTest {
        launch { tracer.watch() }.join()
        tracer.prepareFor(TimelineMode.SEPARATE, action = 1)
        assertEquals(emptyList<Long>(), starts())
    }

    @Test
    fun compareRunsAreLabeledSoTwoScreenLanesAreTellApart() = runTest {
        tracer.prepareFor(TimelineMode.COMPARE, action = 0, label = "Последовательно")
        launch { tracer.watch() }.join()
        tracer.prepareFor(TimelineMode.COMPARE, action = 1, label = "Параллельно")
        launch { tracer.watch() }.join()

        val snapshot = tracer.snapshot.value
        assertEquals(listOf("Последовательно", "Параллельно"), snapshot.runs)
        assertEquals(listOf(0, 1), snapshot.lanes.map { it.run })

        tracer.prepareFor(TimelineMode.COMPARE, action = 0, label = "Последовательно")
        assertEquals(listOf("Последовательно"), tracer.snapshot.value.runs, "первый шаг — запуски заново")
    }

    @Test
    fun logKeepsFirstStepWhenSecondStepRunsSoTheyCanBeCompared() = runTest {
        TimelineMode.entries.forEach { mode ->
            tracer.prepareFor(mode, action = 0)
            tracer.logPlain("1000 потоков: +29 МБ")
            tracer.prepareFor(mode, action = 1)
            tracer.logPlain("1000 корутин: +1 МБ")
            assertEquals(2, tracer.snapshot.value.log.size, "$mode: второй шаг стёр лог первого")

            tracer.prepareFor(mode, action = 0)
            assertTrue(tracer.snapshot.value.log.isEmpty(), "$mode: первый шаг — лог с чистого листа")
        }
    }

    @Test
    fun compareModeKeepsPreviousRunAndStartsNextFromZero() = runTest {
        tracer.prepareFor(TimelineMode.COMPARE, action = 0)
        launch { tracer.watch() }.join()
        clock = 5_000
        tracer.prepareFor(TimelineMode.COMPARE, action = 1)
        clock = 5_030
        launch { tracer.watch() }.join()

        assertEquals(listOf(0L, 0L), starts(), "оба запуска от нуля — видна разница длительности")
    }

    @Test
    fun chronologyModeKeepsOneRealTimeAxis() = runTest {
        tracer.prepareFor(TimelineMode.CHRONOLOGY, action = 0)
        launch { tracer.watch() }.join()
        clock = 7_000
        tracer.prepareFor(TimelineMode.CHRONOLOGY, action = 1)
        launch { tracer.watch() }.join()

        assertEquals(listOf(0L, 7_000L), starts(), "второе действие — когда нажали")
    }

    @Test
    fun firstActionStartsTimelineAnewInEveryMode() = runTest {
        TimelineMode.entries.forEach { mode ->
            launch { tracer.watch() }.join()
            tracer.prepareFor(mode, action = 0)
            assertEquals(emptyList<Long>(), starts(), "$mode")
        }
    }
}
