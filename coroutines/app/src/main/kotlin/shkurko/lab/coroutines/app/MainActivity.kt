package shkurko.lab.coroutines.app

import androidx.compose.runtime.Composable
import shkurko.lab.coroutines.app.home.HomeScreen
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
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.shell.LabActivity
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.shell.TheoryLinks
import shkurko.lab.kit.shell.searchSection

/**
 * Каркас (тема, стек экранов, теория, отзывы) — LabActivity из ../lab-kit/shell.
 * Здесь — только то, что есть у этого курса: главный экран, уроки и справочник. Теория курса — «На практике»:
 * ссылки с её карточек ведут в уроки. (Navigation Compose здесь только отвлекал бы от корутин: навигация — простой
 * стек экранов.)
 */
class MainActivity : LabActivity() {
    override val theory = coroutinesTheory

    override val experiments = LessonCatalog

    // финал «На практике» без кнопки «К опытам»: опыты живут в уроках
    override val theoryLinks = TheoryLinks(link = { Route.Lesson(it) }, end = null)

    override val search by lazy { listOf(lessons.searchSection(), theory.searchSection()) }

    private val lessonProgress get() = (application as CoroutineLabApp).lessonProgress

    @Composable
    override fun LabShellScope.Screen(route: Route) {
        when (route) {
            Route.Lessons -> LessonModulesScreen(
                modules = lessonModules,
                progress = lessonProgress,
                onBack = nav::back,
                onOpen = { nav.open(Route.LessonModule(it.number)) },
                onReset = { forgetFeedback(lessons.flatMap { it.feedbackKeys }.toSet()) },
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
            )

            is Route.CourseScreen -> ReferenceRoute(route)

            // раздела «Опыты» больше нет: сохранённый стек старой версии попадёт в справочник
            Route.ExperimentTopics, is Route.ExperimentTopic -> ReferenceExperimentsScreen()

            Route.Home -> HomeScreen(lessonProgress)

            // теорию и поиск рисует каркас — сюда её маршруты не приходят
            Route.Theory, Route.Search, is Route.TheoryPart, is Route.TheoryTopic -> Unit
        }
    }

    @Composable
    private fun LabShellScope.ReferenceRoute(route: Route.CourseScreen) {
        when (route) {
            ReferenceRoutes.Concepts -> ConceptsScreen()

            ReferenceRoutes.Experiments -> ReferenceExperimentsScreen()

            ReferenceRoutes.About -> AboutScreen()

            ReferenceRoutes.Shortcuts -> ShortcutsScreen()

            // незнакомый экран (после обновления) — корень справочника, а не пустота
            else -> ReferenceScreen()
        }
    }
}
