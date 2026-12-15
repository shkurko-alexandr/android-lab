package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic

class CardSearchTest {

    private val inText = card("in-text", "Гонка", definition = "спасает Mutex")
    private val inSubtitle = card("in-subtitle", "Замок", subtitle = "он же mutex")
    private val inTitle = card("in-title", "Зачем Mutex")
    private val atStart = card("at-start", "Mutex")
    private val cancelled = card("cancelled", "Отменён")

    private val first = section("Первый", inText, inSubtitle, inTitle, atStart)
    private val second = section("Второй", cancelled, inText)

    @Test
    fun betterMatchesComeFirstWithinSection() {
        val found = listOf(first).search("mutex").single()
        assertEquals(listOf(atStart, inTitle, inSubtitle, inText), found.entries.map { it.card })
    }

    @Test
    fun wholeWordInTitleBeatsPartOfWordWithManyRepeats() {
        val repeats = card("repeats", "MutableStateFlow", definition = "flow ".repeat(50))
        val exact = card("exact", "Flow")
        val start = card("start", "flowOn")
        assertEquals(listOf(exact, start, repeats), cardsFor("flow", repeats, start, exact))
    }

    @Test
    fun explanationComesBeforeQuestionAboutIt() {
        val question = card(
            "question",
            "Mutex или Atomic",
            definition = "mutex, снова mutex",
        ).copy(question = "Что взять?")
        assertEquals(listOf(atStart, question), cardsFor("mutex", question, atStart))
    }

    @Test
    fun moreRepeatsComeFirst() {
        val once = card("once", "Гонка", definition = "нужен mutex")
        val twice = card("twice", "Замок", definition = "mutex, снова mutex")
        assertEquals(listOf(twice, once), cardsFor("mutex", once, twice))
    }

    @Test
    fun textWeighsMoreThanAnalogy() {
        val analogy = card("analogy", "Гонка").copy(analogy = "как mutex")
        assertEquals(listOf(inText, analogy), cardsFor("mutex", analogy, inText))
    }

    @Test
    fun equalMatchesKeepCourseOrder() {
        val later = card("later", "Другой", definition = "спасает Mutex")
        assertEquals(listOf(inText, later), cardsFor("mutex", inText, later))
        assertEquals(listOf(later, inText), cardsFor("mutex", later, inText))
    }

    @Test
    fun cardExplainingQueriedTermComesFirst() {
        val defining = SearchEntry("Раздел", inText, Route.TheoryTopic(0, 1), terms = listOf("Mutex"))
        val entries = listOf(SearchEntry("Раздел", atStart, Route.TheoryTopic(0, 0)), defining)
        val found = listOf(SearchSection("Раздел", entries)).search("mutex").single().entries
        assertEquals(listOf(defining.card, atStart), found.map { it.card })
    }

    @Test
    fun sectionsKeepOrderAndEmptyOnesAreSkipped() {
        assertEquals(listOf("Первый", "Второй"), listOf(first, second).search("mutex").map { it.title })
        assertEquals(listOf("Второй"), listOf(first, second).search("отмен").map { it.title })
    }

    @Test
    fun caseAndYoLetterDoNotMatter() {
        listOf("ОТМЕНЁН", "отменен").forEach { query ->
            assertEquals(listOf(cancelled), listOf(second).search(query).flatMap { it.entries }.map { it.card }, query)
        }
    }

    @Test
    fun shortQueryFindsNothing() {
        listOf("m", "  ", " m ").forEach { assertEquals(emptyList<SearchSection>(), listOf(first).search(it), it) }
    }

    @Test
    fun theoryHitOpensItsCard() {
        val theory = Theory(
            listOf(
                TheoryPart("a", "A", "a", listOf(TheoryTopic("a1", "A1", "a1", listOf(cancelled)))),
                TheoryPart("b", "B", "b", listOf(TheoryTopic("b1", "B1", "b1", listOf(inText, atStart)))),
            ),
        )
        val hit = listOf(theory.searchSection()).search("mutex").single().entries.first()
        assertEquals(SearchEntry("B · B1", atStart, Route.TheoryTopic(index = 1, card = 1)), hit)
    }

    private fun cardsFor(query: String, vararg cards: TheoryCard): List<TheoryCard> =
        listOf(section("Раздел", *cards)).search(query).flatMap { it.entries }.map { it.card }

    private fun section(title: String, vararg cards: TheoryCard) =
        SearchSection(title, cards.mapIndexed { index, card -> SearchEntry(title, card, Route.TheoryTopic(0, index)) })

    private fun card(id: String, title: String, subtitle: String? = null, definition: String = "суть") =
        TheoryCard(id = id, title = title, subtitle = subtitle, definition = definition)
}
