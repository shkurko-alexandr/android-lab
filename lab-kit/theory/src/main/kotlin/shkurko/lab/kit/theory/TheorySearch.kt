package shkurko.lab.kit.theory

/** Найденная карточка: где она лежит ([part] → [topic] → номер [cardIndex]) и насколько точно совпала ([rank]). */
data class SearchHit(
    val part: TheoryPart,
    val topic: TheoryTopic,
    val card: TheoryCard,
    val cardIndex: Int,
    val rank: Int,
)

/** Короче — не ищем: на одну букву совпадает почти каждая карточка. */
const val MIN_QUERY_LENGTH = 2

/**
 * Поиск по карточкам теории. Без учёта регистра, «ё» = «е».
 *
 * Порядок выдачи: разделы — в обычном порядке; внутри раздела сначала лучшие совпадения:
 * 0 — заголовок начинается с запроса, 1 — заголовок содержит запрос,
 * 2 — запрос в подзаголовке, 3 — запрос в тексте, аналогии или коде.
 */
fun searchTheory(query: String, theory: Theory): List<SearchHit> {
    val q = query.normalized()
    if (q.length < MIN_QUERY_LENGTH) return emptyList()
    return theory.parts.flatMap { part ->
        part.topics
            .flatMap { topic ->
                topic.cards.mapIndexedNotNull { index, card ->
                    card.rank(q)?.let { SearchHit(part, topic, card, index, it) }
                }
            }
            .sortedBy { it.rank } // sortedBy устойчивая: внутри одного ранга порядок карточек сохраняется
    }
}

private fun TheoryCard.rank(q: String): Int? {
    val title = title.normalized()
    return when {
        title.startsWith(q) -> 0
        q in title -> 1
        q in subtitle.orEmpty().normalized() -> 2
        listOfNotNull(question, definition, analogy, code, bad, good).any { q in it.normalized() } -> 3
        else -> null
    }
}

internal fun String.normalized(): String = trim().lowercase().replace('ё', 'е')
