package shkurko.lab.compose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import shkurko.lab.compose.theory.composeTheory
import shkurko.lab.kit.shell.LabHomeScreen
import shkurko.lab.kit.shell.LabShell

/**
 * Каркас (тема, стек экранов, теория, отзывы) — LabShell из ../lab-kit/shell.
 * Своих маршрутов у курса пока нет: только главный экран. Уроки появятся позже — маршруты «lesson/N».
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val services = (application as ComposeLabApp).services
        setContent {
            LabShell(theory = composeTheory, services = services, appVersion = BuildConfig.VERSION_NAME) {
                LabHomeScreen(
                    title = "Compose Lab",
                    appVersion = BuildConfig.VERSION_NAME,
                    theory = composeTheory,
                    theoryHint = "Карточки по Jetpack Compose",
                    // название красной плашкой — отличить Compose Lab от Coroutines Lab с первого взгляда
                    titleColor = MaterialTheme.colorScheme.errorContainer,
                    titleContentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}
