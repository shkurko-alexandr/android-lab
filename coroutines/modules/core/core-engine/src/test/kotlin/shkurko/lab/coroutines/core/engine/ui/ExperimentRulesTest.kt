package shkurko.lab.coroutines.core.engine.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Experiment

/** Правила страницы опыта, которые решает не Composable: вкладки и вид кнопки шага. */
class ExperimentRulesTest {

    private val withTimeline = Experiment("a", "A", "", run = {})
    private val logOnly = Experiment("b", "B", "", timeline = null, run = {})

    @Test
    fun experimentWithoutTimelineHasNoTimelineTabAndRunOpensLog() {
        assertEquals(listOf(Tab.Code, Tab.Timeline, Tab.Log), withTimeline.tabs)
        assertEquals(Tab.Timeline, withTimeline.tabAfterRun(from = Tab.Code))
        assertEquals(listOf(Tab.Code, Tab.Log), logOnly.tabs)
        assertEquals(Tab.Log, logOnly.tabAfterRun(from = Tab.Code))
        // таймлайн был открыт на соседнем опыте — здесь его нет, показываем лог
        assertEquals(Tab.Log, logOnly.shown(Tab.Timeline))
        assertEquals(Tab.Code, logOnly.shown(Tab.Code))
    }

    @Test
    fun runFromLogOrTimelineStaysOnThatTab() {
        // в опытах на гонки смотрят, как пишется лог: запуск со вкладки «Лог» не уводит на таймлайн
        assertEquals(Tab.Log, withTimeline.tabAfterRun(from = Tab.Log))
        assertEquals(Tab.Timeline, withTimeline.tabAfterRun(from = Tab.Timeline))
        // таймлайн выбран на соседнем опыте, а у этого его нет — лог
        assertEquals(Tab.Log, logOnly.tabAfterRun(from = Tab.Timeline))
    }

    @Test
    fun secondStepLooksDifferentAndCancelIsRed() {
        assertEquals(StepStyle.Primary, StepStyle.of(step = 0, cancels = false))
        assertEquals(StepStyle.Alternative, StepStyle.of(step = 1, cancels = false))
        assertEquals(StepStyle.Cancel, StepStyle.of(step = 1, cancels = true))
    }
}
