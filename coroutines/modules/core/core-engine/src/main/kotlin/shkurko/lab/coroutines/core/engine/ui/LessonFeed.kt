package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.runtime.Composable
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.StepKind
import shkurko.lab.coroutines.core.engine.model.StepLabel
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

/**
 * Подписи экрана урока: [title] — раздел (первый шаг пути в шапке, заголовок списка), [topicWord] — «Урок 1»,
 * [toList] — кнопка стартового экрана, [step] — как называть шаг: «8 шагов»; [hint] — подсказка над списком,
 * [LETTER] — буква перед номером карточки («Т.7.4»), у «На практике» — «П».
 */
object LessonLabels {
    const val TITLE = "Уроки"
    const val TOPIC_WORD = "Урок"
    const val LETTER = "Т"
    const val TO_LIST = "К урокам"
    const val STEP = "шаг"
    const val STEPS_2_TO_4 = "шага"
    const val STEPS_MANY = "шагов"
    const val HINT = "Теория и опыты одной лентой — прочитал карточку, тут же проверил на таймлайне."
    const val RESET = "Сбросить прогресс урока"
    const val RESET_TITLE = "Сбросить прогресс урока?"
    const val RESET_MODULE = "Сбросить прогресс модуля"
    const val RESET_MODULE_TITLE = "Сбросить прогресс модуля?"
    const val RESET_ALL_TITLE = "Сбросить прогресс уроков?"
    const val RESET_ALL_TEXT = "Все уроки снова станут непройденными, а прошлые оценки их карточек и опытов — забытыми."

    /** Текст подтверждения сброса урока: пройденное и прошлые оценки. */
    fun resetText(title: String): String =
        "Карточки и опыты урока \"$title\" снова станут непройденными, а прошлые оценки — забытыми."

    fun resetModuleText(title: String): String =
        "Все уроки модуля \"$title\" снова станут непройденными, а прошлые оценки — забытыми."
}

/**
 * Лента урока: карточки теории между опытами темы. [steps] — порядок шагов ([TopicPage.Experiment] и
 * [TopicPage.Card]), [cardIds] — коды карточек (по ним хранится «прочитано»), [cardLabels] — вид и название для списка
 * на стартовом экране и значка в шапке. Карточку, отзывы о ней, о стартовом экране и об опыте (с текстом вкладки «Код»),
 * финал курса за последней темой рисует приложение ([card], [cardFeedback], [introFeedback], [experimentFeedback],
 * [courseEnd]): движок опытов о теории и отзывах не знает.
 */
class LessonFeed(
    val steps: List<TopicPage>,
    val cardIds: List<String>,
    val cardLabels: List<StepLabel>,
    val card: @Composable (index: Int) -> Unit,
    val cardFeedback: @Composable (index: Int) -> Unit,
    val introFeedback: @Composable () -> Unit,
    val experimentFeedback: @Composable (experiment: Experiment, code: String) -> Unit,
    val courseEnd: @Composable (onDismiss: () -> Unit) -> Unit,
) {
    internal val pages: TopicPages get() = TopicPages(steps)
}

/**
 * Название в шапке: на стартовом экране — «Урок 10»; на шаге — номер и что сделать ([step]): «10.3 · Запусти».
 * Вид шага показывает значок рядом, название опыта стоит на его странице.
 */
internal fun pageTitle(page: TopicPage, topic: ExperimentTopic, pages: TopicPages, step: StepKind?): String =
    when (page) {
        TopicPage.Intro -> "${LessonLabels.TOPIC_WORD} ${topic.number}"

        is TopicPage.Experiment, is TopicPage.Card -> "${pages.numberOf(
            topic.number,
            page,
        )} · ${checkNotNull(step).action}"
    }

/** Вид страницы для значка в шапке; у стартового экрана его нет. */
internal fun stepKind(page: TopicPage, experiments: List<Experiment>, feed: LessonFeed): StepKind? =
    if (page == TopicPage.Intro) null else stepLabel(page, experiments, feed).kind

/** Вид и название шага — для списка стартового экрана и значка в шапке. */
internal fun stepLabel(page: TopicPage, experiments: List<Experiment>, feed: LessonFeed): StepLabel = when (page) {
    is TopicPage.Experiment -> StepLabel(StepKind.Experiment, experiments[page.index].title)
    is TopicPage.Card -> feed.cardLabels[page.index]
    TopicPage.Intro -> error("стартовый экран — не шаг")
}
