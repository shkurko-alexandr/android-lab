package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TopicSlideTest {

    @Test
    fun nextTopicSlidesForwardPreviousSlidesBack() {
        assertEquals(1, topicSlide(Route.TheoryTopic(2), Route.TheoryTopic(3)))
        assertEquals(-1, topicSlide(Route.TheoryTopic(3), Route.TheoryTopic(2, card = 7)))
        assertEquals(-1, topicSlide(Route.ExperimentTopic(4), Route.ExperimentTopic(3, experiment = 5)))
        assertEquals(1, topicSlide(Route.Lesson(1), Route.Lesson(2)))
    }

    @Test
    fun otherScreenChangesAreNotSlid() {
        assertNull(topicSlide(Route.TheoryPart(0), Route.TheoryTopic(0)), "открыть тему из списка")
        assertNull(topicSlide(Route.TheoryTopic(0), Route.TheoryPart(0)), "назад к списку")
        assertNull(topicSlide(Route.TheoryTopic(5), Route.ExperimentTopic(2)), "ссылка на опыты с карточки")
        assertNull(topicSlide(Route.TheoryTopic(1), Route.TheoryTopic(1, card = 3)), "та же тема")
        assertNull(topicSlide(Route.ExperimentTopic(1), Route.Lesson(2)), "опыты и уроки — разные разделы")
    }
}
