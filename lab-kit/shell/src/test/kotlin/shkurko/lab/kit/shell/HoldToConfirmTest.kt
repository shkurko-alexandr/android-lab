package shkurko.lab.kit.shell

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HoldToConfirmTest {
    private val ticks = mutableListOf<Int>()
    private var done = false

    @Test
    fun holdingSixSecondsCountsDownThenConfirms() = runTest {
        launch { holdToConfirm(6, { ticks += it }) { done = true } }
        advanceTimeBy(5_999)
        assertFalse(done, "секунды ещё не прошли")
        advanceTimeBy(1)
        runCurrent()
        assertTrue(done)
        assertEquals(listOf(6, 5, 4, 3, 2, 1), ticks)
    }

    @Test
    fun releaseBeforeTheEndDoesNothing() = runTest {
        val hold = launch { holdToConfirm(6, { ticks += it }) { done = true } }
        advanceTimeBy(3_500)
        hold.cancel() // отпустил палец
        advanceTimeBy(10_000)
        assertFalse(done)
        assertEquals(listOf(6, 5, 4, 3), ticks)
    }
}
