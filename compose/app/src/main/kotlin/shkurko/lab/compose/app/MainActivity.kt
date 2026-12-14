package shkurko.lab.compose.app

import androidx.compose.runtime.Composable
import shkurko.lab.compose.theory.composeTheory
import shkurko.lab.kit.shell.LabActivity
import shkurko.lab.kit.shell.LabHomeScreen
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route

/**
 * Каркас (тема, стек экранов, теория, отзывы) — LabActivity из ../lab-kit/shell.
 * Своих экранов у курса пока нет: только главный. Уроки появятся позже — как в Coroutines Lab (Route.Lessons).
 */
class MainActivity : LabActivity() {
    override val theory = composeTheory

    @Composable
    override fun LabShellScope.Screen(route: Route.OfCourse) {
        LabHomeScreen(
            title = courseTitle(),
            theory = composeTheory,
            theoryHint = "Карточки по Jetpack Compose",
        )
    }
}
