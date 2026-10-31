package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import shkurko.lab.kit.designsystem.component.PageTap

/** Правила чтения темы: страница 0 — стартовый экран, карточка `i` — страница `i + 1`. */
class TheoryTopicReaderTest {

    private val topic = testTopic("t", 5)
    private val reader = TheoryTopicReader(topic)

    @Test
    fun topicOpensOnIntroOrOnCardFromSearch() {
        assertEquals(0, reader.initialPage(null))
        assertEquals(3, reader.initialPage(2))
    }

    @Test
    fun cardByPageAndNoneOnIntro() {
        assertNull(reader.card(0))
        assertEquals(topic.cards[0], reader.card(1))
        assertEquals(topic.cards.last(), reader.card(reader.lastPage))
    }

    // --- «Продолжить» ---

    @Test
    fun continueGoesToLastOpenedCard() {
        assertEquals(3, reader.startPage(topic.ids(1, 2, 3), lastCardId = "t-3"))
    }

    @Test
    fun continueWithoutLastCardGoesToFirstUnreadNotFirst() {
        // баг 2026-10-22: тема, начатая на старой версии, открывалась с первой карточки
        assertEquals(3, reader.startPage(topic.ids(1, 2), lastCardId = null))
    }

    @Test
    fun newTopicStartsFromFirstCard() {
        assertEquals(1, reader.startPage(emptySet(), lastCardId = null))
    }

    @Test
    fun finishedTopicRepeatsFromFirstCardEvenWithLastCard() {
        assertEquals(1, reader.startPage(topic.allIds, lastCardId = "t-4"))
    }

    @Test
    fun lastCardFromAnotherTopicIsIgnored() {
        assertEquals(2, reader.startPage(topic.ids(1), lastCardId = "other-3"))
    }

    @Test
    fun lastCardIsFarthestOpenedAndPagingBackKeepsIt() {
        // баг 2026-10-22: дошёл до 4-й, вернулся тапами к старту — «Продолжить» вёл на 1-ю
        assertEquals("t-4", reader.placeAfter(stored = null, page = 4))
        assertEquals("t-4", reader.placeAfter(stored = "t-4", page = 3))
        assertEquals("t-4", reader.placeAfter(stored = "t-4", page = 1))
        assertEquals("t-5", reader.placeAfter(stored = "t-4", page = 5))
    }

    @Test
    fun lastCardFromAnotherTopicIsReplacedByOpenedCard() {
        assertEquals("t-2", reader.placeAfter(stored = "other-9", page = 2))
    }

    @Test
    fun introActionIsStartContinueRepeat() {
        assertEquals(StartAction.Start, reader.startAction(emptySet()))
        assertEquals(StartAction.Continue, reader.startAction(topic.ids(1)))
        assertEquals(StartAction.Repeat, reader.startAction(topic.allIds))
    }

    // --- что засчитать прочитанным ---

    @Test
    fun openedCardIsMarkedReadImmediately() {
        assertEquals(listOf(topic.cards[1]), reader.cardsToMark(previous = 2, page = 2))
    }

    @Test
    fun cardsPassedWithNextAreMarkedRead() {
        // быстрые нажатия: snapshotFlow склеил переход 2 → 4
        assertEquals(topic.cards.subList(1, 4), reader.cardsToMark(previous = 2, page = 4))
    }

    @Test
    fun jumpFromIntroDoesNotMarkIntermediateCards() {
        // баг 2026-10-22: «Продолжить» на 4-ю карточку засчитывал 1–3
        assertEquals(listOf(topic.cards[3]), reader.cardsToMark(previous = 0, page = 4))
    }

    @Test
    fun backMarksOnlyOpenedCard() {
        assertEquals(listOf(topic.cards[1]), reader.cardsToMark(previous = 4, page = 2))
    }

    @Test
    fun introMarksNothing() {
        assertEquals(emptyList<TheoryCard>(), reader.cardsToMark(previous = 3, page = 0))
    }

    @Test
    fun questionIsMarkedOnAnswerNotOnOpen() {
        val withQuestion = TheoryTopic("q", "q", "q", listOf(testCard("q-1"), testCard("q-2", question = "?")))
        assertEquals(listOf(withQuestion.cards[0]), TheoryTopicReader(withQuestion).cardsToMark(previous = 1, page = 2))
    }

    // --- тапы ---

    @Test
    fun tapAnywhereButLeftEdgeOnIntroContinues() {
        // баг 2026-10-22: тап по списку карточек уводил на карточку из строки
        assertEquals(PageTap.Start, reader.tapAction(0.5f, page = 0))
        assertEquals(PageTap.Start, reader.tapAction(0.9f, page = 0))
        assertEquals(PageTap.None, reader.tapAction(0.1f, page = 0))
        assertEquals(PageTap.None, reader.tapAction(0.3f, page = 0))
    }

    @Test
    fun onCardLeftThirdGoesBackRestGoesForwardNoDeadZone() {
        // UX 2026-10-22: тап по центру карточки ничего не делал — казалось, что приложение зависло
        assertEquals(PageTap.Back, reader.tapAction(0.1f, page = 2))
        assertEquals(PageTap.Back, reader.tapAction(0.3f, page = 2))
        assertEquals(PageTap.Next, reader.tapAction(0.4f, page = 2))
        assertEquals(PageTap.Next, reader.tapAction(0.5f, page = 2))
        assertEquals(PageTap.Next, reader.tapAction(0.9f, page = 2))
    }

    @Test
    fun backFromFirstCardGoesToIntro() {
        assertEquals(PageTap.Back, reader.tapAction(0.1f, page = 1))
    }

    @Test
    fun rightEdgeOnLastCardFinishesTopic() {
        assertEquals(PageTap.Finish, reader.tapAction(0.9f, page = reader.lastPage))
        assertEquals(PageTap.Finish, reader.tapAction(0.5f, page = reader.lastPage))
    }

    // --- процент ---

    @Test
    fun percentCountsOnlyThisTopicsReadCards() {
        assertEquals(40, reader.percent(topic.ids(1, 2) + "other-1"))
        assertEquals(100, reader.percent(topic.allIds))
    }
}
