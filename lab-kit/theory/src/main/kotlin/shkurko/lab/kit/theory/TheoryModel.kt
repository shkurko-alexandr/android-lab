package shkurko.lab.kit.theory

import shkurko.lab.kit.designsystem.text.plural

/**
 * Карточка теории: одно понятие на один экран.
 *
 * Правила содержимого (объём проверяет TheoryContentTest — карточка должна влезать в экран без прокрутки):
 * - [title] — термин на английском, как его пишут в документации и коде (Race condition, Job).
 *   Если карточка не про термин, а про идею («Зачем корутины») — можно по-русски;
 * - [subtitle] — у термина: принятый перевод; у идеи: короткое пояснение, о чём карточка;
 * - [definition] — суть. Абзацы разделяются "\n", пункты списка начинаются с "• " или "1. ";
 * - [analogy] — бытовая аналогия; есть у каждой карточки, кроме карточек ошибок с [bad] / [good]:
 *   там сравнение кода и так наглядно, а аналогия вклинивалась бы между «Плохо» и «Так лучше»;
 * - [code] — короткий пример на Kotlin (до 7 строк);
 * - [bad] / [good] — пара «Плохо» / «Так лучше» для карточек про ошибки (по 5 строк, только вместе);
 * - [pair] — чем подписать эту пару: ошибка («Плохо» / «Так лучше») или замена старого API («Было» / «Стало»);
 * - [question] — только в «Каверзных вопросах»: вопрос, а [definition] и [analogy] — ответ, свёрнутый
 *   до нажатия; [title] тогда — краткая подсказка темы, [code] относится к вопросу;
 * - [experiments] — где понятие видно вживую и на что там смотреть;
 * - [id] — постоянный код латиницей (`launch-vs-async`): ключ статуса «прочитано» и отзывов в таблице.
 *   Заголовок можно переписывать, код — нет.
 *
 * В тексте `обратные кавычки` выделяют код: такие слова рисуются моноширинным шрифтом.
 */
data class TheoryCard(
    val id: String,
    val title: String,
    val subtitle: String?,
    val definition: String,
    val analogy: String = "",
    val code: String? = null,
    val bad: String? = null,
    val good: String? = null,
    val pair: CodePair = CodePair.Mistake,
    val question: String? = null,
    val experiments: List<ExperimentTopicLink> = emptyList(),
)

/** Что показывает пара [TheoryCard.bad] / [TheoryCard.good]. Старое API — не ошибка: когда код писали, он был верным. */
enum class CodePair(val badLabel: String, val goodLabel: String) {
    Mistake("Плохо", "Так лучше"),
    Replacement("Было", "Стало"),
}

/** Есть ли у карточки код — оценивать ли его в отзыве. */
val TheoryCard.hasCode: Boolean get() = listOfNotNull(code, bad, good).isNotEmpty()

/** Есть ли у карточки аналогия — оценивать ли её в отзыве. */
val TheoryCard.hasAnalogy: Boolean get() = analogy.isNotBlank()

/** Карточка обычным текстом — для снимка в отзыве: заголовок, суть, аналогия и код. */
fun TheoryCard.asText(): String = listOfNotNull(
    listOfNotNull(title, subtitle).joinToString(" — "),
    question?.let { "Вопрос: $it" },
    definition,
    analogy.takeIf { it.isNotBlank() }?.let { "Аналогия: $it" },
    code,
    bad?.let { "${pair.badLabel}:\n$it" },
    good?.let { "${pair.goodLabel}:\n$it" },
).joinToString("\n\n")

/** Ссылка на урок: [focus] — что именно по этой карточке смотреть в уроке. */
data class ExperimentTopicLink(val number: Int, val focus: String)

fun experimentTopic(number: Int, focus: String) = ExperimentTopicLink(number, focus)

/** Ссылка на урок [number] — у курса, где опыты живут в уроках (подпись ссылки — [ExperimentCatalog.linkLabel]). */
fun lessonLink(number: Int, focus: String) = ExperimentTopicLink(number, focus)

/**
 * Тема = набор карточек, которые читают по порядку.
 * [id] — постоянный код латиницей (`cancellation`): уходит в отзывы, не меняется при переименовании темы.
 * [about] — 1–2 предложения для стартового экрана темы: зачем она и что даст. Нет — там показан [subtitle].
 */
class TheoryTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val cards: List<TheoryCard>,
    val about: String? = null,
)

/**
 * Стартовый экран темы как «карточка» — чтобы на него тоже можно было оставить отзыв.
 * Код `intro:<тема>`: в таблице видно, что отзыв про тему целиком, а не про её карточку. Аналогии нет.
 */
fun Theory.introCard(topic: TheoryTopic): TheoryCard {
    val part = partOf(topic)
    return TheoryCard(
        id = topic.introCardId,
        title = "Стартовый экран: " + topic.title,
        subtitle = topic.subtitle,
        definition = listOfNotNull(
            part.about?.takeIf { part.topics.first() == topic },
            topic.about,
            "Карточки: " + topic.cards.joinToString { it.title },
        ).joinToString("\n"),
        analogy = "",
    )
}

/** Код [introCard] темы. */
val TheoryTopic.introCardId: String get() = "intro:$id"

/** Ключи отзывов о теме — её карточки и стартовый экран: сброс прогресса забывает их оценки. */
val TheoryTopic.feedbackKeys: Set<String> get() = cards.map { it.id }.toSet() + introCardId

val TheoryPart.feedbackKeys: Set<String> get() = topics.flatMap { it.feedbackKeys }.toSet()

val Theory.feedbackKeys: Set<String> get() = topics.flatMap { it.feedbackKeys }.toSet()

/**
 * Раздел теории = несколько тем об одном предмете (Основы, Корутины, Flow, …).
 * [id] — постоянный код, как папка раздела в content/ (`basics`), — уходит в отзывы.
 * [optional] — необязательный раздел, его можно пропустить без ущерба для понимания.
 * [about] — 1–2 предложения о разделе: их показывает стартовый экран первой темы раздела.
 */
class TheoryPart(
    val id: String,
    val title: String,
    val subtitle: String,
    val topics: List<TheoryTopic>,
    val optional: Boolean = false,
    val about: String? = null,
) {
    val cardCount: Int get() = topics.sumOf { it.cards.size }
}

/**
 * Вся теория курса: разделы по порядку. Курс создаёт один экземпляр из своего контента
 * и передаёт его в экраны теории (TheoryPartsScreen, TheoryCardsScreen, SearchScreen).
 * [title] — имя раздела на главном и в заголовках: у курса с уроками теория — уже не учебник, а «На практике».
 * [letter] — буква перед номером карточки («П.4.3»): у уроков того же курса своя, и номера не совпадают.
 */
class Theory(val parts: List<TheoryPart>, val title: String = "Теория", val letter: String = "Т") {
    /** Все темы подряд: индекс в этом списке — адрес темы в навигации («theory/topic/5»). */
    val topics: List<TheoryTopic> = parts.flatMap { it.topics }

    val cardCount: Int get() = parts.sumOf { it.cardCount }

    /** Карточка по коду — и её тема; код «intro:<тема>» — стартовый экран темы. Нет такой — null. */
    fun findCard(id: String): Pair<TheoryTopic, TheoryCard>? = topics.firstNotNullOfOrNull { topic ->
        (topic.cards.firstOrNull { it.id == id } ?: introCard(topic).takeIf { it.id == id })?.let { topic to it }
    }

    /**
     * Следующая тема по порядку — для «Следующая тема» с последней карточки. Пройдена она или нет, неважно:
     * при повторе темы не уводит в другой раздел. Последняя тема теории — null.
     */
    fun nextTopic(current: TheoryTopic): TheoryTopic? = topics.getOrNull(topics.indexOf(current) + 1)

    /** Предыдущая тема по порядку — для жеста «назад» со стартового экрана. Первая тема теории — null. */
    fun previousTopic(current: TheoryTopic): TheoryTopic? = topics.getOrNull(topics.indexOf(current) - 1)

    /** Раздел, в котором лежит тема. */
    fun partOf(topic: TheoryTopic): TheoryPart = parts.first { topic in it.topics }

    /** Номер темы с 1 — сквозной по разделам, как у уроков. */
    fun topicNumber(topic: TheoryTopic): Int = topics.indexOf(topic) + 1

    /** «6 тем: 4–9» — по номерам видно, в каком разделе искать тему. */
    fun topicsLabel(part: TheoryPart): String {
        val numbers = listOf(part.topics.first(), part.topics.last()).map(::topicNumber).distinct()
        return "${plural(part.topics.size, "тема", "темы", "тем")}: ${numbers.joinToString("–")}"
    }

    /** Номер карточки: «4.3» — тема, карточка в теме; стартовый экран темы — «4». Нет такого кода — null. */
    fun cardNumber(cardId: String): String? {
        val (topic, card) = findCard(cardId) ?: return null
        val index = topic.cards.indexOf(card)
        return if (index < 0) "${topicNumber(topic)}" else "${topicNumber(topic)}.${index + 1}"
    }
}
