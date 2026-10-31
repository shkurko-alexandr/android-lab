package shkurko.lab.coroutines.core.engine.run

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader

/** Кнопка опыта без экрана: опыт «идёт», пока хозяин говорит, что занят. */
class ExperimentControlTest {

    private class FakeHost : ExperimentHost {
        val calls = mutableListOf<String>()
        var busy = false

        override fun prepare(experiment: Experiment, step: Int) {
            calls += "prepare ${experiment.id} $step"
        }

        override fun run(experiment: Experiment, step: Int) {
            calls += "run ${experiment.id} $step"
            busy = true
        }

        override fun isBusy() = busy

        override fun stop() {
            calls += "stop"
            busy = false
        }
    }

    private val host = FakeHost()
    private val one = Experiment("one", "Один", "", run = {})
    private val bell = Experiment(
        "bell",
        "Звонок",
        "",
        listOf(ExperimentStep("Ждать") {}, ExperimentStep("Позвонить") {}),
        Timeline(TimelineMode.CHRONOLOGY),
    )
    private val reader = ExperimentTopicReader(topic = 1, ids = listOf("one", "bell"), withoutTimeline = emptySet())
    private val control = ExperimentControl(host, reader)
    private val marked = mutableListOf<String>()

    private fun TestScope.press(page: Int, experiment: Experiment, screen: CoroutineScope = this) = control.press(
        page,
        experiment,
        screen,
        markRan = { id, step, _ -> marked += "$id $step" },
        poll = { delay(16) },
    )

    @Test
    fun pressMarksProgressPreparesAndRunsThenWaitsForEnd() = runTest {
        val tab = press(1, one)
        testScheduler.runCurrent()

        assertEquals(ExperimentTopicReader.Tab.Timeline, tab)
        assertEquals(listOf("one 0"), marked)
        assertEquals(listOf("prepare one 0", "run one 0"), host.calls)
        assertTrue(control.running)
        assertFalse(control.enabled(1, one), "пока опыт идёт — «Идёт…», второе нажатие не смешает запуски")

        host.busy = false
        testScheduler.advanceTimeBy(100)
        assertFalse(control.running, "опыт кончился — кнопка вернулась")
        assertTrue(control.enabled(1, one))
    }

    @Test
    fun secondStepOfChronologyIsAvailableWhileFirstRuns() = runTest {
        press(2, bell)
        testScheduler.runCurrent()

        assertEquals(1, control.step(2), "кнопка предлагает «Позвонить»")
        assertTrue(control.enabled(2, bell), "звонить нужно, пока первый шаг ещё ждёт")
        host.busy = false
        testScheduler.advanceTimeBy(100)
    }

    @Test
    fun leavingPageOfRunningExperimentStopsIt() = runTest {
        press(1, one)
        testScheduler.runCurrent()

        control.onPage(1)
        assertTrue(control.running, "та же страница — опыт идёт дальше")
        control.onPage(2)
        assertFalse(control.running)
        assertEquals("stop", host.calls.last())
    }

    @Test
    fun recreatedScreenFollowsExperimentStartedBeforeRotation() = runTest {
        val oldScreen = CoroutineScope(coroutineContext + Job())
        press(1, one, oldScreen)
        testScheduler.runCurrent()
        oldScreen.cancel() // поворот: scope старого экрана умер, а с ним и слежка за концом опыта

        // новый экран: scope старого умер вместе с ним, слежку за концом начинает новый
        control.resume(this) { delay(16) }
        host.busy = false
        testScheduler.advanceTimeBy(100)
        assertFalse(control.running)
    }

    @Test
    fun resetForgetsStepsAndLastRun() = runTest {
        press(2, bell)
        testScheduler.runCurrent()
        host.busy = false
        testScheduler.advanceTimeBy(100)

        control.reset()
        assertEquals(0, control.step(2))
        assertNull(control.lastRun)
    }
}
