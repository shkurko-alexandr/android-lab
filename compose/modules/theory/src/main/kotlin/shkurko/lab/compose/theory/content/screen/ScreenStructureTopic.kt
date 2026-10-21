package shkurko.lab.compose.theory.content.screen

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: как разделить экран → что он получает → как сообщает о действиях →
 * одноразовые события → как показать все состояния в Preview.
 */
val screenStructureTopic = TheoryTopic(
    id = "screen-structure",
    title = "Экран",
    subtitle = "ViewModel, UiState и события",
    about = "Как устроен экран: ViewModel отдельно от UI, всё состояние — одним UiState, события — лямбдами.",
    cards = listOf(
        TheoryCard(
            id = "route-and-screen",
            title = "Route и Screen",
            subtitle = "ViewModel отдельно от UI",
            definition = "Экран делят на две функции:\n" +
                "• `ProfileRoute` берёт ViewModel, собирает её состояние и передаёт события;\n" +
                "• `ProfileScreen` — stateless: получает только UiState и лямбды.\n" +
                "Screen можно показать в Preview и проверить тестом без ViewModel.",
            analogy = "Официант общается с кухней, а тарелка просто показывает блюдо.",
            code = """
                @Composable
                fun ProfileRoute(vm: ProfileVm) {
                    val ui by vm.ui
                        .collectAsStateWithLifecycle()
                    ProfileScreen(ui, vm::retry)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "ui-state",
            title = "UiState",
            subtitle = "всё для экрана — одним объектом",
            definition = "UiState — неизменяемый класс со всем, что нужно экрану: данные, загрузка, ошибка. " +
                "ViewModel отдаёт его как `StateFlow<UiState>`.\n" +
                "Взаимоисключающие состояния удобно описать через `sealed interface` — " +
                "тогда экран не покажет одновременно спиннер и ошибку.",
            analogy = "Табло в аэропорту: один взгляд — и видно всё о рейсе.",
            code = """
                sealed interface ProfileUi {
                    data object Loading : ProfileUi
                    data class Content(val user: User) :
                        ProfileUi
                    data object Error : ProfileUi
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "ui-events",
            title = "События — лямбдами",
            subtitle = "Screen не знает о ViewModel",
            definition = "Screen сообщает о действиях пользователя через лямбды: `onRetry`, `onLike`. " +
                "Кто их обработает, он не знает.\n" +
                "Лямбд стало много — объедини их в одну `onAction: (ProfileAction) -> Unit` " +
                "с `sealed interface` действий.",
            analogy = "Кнопка лифта не знает, как устроен мотор: она только сообщает о нажатии.",
            code = """
                @Composable
                fun ProfileScreen(
                    ui: ProfileUi,
                    onRetry: () -> Unit,
                    onLike: (postId: String) -> Unit,
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "one-off-events",
            title = "Одноразовые события",
            subtitle = "Snackbar, переход, сообщение",
            definition = "Snackbar нужно показать один раз, а State хранит значение постоянно.\n" +
                "Надёжный путь — тоже через состояние: ViewModel кладёт сообщение в UiState, " +
                "экран показывает его в `LaunchedEffect` и сообщает \"показано\", а ViewModel его убирает. " +
                "Так событие не потеряется при повороте.",
            analogy = "Записка на холодильнике: висит, пока её не прочитали и не сняли.",
            code = """
                LaunchedEffect(ui.message) {
                    ui.message?.let {
                        snackbar.showSnackbar(it)
                        onMessageShown()
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "screen-preview",
            title = "Preview экрана",
            subtitle = "все состояния без запуска",
            definition = "Stateless Screen легко показать в Preview в каждом состоянии: " +
                "загрузка, данные, ошибка, пустой список.\n" +
                "`@PreviewParameter` подставляет варианты из списка, " +
                "а `@PreviewLightDark` показывает сразу светлую и тёмную темы.",
            analogy = "Фотопробы актёра во всех образах до начала съёмок.",
            code = """
                @PreviewLightDark
                @Composable
                fun ProfileErrorPreview() = AppTheme {
                    ProfileScreen(Error, {}, {})
                }
            """.trimIndent(),
        ),
    ),
)
