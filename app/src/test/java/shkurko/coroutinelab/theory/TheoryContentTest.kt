package shkurko.coroutinelab.theory

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Проверяет, что каждая карточка влезает в один экран телефона без прокрутки.
 * Лимиты подобраны на эмуляторе (экран ~411 × 914 dp): если тест упал — сократи текст карточки.
 */
class TheoryContentTest {

    private val cards = theoryTopics.flatMap { it.cards }

    @Test
    fun `термины уникальны - на них завязан статус прочтения`() {
        val duplicates = cards.groupBy { it.id }.filterValues { it.size > 1 }.keys
        assertTrue("Повторяются: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun `тексты укладываются в лимиты`() {
        val problems = cards.flatMap { card ->
            buildList {
                if (card.term.length > MAX_TERM) add("term ${card.term.length} > $MAX_TERM")
                if ((card.translation?.length ?: 0) > MAX_TRANSLATION) add("translation > $MAX_TRANSLATION")
                if (card.definition.length > MAX_DEFINITION) add("definition ${card.definition.length} > $MAX_DEFINITION")
                if (card.analogy.length > MAX_ANALOGY) add("analogy ${card.analogy.length} > $MAX_ANALOGY")
                if (card.analogy.isBlank()) add("нет аналогии")
                card.code?.lines()?.let { lines ->
                    if (lines.size > MAX_CODE_LINES) add("code ${lines.size} строк > $MAX_CODE_LINES")
                    lines.filter { it.length > MAX_CODE_WIDTH }
                        .forEach { add("code: строка ${it.length} > $MAX_CODE_WIDTH: «$it»") }
                }
            }.map { "${card.term}: $it" }
        }
        assertTrue(problems.joinToString("\n", prefix = "\n"), problems.isEmpty())
    }

    @Test
    fun `номера уроков существуют`() {
        val wrong = cards.filter { card -> card.lessons.any { it !in 1..21 } }.map { it.term }
        assertTrue("Неверные номера уроков: $wrong", wrong.isEmpty())
    }

    private companion object {
        const val MAX_TERM = 50
        const val MAX_TRANSLATION = 50
        const val MAX_DEFINITION = 300
        const val MAX_ANALOGY = 110
        const val MAX_CODE_LINES = 7
        const val MAX_CODE_WIDTH = 44
    }
}
