package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** По коду из отзыва находим карточку и тему — от этого зависит, уйдёт ли черновик отзыва. */
class FindCardTest {

    private val a2 = testTheory.topics[1]

    @Test
    fun topicCard() {
        assertEquals(a2 to a2.cards[1], testTheory.findCard("a2-2"))
    }

    @Test
    fun topicIntroHasIntroId() {
        val (topic, card) = testTheory.findCard("intro:a2")!!
        assertEquals(a2, topic)
        assertEquals(testTheory.introCard(a2), card)
    }

    @Test
    fun unknownIdIsNull() {
        assertNull(testTheory.findCard("нет-такой"))
    }
}
