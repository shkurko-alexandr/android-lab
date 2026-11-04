package shkurko.lab.coroutines.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.app.home.HomeScreen
import shkurko.lab.coroutines.core.engine.ui.ExperimentTopicsScreen
import shkurko.lab.coroutines.core.engine.ui.ExperimentsScreen
import shkurko.lab.coroutines.experiments.experimentTopics
import shkurko.lab.coroutines.experiments.topicTitle
import shkurko.lab.coroutines.lessons.content.lessonModules
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.ui.LessonFeedScreen
import shkurko.lab.coroutines.lessons.ui.LessonModuleScreen
import shkurko.lab.coroutines.lessons.ui.LessonModulesScreen
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.shell.LabActivity
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.theory.ExperimentCatalog

/**
 * Каркас (тема, стек экранов, теория, отзывы) — LabActivity из ../lab-kit/shell.
 * Здесь — только то, что есть у этого курса: главный экран, опыты и уроки (эксперимент).
 * (Navigation Compose здесь только отвлекал бы от корутин: навигация — простой стек экранов.)
 */
class MainActivity : LabActivity() {
    override val theory = coroutinesTheory

    override val experiments = object : ExperimentCatalog {
        override fun title(number: Int) = topicTitle(number)

        override fun isAvailable(number: Int) = experimentTopics.any { it.number == number }
    }

    private val progress get() = (application as CoroutineLabApp).experimentProgress

    private val lessonProgress get() = (application as CoroutineLabApp).lessonProgress

    @Composable
    override fun LabShellScope.Screen(route: Route) {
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

            Route.Lessons -> LessonModulesScreen(
                modules = lessonModules,
                progress = lessonProgress,
                onBack = nav::back,
                onOpen = { nav.open(Route.LessonModule(it.number)) },
            )

            is Route.LessonModule -> LessonModuleScreen(
                lessonModules.first {
                    it.number == route.number
                },
                lessonProgress,
            )

            is Route.Lesson -> LessonFeedScreen(
                lessons.first {
                    it.number == route.number
                },
                route.step,
                lessonProgress,
                theory,
            )

            Route.Home -> HomeScreen(progress, lessonProgress)

            // теорию рисует каркас — сюда её маршруты не приходят
            Route.Theory, Route.Search, is Route.TheoryPart, is Route.TheoryTopic -> Unit
        }
    }
}
