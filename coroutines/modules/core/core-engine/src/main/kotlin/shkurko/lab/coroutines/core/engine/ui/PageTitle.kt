package shkurko.lab.coroutines.core.engine.ui

import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.StepKind
import shkurko.lab.coroutines.core.engine.model.StepLabel
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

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
