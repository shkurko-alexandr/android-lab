package shkurko.lab.kit.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EdgeSwipeTest {

    private val moves = mutableListOf<Boolean>()
    private val edge = EdgeSwipe(threshold = 100f) { moves += it }

    private fun swipe(vararg leftovers: Float, source: NestedScrollSource = NestedScrollSource.UserInput) {
        leftovers.forEach { edge.onPostScroll(Offset.Zero, Offset(it, 0f), source) }
        runBlocking { edge.onPostFling(Velocity.Zero, Velocity.Zero) }
    }

    @Test
    fun pullRightPastStartGoesBackPullLeftPastEndGoesForward() {
        swipe(60f, 60f)
        swipe(-150f)
        assertEquals(listOf(false, true), moves)
    }

    @Test
    fun shortPullDoesNothingAndIsForgottenAfterRelease() {
        swipe(60f)
        swipe(60f)
        assertEquals(emptyList<Boolean>(), moves, "два коротких свайпа не складываются в один длинный")
    }

    @Test
    fun pagerOwnAnimationIsNotASwipe() {
        swipe(500f, source = NestedScrollSource.SideEffect)
        assertEquals(emptyList<Boolean>(), moves)
    }
}
