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
        nav.showNeighbour(Route.TheoryTopic(1), Route.TheoryPart(0))
        nav.showNeighbour(Route.TheoryTopic(2), Route.TheoryPart(0))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(0), Route.TheoryTopic(2)), stack)
    }

    @Test
    fun nextTopicInAnotherPartHasItsPartBelow() {
        nav.open(Route.TheoryPart(0))
        nav.open(Route.TheoryTopic(2))
        nav.showNeighbour(Route.TheoryTopic(3), Route.TheoryPart(1))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(1), Route.TheoryTopic(3)), stack)
    }

    @Test
    fun nextTopicAfterSearchGoesBackToSearch() {
        nav.open(Route.Search)
        nav.open(Route.TheoryTopic(4, 1))
        nav.showNeighbour(Route.TheoryTopic(5), Route.TheoryPart(1))
        assertEquals(listOf(Route.Home, Route.Theory, Route.Search, Route.TheoryTopic(5)), stack)
    }

    @Test
    fun previousTopicInAnotherPartHasItsPartBelow() {
        nav.open(Route.TheoryPart(1))
        nav.open(Route.TheoryTopic(3))
        nav.showNeighbour(Route.TheoryTopic(2, card = 4), Route.TheoryPart(0))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(0), Route.TheoryTopic(2, card = 4)), stack)
    }

    @Test
    fun lessonsOpenedFromSearchDoNotGrowStack() {
        val fromSearch = mutableListOf<NavKey>(Route.Home, Route.Search, Route.Lesson(5))
        val nav = LabNavigator(fromSearch)
        nav.showNeighbour(Route.Lesson(6), Route.LessonModule(2))
        nav.showNeighbour(Route.Lesson(7), Route.LessonModule(3))
        nav.showNeighbour(Route.Lesson(8), Route.LessonModule(3))
        assertEquals(listOf(Route.Home, Route.Search, Route.Lesson(8)), fromSearch)
    }

    @Test
    fun nextPartReplacesPartWhereverItWasOpenedFrom() {
        nav.open(Route.Search)
        nav.open(Route.TheoryPart(0))
        nav.replace(Route.TheoryPart(1))
        assertEquals(listOf(Route.Home, Route.Theory, Route.Search, Route.TheoryPart(1)), stack)
    }

    @Test
    fun showListGoesBackToItOrOpensItWhenMissing() {
        nav.open(Route.TheoryPart(0))
        nav.open(Route.TheoryTopic(1))
        nav.showList(Route.TheoryPart(0))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(0)), stack)
        nav.showList(Route.LessonModule(1))
        assertEquals(listOf(Route.Home, Route.Theory, Route.TheoryPart(0), Route.LessonModule(1)), stack)
    }
}
