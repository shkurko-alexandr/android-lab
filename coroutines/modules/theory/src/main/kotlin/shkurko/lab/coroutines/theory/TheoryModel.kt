package shkurko.lab.coroutines.theory

import shkurko.lab.coroutines.theory.content.basics.introTopic
import shkurko.lab.coroutines.theory.content.basics.threadProblemsTopic
import shkurko.lab.coroutines.theory.content.basics.threadsTopic
import shkurko.lab.coroutines.theory.content.coroutines.cancellationTopic
import shkurko.lab.coroutines.theory.content.coroutines.coroutinesBasicsTopic
import shkurko.lab.coroutines.theory.content.coroutines.coroutinesDownsidesTopic
import shkurko.lab.coroutines.theory.content.coroutines.coroutinesInsideTopic
import shkurko.lab.coroutines.theory.content.flow.flowBasicsTopic
import shkurko.lab.coroutines.theory.content.flow.flowInsideTopic
import shkurko.lab.coroutines.theory.content.flow.flowOperatorsTopic
import shkurko.lab.coroutines.theory.content.flow.hotFlowTopic
import shkurko.lab.coroutines.theory.content.migration.bridgesTopic
import shkurko.lab.coroutines.theory.content.migration.layersTopic
import shkurko.lab.coroutines.theory.content.migration.migrationMistakesTopic
import shkurko.lab.coroutines.theory.content.migration.strategyTopic
import shkurko.lab.coroutines.theory.content.practices.androidTopic
import shkurko.lab.coroutines.theory.content.practices.coroutinesPracticesTopic
import shkurko.lab.coroutines.theory.content.practices.flowPracticesTopic
import shkurko.lab.coroutines.theory.content.problems.androidMistakesTopic
import shkurko.lab.coroutines.theory.content.problems.coroutinesMistakesTopic
import shkurko.lab.coroutines.theory.content.problems.debuggingTopic
import shkurko.lab.coroutines.theory.content.problems.flowMistakesTopic
import shkurko.lab.coroutines.theory.content.problems.syncTopic
import shkurko.lab.coroutines.theory.content.testing.testingFlowTopic
import shkurko.lab.coroutines.theory.content.testing.testingTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyAndroidTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyCoroutinesTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyFlowTopic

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
 * - [question] — только в «Каверзных вопросах»: вопрос, а [definition] и [analogy] — ответ, свёрнутый
 *   до нажатия; [title] тогда — краткая подсказка темы, [code] относится к вопросу;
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
    val question: String? = null,
    val lessons: List<LessonLink> = emptyList(),
)

/** Карточка обычным текстом — для снимка в отзыве: заголовок, суть, аналогия и код. */
fun TheoryCard.asText(): String = listOfNotNull(
    listOfNotNull(title, subtitle).joinToString(" — "),
    question?.let { "Вопрос: $it" },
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
 * Раздел теории = несколько тем об одном предмете (Основы, Корутины, Flow, …).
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
        subtitle = "многопоточность: ликбез",
        topics = listOf(introTopic, threadsTopic, threadProblemsTopic),
    ),
    TheoryPart(
        id = "coroutines",
        title = "Корутины",
        subtitle = "suspend, scope, отмена, ошибки",
        topics = listOf(coroutinesBasicsTopic, cancellationTopic, coroutinesInsideTopic, coroutinesDownsidesTopic),
    ),
    TheoryPart(
        id = "flow",
        title = "Flow",
        subtitle = "потоки значений",
        topics = listOf(flowBasicsTopic, flowOperatorsTopic, hotFlowTopic, flowInsideTopic),
    ),
    TheoryPart(
        id = "practices",
        title = "Лучшие практики",
        subtitle = "как применять",
        topics = listOf(coroutinesPracticesTopic, flowPracticesTopic, androidTopic),
    ),
    TheoryPart(
        id = "problems",
        title = "Устранение проблем",
        subtitle = "частые ошибки, гонки, отладка",
        topics = listOf(coroutinesMistakesTopic, flowMistakesTopic, androidMistakesTopic, syncTopic, debuggingTopic),
    ),
    TheoryPart(
        id = "testing",
        title = "Тестирование",
        subtitle = "проверка кодом",
        topics = listOf(testingTopic, testingFlowTopic),
    ),
    TheoryPart(
        id = "migration",
        title = "Миграция",
        subtitle = "внедрение в существующий проект",
        topics = listOf(strategyTopic, bridgesTopic, layersTopic, migrationMistakesTopic),
    ),
    TheoryPart(
        id = "tricky",
        title = "Каверзные вопросы",
        subtitle = "тонкие детали — необязательно",
        topics = listOf(trickyCoroutinesTopic, trickyFlowTopic, trickyAndroidTopic),
        optional = true,
    ),
)

/** Все темы подряд: индекс в этом списке — адрес темы в навигации («theory/topic/5»). */
val theoryTopics: List<TheoryTopic> = theoryParts.flatMap { it.topics }

/** Раздел, в котором лежит тема. */
fun TheoryTopic.part(): TheoryPart = theoryParts.first { this in it.topics }
