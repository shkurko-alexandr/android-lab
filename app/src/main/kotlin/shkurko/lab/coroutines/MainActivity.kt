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
import shkurko.lab.coroutines.theory.CardsScreen
import shkurko.lab.coroutines.theory.PartsScreen
import shkurko.lab.coroutines.theory.SearchScreen
import shkurko.lab.coroutines.theory.TheoryPart
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.TopicsScreen
import shkurko.lab.coroutines.theory.part
import shkurko.lab.coroutines.theory.theoryParts
import shkurko.lab.coroutines.theory.theoryTopics

/**
 * Навигация намеренно простая: стек строк-маршрутов.
 * «home» → «theory» (разделы) → «theory/part/1» (темы раздела) → «theory/topic/5» (карточки) → «lesson/4».
 * Поиск: «theory/search» → «theory/topic/5/2» (тема 5, сразу карточка 2).
 * «Назад» снимает верхний маршрут.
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
                // Сохраняет состояние экранов в стеке (например, открытую карточку темы),
                // пока поверх открыт другой экран.
                val stateHolder = rememberSaveableStateHolder()
                val open: (String) -> Unit = { backStack.add(it) }
                val back: () -> Unit = {
                    val closed = backStack.removeAt(backStack.lastIndex)
                    // Экран закрыт насовсем — забываем его состояние, иначе тема при следующем открытии
                    // вернётся на старую карточку, а не на первую непрочитанную.
                    if (closed !in backStack) stateHolder.removeState(closed)
                }
                val backTo: (String) -> Unit = { target -> while (backStack.last() != target) back() }
                val partRoute: (TheoryPart) -> String = { "theory/part/${theoryParts.indexOf(it)}" }
                // Переход «дальше» без лишних экранов в стеке: под темой всегда лежит список тем её раздела,
                // поэтому «назад» из следующей темы ведёт к её разделу.
                val showPart: (TheoryPart) -> Unit = { part ->
                    backTo("theory")
                    open(partRoute(part))
                }
                val showNextTopic: (TheoryTopic) -> Unit = { topic ->
                    val part = partRoute(topic.part())
                    if (part in backStack) backTo(part) else showPart(topic.part())
                    open("theory/topic/${theoryTopics.indexOf(topic)}")
                }
                BackHandler(enabled = backStack.size > 1, onBack = back)

                stateHolder.SaveableStateProvider(route) {
                    when {
                        route == "theory" -> PartsScreen(
                            progress = progress,
                            onBack = back,
                            onOpenPart = { open("theory/part/$it") },
                            onSearch = { open("theory/search") },
                        )

                        route == "theory/search" -> SearchScreen(
                            onBack = back,
                            onOpenCard = { topic, card -> open("theory/topic/${theoryTopics.indexOf(topic)}/$card") },
                        )

                        route.startsWith("theory/part/") -> TopicsScreen(
                            part = theoryParts[route.removePrefix("theory/part/").toInt()],
                            progress = progress,
                            onBack = back,
                            onOpenTopic = { open("theory/topic/${theoryTopics.indexOf(it)}") },
                            onOpenPart = showPart,
                        )

                        route.startsWith("theory/topic/") -> {
                            // «theory/topic/5» или «theory/topic/5/2» — из поиска, сразу на карточку 2
                            val ids = route.removePrefix("theory/topic/").split("/").map { it.toInt() }
                            val topic = theoryTopics[ids[0]]
                            val partRoute = "theory/part/${theoryParts.indexOf(topic.part())}"
                            CardsScreen(
                                topic = topic,
                                initialCard = ids.getOrNull(1),
                                onOpenPart = { if (partRoute in backStack) backTo(partRoute) else open(partRoute) },
                                progress = progress,
                                lessonTitle = ::lessonTitle,
                                availableLessons = allLessons.map { it.number }.toSet(),
                                onBack = back,
                                onBackToTheory = { backTo("theory") },
                                onOpenLesson = { open("lesson/$it") },
                                onOpenTopic = showNextTopic,
                            )
                        }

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
