package shkurko.lab.coroutines

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.ui.LessonScreen
import shkurko.lab.coroutines.core.engine.ui.LessonsScreen
import shkurko.lab.coroutines.home.HomeScreen
import shkurko.lab.coroutines.lessons.allLessons
import shkurko.lab.coroutines.lessons.lessonTitle
import shkurko.lab.coroutines.lessons.plannedLessons
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.shell.LabActivity
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.theory.LessonCatalog

/**
 * Каркас (тема, стек экранов, теория, отзывы) — LabActivity из ../lab-kit/shell.
 * Здесь — только то, что есть у этого курса: главный экран и опыты.
 * (Navigation Compose здесь только отвлекал бы от корутин: навигация — простой стек экранов.)
 */
class MainActivity : LabActivity() {
    override val theory = coroutinesTheory

    override val lessons = object : LessonCatalog {
        override fun title(number: Int) = lessonTitle(number)

        override fun isAvailable(number: Int) = allLessons.any { it.number == number }
    }

    private val progress get() = (application as CoroutineLabApp).experimentProgress

    @Composable
    override fun LabShellScope.Screen(route: Route) {
        when (route) {
            Route.Lessons -> LessonsScreen(
                lessons = allLessons,
                planned = plannedLessons.map { it.number to it.title },
                progress = progress,
                onBack = nav::back,
                onOpen = { nav.open(Route.Lesson(it.number)) },
                onReset = { forgetFeedback(FeedbackKind.Experiments, null) },
            )

            is Route.Lesson -> {
                val lesson = allLessons.first { it.number == route.number }
                val night by services.themeSettings.night.collectAsStateWithLifecycle()
                LessonScreen(
                    lesson = lesson,
                    // «Тема 21 из 21»: номера тем идут по плану, часть ещё не готова
                    lessonCount = (allLessons.map { it.number } + plannedLessons.map { it.number }).max(),
                    progress = progress,
                    onBack = nav::back,
                    initialExperiment = route.experiment,
                    nextLesson = allLessons.getOrNull(allLessons.indexOf(lesson) + 1),
                    // следующая тема — вместо текущей, чтобы «назад» вело к списку тем
                    onOpenLesson = {
                        nav.back()
                        nav.open(Route.Lesson(it.number))
                    },
                    onHome = { nav.backTo(Route.Home) },
                    nightPalette = night,
                    onNightPalette = services.themeSettings::setNight,
                    onReset = { forgetFeedback(FeedbackKind.Experiments, "${lesson.number}") },
                    feedback = { scenario, code ->
                        feedbackButton(
                            FeedbackSubject(
                                kind = FeedbackKind.Experiments,
                                part = "experiments",
                                topic = "${lesson.number}",
                                id = scenario.id,
                                title = scenario.title,
                                text = listOf(scenario.title, scenario.description, code).joinToString("\n\n"),
                            ),
                        )
                    },
                )
            }

            else -> HomeScreen(progress)
        }
    }
}
