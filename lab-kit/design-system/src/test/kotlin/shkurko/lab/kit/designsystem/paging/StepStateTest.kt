package shkurko.lab.kit.designsystem.paging

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StepStateTest {

    private fun states(current: Int, finished: Boolean = false) = List(4) { step ->
        stepState(step, current, finished, isDone = { it == 0 }, isStarted = { it <= 1 })
    }

    @Test
    fun eachStepShowsItsProgress() {
        assertEquals(
            listOf(StepState.Done, StepState.Started, StepState.Ahead, StepState.Current),
            states(current = 3),
        )
    }

    @Test
    fun openStepIsCurrentEvenWhenDoneOrStarted() {
        assertEquals(StepState.Current, states(current = 0)[0])
        assertEquals(StepState.Current, states(current = 1)[1])
    }

    @Test
    fun finishedTopicFlashesWholeBar() {
        assertEquals(List(4) { StepState.Current }, states(current = 3, finished = true))
    }

    @Test
    fun longTopicShowsShareOfDoneSteps() {
        assertEquals(0.25f, doneShare(total = 24, finished = false) { it < 6 })
        assertEquals(1f, doneShare(total = 24, finished = true) { it < 6 })
    }
}
