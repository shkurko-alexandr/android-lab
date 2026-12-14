package shkurko.lab.kit.designsystem.component

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TopicExitsTest {

    private val log = mutableListOf<String>()

    private fun exits(next: Boolean = false, previous: Boolean = false) = TopicExits(
        back = { log += "back" },
        list = { log += "list" },
        nextTopic = if (next) ({ log += "next" }) else null,
        previousTopic = if (previous) ({ log += "previous" }) else null,
    )

    @Test
    fun forwardGoesToNextTopicWhenThereIsOne() {
        exits(next = true).toNext { log += "end" }
        assertEquals(listOf("next"), log)
    }

    @Test
    fun forwardPastLastTopicGoesWhereCallerSays() {
        exits().toNext { log += "end" }
        assertEquals(listOf("end"), log)
    }

    @Test
    fun backGoesToPreviousTopicWhenThereIsOne() {
        exits(previous = true).toPrevious { log += "start" }
        assertEquals(listOf("previous"), log)
    }

    @Test
    fun backFromFirstTopicGoesWhereCallerSays() {
        exits().toPrevious { log += "start" }
        assertEquals(listOf("start"), log)
    }
}
