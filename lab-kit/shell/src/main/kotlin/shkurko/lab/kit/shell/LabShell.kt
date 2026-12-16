package shkurko.lab.kit.shell

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.theme.LabAppTheme
import shkurko.lab.kit.feedback.FeedbackUser
import shkurko.lab.kit.feedback.UserNameDialog
import shkurko.lab.kit.theory.Guide
import shkurko.lab.kit.theory.LessonDirectory
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.updater.UpdateDialog

/**
 * То, что курс получает в своих экранах: навигация, сервисы, «поменять имя для отзывов» и кнопка отзыва
 * о своём экране ([FeedbackSubject]) — со звездой, как у карточки, и той же шторкой.
 * [forgetFeedback] — сброс прогресса курса: забыть отзывы с этими ключами ([FeedbackSubject.key]) и их черновики.
 */
class LabShellScope internal constructor(
    val nav: LabNavigator,
    val services: LabServices,
    internal val editUserName: () -> Unit,
    val feedbackButton: @Composable (FeedbackSubject) -> Unit,
    val forgetFeedback: (keys: Set<String>) -> Unit,
    internal val forgetAllFeedback: () -> Unit,
)

/**
 * Каркас приложения курса: тема, стек экранов, все экраны теории, шторка отзыва и диалог имени.
 * Экраны теории, обучалку [guide] и поиск по разделам [search] рисует сам; остальные ([Route.OfCourse]) — [routes] курса.
 * [directory] — для ссылок на уроки с карточек: они открывают [Route.Lesson].
 */
@Composable
internal fun LabShell(
    theory: Theory,
    guide: Guide,
    services: LabServices,
    directory: LessonDirectory,
    search: List<SearchSection>,
    routes: @Composable LabShellScope.(route: Route.OfCourse) -> Unit,
) {
    // Каждый экран сам рисует свой Scaffold (верхнюю панель и отступы от системных баров).
    // Палитру тёмной темы выбирают на главном экране — тема меняется сразу.
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    LabAppTheme(nightPalette = night) {
        val nav = rememberLabNavigator()
        val feedback = rememberShellFeedback(services)
        // Приложение ушло в фон — отправляем все черновики: процесс могут выгрузить, а живут они в памяти
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { feedback.sendAll() }
        // Вернулись — досылаем: в фоне Android замораживает приложение, и отправка могла оборваться
        LifecycleEventEffect(Lifecycle.Event.ON_START) { services.sendFeedbackNow() }
        // Имя спрашиваем один раз — при первом запуске
        var askName by rememberSaveable { mutableStateOf(!services.feedbackUser.nameAsked) }
        val scope = remember(nav, services, feedback) {
            LabShellScope(
                nav,
                services,
                editUserName = { askName = true },
                feedbackButton = { feedback.Star(it) },
                forgetFeedback = feedback::forget,
                forgetAllFeedback = feedback::forgetAll,
            )
        }

        // Экраны сменяются без анимации, кроме перехода в соседнюю тему — сдвиг вбок (screenTransition)
        val noAnimation = EnterTransition.None togetherWith ExitTransition.None
        NavDisplay(
            backStack = nav.backStack,
            onBack = nav::back,
            // состояние экранов в стеке (открытая карточка темы) и их ViewModel живут, пока экран в стеке,
            // и забываются при уходе
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            transitionSpec = { screenTransition(initialState, targetState) },
            popTransitionSpec = { screenTransition(initialState, targetState) },
            predictivePopTransitionSpec = { noAnimation },
            entryProvider = { key ->
                NavEntry(key, metadata = mapOf(ROUTE_METADATA to key)) { route ->
                    when (route) {
                        Route.Search -> SearchScreen(search, onBack = nav::back, onOpen = nav::open)

                        Route.Guide ->
                            GuideScreen(guide, directory, onOpenLesson = {
                                nav.open(Route.Lesson(it))
                            }, onClose = nav::back)

                        is Route.OfTheory ->
                            TheoryScreen(route, theory, nav, services, directory, feedback, night)

                        is Route.OfCourse -> scope.routes(route)
                    }
                }
            },
        )

        feedback.Sheets()
        AutoUpdate(services)
        if (askName) AskNameDialog(services.feedbackUser) { askName = false }
    }
}

/** Автообновление: на старте — тихая проверка (не чаще раза в час), вручную — тап по версии на главном. */
@Composable
private fun AutoUpdate(services: LabServices) {
    val updater = services.updater
    val state by updater.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { updater.check(manual = false) }
    UpdateDialog(
        state = state,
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
}

/** Имя для отзывов; «Пропустить» — тоже ответ: больше не спрашиваем. */
@Composable
private fun AskNameDialog(user: FeedbackUser, onDone: () -> Unit) {
    val name by user.name.collectAsStateWithLifecycle()
    UserNameDialog(
        initial = name,
        onSave = { newName ->
            user.saveName(newName)
            onDone()
        },
        onSkip = {
            user.saveName(name)
            onDone()
        },
    )
}
