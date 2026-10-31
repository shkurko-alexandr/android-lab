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
import shkurko.lab.coroutines.core.engine.model.ExperimentAction
import shkurko.lab.coroutines.core.engine.model.Scenario
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.progress.PracticeReader

/** Кнопка опыта без экрана: опыт «идёт», пока хозяин говорит, что занят. */
class ExperimentControlTest {

    private class FakeHost : ExperimentHost {
        val calls = mutableListOf<String>()
        var busy = false

        override fun prepare(scenario: Scenario, action: Int) {
            calls += "prepare ${scenario.id} $action"
        }

        override fun run(scenario: Scenario, action: Int) {
            calls += "run ${scenario.id} $action"
            busy = true
        }

        override fun isBusy() = busy

        override fun stop() {
            calls += "stop"
            busy = false
        }
    }

    private val host = FakeHost()
    private val one = Scenario("one", "Один", "", action = {})
    private val bell = Scenario(
        "bell",
        "Звонок",
        "",
        listOf(ExperimentAction("Ждать") {}, ExperimentAction("Позвонить") {}),
        Timeline(TimelineMode.CHRONOLOGY),
    )
    private val reader = PracticeReader(lesson = 1, ids = listOf("one", "bell"), withoutTimeline = emptySet())
    private val control = ExperimentControl(host, reader)
    private val marked = mutableListOf<String>()

    private fun TestScope.press(page: Int, scenario: Scenario, screen: CoroutineScope = this) = control.press(
        page,
        scenario,
        screen,
        markRan = { id, action, _ -> marked += "$id $action" },
        poll = { delay(16) },
    )

    @Test
    fun pressMarksProgressPreparesAndRunsThenWaitsForEnd() = runTest {
        val tab = press(1, one)
        testScheduler.runCurrent()

        assertEquals(PracticeReader.Tab.Timeline, tab)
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

        assertEquals(1, control.action(2), "кнопка предлагает «Позвонить»")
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
        assertEquals(0, control.action(2))
        assertNull(control.lastRun)
    }
}
