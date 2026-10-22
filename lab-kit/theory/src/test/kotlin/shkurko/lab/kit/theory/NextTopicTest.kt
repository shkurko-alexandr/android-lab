package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Куда ведут кнопки «Следующая тема» и «Продолжить» на списке тем. */
class NextTopicTest {

    private val a1 = testTheory.topics[0]
    private val a2 = testTheory.topics[1]
    private val b1 = testTheory.topics[2]

    private fun readAll(vararg topics: TheoryTopic) = topics.flatMap { it.allIds }.toSet()

    @Test
    fun `следующая тема — ближайшая непройденная после текущей`() {
        assertEquals(b1, testTheory.nextUnreadTopic(a1, readAll(a2)))
    }

    @Test
    fun `после последней темы поиск идёт с начала`() {
        assertEquals(a1, testTheory.nextUnreadTopic(b1, emptySet()))
    }

    @Test
    fun `всё прочитано — следующей темы нет`() {
        assertNull(testTheory.nextUnreadTopic(a1, readAll(a1, a2, b1)))
    }

    @Test
    fun `раздел пройден — предлагается следующий раздел`() {
        val first = testTheory.parts.first()
        val read = readAll(a1, a2)
        assertNull(first.firstUnreadTopic(read))
        assertEquals(testTheory.parts[1], testTheory.nextUnreadPart(first, read))
    }
}

/** «Следующая тема» с последней карточки — следующая по порядку, пройдена она или нет. */
class NextTopicInOrderTest {

    private val a1 = testTheory.topics[0]
    private val a2 = testTheory.topics[1]
    private val b1 = testTheory.topics[2]

    @Test
    fun `следующая по порядку внутри раздела`() {
        assertEquals(a2, testTheory.nextTopic(a1))
    }

    @Test
    fun `в конце раздела — первая тема следующего`() {
        assertEquals(b1, testTheory.nextTopic(a2))
    }

    @Test
    fun `последняя тема теории — дальше ничего`() {
        assertNull(testTheory.nextTopic(b1))
    }
}
