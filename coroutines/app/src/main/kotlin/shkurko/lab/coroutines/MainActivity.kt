package shkurko.lab.coroutines

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.ui.LessonScreen
import shkurko.lab.coroutines.home.HomeScreen
import shkurko.lab.coroutines.lessons.allLessons
import shkurko.lab.coroutines.lessons.lessonTitle
import shkurko.lab.coroutines.theory.coroutinesTheory as theory
import shkurko.lab.kit.designsystem.theme.LabAppTheme
import shkurko.lab.kit.feedback.Feedback
import shkurko.lab.kit.feedback.FeedbackSheet
import shkurko.lab.kit.feedback.UserNameDialog
import shkurko.lab.kit.feedback.shareFeedbackCsv
import shkurko.lab.kit.theory.CardsScreen
import shkurko.lab.kit.theory.PartsScreen
import shkurko.lab.kit.theory.SearchScreen
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.TopicsScreen
import shkurko.lab.kit.theory.asText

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
            LabAppTheme {
                val app = application as CoroutineLabApp
                val progress = app.readProgress
                val context = LocalContext.current
                // Отзывы: какие карточки уже оценены и сколько отзывов ждут отправки
                val feedbackHistory by app.feedback.history.collectAsStateWithLifecycle()
                val feedbackPending by app.feedback.outbox.collectAsStateWithLifecycle()
                // последняя оценка каждой карточки — её показывает кнопка под карточкой
                val ratings = remember(feedbackHistory) { feedbackHistory.associate { it.cardId to it.rating } }
                val userName by app.feedbackUser.name.collectAsStateWithLifecycle()
                var feedbackCard by remember { mutableStateOf<TheoryCard?>(null) }
                // Имя спрашиваем один раз — при первом запуске
                var askName by rememberSaveable { mutableStateOf(!app.feedbackUser.nameAsked) }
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
                val partRoute: (TheoryPart) -> String = { "theory/part/${theory.parts.indexOf(it)}" }
                // Переход «дальше» без лишних экранов в стеке: под темой всегда лежит список тем её раздела,
                // поэтому «назад» из следующей темы ведёт к её разделу.
                val showPart: (TheoryPart) -> Unit = { part ->
                    backTo("theory")
                    open(partRoute(part))
                }
                val showNextTopic: (TheoryTopic) -> Unit = { topic ->
                    val part = partRoute(theory.partOf(topic))
                    if (part in backStack) backTo(part) else showPart(theory.partOf(topic))
                    open("theory/topic/${theory.topics.indexOf(topic)}")
                }
                BackHandler(enabled = backStack.size > 1, onBack = back)

                stateHolder.SaveableStateProvider(route) {
                    when {
                        route == "theory" -> PartsScreen(
                            theory = theory,
                            progress = progress,
                            onBack = back,
                            onOpenPart = { open("theory/part/$it") },
                            onSearch = { open("theory/search") },
                            feedbackPending = feedbackPending.size,
                            onExportFeedback = { shareFeedbackCsv(context, feedbackHistory) },
                        )

                        route == "theory/search" -> SearchScreen(
                            theory = theory,
                            onBack = back,
                            onOpenCard = { topic, card -> open("theory/topic/${theory.topics.indexOf(topic)}/$card") },
                        )

                        route.startsWith("theory/part/") -> TopicsScreen(
                            theory = theory,
                            part = theory.parts[route.removePrefix("theory/part/").toInt()],
                            progress = progress,
                            onBack = back,
                            onOpenTopic = { open("theory/topic/${theory.topics.indexOf(it)}") },
                            onOpenPart = showPart,
                        )

                        route.startsWith("theory/topic/") -> {
                            // «theory/topic/5» или «theory/topic/5/2» — из поиска, сразу на карточку 2
                            val ids = route.removePrefix("theory/topic/").split("/").map { it.toInt() }
                            val topic = theory.topics[ids[0]]
                            val partRoute = "theory/part/${theory.parts.indexOf(theory.partOf(topic))}"
                            CardsScreen(
                                theory = theory,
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
                                onFeedback = { feedbackCard = it },
                                ratings = ratings,
                            )
                        }

                        route.startsWith("lesson/") -> {
                            val number = route.removePrefix("lesson/").toInt()
                            LessonScreen(allLessons.first { it.number == number }, onBack = back)
                        }

                        else -> HomeScreen(progress, userName, onEditName = { askName = true }, onOpen = open)
                    }
                }

                feedbackCard?.let { card ->
                    FeedbackSheet(
                        cardTitle = card.title,
                        previous = feedbackHistory.lastOrNull { it.cardId == card.id },
                        onDismiss = { feedbackCard = null },
                        onSubmit = { rating, comment ->
                            val topic = theory.topics.first { card in it.cards }
                            val user = app.feedbackUser
                            val feedback = Feedback(
                                timestamp = Instant.now().toString(),
                                appVersion = BuildConfig.VERSION_NAME,
                                user = user.name.value,
                                installId = user.installId,
                                device = user.device,
                                android = user.android,
                                part = theory.partOf(topic).id, // коды, а не названия: переименование не рвёт историю
                                topic = topic.id,
                                cardId = card.id,
                                rating = rating,
                                comment = comment,
                                cardText = card.asText(),
                            )
                            // в scope приложения: экран можно закрыть, отправка продолжится
                            app.appScope.launch { app.feedback.submit(feedback) }
                            feedbackCard = null
                            Toast.makeText(context, "Спасибо за отзыв!", Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                if (askName) {
                    UserNameDialog(
                        initial = userName,
                        onSave = {
                            app.feedbackUser.saveName(it)
                            askName = false
                        },
                        onSkip = {
                            app.feedbackUser.saveName(userName) // «Пропустить» — тоже ответ: больше не спрашиваем
                            askName = false
                        },
                    )
                }
            }
        }
    }
}

private val backStackSaver = listSaver<SnapshotStateList<String>, String>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)
