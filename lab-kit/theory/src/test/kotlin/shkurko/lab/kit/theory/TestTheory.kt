package shkurko.lab.kit.theory

/** Маленькая теория для тестов: коды карточек — «тема-номер», чтобы ошибки читались сразу. */
internal fun testCard(id: String, question: String? = null) =
    TheoryCard(id = id, title = id, subtitle = null, definition = "суть", analogy = "аналогия", question = question)

internal fun testTopic(id: String, cards: Int) =
    TheoryTopic(id = id, title = id, subtitle = id, cards = (1..cards).map { testCard("$id-$it") })

/** Раздел a: темы a1 (5 карточек), a2 (3); раздел b: тема b1 (2). */
internal val testTheory = Theory(
    listOf(
        TheoryPart(id = "a", title = "A", subtitle = "a", topics = listOf(testTopic("a1", 5), testTopic("a2", 3))),
        TheoryPart(id = "b", title = "B", subtitle = "b", topics = listOf(testTopic("b1", 2))),
    ),
)

internal fun TheoryTopic.ids(vararg numbers: Int): Set<String> = numbers.map { cards[it - 1].id }.toSet()

internal val TheoryTopic.allIds: Set<String> get() = cards.map { it.id }.toSet()

/** Хранилище в памяти вместо SharedPreferences. */
internal class MemoryStore : ProgressStore {
    val sets = mutableMapOf<String, Set<String>>()
    val strings = mutableMapOf<String, String>()

    override fun getStringSet(key: String) = sets[key].orEmpty()

    override fun putStringSet(key: String, value: Set<String>) {
        sets[key] = value
    }

    override fun getString(key: String) = strings[key]

    override fun putString(key: String, value: String) {
        strings[key] = value
    }

    override fun remove(key: String) {
        strings.remove(key)
    }

    override fun clear() {
        sets.clear()
        strings.clear()
    }
}
