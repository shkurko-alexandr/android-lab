package shkurko.lab.coroutines

import androidx.compose.runtime.Composable
import shkurko.lab.coroutines.core.ui.LessonScreen
import shkurko.lab.coroutines.home.HomeScreen
import shkurko.lab.coroutines.lessons.allLessons
import shkurko.lab.coroutines.lessons.lessonTitle
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.shell.LabActivity
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.theory.LessonCatalog

/**
 * Каркас (тема, стек экранов, теория, отзывы) — LabActivity из ../lab-kit/shell.
 * Здесь — только то, что есть у этого курса: главный экран и уроки.
 * (Navigation Compose здесь только отвлекал бы от корутин: навигация — простой стек экранов.)
 */
class MainActivity : LabActivity() {
    override val theory = coroutinesTheory

    override val lessons = object : LessonCatalog {
        override fun title(number: Int) = lessonTitle(number)

        override fun isAvailable(number: Int) = allLessons.any { it.number == number }
    }

    @Composable
    override fun LabShellScope.Screen(route: Route) {
        if (route is Route.Lesson) {
            LessonScreen(allLessons.first { it.number == route.number }, onBack = nav::back)
        } else {
            HomeScreen()
        }
    }
}
