package shkurko.lab.compose.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import shkurko.lab.compose.theory.composeGuide
import shkurko.lab.compose.theory.composeTheory
import shkurko.lab.kit.shell.LabHomeScreen
import shkurko.lab.kit.shell.setLabContent

/**
 * Каркас (тема, стек экранов, теория, отзывы) — setLabContent из ../lab-kit/shell.
 * Своих экранов у курса пока нет: только главный. Уроки появятся позже — как в Coroutines Lab (Route.Lessons).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setLabContent(composeTheory, composeGuide) {
            LabHomeScreen(
                title = courseTitle(),
                theory = composeTheory,
                theoryHint = "Карточки по Jetpack Compose",
            )
        }
    }
}
