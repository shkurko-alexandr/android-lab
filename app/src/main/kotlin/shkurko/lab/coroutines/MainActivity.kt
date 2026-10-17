package shkurko.lab.coroutines

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import shkurko.lab.coroutines.core.ui.LessonScreen
import shkurko.lab.coroutines.designsystem.theme.CoroutineLabTheme
import shkurko.lab.coroutines.home.HomeScreen
import shkurko.lab.coroutines.lessons.allLessons
import shkurko.lab.coroutines.lessons.lessonTitle
import shkurko.lab.coroutines.reference.BestPracticesScreen
import shkurko.lab.coroutines.theory.CardsScreen
import shkurko.lab.coroutines.theory.TopicsScreen
import shkurko.lab.coroutines.theory.theoryTopics

/**
 * Навигация намеренно простая: стек строк-маршрутов.
 * «home» → «theory» → «theory/2» → «lesson/4»; «назад» снимает верхний маршрут.
 * (Navigation Compose здесь только отвлекал бы от корутин.)
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Тема — из модуля :designsystem. Каждый экран сам рисует свой Scaffold
            // (верхнюю панель и отступы от системных баров).
            CoroutineLabTheme {
                val progress = (application as CoroutineLabApp).readProgress
                val backStack = rememberSaveable(saver = backStackSaver) { mutableStateListOf("home") }
                val route = backStack.last()
                val open: (String) -> Unit = { backStack.add(it) }
                val back: () -> Unit = { backStack.removeAt(backStack.lastIndex) }
                BackHandler(enabled = backStack.size > 1, onBack = back)

                // Сохраняет состояние экранов в стеке (например, открытую карточку темы),
                // пока поверх открыт другой экран.
                val stateHolder = rememberSaveableStateHolder()
                stateHolder.SaveableStateProvider(route) {
                    when {
                        route == "theory" -> TopicsScreen(progress, onBack = back, onOpenTopic = { open("theory/$it") })

                        route.startsWith("theory/") -> CardsScreen(
                            topic = theoryTopics[route.removePrefix("theory/").toInt()],
                            progress = progress,
                            lessonTitle = ::lessonTitle,
                            availableLessons = allLessons.map { it.number }.toSet(),
                            onBack = back,
                            onOpenLesson = { open("lesson/$it") },
                        )

                        route == "practices" -> BestPracticesScreen(onBack = back)

                        route.startsWith("lesson/") -> {
                            val number = route.removePrefix("lesson/").toInt()
                            LessonScreen(allLessons.first { it.number == number }, onBack = back)
                        }

                        else -> HomeScreen(progress, onOpen = open)
                    }
                }
            }
        }
    }
}

private val backStackSaver = listSaver<SnapshotStateList<String>, String>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)
