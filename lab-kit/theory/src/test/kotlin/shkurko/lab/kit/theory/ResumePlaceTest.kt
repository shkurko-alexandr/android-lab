package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** «Продолжить» на главном: куда ведёт плашка теории и когда её нет. */
class ResumePlaceTest {

    private val a1 = testTheory.topics[0]
    private val a2 = testTheory.topics[1]
    private val b1 = testTheory.topics[2]

    private fun place(read: Set<String>, lastTopic: TheoryTopic?, lastCard: String? = null) =
        testTheory.resumePlace(read, lastTopic?.id) { topic -> lastCard.takeIf { topic == lastTopic } }

    @Test
    fun untouchedTheoryHasNothingToResume() {
        assertNull(place(emptySet(), lastTopic = null))
    }

    @Test
    fun finishedTheoryHasNothingToResume() {
        assertNull(place(a1.allIds + a2.allIds + b1.allIds, lastTopic = b1, lastCard = "b1-2"))
    }

    @Test
    fun resumesLastOpenedTopicOnItsCardEvenIfAnotherIsReadFurther() {
        assertEquals(ResumePlace(a1, 2), place(a1.ids(1, 2, 3) + b1.ids(1), lastTopic = a1, lastCard = "a1-3"))
    }

    @Test
    fun openedQuestionWithoutAnswerIsResumedToo() {
        // каверзный вопрос прочитан только после ответа: в теме ещё ничего не прочитано, но место уже есть
        assertEquals(ResumePlace(a2, 0), place(emptySet(), lastTopic = a2, lastCard = "a2-1"))
    }

    @Test
    fun openedStartScreenIsPlaceToo() {
        assertEquals(ResumePlace(a2, null), place(a1.ids(1), lastTopic = a2))
    }

    @Test
    fun finishedTopicLeadsToStartOfNextUnread() {
        assertEquals(ResumePlace(b1, null), place(a1.allIds + a2.allIds, lastTopic = a1, lastCard = "a1-5"))
    }

    @Test
    fun progressWithoutRememberedTopicResumesFurthestStarted() {
        assertEquals(ResumePlace(a2, 1), place(a1.ids(1) + a2.ids(1), lastTopic = null))
    }
}
