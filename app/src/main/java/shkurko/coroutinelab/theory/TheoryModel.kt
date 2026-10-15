package shkurko.coroutinelab.theory

import shkurko.coroutinelab.theory.content.androidTopic
import shkurko.coroutinelab.theory.content.coroutinesTopic
import shkurko.coroutinelab.theory.content.flowTopic
import shkurko.coroutinelab.theory.content.introTopic
import shkurko.coroutinelab.theory.content.testingTopic
import shkurko.coroutinelab.theory.content.threadsTopic

/**
 * Карточка теории: одно понятие на один экран.
 *
 * Правила содержимого (их проверяет TheoryContentTest, чтобы карточка влезала в экран без прокрутки):
 * - [term] — англоязычный термин, как его пишут в документации и коде;
 * - [translation] — принятый русский перевод (или null, если его нет и все говорят по-английски);
 * - [definition] — суть в 2–4 предложениях;
 * - [analogy] — бытовая аналогия, есть у каждой карточки;
 * - [code] — короткий пример (до 7 строк);
 * - [lessons] — номера уроков, где понятие видно вживую.
 */
data class TheoryCard(
    val term: String,
    val translation: String?,
    val definition: String,
    val analogy: String,
    val code: String? = null,
    val lessons: List<Int> = emptyList(),
) {
    /** Ключ для статуса «прочитано». Термины уникальны во всей теории. */
    val id: String get() = term
}

/** Тема = набор карточек, которые читают по порядку. */
class TheoryTopic(
    val title: String,
    val subtitle: String,
    val cards: List<TheoryCard>,
)

/** Темы в порядке изучения: зачем → основы многопоточности → корутины → Flow → Android → тесты. */
val theoryTopics: List<TheoryTopic> = listOf(
    introTopic,
    threadsTopic,
    coroutinesTopic,
    flowTopic,
    androidTopic,
    testingTopic,
)
