package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Номер в заголовке шторки отзыва: «Оцените карточку 1.2.3». */
class CardNumberTest {

    @Test
    fun cardIsPartTopicCard() {
        assertEquals("1.2.3", testTheory.cardNumber("a2-3"))
        assertEquals("2.1.1", testTheory.cardNumber("b1-1"))
    }

    @Test
    fun topicIntroIsPartTopic() {
        assertEquals("1.2", testTheory.cardNumber("intro:a2"))
    }

    @Test
    fun unknownIdIsNull() {
        assertNull(testTheory.cardNumber("нет-такой"))
    }
}
