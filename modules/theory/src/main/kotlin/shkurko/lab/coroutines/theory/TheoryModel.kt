package shkurko.lab.coroutines.theory

import shkurko.lab.coroutines.theory.content.basics.cancellationTopic
import shkurko.lab.coroutines.theory.content.basics.coroutinesTopic
import shkurko.lab.coroutines.theory.content.basics.flowTopic
import shkurko.lab.coroutines.theory.content.basics.introTopic
import shkurko.lab.coroutines.theory.content.basics.threadsTopic
import shkurko.lab.coroutines.theory.content.curious.coroutinesInternalsTopic
import shkurko.lab.coroutines.theory.content.curious.flowChannelsInsideTopic
import shkurko.lab.coroutines.theory.content.deep.coroutinesInsideTopic
import shkurko.lab.coroutines.theory.content.deep.flowInsideTopic
import shkurko.lab.coroutines.theory.content.migration.bridgesTopic
import shkurko.lab.coroutines.theory.content.migration.layersTopic
import shkurko.lab.coroutines.theory.content.migration.migrationMistakesTopic
import shkurko.lab.coroutines.theory.content.migration.strategyTopic
import shkurko.lab.coroutines.theory.content.pitfalls.androidMistakesTopic
import shkurko.lab.coroutines.theory.content.pitfalls.coroutinesMistakesTopic
import shkurko.lab.coroutines.theory.content.pitfalls.downsidesTopic
import shkurko.lab.coroutines.theory.content.pitfalls.flowMistakesTopic
import shkurko.lab.coroutines.theory.content.practices.androidTopic
import shkurko.lab.coroutines.theory.content.practices.coroutinesPracticesTopic
import shkurko.lab.coroutines.theory.content.practices.flowPracticesTopic
import shkurko.lab.coroutines.theory.content.testing.testingFlowTopic
import shkurko.lab.coroutines.theory.content.testing.testingTopic
import shkurko.lab.coroutines.theory.content.troubleshooting.debuggingTopic
import shkurko.lab.coroutines.theory.content.troubleshooting.limitsTopic
import shkurko.lab.coroutines.theory.content.troubleshooting.syncTopic

/**
 * Карточка теории: одно понятие на один экран.
 *
 * Правила содержимого (объём проверяет TheoryContentTest — карточка должна влезать в экран без прокрутки):
 * - [title] — термин на английском, как его пишут в документации и коде (Race condition, Job).
 *   Если карточка не про термин, а про идею («Зачем корутины») — можно по-русски;
 * - [subtitle] — у термина: принятый перевод; у идеи: короткое пояснение, о чём карточка;
 * - [definition] — суть. Абзацы разделяются "\n", пункты списка начинаются с "• " или "1. ";
 * - [analogy] — бытовая аналогия, есть у каждой карточки;
 * - [code] — короткий пример на Kotlin (до 7 строк);
 * - [bad] / [good] — пара «Плохо» / «Так лучше» для карточек про ошибки (по 5 строк, только вместе);
 * - [lessons] — где понятие видно вживую и на что там смотреть;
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
    val analogy: String,
    val code: String? = null,
    val bad: String? = null,
    val good: String? = null,
    val lessons: List<LessonLink> = emptyList(),
)

/** Карточка обычным текстом — для снимка в отзыве: заголовок, суть, аналогия и код. */
fun TheoryCard.asText(): String = listOfNotNull(
    listOfNotNull(title, subtitle).joinToString(" — "),
    definition,
    "Аналогия: $analogy",
    code,
    bad?.let { "Плохо:\n$it" },
    good?.let { "Так лучше:\n$it" },
).joinToString("\n\n")

/** Ссылка на урок: [focus] — что именно по этой карточке смотреть в уроке. */
data class LessonLink(val number: Int, val focus: String)

fun lesson(number: Int, focus: String) = LessonLink(number, focus)

/**
 * Тема = набор карточек, которые читают по порядку.
 * [id] — постоянный код латиницей (`cancellation`): уходит в отзывы, не меняется при переименовании темы.
 */
class TheoryTopic(val id: String, val title: String, val subtitle: String, val cards: List<TheoryCard>)

/**
 * Раздел теории = несколько тем на один уровень глубины (Основы, Под капотом, …).
 * [id] — постоянный код, как папка раздела в content/ (`basics`), — уходит в отзывы.
 * [optional] — необязательный раздел, его можно пропустить без ущерба для понимания.
 */
class TheoryPart(
    val id: String,
    val title: String,
    val subtitle: String,
    val topics: List<TheoryTopic>,
    val optional: Boolean = false,
) {
    val cardCount: Int get() = topics.sumOf { it.cards.size }
}

/** Разделы в порядке изучения: от простого к сложному. План — docs/THEORY_PLAN.md. */
val theoryParts: List<TheoryPart> = listOf(
    TheoryPart(
        id = "basics",
        title = "Основы",
        subtitle = "что это такое",
        topics = listOf(introTopic, threadsTopic, coroutinesTopic, cancellationTopic, flowTopic),
    ),
    TheoryPart(
        id = "deep",
        title = "Под капотом",
        subtitle = "почему работает именно так",
        topics = listOf(coroutinesInsideTopic, flowInsideTopic),
    ),
    TheoryPart(
        id = "practices",
        title = "Лучшие практики",
        subtitle = "как применять",
        topics = listOf(coroutinesPracticesTopic, flowPracticesTopic, androidTopic),
    ),
    TheoryPart(
        id = "pitfalls",
        title = "Подводные камни",
        subtitle = "минусы и частые ошибки",
        topics = listOf(downsidesTopic, coroutinesMistakesTopic, flowMistakesTopic, androidMistakesTopic),
    ),
    TheoryPart(
        id = "testing",
        title = "Тестирование",
        subtitle = "проверка кодом",
        topics = listOf(testingTopic, testingFlowTopic),
    ),
    TheoryPart(
        id = "troubleshooting",
        title = "Решение проблем",
        subtitle = "гонки, перегрузка, отладка",
        topics = listOf(syncTopic, limitsTopic, debuggingTopic),
    ),
    TheoryPart(
        id = "migration",
        title = "Миграция",
        subtitle = "внедрение в существующий проект",
        topics = listOf(strategyTopic, bridgesTopic, layersTopic, migrationMistakesTopic),
    ),
    TheoryPart(
        id = "curious",
        title = "Для любознательных",
        subtitle = "детали реализации",
        topics = listOf(coroutinesInternalsTopic, flowChannelsInsideTopic),
        optional = true,
    ),
)

/** Все темы подряд: индекс в этом списке — адрес темы в навигации («theory/topic/5»). */
val theoryTopics: List<TheoryTopic> = theoryParts.flatMap { it.topics }

/** Раздел, в котором лежит тема. */
fun TheoryTopic.part(): TheoryPart = theoryParts.first { this in it.topics }
