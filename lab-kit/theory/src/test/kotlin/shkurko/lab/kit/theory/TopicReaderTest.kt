package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Правила чтения темы: страница 0 — стартовый экран, карточка `i` — страница `i + 1`. */
class TopicReaderTest {

    private val topic = testTopic("t", 5)
    private val reader = TopicReader(topic)

    @Test
    fun `тема открывается со стартового экрана, из поиска — на карточке`() {
        assertEquals(0, reader.initialPage(null))
        assertEquals(3, reader.initialPage(2))
    }

    @Test
    fun `карточка по странице, на стартовом экране — нет`() {
        assertNull(reader.card(0))
        assertEquals(topic.cards[0], reader.card(1))
        assertEquals(topic.cards.last(), reader.card(reader.lastPage))
    }

    // --- «Продолжить» ---

    @Test
    fun `продолжить — на последнюю открытую карточку`() {
        assertEquals(3, reader.startPage(topic.ids(1, 2, 3), lastCardId = "t-3"))
    }

    @Test
    fun `продолжить без запомненного места — на первую непрочитанную, а не на первую`() {
        // баг 2026-10-22: тема, начатая на старой версии, открывалась с первой карточки
        assertEquals(3, reader.startPage(topic.ids(1, 2), lastCardId = null))
    }

    @Test
    fun `новая тема — с первой карточки`() {
        assertEquals(1, reader.startPage(emptySet(), lastCardId = null))
    }

    @Test
    fun `пройденная тема — повторить с первой карточки, даже если место запомнено`() {
        assertEquals(1, reader.startPage(topic.allIds, lastCardId = "t-4"))
    }

    @Test
    fun `место из другой темы не путает — как будто его нет`() {
        assertEquals(2, reader.startPage(topic.ids(1), lastCardId = "other-3"))
    }

    @Test
    fun `место в теме — дальняя открытая карточка, листание назад его не сдвигает`() {
        // баг 2026-10-22: дошёл до 4-й, вернулся тапами к старту — «Продолжить» вёл на 1-ю
        assertEquals("t-4", reader.placeAfter(stored = null, page = 4))
        assertEquals("t-4", reader.placeAfter(stored = "t-4", page = 3))
        assertEquals("t-4", reader.placeAfter(stored = "t-4", page = 1))
        assertEquals("t-5", reader.placeAfter(stored = "t-4", page = 5))
    }

    @Test
    fun `место из другой темы заменяется открытой карточкой`() {
        assertEquals("t-2", reader.placeAfter(stored = "other-9", page = 2))
    }

    @Test
    fun `действие стартового экрана — начать, продолжить, повторить`() {
        assertEquals(StartAction.Start, reader.startAction(emptySet()))
        assertEquals(StartAction.Continue, reader.startAction(topic.ids(1)))
        assertEquals(StartAction.Repeat, reader.startAction(topic.allIds))
    }

    // --- что засчитать прочитанным ---

    @Test
    fun `открытая карточка засчитана сразу`() {
        assertEquals(listOf(topic.cards[1]), reader.cardsToMark(previous = 2, page = 2))
    }

    @Test
    fun `пролистанные «Далее» по пути засчитаны`() {
        // быстрые нажатия: snapshotFlow склеил переход 2 → 4
        assertEquals(topic.cards.subList(1, 4), reader.cardsToMark(previous = 2, page = 4))
    }

    @Test
    fun `прыжок со стартового экрана не засчитывает промежуточные`() {
        // баг 2026-10-22: «Продолжить» на 4-ю карточку засчитывал 1–3
        assertEquals(listOf(topic.cards[3]), reader.cardsToMark(previous = 0, page = 4))
    }

    @Test
    fun `назад засчитывает только открытую карточку`() {
        assertEquals(listOf(topic.cards[1]), reader.cardsToMark(previous = 4, page = 2))
    }

    @Test
    fun `стартовый экран ничего не засчитывает`() {
        assertEquals(emptyList<TheoryCard>(), reader.cardsToMark(previous = 3, page = 0))
    }

    @Test
    fun `вопрос засчитывается только по ответу, а не при открытии`() {
        val withQuestion = TheoryTopic("q", "q", "q", listOf(testCard("q-1"), testCard("q-2", question = "?")))
        assertEquals(listOf(withQuestion.cards[0]), TopicReader(withQuestion).cardsToMark(previous = 1, page = 2))
    }

    // --- тапы ---

    @Test
    fun `на стартовом экране тап где угодно, кроме левого края, — продолжить`() {
        // баг 2026-10-22: тап по списку карточек уводил на карточку из строки
        assertEquals(TapAction.Start, reader.tapAction(0.5f, page = 0))
        assertEquals(TapAction.Start, reader.tapAction(0.9f, page = 0))
        assertEquals(TapAction.None, reader.tapAction(0.1f, page = 0))
        assertEquals(TapAction.None, reader.tapAction(0.3f, page = 0))
    }

    @Test
    fun `на карточке левая треть — назад, остальное — вперёд, мёртвой середины нет`() {
        // UX 2026-10-22: тап по центру карточки ничего не делал — казалось, что приложение зависло
        assertEquals(TapAction.Back, reader.tapAction(0.1f, page = 2))
        assertEquals(TapAction.Back, reader.tapAction(0.3f, page = 2))
        assertEquals(TapAction.Next, reader.tapAction(0.4f, page = 2))
        assertEquals(TapAction.Next, reader.tapAction(0.5f, page = 2))
        assertEquals(TapAction.Next, reader.tapAction(0.9f, page = 2))
    }

    @Test
    fun `с первой карточки назад — на стартовый экран`() {
        assertEquals(TapAction.Back, reader.tapAction(0.1f, page = 1))
    }

    @Test
    fun `правый край на последней карточке — конец темы`() {
        assertEquals(TapAction.Finish, reader.tapAction(0.9f, page = reader.lastPage))
        assertEquals(TapAction.Finish, reader.tapAction(0.5f, page = reader.lastPage))
    }

    // --- процент ---

    @Test
    fun `процент — по прочитанным карточкам темы, чужие не считаются`() {
        assertEquals(40, reader.percent(topic.ids(1, 2) + "other-1"))
        assertEquals(100, reader.percent(topic.allIds))
    }
}
