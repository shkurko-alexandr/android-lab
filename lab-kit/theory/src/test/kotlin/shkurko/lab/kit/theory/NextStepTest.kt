package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Куда ведут кнопка под списком тем раздела и «дальше» с последней карточки темы. */
class NextStepTest {

    private val partA = testTheory.parts[0]
    private val partB = testTheory.parts[1]
    private val a1 = testTheory.topics[0]
    private val a2 = testTheory.topics[1]
    private val b1 = testTheory.topics[2]

    @Test
    fun partContinuesWithItsFirstUnreadTopic() {
        assertEquals(NextStep.OpenTopic(a2), testTheory.continueFrom(partA, a1.allIds))
    }

    @Test
    fun finishedPartContinuesWithNextUnreadPart() {
        assertEquals(NextStep.OpenPart(partB), testTheory.continueFrom(partA, a1.allIds + a2.allIds))
        assertEquals(NextStep.OpenPart(partA), testTheory.continueFrom(partB, b1.allIds), "после последнего — с начала")
    }

    @Test
    fun finishedTheoryHasNothingToContinue() {
        assertNull(testTheory.continueFrom(partA, a1.allIds + a2.allIds + b1.allIds))
    }

    @Test
    fun lastCardLeadsToNextTopicByGestureAndByButton() {
        assertEquals(AfterTopic.OpenNext(a2), testTheory.afterTopic(a1, byGesture = true))
        assertEquals(AfterTopic.OpenNext(a2), testTheory.afterTopic(a1, byGesture = false))
    }

    @Test
    fun lastTopicEndsWithFinaleByGestureAndTopicListByButton() {
        assertEquals(AfterTopic.Finale, testTheory.afterTopic(b1, byGesture = true))
        assertEquals(AfterTopic.TopicList, testTheory.afterTopic(b1, byGesture = false))
    }
}
