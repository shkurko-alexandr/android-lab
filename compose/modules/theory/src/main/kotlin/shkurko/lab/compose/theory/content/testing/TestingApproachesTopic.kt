package shkurko.lab.compose.theory.content.testing

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: логику — без UI → вёрстку — скриншотом → UI-тесты — без эмулятора.
 */
val testingApproachesTopic = TheoryTopic(
    id = "testing-approaches",
    title = "Подходы",
    subtitle = "что и чем проверять",
    about = "Что проверять тестами UI, что — без UI, и когда нужны скриншот-тесты.",
    cards = listOf(
        TheoryCard(
            id = "test-state-holder",
            title = "Логика без UI",
            subtitle = "ViewModel и State Holder — обычными тестами",
            definition = "Большую часть логики проверяй без Compose: ViewModel и State Holder — обычные классы. " +
                "Вызвал метод — проверил состояние.\n" +
                "Такие тесты быстрые и не ломаются от правок вёрстки. " +
                "UI-тесты оставь для того, что видно: показ, клики, переходы.",
            analogy = "Проверить двигатель на стенде, не собирая всю машину.",
            code = """
                @Test fun blankQueryIsEmpty() {
                    val s = SearchState()
                    s.query = "  "
                    assertTrue(s.isEmpty)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "screenshot-tests",
            title = "Скриншот-тесты",
            subtitle = "заметить, что вёрстка поехала",
            definition = "Скриншот-тест рисует функцию и сравнивает картинку с эталоном. " +
                "Сдвинулся отступ или пропала иконка — тест упадёт и покажет разницу.\n" +
                "В Android Studio есть Compose Preview Screenshot Testing: эталоны снимаются с `@Preview`. " +
                "Популярные библиотеки — Roborazzi и Paparazzi.",
            analogy = "Фото комнаты до и после уборки: сразу видно, что передвинули.",
            code = """
                // src/screenshotTest/
                @PreviewTest
                @Preview
                @Composable
                fun ProfileErrorShot() = AppTheme {
                    ProfileScreen(Error, {}, {})
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "robolectric",
            title = "Robolectric",
            subtitle = "UI-тесты без эмулятора",
            definition = "Compose-тесты обычно идут на устройстве, в `androidTest`. " +
                "С Robolectric те же тесты запускаются на JVM, в `src/test`: быстро и в CI без эмулятора.\n" +
                "Но это имитация Android: отрисовку и скорость всё равно проверяй на телефоне.",
            analogy = "Тренажёр для пилотов: учиться удобно, но настоящий полёт другой.",
            code = """
                @RunWith(AndroidJUnit4::class)
                @Config(sdk = [35])
                class ProfileScreenTest {
                    @get:Rule
                    val rule = createComposeRule()
                }
            """.trimIndent(),
        ),
    ),
)
