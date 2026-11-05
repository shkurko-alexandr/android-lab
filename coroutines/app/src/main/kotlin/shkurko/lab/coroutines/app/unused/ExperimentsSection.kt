package shkurko.lab.coroutines.app.unused

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.ui.ExperimentTopicsScreen
import shkurko.lab.coroutines.core.engine.ui.ExperimentsScreen
import shkurko.lab.coroutines.experiments.experimentTopics
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route

/**
 * Не используется с 0.43: прежний раздел «Опыты» — список тем опытов и тема целиком, со своим прогрессом.
 * Опыты теперь открываются только из уроков и справочника; код лежит для просмотра (docs/reports/).
 */
@Suppress("unused")
@Composable
internal fun LabShellScope.ExperimentsSection(route: Route, progress: ExperimentProgress) {
    when (route) {
        Route.ExperimentTopics -> ExperimentTopicsScreen(
            topics = experimentTopics,
            progress = progress,
            onBack = nav::back,
            onOpen = { nav.open(Route.ExperimentTopic(it.number)) },
            onReset = { forgetFeedback(FeedbackKind.Experiments, null) },
        )

        is Route.ExperimentTopic -> {
            val topic = experimentTopics.first { it.number == route.number }
            val night by services.themeSettings.night.collectAsStateWithLifecycle()
            ExperimentsScreen(
                topic = topic,
                topicCount = experimentTopics.maxOf { it.number }, // «Тема 5 из 21»
                progress = progress,
                onBack = nav::back,
                initialStep = route.experiment,
                // следующая тема — вместо текущей, чтобы «назад» вело к списку тем
                onNextTopic = experimentTopics.getOrNull(experimentTopics.indexOf(topic) + 1)?.let { next ->
                    {
                        nav.back()
                        nav.open(Route.ExperimentTopic(next.number))
                    }
                },
                // назад со старта — к последнему опыту прошлой темы, тоже вместо текущей
                onPreviousTopic = experimentTopics.getOrNull(experimentTopics.indexOf(topic) - 1)?.let { previous ->
                    {
                        nav.back()
                        nav.open(Route.ExperimentTopic(previous.number, previous.experimentIds.lastIndex))
                    }
                },
                allTopics = experimentTopics,
                onOpenTheory = {
                    nav.backTo(Route.Home)
                    nav.open(Route.Theory)
                },
                onHome = { nav.backTo(Route.Home) },
                nightPalette = night,
                onNightPalette = services.themeSettings::setNight,
                onReset = { forgetFeedback(FeedbackKind.Experiments, "${topic.number}") },
                feedback = { experiment, number, code ->
                    feedbackButton(
                        FeedbackSubject.experiment(
                            topic = topic.number,
                            id = experiment.id,
                            title = "Оцените опыт ${topic.number}.$number",
                            experimentTitle = experiment.title,
                            description = experiment.description,
                            code = code,
                        ),
                    )
                },
            )
        }

        Route.Home, Route.Theory, Route.Search, is Route.TheoryPart, is Route.TheoryTopic, Route.Lessons,
        is Route.LessonModule, is Route.Lesson, is Route.CourseScreen,
        -> Unit
    }
}
