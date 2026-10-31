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
import shkurko.lab.coroutines.core.engine.model.TopicPage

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
    private val control = ExperimentControl(host)
    private val marked = mutableListOf<String>()

    private fun TestScope.press(index: Int, experiment: Experiment, screen: CoroutineScope = this) = control.press(
        index,
        experiment,
        screen,
        markRan = { step -> marked += "${experiment.id} $step" },
        poll = { delay(16) },
    )

    /** Опыт запустился и кончился: сначала шаг доходит до хозяина (тот «занят»), потом хозяин освобождается. */
    private fun TestScope.finish() {
        testScheduler.runCurrent()
        host.busy = false
        testScheduler.advanceTimeBy(100)
    }

    @Test
    fun pressMarksProgressPreparesAndRunsThenWaitsForEnd() = runTest {
        press(0, one)
        testScheduler.runCurrent()

        assertEquals(listOf("one 0"), marked)
        assertEquals(listOf("prepare one 0", "run one 0"), host.calls)
        assertTrue(control.running)
        assertFalse(control.enabled(0, one), "пока опыт идёт — «Идёт…», второе нажатие не смешает запуски")

        finish()
        assertFalse(control.running, "опыт кончился — кнопка вернулась")
        assertTrue(control.enabled(0, one))
    }

    @Test
    fun buttonOffersStepsInOrderThenStartsOver() = runTest {
        press(1, bell)
        testScheduler.runCurrent()
        assertEquals(1, control.step(1), "после «Ждать» — «Позвонить»")
        press(1, bell)
        finish()
        assertEquals(0, control.step(1), "после последнего шага — снова первый")
        assertEquals(listOf("bell 0", "bell 1"), marked)
    }

    @Test
    fun secondStepOfChronologyIsAvailableWhileFirstRuns() = runTest {
        press(1, bell)
        testScheduler.runCurrent()

        assertTrue(control.enabled(1, bell), "звонить нужно, пока первый шаг ещё ждёт")
        assertTrue(control.enabled(0, one), "соседний опыт не идёт — его кнопка доступна")
        finish()
    }

    @Test
    fun traceIsShownOnlyOnPageOfLastRunExperiment() = runTest {
        press(1, bell)
        finish()

        assertTrue(control.showsTrace(TopicPage.Experiment(1)))
        assertFalse(control.showsTrace(TopicPage.Experiment(0)), "таймлайн чужого опыта сбивал бы с толку")
        assertFalse(control.showsTrace(TopicPage.Intro))
    }

    @Test
    fun leavingPageOfRunningExperimentStopsIt() = runTest {
        press(0, one)
        testScheduler.runCurrent()

        control.onPage(TopicPage.Experiment(0))
        assertTrue(control.running, "та же страница — опыт идёт дальше")
        control.onPage(TopicPage.Experiment(1))
        assertFalse(control.running)
        assertEquals("stop", host.calls.last())
    }

    @Test
    fun recreatedScreenFollowsExperimentStartedBeforeRotation() = runTest {
        val oldScreen = CoroutineScope(coroutineContext + Job())
        press(0, one, oldScreen)
        testScheduler.runCurrent()
        oldScreen.cancel() // поворот: scope старого экрана умер, а с ним и слежка за концом опыта

        // новый экран: scope старого умер вместе с ним, слежку за концом начинает новый
        control.resume(this) { delay(16) }
        finish()
        assertFalse(control.running)
    }

    @Test
    fun resetForgetsStepsAndLastRun() = runTest {
        press(1, bell)
        finish()

        control.reset()
        assertEquals(0, control.step(1))
        assertNull(control.lastRun)
    }
}
