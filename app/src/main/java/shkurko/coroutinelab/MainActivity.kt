package shkurko.coroutinelab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import shkurko.coroutinelab.core.ui.LessonScreen
import shkurko.coroutinelab.home.HomeScreen
import shkurko.coroutinelab.lessons.allLessons
import shkurko.coroutinelab.reference.BestPracticesScreen
import shkurko.coroutinelab.reference.GlossaryScreen

/**
 * Навигация намеренно простая: текущий экран — это строка-маршрут.
 * (Navigation Compose здесь только отвлекал бы от корутин.)
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    var route by rememberSaveable { mutableStateOf("home") }
                    BackHandler(enabled = route != "home") { route = "home" }
                    val goHome = { route = "home" }

                    Box(Modifier.safeDrawingPadding()) {
                        when {
                            route == "glossary" -> GlossaryScreen(onBack = goHome)
                            route == "practices" -> BestPracticesScreen(onBack = goHome)
                            route.startsWith("lesson/") -> {
                                val number = route.removePrefix("lesson/").toInt()
                                LessonScreen(allLessons.first { it.number == number }, onBack = goHome)
                            }
                            else -> HomeScreen(onOpen = { route = it })
                        }
                    }
                }
            }
        }
    }
}
