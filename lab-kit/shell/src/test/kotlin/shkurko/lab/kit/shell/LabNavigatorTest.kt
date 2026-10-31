package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LabNavigatorTest {

    /** Запоминает, состояние каких экранов забыли. */
    private class FakeStateHolder : SaveableStateHolder {
        val removed = mutableListOf<Any>()

        @Composable
        override fun SaveableStateProvider(key: Any, content: @Composable () -> Unit) = content()

        override fun removeState(key: Any) {
            removed += key
        }
    }

    private val states = FakeStateHolder()
    private val stack = mutableStateListOf("home", "theory")
    private val nav = LabNavigator(stack, states)

    @Test
    fun backPopsScreenAndForgetsItsState() {
        nav.open(Route.TheoryPart(0))
        nav.back()
        assertEquals(listOf("home", "theory"), stack)
        assertEquals(listOf<Any>("theory/part/0"), states.removed)
    }

    @Test
    fun backToScreenPopsEverythingAboveIt() {
        nav.open(Route.TheoryPart(0))
        nav.open(Route.TheoryTopic(3))
        nav.backTo(Route.Theory)
        assertEquals(listOf("home", "theory"), stack)
    }

    @Test
    fun backToMissingScreenBreaksNothing() {
        nav.open(Route.TheoryPart(0))
        nav.backTo(Route.TheoryPart(5))
        assertEquals(listOf("home", "theory", "theory/part/0"), stack)
    }

    @Test
    fun nextTopicInSamePartDoesNotGrowStack() {
        nav.open(Route.TheoryPart(0))
        nav.open(Route.TheoryTopic(0))
        nav.showNextTopic(Route.TheoryPart(0), Route.TheoryTopic(1))
        nav.showNextTopic(Route.TheoryPart(0), Route.TheoryTopic(2))
        assertEquals(listOf("home", "theory", "theory/part/0", "theory/topic/2"), stack)
    }

    @Test
    fun nextTopicInAnotherPartHasItsPartBelow() {
        nav.open(Route.TheoryPart(0))
        nav.open(Route.TheoryTopic(2))
        nav.showNextTopic(Route.TheoryPart(1), Route.TheoryTopic(3))
        assertEquals(listOf("home", "theory", "theory/part/1", "theory/topic/3"), stack)
    }

    @Test
    fun nextTopicAfterSearchPutsPartBelowTopic() {
        nav.open(Route.Search)
        nav.open(Route.TheoryTopic(4, 1))
        nav.showNextTopic(Route.TheoryPart(1), Route.TheoryTopic(5))
        assertEquals(listOf("home", "theory", "theory/part/1", "theory/topic/5"), stack)
    }
}
