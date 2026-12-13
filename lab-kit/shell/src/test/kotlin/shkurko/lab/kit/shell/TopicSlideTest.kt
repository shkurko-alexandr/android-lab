package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TopicSlideTest {

    @Test
    fun nextTopicSlidesForwardPreviousSlidesBack() {
        assertEquals(1, topicSlide(Route.TheoryTopic(2), Route.TheoryTopic(3)))
        assertEquals(-1, topicSlide(Route.TheoryTopic(3), Route.TheoryTopic(2, card = 7)))
        assertEquals(1, topicSlide(Route.Lesson(1), Route.Lesson(2)))
        assertEquals(-1, topicSlide(Route.Lesson(4), Route.Lesson(3, step = 5)))
    }

    @Test
    fun otherScreenChangesAreNotSlid() {
        assertNull(topicSlide(Route.TheoryPart(0), Route.TheoryTopic(0)), "открыть тему из списка")
        assertNull(topicSlide(Route.TheoryTopic(0), Route.TheoryPart(0)), "назад к списку")
        assertNull(topicSlide(Route.TheoryTopic(5), Route.Lesson(6)), "ссылка на урок с карточки")
        assertNull(topicSlide(Route.TheoryTopic(1), Route.TheoryTopic(1, card = 3)), "та же тема")
    }
}
