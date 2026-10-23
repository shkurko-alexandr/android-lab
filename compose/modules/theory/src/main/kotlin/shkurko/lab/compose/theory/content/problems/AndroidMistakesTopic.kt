package shkurko.lab.compose.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Ошибки на стыке с Android: работа в фоне → потеря ввода → утечка Activity → ViewModel в глубине экрана.
 */
val androidMistakesTopic = TheoryTopic(
    id = "android-mistakes",
    title = "Ошибки: Android",
    subtitle = "фон, выгрузка процесса, утечки",
    about = "Ошибки на стыке с Android: работа в фоне, потеря ввода, утечки Activity, скрытые зависимости.",
    cards = listOf(
        TheoryCard(
            id = "collect-without-lifecycle",
            title = "collectAsState в Android",
            subtitle = "Flow собирается в фоне",
            definition = "`collectAsState()` собирает Flow, пока функция в Composition, — " +
                "даже когда приложение свёрнуто. Невидимый UI обновляется и тратит батарею.\n" +
                "В Android бери `collectAsStateWithLifecycle()`.",
            bad = """
                // собирает и в фоне
                val ui by vm.ui.collectAsState()
            """.trimIndent(),
            good = """
                // в фоне останавливается
                val ui by vm.ui
                    .collectAsStateWithLifecycle()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "lost-on-process-death",
            title = "Ввод пропал после выгрузки",
            subtitle = "remember не переживает смерть процесса",
            definition = "Система выгружает свёрнутое приложение из памяти. " +
                "Пользователь возвращается — а форма пустая: `remember` и обычные поля ViewModel пропали.\n" +
                "Ввод храни в `rememberSaveable` или в `SavedStateHandle`. " +
                "Проверка — `adb shell am kill` при свёрнутом приложении.",
            bad = """
                var text by remember {
                    mutableStateOf("")
                } // пропадёт после выгрузки
            """.trimIndent(),
            good = """
                var text by rememberSaveable {
                    mutableStateOf("")
                } // переживёт выгрузку
            """.trimIndent(),
        ),
        TheoryCard(
            id = "context-leak",
            title = "Activity в долгоживущем объекте",
            subtitle = "утечка через LocalContext",
            definition = "`LocalContext.current` — это Activity. " +
                "Отдал её синглтону или ViewModel — после поворота старая Activity не освободится " +
                "вместе со всем своим UI.\n" +
                "Долгоживущим объектам давай `applicationContext`.",
            bad = """
                val ctx = LocalContext.current
                LaunchedEffect(Unit) {
                    Stats.init(ctx) // утечка Activity
                }
            """.trimIndent(),
            good = """
                val ctx = LocalContext.current
                LaunchedEffect(Unit) {
                    Stats.init(ctx.applicationContext)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "viewmodel-in-child",
            title = "viewModel() в глубине экрана",
            subtitle = "скрытая зависимость",
            definition = "`viewModel()` в мелком компоненте привязывает его к ViewModel: " +
                "его не показать в Preview, не переиспользовать и не проверить отдельно.\n" +
                "ViewModel получает Route экрана, а вниз идут данные и лямбды.",
            bad = """
                @Composable
                fun LikeButton(postId: String) {
                    val vm: FeedVm = viewModel()
                    IconButton({ vm.like(postId) }) {}
                }
            """.trimIndent(),
            good = """
                @Composable
                fun LikeButton(onLike: () -> Unit) {
                    IconButton(onLike) { … }
                }
            """.trimIndent(),
        ),
    ),
)
