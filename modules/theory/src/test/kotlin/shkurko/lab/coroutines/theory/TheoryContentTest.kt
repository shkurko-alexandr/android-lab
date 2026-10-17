package shkurko.lab.coroutines.theory

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Проверяет содержимое теории. Главное — каждая карточка влезает в один экран телефона без прокрутки.
 *
 * Высоту карточки оцениваем грубо: сколько строк займёт каждый блок при ширине экрана ~411 dp.
 * Коэффициенты подобраны по скриншотам эмулятора. Если тест упал — сократи текст карточки.
 */
class TheoryContentTest {

    private val cards = theoryTopics.flatMap { it.cards }

    @Test
    fun `заголовки уникальны - на них завязан статус прочтения`() {
        val duplicates = cards.groupBy { it.id }.filterValues { it.size > 1 }.keys
        assertTrue(duplicates.isEmpty(), "Повторяются: $duplicates")
    }

    @Test
    fun `карточка влезает в экран`() {
        val tooTall = cards.map { it.title to estimatedHeightDp(it) }.filter { it.second > MAX_CARD_HEIGHT_DP }
        assertTrue(
            tooTall.isEmpty(),
            tooTall.joinToString("\n", prefix = "Выше $MAX_CARD_HEIGHT_DP dp:\n") { "${it.first}: ${it.second}" },
        )
    }

    @Test
    fun `код не шире экрана и не длиннее 7 строк`() {
        val problems = cards.flatMap { card ->
            val lines = card.code?.lines().orEmpty()
            buildList {
                if (lines.size > 7) add("${card.title}: ${lines.size} строк")
                lines.filter { it.length > MAX_CODE_WIDTH }.forEach { add("${card.title}: «$it» (${it.length})") }
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n", prefix = "\n"))
    }

    @Test
    fun `у каждой карточки есть аналогия, а уроки существуют`() {
        val problems = cards.flatMap { card ->
            buildList {
                if (card.analogy.isBlank()) add("${card.title}: нет аналогии")
                // список уроков живёт в :lessons; здесь проверяем только, что номер из плана (docs/ROADMAP.md)
                card.lessons.filter {
                    it.number !in 1..LAST_LESSON
                }.forEach { add("${card.title}: нет урока ${it.number}") }
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n", prefix = "\n"))
    }

    /** Сколько строк займёт текст, если в строку влезает [charsPerLine] символов. */
    private fun lines(text: String, charsPerLine: Int) = (text.length + charsPerLine - 1) / charsPerLine

    private fun estimatedHeightDp(card: TheoryCard): Int {
        val blocks = buildList {
            add(lines(card.title, 24) * 32 + (card.subtitle?.let { lines(it, 34) * 24 } ?: 0))
            add(card.definition.lines().sumOf { lines(it, 34) * 24 + 6 })
            add(lines(card.analogy, 34) * 20 + 24)
            card.code?.let { add(it.lines().size * 18 + 16) }
            if (card.lessons.isNotEmpty()) {
                add(
                    20 +
                        card.lessons.sumOf { link ->
                            16 + lines("Урок ${link.number} · скоро — ${link.focus}", 36) * 20 +
                                8
                        },
                )
            }
        }
        return blocks.sum() + (blocks.size - 1) * 12
    }

    private companion object {
        /** Высота области карточки на телефоне ~411 × 914 dp за вычетом панелей и отступов — с запасом. */
        const val MAX_CARD_HEIGHT_DP = 640
        const val MAX_CODE_WIDTH = 43
        const val LAST_LESSON = 21
    }
}
