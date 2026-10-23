package shkurko.lab.kit.shell

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import shkurko.lab.kit.feedback.FeedbackDrafts
import shkurko.lab.kit.feedback.FeedbackSheet
import shkurko.lab.kit.feedback.UserNameDialog
import shkurko.lab.kit.feedback.shareFeedbackCsv
import shkurko.lab.kit.theory.CardsScreen
import shkurko.lab.kit.theory.PartsScreen
import shkurko.lab.kit.theory.SearchScreen
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.TopicsScreen
import shkurko.lab.kit.theory.asText
import shkurko.lab.kit.updater.UpdateDialog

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
    // Палитру тёмной темы выбирают на главном экране — тема меняется сразу.
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    LabAppTheme(nightPalette = night) {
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
        // Черновики отзывов: правила — в FeedbackDrafts, здесь только отправка
        val drafts = remember { FeedbackDrafts() }
        val draftMap by drafts.drafts.collectAsStateWithLifecycle()
        val send: (cardId: String, draft: FeedbackDraft) -> Unit = { cardId, draft ->
            theory.findCard(cardId)?.let { (topic, card) ->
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
        }
        // Ушли с карточки — её черновик отправляется (без тоста: отправку видно по кнопке «Оценка 4»)
        val onLeaveCard: (TheoryCard) -> Unit = { card -> drafts.take(card.id)?.let { send(card.id, it) } }
        // Приложение ушло в фон — отправляем всё: процесс могут выгрузить, а черновики живут в памяти
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { drafts.takeAll().forEach { (id, draft) -> send(id, draft) } }
        // Имя спрашиваем один раз — при первом запуске
        var askName by rememberSaveable { mutableStateOf(!services.feedbackUser.nameAsked) }
        val scope = remember(nav, services) { LabShellScope(nav, services, editUserName = { askName = true }) }

        val partRoute: (TheoryPart) -> String = { "theory/part/${theory.parts.indexOf(it)}" }
        val showPart: (TheoryPart) -> Unit = { nav.showPart(partRoute(it)) }
        val showNextTopic: (TheoryTopic) -> Unit = { topic ->
            nav.showNextTopic(partRoute(theory.partOf(topic)), "theory/topic/${theory.topics.indexOf(topic)}")
        }
        BackHandler(enabled = nav.canGoBack, onBack = nav::back)

        // Автообновление: на старте — тихая проверка (не чаще раза в час), вручную — тап по версии на главном
        val updater = services.updater
        val updateState by updater.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { updater.check(manual = false) }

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
                    onHome = { nav.backTo("home") },
                    nightPalette = night,
                    onNightPalette = services.themeSettings::setNight,
                )

                route.startsWith("theory/topic/") -> {
                    // «theory/topic/5» — со стартового экрана темы, «theory/topic/5/2» — из поиска, сразу на карточку 2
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
                        draftRatings = draftMap.mapValues { it.value.parts.average() ?: 0.0 },
                        onLeaveCard = onLeaveCard,
                        onHome = { nav.backTo("home") },
                        nightPalette = night,
                        onNightPalette = services.themeSettings::setNight,
                    )
                }

                else -> scope.routes(route)
            }
        }

        feedbackCard?.let { card ->
            val initial = drafts.initialFor(card.id, feedbackHistory)
            FeedbackSheet(
                cardTitle = card.title,
                hasCode = listOfNotNull(card.code, card.bad, card.good).isNotEmpty(),
                hasAnalogy = card.analogy.isNotBlank(),
                question = if (card.id.startsWith("intro:")) "Как вам тема?" else "Как вам карточка?",
                initial = initial,
                onClose = { draft ->
                    drafts.close(card.id, initial, draft)
                    feedbackCard = null
                },
            )
        }

        UpdateDialog(
            state = updateState,
            // в scope приложения: загрузка переживёт поворот экрана
            onDownload = { services.appScope.launch { updater.download(it) } },
            onInstall = { ready ->
                // без разрешения «Установка из этого источника» — сначала настройка; диалог остаётся, вернуться и нажать снова
                if (updater.canInstall()) {
                    updater.install(ready.file)
                    updater.dismiss()
                } else {
                    updater.openInstallPermission()
                }
            },
            onDismiss = updater::dismiss,
        )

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
