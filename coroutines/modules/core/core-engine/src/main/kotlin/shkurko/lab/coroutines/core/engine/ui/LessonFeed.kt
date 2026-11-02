package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.runtime.Composable
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

/**
 * Подписи экрана темы: раздел «Опыты» (тема из опытов) или «Уроки» (лента из карточек и опытов).
 * [section] — первый шаг пути в шапке, [topicWord] — «Тема 5» / «Урок 1», [toList] — кнопка стартового экрана,
 * [step] — как называть шаг: «Продолжить: опыт 2», «8 шагов».
 */
enum class TopicKind(
    val section: String,
    val topicWord: String,
    val toList: String,
    val step: String,
    val steps2to4: String,
    val stepsMany: String,
) {
    Experiments("Опыты", "Тема", "К темам", "опыт", "опыта", "опытов"),
    Lesson("Уроки", "Урок", "К урокам", "шаг", "шага", "шагов"),
    ;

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
    val card: @Composable (index: Int) -> Unit,
    val cardFeedback: @Composable (index: Int) -> Unit,
) {
    internal val pages: TopicPages get() = TopicPages(steps)

    /** Ключ прогресса карточки — рядом с опытами темы, но не совпадает с их `id`. */
    internal fun progressId(card: Int): String = "card:${cardIds[card]}"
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

/** Ключ прогресса шага: у опыта — его `id`, у карточки урока — `card:<id>`. */
internal fun stepId(page: TopicPage, experiments: List<Experiment>, feed: LessonFeed?): String = when (page) {
    is TopicPage.Experiment -> experiments[page.index].id
    is TopicPage.Card -> checkNotNull(feed).progressId(page.index)
    TopicPage.Intro -> error("стартовый экран — не шаг")
}

/** Название шага в списке стартового экрана. */
internal fun stepTitle(page: TopicPage, experiments: List<Experiment>, feed: LessonFeed?): String = when (page) {
    is TopicPage.Experiment -> experiments[page.index].title
    is TopicPage.Card -> checkNotNull(feed).cardTitles[page.index]
    TopicPage.Intro -> error("стартовый экран — не шаг")
}
