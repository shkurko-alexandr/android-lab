package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RouteTest {

    @Test
    fun `каждый экран разбирается из своей строки`() {
        val routes = listOf(
            Route.Home,
            Route.Theory,
            Route.Search,
            Route.Part(2),
            Route.Topic(5),
            Route.Topic(5, card = 0),
            Route.Lessons,
            Route.Lesson(4),
            Route.Lesson(4, experiment = 2),
        )
        routes.forEach { assertEquals(it, Route.parse(it.path)) }
    }

    @Test
    fun `строки как в стеке прошлых версий`() {
        assertEquals(Route.Topic(5, card = 2), Route.parse("theory/topic/5/2"))
        assertEquals(Route.Part(1), Route.parse("theory/part/1"))
    }

    @Test
    fun `незнакомая строка — не экран, а не падение`() {
        listOf("", "theory/part", "theory/part/x", "theory/0/part", "lesson/1/2/3", "lessons/1", "settings").forEach {
            assertNull(Route.parse(it), it)
        }
    }
}
