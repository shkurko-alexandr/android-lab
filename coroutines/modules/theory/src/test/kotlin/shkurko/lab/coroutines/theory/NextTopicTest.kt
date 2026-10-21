package shkurko.lab.coroutines.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Куда ведут кнопки «Следующая тема» и «Продолжить». */
class NextTopicTest {

    private fun readAll(vararg topics: TheoryTopic) = topics.flatMap { it.cards }.map { it.id }.toSet()

    @Test
    fun `следующая тема — ближайшая непройденная после текущей`() {
        val (first, second, third) = theoryTopics
        assertEquals(third, nextUnreadTopic(first, readAll(second)))
    }

    @Test
    fun `после последней темы поиск идёт с начала`() {
        assertEquals(theoryTopics.first(), nextUnreadTopic(theoryTopics.last(), emptySet()))
    }

    @Test
    fun `всё прочитано — следующей темы нет`() {
        assertNull(nextUnreadTopic(theoryTopics.first(), readAll(*theoryTopics.toTypedArray())))
    }

    @Test
    fun `раздел пройден — предлагается следующий раздел`() {
        val first = theoryParts.first()
        val read = readAll(*first.topics.toTypedArray())
        assertNull(first.firstUnreadTopic(read))
        assertEquals(theoryParts[1], nextUnreadPart(first, read))
    }
}
