package shkurko.lab.coroutines.app.lessons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.ui.ExperimentTopicsScreen
import shkurko.lab.coroutines.core.engine.ui.ExperimentsScreen
import shkurko.lab.coroutines.core.engine.ui.LessonFeed
import shkurko.lab.coroutines.core.engine.ui.TopicKind
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.theory.ExperimentCatalog
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryCardView
import shkurko.lab.kit.theory.asText

/** «Уроки» — список уроков с прогрессом, тем же экраном, что «Опыты». */
@Composable
fun LabShellScope.LessonListScreen(progress: ExperimentProgress) {
    ExperimentTopicsScreen(
        topics = lessons.map { it.topic },
        progress = progress,
        onBack = nav::back,
        onOpen = { nav.open(Route.Lesson(it.number)) },
        kind = TopicKind.Lesson,
        stepIds = { topic -> lessons.first { it.topic == topic }.stepIds },
    )
}

/**
 * Урок — лента на экране опытов: карточки рисует теория ([TheoryCardView]), отзыв о карточке уходит туда же, куда
 * из теории (тот же код — те же черновик и оценка), отзыв об опыте — как из «Опытов».
 */
@Composable
fun LabShellScope.LessonFeedScreen(lesson: Lesson, progress: ExperimentProgress, theory: Theory) {
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    val cards = remember(lesson) { lesson.cardSteps.map { it.shown(theory) } }
    val feed = LessonFeed(
        steps = lesson.pages,
        cardIds = cards.map { it.id },
        cardTitles = cards.map { it.title },
        card = { TheoryCardView(cards[it], ExperimentCatalog.None, onOpenExperiments = {}, onShowAnswer = {}) },
        cardFeedback = { feedbackButton(cardSubject(theory, cards[it])) },
    )
    val index = lessons.indexOf(lesson)
    ExperimentsScreen(
        topic = lesson.topic,
        topicCount = lessons.size,
        progress = progress,
        onBack = nav::back,
        // соседний урок — вместо текущего, чтобы «назад» вело к списку уроков
        onNextTopic = lessons.getOrNull(index + 1)?.let { next -> { replaceWith(Route.Lesson(next.number)) } },
        onPreviousTopic = lessons.getOrNull(index - 1)?.let { previous ->
            { replaceWith(Route.Lesson(previous.number)) }
        },
        onHome = { nav.backTo(Route.Home) },
        feedback = { experiment, _, code -> feedbackButton(experimentSubject(lesson, experiment, code)) },
        nightPalette = night,
        onNightPalette = services.themeSettings::setNight,
        kind = TopicKind.Lesson,
        feed = feed,
    )
}

private fun LabShellScope.replaceWith(route: Route) {
    nav.back()
    nav.open(route)
}

/** Отзыв о карточке урока — как из теории: лист теории, коды раздела, темы и карточки. */
private fun cardSubject(theory: Theory, card: TheoryCard): FeedbackSubject {
    val (topic, _) = checkNotNull(theory.findCard(card.id))
    return FeedbackSubject(
        kind = FeedbackKind.Theory,
        part = theory.partOf(topic).id,
        topic = topic.id,
        id = card.id,
        title = "Оцените карточку ${theory.cardNumber(card.id).orEmpty()}",
        text = card.asText(),
        hasCode = listOfNotNull(card.code, card.bad, card.good).isNotEmpty(),
        hasAnalogy = card.analogy.isNotBlank(),
        subject = "этой карточке",
        textLabel = "Текст",
        hasTrace = false,
    )
}

/** Отзыв об опыте урока — как из «Опытов»: номер опыта — его место в теме опытов, а не в ленте урока. */
private fun experimentSubject(lesson: Lesson, experiment: Experiment, code: String): FeedbackSubject {
    val number = lesson.source.experimentIds.indexOf(experiment.id) + 1
    return FeedbackSubject(
        kind = FeedbackKind.Experiments,
        part = "experiments",
        topic = "${lesson.number}",
        id = experiment.id,
        title = "Оцените опыт ${lesson.number}.$number",
        text = listOf(experiment.title, experiment.description, code).joinToString("\n\n"),
    )
}
