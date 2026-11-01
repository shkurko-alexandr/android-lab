package shkurko.lab.coroutines.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.app.home.HomeScreen
import shkurko.lab.coroutines.core.engine.ui.ExperimentTopicsScreen
import shkurko.lab.coroutines.core.engine.ui.ExperimentsScreen
import shkurko.lab.coroutines.lessons.experimentTopics
import shkurko.lab.coroutines.lessons.plannedTopics
import shkurko.lab.coroutines.lessons.topicTitle
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.shell.LabActivity
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.theory.ExperimentCatalog

/**
 * Каркас (тема, стек экранов, теория, отзывы) — LabActivity из ../lab-kit/shell.
 * Здесь — только то, что есть у этого курса: главный экран и опыты.
 * (Navigation Compose здесь только отвлекал бы от корутин: навигация — простой стек экранов.)
 */
class MainActivity : LabActivity() {
    override val theory = coroutinesTheory

    override val experiments = object : ExperimentCatalog {
        override fun title(number: Int) = topicTitle(number)

        override fun isAvailable(number: Int) = experimentTopics.any { it.number == number }
    }

    private val progress get() = (application as CoroutineLabApp).experimentProgress

    @Composable
    override fun LabShellScope.Screen(route: Route) {
        when (route) {
            Route.ExperimentTopics -> ExperimentTopicsScreen(
                topics = experimentTopics,
                planned = plannedTopics,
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
                    // «Тема 21 из 21»: номера тем идут по плану, часть ещё не готова
                    topicCount = (experimentTopics.map { it.number } + plannedTopics.map { it.number }).max(),
                    progress = progress,
                    onBack = nav::back,
                    initialExperiment = route.experiment,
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
                            FeedbackSubject(
                                kind = FeedbackKind.Experiments,
                                part = "experiments",
                                topic = "${topic.number}",
                                id = experiment.id,
                                title = "Оцените опыт ${topic.number}.$number",
                                text = listOf(experiment.title, experiment.description, code).joinToString("\n\n"),
                            ),
                        )
                    },
                )
            }

            Route.Home -> HomeScreen(progress)

            // теорию рисует каркас — сюда её маршруты не приходят
            Route.Theory, Route.Search, is Route.TheoryPart, is Route.TheoryTopic -> Unit
        }
    }
}
