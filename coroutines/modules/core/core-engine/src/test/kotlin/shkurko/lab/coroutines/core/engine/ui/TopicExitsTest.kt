package shkurko.lab.coroutines.core.engine.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TopicExitsTest {

    private val log = mutableListOf<String>()

    private fun exits(next: Boolean) = TopicExits(
        back = { log += "back" },
        list = { log += "list" },
        home = { log += "home" },
        nextTopic = if (next) ({ log += "next" }) else null,
        previousTopic = null,
    )

    @Test
    fun forwardGoesToNextTopicWhenThereIsOne() {
        exits(next = true).toNext { log += "end" }
        assertEquals(listOf("next"), log)
    }

    @Test
    fun forwardPastLastLessonOpensCourseEnd() {
        exits(next = false).toNext { log += "end" }
        assertEquals(listOf("end"), log)
    }

    @Test
    fun backFromFirstTopicLeavesTopic() {
        exits(next = false).toPrevious()
        assertEquals(listOf("back"), log)
    }
}
