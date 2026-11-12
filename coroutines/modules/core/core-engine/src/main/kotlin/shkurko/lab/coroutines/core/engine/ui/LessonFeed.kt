package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.runtime.Composable
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.StepKind
import shkurko.lab.coroutines.core.engine.model.StepLabel
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

/**
 * Подписи экрана темы: раздел «Опыты» (тема из опытов) или «Уроки» (лента из карточек и опытов).
 * [section] — первый шаг пути в шапке, [listTitle] — заголовок списка тем,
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
        "Уроки",
        "Урок",
        "К урокам",
        "шаг",
        "шага",
        "шагов",
        "Теория и опыты одной лентой — прочитал карточку, тут же проверил на таймлайне.",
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
            Lesson -> "Все уроки снова станут непройденными, а прошлые оценки их карточек и опытов — забытыми."
        }

    /** Текст подтверждения сброса темы: пройденное и прошлые оценки. */
    fun resetText(title: String): String = when (this) {
        Experiments -> "Опыты темы \"$title\" снова станут непройденными, а прошлые оценки — забытыми."
        Lesson -> "Карточки и опыты урока \"$title\" снова станут непройденными, а прошлые оценки — забытыми."
    }
}

/**
 * Лента урока: карточки теории между опытами темы. [steps] — порядок шагов ([TopicPage.Experiment] и
 * [TopicPage.Card]), [cardIds] — коды карточек (по ним хранится «прочитано»), [cardLabels] — вид и название для списка
 * на стартовом экране и значка в шапке. Карточку и её отзыв, а также отзыв о стартовом экране рисует приложение
 * ([card], [cardFeedback], [introFeedback]): движок опытов о теории и отзывах не знает.
 */
class LessonFeed(
    val steps: List<TopicPage>,
    val cardIds: List<String>,
    val cardLabels: List<StepLabel>,
    val card: @Composable (index: Int) -> Unit,
    val cardFeedback: @Composable (index: Int) -> Unit,
    val introFeedback: @Composable () -> Unit,
) {
    internal val pages: TopicPages get() = TopicPages(steps)
}

/**
 * Название в шапке: на стартовом экране — «Тема 5»; на шаге урока — номер и что сделать ([step]): «10.3 · Запусти»;
 * в теме опытов — «Опыт 5.2». Вид шага показывает значок рядом, название опыта стоит на его странице.
 */
internal fun pageTitle(
    page: TopicPage,
    kind: TopicKind,
    topic: ExperimentTopic,
    pages: TopicPages,
    step: StepKind?,
): String = when (page) {
    TopicPage.Intro -> "${kind.topicWord} ${topic.number}"

    is TopicPage.Experiment, is TopicPage.Card -> {
        val number = pages.numberOf(topic.number, page)
        when (kind) {
            TopicKind.Experiments -> "${kind.step.replaceFirstChar { it.uppercase() }} $number"
            TopicKind.Lesson -> "$number · ${checkNotNull(step).action}"
        }
    }
}

/** Вид страницы для значка в шапке; у стартового экрана его нет. */
internal fun stepKind(page: TopicPage, experiments: List<Experiment>, feed: LessonFeed?): StepKind? =
    if (page == TopicPage.Intro) null else stepLabel(page, experiments, feed).kind

/** Вид и название шага — для списка стартового экрана и значка в шапке. */
internal fun stepLabel(page: TopicPage, experiments: List<Experiment>, feed: LessonFeed?): StepLabel = when (page) {
    is TopicPage.Experiment -> StepLabel(StepKind.Experiment, experiments[page.index].title)
    is TopicPage.Card -> checkNotNull(feed).cardLabels[page.index]
    TopicPage.Intro -> error("стартовый экран — не шаг")
}
