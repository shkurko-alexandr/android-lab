package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RouteTest {

    @Test
    fun everyRouteParsesFromItsPath() {
        val routes = listOf(
            Route.Home,
            Route.Theory,
            Route.Search,
            Route.TheoryPart(2),
            Route.TheoryTopic(5),
            Route.TheoryTopic(5, card = 0),
            Route.ExperimentTopics,
            Route.ExperimentTopic(4),
            Route.ExperimentTopic(4, experiment = 2),
        )
        routes.forEach { assertEquals(it, Route.parse(it.path)) }
    }

    @Test
    fun pathsFromPreviousVersionsStack() {
        assertEquals(Route.TheoryTopic(5, card = 2), Route.parse("theory/topic/5/2"))
        assertEquals(Route.TheoryPart(1), Route.parse("theory/part/1"))
    }

    @Test
    fun unknownPathIsNullNotCrash() {
        listOf(
            "",
            "theory/part",
            "theory/part/x",
            "theory/0/part",
            "experiments/1/2/3",
            "experiment/1",
            "lesson/1",
            "settings",
        ).forEach {
            assertNull(Route.parse(it), it)
        }
    }
}
