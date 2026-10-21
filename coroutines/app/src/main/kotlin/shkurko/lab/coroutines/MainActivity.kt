package shkurko.lab.coroutines

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import shkurko.lab.coroutines.core.ui.LessonScreen
import shkurko.lab.coroutines.home.HomeScreen
import shkurko.lab.coroutines.lessons.allLessons
import shkurko.lab.coroutines.lessons.lessonTitle
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.shell.LabShell

/**
 * Каркас (тема, стек экранов, теория, отзывы) — LabShell из ../lab-kit/shell.
 * Здесь — только то, что есть у этого курса: главный экран «home» и уроки «lesson/4».
 * (Navigation Compose здесь только отвлекал бы от корутин: навигация — простой стек строк-маршрутов.)
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val services = (application as CoroutineLabApp).services
        setContent {
            LabShell(
                theory = coroutinesTheory,
                services = services,
                appVersion = BuildConfig.VERSION_NAME,
                lessonTitle = ::lessonTitle,
                availableLessons = allLessons.map { it.number }.toSet(),
            ) { route ->
                if (route.startsWith("lesson/")) {
                    val number = route.removePrefix("lesson/").toInt()
                    LessonScreen(allLessons.first { it.number == number }, onBack = nav::back)
                } else {
                    HomeScreen()
                }
            }
        }
    }
}
