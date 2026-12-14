package shkurko.lab.coroutines.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import shkurko.lab.coroutines.app.home.HomeScreen
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.lessons.content.LessonCatalog
import shkurko.lab.coroutines.lessons.content.lessonModules
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.searchSection
import shkurko.lab.coroutines.lessons.ui.AboutScreen
import shkurko.lab.coroutines.lessons.ui.ConceptsScreen
import shkurko.lab.coroutines.lessons.ui.LessonFeedScreen
import shkurko.lab.coroutines.lessons.ui.LessonModuleScreen
import shkurko.lab.coroutines.lessons.ui.LessonModulesScreen
import shkurko.lab.coroutines.lessons.ui.ReferenceExperimentsScreen
import shkurko.lab.coroutines.lessons.ui.ReferenceRoutes
import shkurko.lab.coroutines.lessons.ui.ReferenceScreen
import shkurko.lab.coroutines.lessons.ui.ShortcutsScreen
import shkurko.lab.coroutines.theory.coroutinesGuide
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.shell.searchSection
import shkurko.lab.kit.shell.setLabContent

/**
 * Каркас (тема, стек экранов на Navigation 3, теория, отзывы) — setLabContent из ../lab-kit/shell.
 * Здесь — только то, что есть у этого курса: главный экран, уроки и справочник. Теория курса — «На практике»:
 * ссылки с её карточек ведут в уроки.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lessonProgress = (application as CoroutineLabApp).lessonProgress
        setLabContent(
            theory = coroutinesTheory,
            guide = coroutinesGuide,
            experiments = LessonCatalog,
            search = listOf(lessons.searchSection(), coroutinesTheory.searchSection()),
        ) { route -> CourseScreens(route, lessonProgress) }
    }
}

@Composable
private fun LabShellScope.CourseScreens(route: Route.OfCourse, lessonProgress: ExperimentProgress) {
    when (route) {
        Route.Home -> HomeScreen(lessonProgress)

        Route.Lessons -> LessonModulesScreen(
            modules = lessonModules,
            progress = lessonProgress,
            onBack = nav::back,
            onOpen = { nav.open(Route.LessonModule(it.number)) },
            onReset = { forgetFeedback(lessons.flatMap { it.feedbackKeys }.toSet()) },
        )

        is Route.LessonModule ->
            LessonModuleScreen(lessonModules.first { it.number == route.number }, lessonProgress)

        is Route.Lesson ->
            LessonFeedScreen(lessons.first { it.number == route.number }, route.step, lessonProgress)

        is Route.CourseScreen -> ReferenceScreens(route)
    }
}

@Composable
private fun LabShellScope.ReferenceScreens(route: Route.CourseScreen) {
    when (route) {
        ReferenceRoutes.Concepts -> ConceptsScreen()

        ReferenceRoutes.Experiments -> ReferenceExperimentsScreen()

        ReferenceRoutes.About -> AboutScreen()

        ReferenceRoutes.Shortcuts -> ShortcutsScreen()

        // незнакомый экран (после обновления) — корень справочника, а не пустота
        else -> ReferenceScreen()
    }
}
