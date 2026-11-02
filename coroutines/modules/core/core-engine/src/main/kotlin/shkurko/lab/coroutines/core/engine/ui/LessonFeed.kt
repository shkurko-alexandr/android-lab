package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.runtime.Composable
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

/**
 * Подписи экрана темы: раздел «Опыты» (тема из опытов) или «Уроки» (лента из карточек и опытов).
 * [section] — первый шаг пути в шапке, [listTitle] — заголовок списка тем (у уроков с пометкой Beta: раздел сырой),
 * [topicWord] — «Тема 5» / «Урок 1», [toList] — кнопка стартового экрана,
 * [step] — как называть шаг: «Продолжить: опыт 2», «8 шагов»; [hint] — подсказка над списком тем.
 */
enum class TopicKind(
    val section: String,
    val listTitle: String,
    val topicWord: String,
    val toList: String,
    val step: String,
    val steps2to4: String,
    val stepsMany: String,
    val hint: String,
) {
    Experiments(
        "Опыты",
        "Опыты",
        "Тема",
        "К темам",
        "опыт",
        "опыта",
        "опытов",
        "Запусти код и смотри на таймлайн: что выполняется, что ждёт, на каком потоке.",
    ),
    Lesson(
        "Уроки",
        "Уроки · Beta",
        "Урок",
        "К урокам",
        "шаг",
        "шага",
        "шагов",
        "Beta: раздел сырой. Теория и опыты одной лентой — прочитал карточку, тут же проверил на таймлайне.",
    ),
    ;

    /** Подтверждение сброса всех тем: заголовок и текст. */
    val resetAllTitle: String
        get() = when (this) {
            Experiments -> "Сбросить прогресс опытов?"
            Lesson -> "Сбросить прогресс уроков?"
        }

    val resetAllText: String
        get() = when (this) {
            Experiments -> "Все опыты снова станут непройденными, а прошлые оценки опытов — забытыми."
            Lesson -> "Все уроки снова станут непройденными. Оценки карточек и опытов останутся."
        }

    /** Текст подтверждения сброса: у опытов забываются и оценки, у урока — только пройденное. */
    fun resetText(title: String): String = when (this) {
        Experiments -> "Опыты темы \"$title\" снова станут непройденными, а прошлые оценки — забытыми."
        Lesson -> "Карточки и опыты урока \"$title\" снова станут непройденными."
    }
}

/**
 * Лента урока: карточки теории между опытами темы. [steps] — порядок шагов ([TopicPage.Experiment] и
 * [TopicPage.Card]), [cardIds] — коды карточек (по ним хранится «прочитано»), [cardTitles] — для списка на
 * стартовом экране. Карточку и её отзыв рисует приложение ([card], [cardFeedback]): движок опытов о теории не знает.
 */
class LessonFeed(
    val steps: List<TopicPage>,
    val cardIds: List<String>,
    val cardTitles: List<String>,
    val cardNumbers: List<String>,
    val card: @Composable (index: Int) -> Unit,
    val cardFeedback: @Composable (index: Int) -> Unit,
) {
    internal val pages: TopicPages get() = TopicPages(steps)
}

/**
 * Ключи прогресса шагов по порядку: у опыта — его `id` ([experimentIds]), у карточки — `card:<id>` ([cardIds]),
 * чтобы не совпасть с опытами. Одно место для экрана темы и списка уроков.
 */
fun stepIds(steps: List<TopicPage>, experimentIds: List<String>, cardIds: List<String>): List<String> =
    steps.map { step ->
        when (step) {
            is TopicPage.Experiment -> experimentIds[step.index]
            is TopicPage.Card -> "card:${cardIds[step.index]}"
            TopicPage.Intro -> error("стартовый экран — не шаг")
        }
    }

/**
 * Название в шапке: на стартовом экране — «Тема 5» (полное название рядом, в карточке, а в шапке оно обрезалось),
 * на опыте — его заголовок, на карточке урока — «Теория» (её заголовок крупно в самой карточке).
 */
internal fun pageTitle(page: TopicPage, kind: TopicKind, topic: ExperimentTopic, experiments: List<Experiment>) =
    when (page) {
        TopicPage.Intro -> "${kind.topicWord} ${topic.number}"
        is TopicPage.Experiment -> experiments[page.index].title
        is TopicPage.Card -> "Теория"
    }

/** Название шага в списке стартового экрана. */
internal fun stepTitle(page: TopicPage, experiments: List<Experiment>, feed: LessonFeed?): String = when (page) {
    is TopicPage.Experiment -> experiments[page.index].title
    is TopicPage.Card -> checkNotNull(feed).cardTitles[page.index]
    TopicPage.Intro -> error("стартовый экран — не шаг")
}
