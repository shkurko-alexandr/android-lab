package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Номер карточки — в углу страницы и в отзыве: темы нумеруются сквозь разделы. */
class CardNumberTest {

    @Test
    fun cardIsTopicCardWithTopicsNumberedThroughParts() {
        assertEquals("2.3", testTheory.cardNumber("a2-3"))
        assertEquals("3.1", testTheory.cardNumber("b1-1"))
    }

    @Test
    fun topicIntroIsTopicNumber() {
        assertEquals("2", testTheory.cardNumber("intro:a2"))
    }

    @Test
    fun partShowsRangeOfItsTopicNumbers() {
        assertEquals(listOf("2 темы: 1–2", "1 тема: 3"), testTheory.parts.map(testTheory::topicsLabel))
    }

    @Test
    fun unknownIdIsNull() {
        assertNull(testTheory.cardNumber("нет-такой"))
    }
}
