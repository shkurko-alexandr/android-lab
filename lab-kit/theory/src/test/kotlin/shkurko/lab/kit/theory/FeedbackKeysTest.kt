package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Сброс раздела забывает оценки его карточек и стартовых экранов тем — по тем же кодам, под которыми их ставят. */
class FeedbackKeysTest {

    @Test
    fun partKeysAreItsCardsAndTopicIntros() {
        val (a1, a2) = testTheory.parts[0].topics
        assertEquals(
            a1.allIds + a2.allIds + setOf("intro:a1", "intro:a2"),
            testTheory.parts[0].feedbackKeys,
        )
    }

    @Test
    fun introKeyIsIdOfIntroCardThatGetsRated() {
        val topic = testTheory.topics.first()
        assertEquals(testTheory.introCard(topic).id, topic.introCardId)
    }

    @Test
    fun theoryKeysCoverAllParts() {
        assertEquals(testTheory.parts.flatMap { it.feedbackKeys }.toSet(), testTheory.feedbackKeys)
    }
}
