package shkurko.lab.kit.shell

import androidx.navigation3.runtime.NavKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LabNavigatorTest {

    private val stack = mutableListOf<NavKey>(Route.Home, Route.Theory)
    private val nav = LabNavigator(stack)

    @Test
    fun backPopsScreenButNeverTheLast() {
        nav.open(Route.TheoryPart(0))
        nav.back()
        assertEquals(listOf(Route.Home, Route.Theory), stack)
        nav.back()
        nav.back()
        assertEquals(listOf(Route.Home), stack, "главный остаётся: пустой стек NavDisplay не нарисует")
    }

    @Test
    fun backToScreenPopsEverythingAboveIt() {
        nav.open(Route.TheoryPart(0))
        nav.open(Route.TheoryTopic(3))
        nav.backTo(Route.Theory)
        assertEquals(listOf(Route.Home, Route.Theory), stack)
    }

    @Test
    fun backToMissingScreenBreaksNothing() {
        nav.open(Route.TheoryPart(0))
        nav.backTo(Route.TheoryPart(5))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(0)), stack)
    }

    @Test
    fun nextTopicInSamePartDoesNotGrowStack() {
        nav.open(Route.TheoryPart(0))
        nav.open(Route.TheoryTopic(0))
        nav.showTopic(Route.TheoryPart(0), Route.TheoryTopic(1))
        nav.showTopic(Route.TheoryPart(0), Route.TheoryTopic(2))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(0), Route.TheoryTopic(2)), stack)
    }

    @Test
    fun nextTopicInAnotherPartHasItsPartBelow() {
        nav.open(Route.TheoryPart(0))
        nav.open(Route.TheoryTopic(2))
        nav.showTopic(Route.TheoryPart(1), Route.TheoryTopic(3))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(1), Route.TheoryTopic(3)), stack)
    }

    @Test
    fun nextTopicAfterSearchPutsPartBelowTopic() {
        nav.open(Route.Search)
        nav.open(Route.TheoryTopic(4, 1))
        nav.showTopic(Route.TheoryPart(1), Route.TheoryTopic(5))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(1), Route.TheoryTopic(5)), stack)
    }

    @Test
    fun previousTopicInAnotherPartHasItsPartBelow() {
        nav.open(Route.TheoryPart(1))
        nav.open(Route.TheoryTopic(3))
        nav.showTopic(Route.TheoryPart(0), Route.TheoryTopic(2, card = 4))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(0), Route.TheoryTopic(2, card = 4)), stack)
    }

    @Test
    fun experimentsFromTheoryEndSitOnHome() {
        nav.open(Route.TheoryPart(1))
        nav.open(Route.TheoryTopic(5))
        nav.showOverHome(Route.ExperimentTopics)
        assertEquals(listOf(Route.Home, Route.ExperimentTopics), stack)
    }
}
