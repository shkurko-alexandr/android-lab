package shkurko.lab.coroutines.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.firstUnreadTopic
import shkurko.lab.kit.theory.nextUnreadPart
import shkurko.lab.kit.theory.nextUnreadTopic

/** Куда ведут кнопки «Следующая тема» и «Продолжить». */
class NextTopicTest {

    private fun readAll(vararg topics: TheoryTopic) = topics.flatMap { it.cards }.map { it.id }.toSet()

    @Test
    fun `следующая тема — ближайшая непройденная после текущей`() {
        val (first, second, third) = coroutinesTheory.topics
        assertEquals(third, coroutinesTheory.nextUnreadTopic(first, readAll(second)))
    }

    @Test
    fun `после последней темы поиск идёт с начала`() {
        assertEquals(
            coroutinesTheory.topics.first(),
            coroutinesTheory.nextUnreadTopic(coroutinesTheory.topics.last(), emptySet()),
        )
    }

    @Test
    fun `всё прочитано — следующей темы нет`() {
        assertNull(
            coroutinesTheory.nextUnreadTopic(
                coroutinesTheory.topics.first(),
                readAll(*coroutinesTheory.topics.toTypedArray()),
            ),
        )
    }

    @Test
    fun `раздел пройден — предлагается следующий раздел`() {
        val first = coroutinesTheory.parts.first()
        val read = readAll(*first.topics.toTypedArray())
        assertNull(first.firstUnreadTopic(read))
        assertEquals(coroutinesTheory.parts[1], coroutinesTheory.nextUnreadPart(first, read))
    }
}
