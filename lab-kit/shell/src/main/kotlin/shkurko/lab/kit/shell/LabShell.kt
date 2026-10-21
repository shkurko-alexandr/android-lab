package shkurko.lab.kit.shell

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.theme.LabAppTheme
import shkurko.lab.kit.feedback.Feedback
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackSheet
import shkurko.lab.kit.feedback.PartRatings
import shkurko.lab.kit.feedback.UserNameDialog
import shkurko.lab.kit.feedback.shareFeedbackCsv
import shkurko.lab.kit.theory.CardsScreen
import shkurko.lab.kit.theory.INTRO
import shkurko.lab.kit.theory.PartsScreen
import shkurko.lab.kit.theory.SearchScreen
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.TopicsScreen
import shkurko.lab.kit.theory.asText
import shkurko.lab.kit.theory.introCard

/** То, что курс получает в своих экранах: навигация, сервисы и «поменять имя для отзывов». */
class LabShellScope internal constructor(
    val nav: LabNavigator,
    val services: LabServices,
    val editUserName: () -> Unit,
)

/**
 * Каркас приложения курса: тема, стек экранов, все экраны теории, шторка отзыва и диалог имени.
 * Маршруты «theory…» рисует сам; остальные (главный экран «home», уроки) — [routes] курса.
 *
 * [lessonTitle] и [availableLessons] — для ссылок «Где посмотреть вживую» на карточках;
 * ссылка ведёт на маршрут «lesson/N» — его рисует курс.
 */
@Composable
fun LabShell(
    theory: Theory,
    services: LabServices,
    appVersion: String,
    lessonTitle: (Int) -> String? = { null },
    availableLessons: Set<Int> = emptySet(),
    routes: @Composable LabShellScope.(route: String) -> Unit,
) {
    // Каждый экран сам рисует свой Scaffold (верхнюю панель и отступы от системных баров).
    LabAppTheme {
        val nav = rememberLabNavigator()
        val context = LocalContext.current
        // Отзывы: какие карточки уже оценены и сколько отзывов ждут отправки
        val feedbackHistory by services.feedback.history.collectAsStateWithLifecycle()
        val feedbackPending by services.feedback.outbox.collectAsStateWithLifecycle()
        // последний отзыв на каждую карточку — средняя по частям (0 — только комментарий), её показывает кнопка
        val ratings = remember(feedbackHistory) {
            feedbackHistory.associate { it.cardId to (it.parts.average() ?: 0.0) }
        }
        val userName by services.feedbackUser.name.collectAsStateWithLifecycle()
        var feedbackCard by remember { mutableStateOf<TheoryCard?>(null) }
        // Черновики отзывов по id карточки: шторка их сохраняет, уходят они при уходе с карточки
        val drafts = remember { mutableStateMapOf<String, FeedbackDraft>() }
        val sendDraft: (cardId: String) -> Boolean = { cardId ->
            val draft = drafts.remove(cardId)
            // карточка темы или её стартовый экран (код «intro:<тема>»)
            val topic = theory.topics.firstOrNull { t ->
                t.cards.any { it.id == cardId } ||
                    theory.introCard(t).id == cardId
            }
            if (draft != null && topic != null) {
                val card = topic.cards.firstOrNull { it.id == cardId } ?: theory.introCard(topic)
                val user = services.feedbackUser
                val feedback = Feedback(
                    timestamp = Instant.now().toString(),
                    appVersion = appVersion,
                    user = user.name.value,
                    installId = user.installId,
                    device = user.device,
                    android = user.android,
                    part = theory.partOf(topic).id, // коды, а не названия: переименование не рвёт историю
                    topic = topic.id,
                    cardId = card.id,
                    comment = draft.comment.trim(),
                    cardText = card.asText(),
                    parts = draft.parts,
                )
                // в scope приложения: экран можно закрыть, отправка продолжится
                services.appScope.launch { services.feedback.submit(feedback) }
            }
            draft != null
        }
        // Ушли с карточки — её черновик отправляется
        val onLeaveCard: (TheoryCard) -> Unit = { card ->
            if (sendDraft(card.id)) Toast.makeText(context, "Спасибо за отзыв!", Toast.LENGTH_SHORT).show()
        }
        // Приложение ушло в фон — отправляем всё: процесс могут выгрузить, а черновики живут в памяти
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { drafts.keys.toList().forEach { sendDraft(it) } }
        // Имя спрашиваем один раз — при первом запуске
        var askName by rememberSaveable { mutableStateOf(!services.feedbackUser.nameAsked) }
        val scope = remember(nav, services) { LabShellScope(nav, services, editUserName = { askName = true }) }

        val partRoute: (TheoryPart) -> String = { "theory/part/${theory.parts.indexOf(it)}" }
        // Переход «дальше» без лишних экранов в стеке: под темой всегда лежит список тем её раздела,
        // поэтому «назад» из следующей темы ведёт к её разделу.
        val showPart: (TheoryPart) -> Unit = { part ->
            nav.backTo("theory")
            nav.open(partRoute(part))
        }
        val showNextTopic: (TheoryTopic) -> Unit = { topic ->
            val part = partRoute(theory.partOf(topic))
            if (part in nav) nav.backTo(part) else showPart(theory.partOf(topic))
            // следующая тема — всегда со стартового экрана: видно, что началась новая
            nav.open("theory/topic/${theory.topics.indexOf(topic)}/$INTRO")
        }
        BackHandler(enabled = nav.canGoBack, onBack = nav::back)

        val route = nav.route
        nav.stateHolder.SaveableStateProvider(route) {
            when {
                route == "theory" -> PartsScreen(
                    theory = theory,
                    progress = services.readProgress,
                    onBack = nav::back,
                    onOpenPart = { nav.open("theory/part/$it") },
                    onSearch = { nav.open("theory/search") },
                    feedbackPending = feedbackPending.size,
                    onExportFeedback = { shareFeedbackCsv(context, feedbackHistory) },
                )

                route == "theory/search" -> SearchScreen(
                    theory = theory,
                    onBack = nav::back,
                    onOpenCard = { topic, card -> nav.open("theory/topic/${theory.topics.indexOf(topic)}/$card") },
                )

                route.startsWith("theory/part/") -> TopicsScreen(
                    theory = theory,
                    part = theory.parts[route.removePrefix("theory/part/").toInt()],
                    progress = services.readProgress,
                    onBack = nav::back,
                    onOpenTopic = { nav.open("theory/topic/${theory.topics.indexOf(it)}") },
                    onOpenPart = showPart,
                )

                route.startsWith("theory/topic/") -> {
                    // «theory/topic/5» или «theory/topic/5/2» — из поиска, сразу на карточку 2;
                    // «theory/topic/5/-1» — со стартового экрана
                    val ids = route.removePrefix("theory/topic/").split("/").map { it.toInt() }
                    val topic = theory.topics[ids[0]]
                    val topicPart = partRoute(theory.partOf(topic))
                    CardsScreen(
                        theory = theory,
                        topic = topic,
                        initialCard = ids.getOrNull(1),
                        onOpenPart = { if (topicPart in nav) nav.backTo(topicPart) else nav.open(topicPart) },
                        progress = services.readProgress,
                        lessonTitle = lessonTitle,
                        availableLessons = availableLessons,
                        onBack = nav::back,
                        onOpenLesson = { nav.open("lesson/$it") },
                        onOpenTopic = showNextTopic,
                        onFeedback = { feedbackCard = it },
                        ratings = ratings,
                        draftIds = drafts.keys,
                        onLeaveCard = onLeaveCard,
                    )
                }

                else -> scope.routes(route)
            }
        }

        feedbackCard?.let { card ->
            // черновик, а если его нет — прошлые оценки без прошлого комментария: дописывать его не нужно
            val initial = drafts[card.id]
                ?: FeedbackDraft(feedbackHistory.lastOrNull { it.cardId == card.id }?.parts ?: PartRatings())
            FeedbackSheet(
                cardTitle = card.title,
                hasCode = listOfNotNull(card.code, card.bad, card.good).isNotEmpty(),
                hasAnalogy = card.analogy.isNotBlank(),
                question = if (card.id.startsWith("intro:")) "Как вам тема?" else "Как вам карточка?",
                initial = initial,
                onClose = { draft ->
                    // ничего не поменяли — черновик не нужен (иначе прошлые оценки ушли бы ещё раз)
                    when {
                        draft == initial -> Unit
                        draft.isEmpty -> drafts.remove(card.id)
                        else -> drafts[card.id] = draft
                    }
                    feedbackCard = null
                },
            )
        }

        if (askName) {
            UserNameDialog(
                initial = userName,
                onSave = {
                    services.feedbackUser.saveName(it)
                    askName = false
                },
                onSkip = {
                    services.feedbackUser.saveName(userName) // «Пропустить» — тоже ответ: больше не спрашиваем
                    askName = false
                },
            )
        }
    }
}
