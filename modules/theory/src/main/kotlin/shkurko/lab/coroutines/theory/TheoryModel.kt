package shkurko.lab.coroutines.theory

import shkurko.lab.coroutines.theory.content.androidTopic
import shkurko.lab.coroutines.theory.content.coroutinesTopic
import shkurko.lab.coroutines.theory.content.flowTopic
import shkurko.lab.coroutines.theory.content.introTopic
import shkurko.lab.coroutines.theory.content.testingTopic
import shkurko.lab.coroutines.theory.content.threadsTopic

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
 * - [lessons] — где понятие видно вживую и на что там смотреть.
 */
data class TheoryCard(
    val title: String,
    val subtitle: String?,
    val definition: String,
    val analogy: String,
    val code: String? = null,
    val bad: String? = null,
    val good: String? = null,
    val lessons: List<LessonLink> = emptyList(),
) {
    /** Ключ для статуса «прочитано». Заголовки уникальны во всей теории. */
    val id: String get() = title
}

/** Ссылка на урок: [focus] — что именно по этой карточке смотреть в уроке. */
data class LessonLink(val number: Int, val focus: String)

fun lesson(number: Int, focus: String) = LessonLink(number, focus)

/** Тема = набор карточек, которые читают по порядку. */
class TheoryTopic(val title: String, val subtitle: String, val cards: List<TheoryCard>)

/**
 * Часть теории = несколько тем на один уровень глубины (Основы, Под капотом, …).
 * [optional] — необязательная часть, её можно пропустить без ущерба для понимания.
 */
class TheoryPart(val title: String, val subtitle: String, val topics: List<TheoryTopic>, val optional: Boolean = false)

/** Части в порядке изучения: от простого к сложному. План — docs/THEORY_PLAN.md. */
val theoryParts: List<TheoryPart> = listOf(
    TheoryPart(
        title = "Основы",
        subtitle = "что это такое",
        topics = listOf(introTopic, threadsTopic, coroutinesTopic, flowTopic, androidTopic, testingTopic),
    ),
)

/** Все темы подряд: сквозной номер темы — индекс в этом списке (по нему идёт навигация). */
val theoryTopics: List<TheoryTopic> = theoryParts.flatMap { it.topics }
