package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import shkurko.lab.kit.designsystem.component.TopicExits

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

    private fun leaveLastCard(hasNext: Boolean, byGesture: Boolean): List<String> {
        val log = mutableListOf<String>()
        val exits = TopicExits(
            back = { log += "back" },
            list = { log += "list" },
            nextTopic = if (hasNext) ({ log += "next" }) else null,
            previousTopic = null,
        )
        exits.afterLastCard(byGesture) { log += "finale" }
        return log
    }

    @Test
    fun lastCardLeadsToNextTopicByGestureAndByButton() {
        assertEquals(listOf("next"), leaveLastCard(hasNext = true, byGesture = true))
        assertEquals(listOf("next"), leaveLastCard(hasNext = true, byGesture = false))
    }

    @Test
    fun lastTopicEndsWithFinaleByGestureAndLeavesTopicByButton() {
        assertEquals(listOf("finale"), leaveLastCard(hasNext = false, byGesture = true))
        assertEquals(listOf("back"), leaveLastCard(hasNext = false, byGesture = false))
    }
}
