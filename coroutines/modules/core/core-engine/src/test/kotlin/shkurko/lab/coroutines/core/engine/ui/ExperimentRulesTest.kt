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
        assertEquals(Tab.Timeline, withTimeline.tabAfterRun)
        assertEquals(listOf(Tab.Code, Tab.Log), logOnly.tabs)
        assertEquals(Tab.Log, logOnly.tabAfterRun)
        // таймлайн был открыт на соседнем опыте — здесь его нет, показываем лог
        assertEquals(Tab.Log, logOnly.shown(Tab.Timeline))
        assertEquals(Tab.Code, logOnly.shown(Tab.Code))
    }

    @Test
    fun secondStepLooksDifferentAndCancelIsRed() {
        assertEquals(StepStyle.Primary, StepStyle.of(step = 0, cancels = false))
        assertEquals(StepStyle.Alternative, StepStyle.of(step = 1, cancels = false))
        assertEquals(StepStyle.Cancel, StepStyle.of(step = 1, cancels = true))
    }
}
