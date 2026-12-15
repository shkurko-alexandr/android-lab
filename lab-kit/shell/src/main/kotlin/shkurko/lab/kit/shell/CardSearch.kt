package shkurko.lab.kit.shell

import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard

/**
 * Карточка в поиске: где она лежит ([place] — «5.2 Как запустить корутину») и какой экран её открывает ([route]);
 * [terms] — понятия, которые она объясняет (`Semaphore`): по такому запросу она первая в своём разделе.
 */
data class SearchEntry(
    val place: String,
    val card: TheoryCard,
    val route: Route,
    val terms: List<String> = emptyList(),
) {
    /** Готовится один раз, при первом поиске: на каждую букву заново — на медленном телефоне экран зависал. */
    internal val text by lazy { SearchText(card, terms) }
}

/** Тексты карточки, готовые к поиску ([normalized]); части одного веса — вместе. */
internal class SearchText(card: TheoryCard, terms: List<String>) {
    val terms = terms.map { it.normalized() }
    val title = card.title.normalized()
    val subtitle = normalized(card.subtitle)
    val body = normalized(card.question, card.definition)
    val analogy = normalized(card.analogy)
    val code = normalized(card.code, card.bad, card.good)
    val isQuestion = card.question != null

    private fun normalized(vararg texts: String?) = texts.filterNotNull().map { it.normalized() }
}

/** Раздел курса в поиске и в выдаче («Уроки», «На практике»); [entries] — в порядке курса. */
data class SearchSection(val title: String, val entries: List<SearchEntry>)

/** Карточки теории для поиска. */
fun Theory.searchSection() = SearchSection(
    title,
    topics.flatMap { topic ->
        val place = "${partOf(topic).title} · ${topic.title}"
        topic.cards.mapIndexed { index, card -> SearchEntry(place, card, topicRoute(topic, index)) }
    },
)

/** Короче — не ищем: на одну букву совпадает почти каждая карточка. */
internal const val MIN_QUERY_LENGTH = 2

/**
 * Поиск по карточкам. Без учёта регистра, «ё» = «е». Разделы — в обычном порядке, без находок — пропущены;
 * внутри раздела — по весу совпадений ([relevance]), при равном — в порядке курса: ранний урок понятие объясняет,
 * поздний им только пользуется.
 */
fun List<SearchSection>.search(query: String): List<SearchSection> {
    val q = query.normalized()
    if (q.length < MIN_QUERY_LENGTH) return emptyList()
    return map { section ->
        val weighted = section.entries.map { it to it.text.relevance(q) }.filter { (_, weight) -> weight > 0 }
        // sortedByDescending устойчивая: при равном весе порядок курса сохраняется
        section.copy(entries = weighted.sortedByDescending { (_, weight) -> weight }.map { (entry, _) -> entry })
    }.filter { it.entries.isNotEmpty() }
}

/**
 * Вес карточки для запроса [q]; 0 — не нашлось. Чем чаще запрос в тексте, аналогии и коде, тем больше, но все они
 * вместе (до 20) не перевешивают заголовок: он говорит, о чём карточка. Запрос — понятие, которое карточка объясняет, —
 * перевешивает всё: иначе урок, где понятие часто в коде, обошёл бы урок, который его вводит.
 */
private fun SearchText.relevance(q: String): Int = (if (q in terms) TERM_WEIGHT else 0) +
    titleWeight(q) +
    (if (subtitle.count(q) > 0) SUBTITLE_WEIGHT else 0) +
    TEXT_WEIGHT * body.count(q) +
    analogy.count(q) +
    code.count(q)

/**
 * По «flow» карточка Flow нужнее, чем Cold Flow, а та — чем MutableStateFlow: запрос первым словом, отдельным словом,
 * началом слова, серединой. У вопроса вес меньше: он проверяет понятие, а объясняют его другие карточки.
 */
private fun SearchText.titleWeight(q: String): Int {
    val weight = title.placesOf(q).maxOfOrNull { start ->
        val startsWord = title.getOrNull(start - 1)?.isLetterOrDigit() != true
        val endsWord = title.getOrNull(start + q.length)?.isLetterOrDigit() != true
        when {
            start == 0 && endsWord -> TITLE_FIRST_WORD_WEIGHT
            startsWord && endsWord -> TITLE_WORD_WEIGHT
            startsWord -> TITLE_WORD_START_WEIGHT
            else -> TITLE_PART_WEIGHT
        }
    } ?: return 0
    return if (isQuestion) weight - QUESTION_PENALTY else weight
}

/** Сколько раз [q] встречается в текстах; больше [MAX_COUNT] не считаем — длинная карточка не важнее точной. */
private fun List<String>.count(q: String): Int = asSequence().flatMap { it.placesOf(q) }.take(MAX_COUNT).count()

/** Где в строке встречается [q], по порядку. */
private fun String.placesOf(q: String): Sequence<Int> =
    generateSequence(indexOf(q)) { indexOf(q, it + 1) }.takeWhile { it >= 0 }

private const val TERM_WEIGHT = 200
private const val TITLE_FIRST_WORD_WEIGHT = 80
private const val TITLE_WORD_WEIGHT = 60
private const val TITLE_WORD_START_WEIGHT = 45
private const val TITLE_PART_WEIGHT = 30
private const val QUESTION_PENALTY = 20
private const val SUBTITLE_WEIGHT = 10
private const val TEXT_WEIGHT = 2
private const val MAX_COUNT = 5

internal fun String.normalized(): String = trim().lowercase().replace('ё', 'е')
