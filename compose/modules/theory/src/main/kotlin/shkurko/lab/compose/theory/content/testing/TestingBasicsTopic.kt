package shkurko.lab.compose.theory.content.testing

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: запустить UI в тесте → найти узел, нажать и проверить → метка для поиска →
 * что на самом деле видит тест → время и анимации.
 */
val testingBasicsTopic = TheoryTopic(
    id = "testing-basics",
    title = "Основы тестов",
    subtitle = "UI-тесты на Compose",
    about = "UI-тесты на Compose: найти элемент, нажать, проверить, и как тест ждёт UI.",
    cards = listOf(
        TheoryCard(
            id = "compose-test-rule",
            title = "createComposeRule",
            subtitle = "запустить UI в тесте",
            definition = "`@get:Rule val rule = createComposeRule()` поднимает Compose в тесте. " +
                "`setContent { }` показывает функцию, дальше ищешь узлы и проверяешь их.\n" +
                "Обычно тестируют stateless Screen с подставленным UiState — без сети и ViewModel.",
            analogy = "Испытательный стенд: деталь проверяют отдельно от машины.",
            code = """
                @Test fun showsError() {
                    rule.setContent {
                        ProfileScreen(Error, {}, {})
                    }
                    rule.onNodeWithText("Повторить")
                        .assertIsDisplayed()
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "find-act-assert",
            title = "Найти, сделать, проверить",
            subtitle = "onNode, perform, assert",
            definition = "Тест повторяет пользователя:\n" +
                "1. Найти узел, как его видит человек: `onNodeWithText`, `onNodeWithContentDescription`.\n" +
                "2. Сделать: `performClick()`, `performTextInput()`.\n" +
                "3. Проверить экран: `assertIsDisplayed()`, `assertIsEnabled()`.\n" +
                "Не нашёл узел или нашёл два — тест упадёт с понятной ошибкой.",
            analogy = "Тест-драйв: найти педаль, нажать на газ и посмотреть, поехала ли машина.",
            code = """
                rule.onNodeWithText("Войти")
                    .assertIsEnabled()
                    .performClick()
                rule.onNodeWithText("Привет!")
                    .assertIsDisplayed()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "test-tag",
            title = "testTag",
            subtitle = "метка для поиска в тесте",
            definition = "`Modifier.testTag(\"mail-list\")` — метка для узла без текста " +
                "или с текстом, который меняется: список, поле, картинка.\n" +
                "Пользователь меток не видит. Но если можно найти узел по тексту — ищи по тексту: " +
                "так тест ближе к тому, что видит человек.",
            analogy = "Инвентарный номер на мебели: гостям не заметен, а завхозу удобно.",
            code = """
                LazyColumn(
                    Modifier.testTag("mail-list"),
                ) { … }
                // в тесте
                rule.onNodeWithTag("mail-list")
            """.trimIndent(),
        ),
        TheoryCard(
            id = "semantics-tree",
            title = "Semantics Tree",
            subtitle = "что видят тесты и TalkBack",
            definition = "Тесты ищут узлы в Semantics Tree — в том же описании экрана, что читает TalkBack. " +
                "Хорошая доступность упрощает тесты, и наоборот.\n" +
                "Не находится узел — распечатай дерево: `printToLog`. " +
                "Узлы внутри объединённых видно с `useUnmergedTree = true`.",
            analogy = "Опись имущества: в ней не цвет обоев, а что где стоит и как называется.",
            code = """
                rule.onRoot().printToLog("UI")
                rule.onNodeWithText(
                    "Удалить",
                    useUnmergedTree = true,
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "test-synchronization",
            title = "Синхронизация и mainClock",
            subtitle = "тест сам ждёт UI",
            definition = "Compose-тест сам ждёт, пока UI успокоится: закончатся recomposition и анимации. " +
                "`sleep` не нужен.\n" +
                "Чтобы проверить середину анимации, выключи `mainClock.autoAdvance` " +
                "и перематывай время вручную: `advanceTimeBy(150)`.",
            analogy = "Видео на паузе с покадровой перемоткой.",
            code = """
                rule.mainClock.autoAdvance = false
                rule.onNodeWithText("Ещё")
                    .performClick()
                rule.mainClock.advanceTimeBy(150)
                rule.onNodeWithTag("panel")
                    .assertIsDisplayed()
            """.trimIndent(),
        ),
    ),
)
