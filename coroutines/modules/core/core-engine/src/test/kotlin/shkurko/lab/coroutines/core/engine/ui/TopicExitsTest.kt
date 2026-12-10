package shkurko.lab.coroutines.core.engine.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TopicExitsTest {

    private val log = mutableListOf<String>()

    private fun exits(next: Boolean, hasCourseEnd: Boolean = true, endOnButton: Boolean = false) = TopicExits(
        back = { log += "back" },
        nextTopic = if (next) ({ log += "next" }) else null,
        previousTopic = null,
        hasCourseEnd = hasCourseEnd,
        endOnButton = endOnButton,
    )

    @Test
    fun forwardGoesToNextTopicWhenThereIsOne() {
        exits(next = true).toNext(byGesture = true) { log += "end" }
        assertEquals(listOf("next"), log)
    }

    @Test
    fun gesturePastLastExperimentTopicOpensCourseEnd() {
        exits(next = false).toNext(byGesture = true) { log += "end" }
        assertEquals(listOf("end"), log)
    }

    @Test
    fun topicWithoutCourseEndGoesBackPastLastTopic() {
        exits(next = false, hasCourseEnd = false).toNext(byGesture = true) { log += "end" }
        assertEquals(listOf("back"), log)
    }

    @Test
    fun buttonPastLastLessonOpensCourseEndToo() {
        exits(next = false, endOnButton = true).toNext(byGesture = false) { log += "end" }
        assertEquals(listOf("end"), log)
    }

    @Test
    fun buttonPastLastTopicGoesBack() {
        exits(next = false).toNext(byGesture = false) { log += "end" }
        assertEquals(listOf("back"), log)
    }

    @Test
    fun backFromFirstTopicLeavesTopic() {
        exits(next = false).toPrevious()
        assertEquals(listOf("back"), log)
    }
}
