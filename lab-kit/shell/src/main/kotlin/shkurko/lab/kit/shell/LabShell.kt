package shkurko.lab.kit.shell

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackDrafts
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.feedback.FeedbackSheet
import shkurko.lab.kit.feedback.UserNameDialog
import shkurko.lab.kit.feedback.shareFeedbackCsv
import shkurko.lab.kit.theory.CardsScreen
import shkurko.lab.kit.theory.LessonCatalog
import shkurko.lab.kit.theory.PartsScreen
import shkurko.lab.kit.theory.SearchScreen
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.TopicsScreen
import shkurko.lab.kit.updater.UpdateDialog

/**
 * То, что курс получает в своих экранах: навигация, сервисы, «поменять имя для отзывов» и кнопка отзыва
 * о своём экране ([FeedbackSubject]) — со звездой, как у карточки, и той же шторкой.
 * [forgetFeedback] — сброс прогресса курса: забыть отзывы вида темы (null — всех тем) и их черновики.
 */
class LabShellScope internal constructor(
    val nav: LabNavigator,
    val services: LabServices,
    val editUserName: () -> Unit,
    val feedbackButton: @Composable (FeedbackSubject) -> Unit,
    val forgetFeedback: (kind: FeedbackKind, topic: String?) -> Unit,
)

/**
 * Каркас приложения курса: тема, стек экранов, все экраны теории, шторка отзыва и диалог имени.
 * Экраны теории рисует сам; остальные ([Route.Home], [Route.Lesson]) — [routes] курса.
 * [lessons] — для ссылок «Где посмотреть вживую» на карточках: они открывают [Route.Lesson].
 */
@Composable
fun LabShell(
    theory: Theory,
    services: LabServices,
    lessons: LessonCatalog = LessonCatalog.None,
    routes: @Composable LabShellScope.(route: Route) -> Unit,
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
            feedbackHistory.associate { it.key to (it.parts.average() ?: 0.0) }
        }
        val userName by services.feedbackUser.name.collectAsStateWithLifecycle()
        var feedbackCard by remember { mutableStateOf<TheoryCard?>(null) }
        var feedbackSubject by remember { mutableStateOf<FeedbackSubject?>(null) }
        // экраны курса, о которых оставляли черновик: по ключу черновика строится строка таблицы
        val subjects = remember { mutableMapOf<String, FeedbackSubject>() }
        // Черновики отзывов: правила — в FeedbackDrafts, здесь только отправка
        val drafts = remember { FeedbackDrafts() }
        val draftMap by drafts.drafts.collectAsStateWithLifecycle()
        val send: (key: String, draft: FeedbackDraft) -> Unit = { key, draft ->
            val author = services.feedbackUser.author
            val version = services.buildInfo.versionName
            val now = Instant.now().toString()
            val feedback = subjects[key]?.feedback(draft, author, version, now)
                ?: theory.feedbackFor(key, draft, author, version, now)
            feedback?.let { feedback ->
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
        // Кнопка отзыва об экране курса. Ушли с экрана (или опыт сменился) — черновик отправляется, как у карточки.
        val feedbackButton: @Composable (FeedbackSubject) -> Unit = { subject ->
            DisposableEffect(subject.key) {
                subjects[subject.key] = subject
                onDispose { drafts.take(subject.key)?.let { send(subject.key, it) } }
            }
            FeedbackIconButton(
                draft = draftMap[subject.key]?.let { it.parts.average() ?: 0.0 },
                sent = ratings[subject.key],
                onClick = { feedbackSubject = subject },
            )
        }
        val scope = remember(nav, services) {
            LabShellScope(
                nav,
                services,
                editUserName = { askName = true },
                feedbackButton = feedbackButton,
                forgetFeedback = { kind, topic ->
                    drafts.forget(kind, topic)
                    services.appScope.launch { services.feedback.forget(kind, topic) }
                },
            )
        }

        val partRoute: (TheoryTopic) -> Route.Part = { Route.Part(theory.parts.indexOf(theory.partOf(it))) }
        val topicRoute: (TheoryTopic) -> Route.Topic = { Route.Topic(theory.topics.indexOf(it)) }
        BackHandler(enabled = nav.canGoBack, onBack = nav::back)

        // Автообновление: на старте — тихая проверка (не чаще раза в час), вручную — тап по версии на главном
        val updater = services.updater
        val updateState by updater.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { updater.check(manual = false) }

        val route = nav.route
        nav.stateHolder.SaveableStateProvider(route.path) {
            when (route) {
                Route.Theory -> PartsScreen(
                    theory = theory,
                    progress = services.readProgress,
                    onBack = nav::back,
                    onOpenPart = { nav.open(Route.Part(it)) },
                    onSearch = { nav.open(Route.Search) },
                    feedbackPending = feedbackPending.size,
                    onExportFeedback = { shareFeedbackCsv(context, feedbackHistory) },
                )

                Route.Search -> SearchScreen(
                    theory = theory,
                    onBack = nav::back,
                    onOpenCard = { topic, card -> nav.open(topicRoute(topic).copy(card = card)) },
                )

                is Route.Part -> TopicsScreen(
                    theory = theory,
                    part = theory.parts[route.index],
                    progress = services.readProgress,
                    onBack = nav::back,
                    onOpenTopic = { nav.open(topicRoute(it)) },
                    onOpenPart = { nav.showPart(Route.Part(theory.parts.indexOf(it))) },
                    onHome = { nav.backTo(Route.Home) },
                    nightPalette = night,
                    onNightPalette = services.themeSettings::setNight,
                )

                is Route.Topic -> {
                    val topic = theory.topics[route.index]
                    val topicPart = partRoute(topic)
                    CardsScreen(
                        theory = theory,
                        topic = topic,
                        initialCard = route.card,
                        onOpenPart = { if (topicPart in nav) nav.backTo(topicPart) else nav.open(topicPart) },
                        progress = services.readProgress,
                        lessons = lessons,
                        onBack = nav::back,
                        onOpenLesson = { nav.open(Route.Lesson(it)) },
                        onOpenTopic = { nav.showNextTopic(partRoute(it), topicRoute(it)) },
                        onFeedback = { feedbackCard = it },
                        ratings = ratings,
                        draftRatings = draftMap.mapValues { it.value.parts.average() ?: 0.0 },
                        onLeaveCard = onLeaveCard,
                        onHome = { nav.backTo(Route.Home) },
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

        feedbackSubject?.let { subject ->
            val initial = drafts.initialFor(subject.key, feedbackHistory)
            FeedbackSheet(
                cardTitle = subject.title,
                hasCode = subject.hasCode,
                hasAnalogy = subject.hasAnalogy,
                question = subject.question,
                textLabel = subject.textLabel,
                hasTrace = subject.hasTrace,
                initial = initial,
                onClose = { draft ->
                    drafts.close(subject.key, initial, draft)
                    feedbackSubject = null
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
