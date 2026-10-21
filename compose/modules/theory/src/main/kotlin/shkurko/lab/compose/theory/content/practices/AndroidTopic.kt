package shkurko.lab.compose.theory.content.practices

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: экран до краёв → пересоздание Activity → доступность → зона нажатия → тексты в ресурсах.
 */
val androidTopic = TheoryTopic(
    id = "android",
    title = "Android",
    subtitle = "Compose на стыке с платформой",
    cards = listOf(
        TheoryCard(
            id = "edge-to-edge",
            title = "Edge-to-edge и insets",
            subtitle = "контент под системными панелями",
            definition =
                "С Android 15 (targetSdk 35) приложение рисует на весь экран: под статус-баром и панелью навигации. " +
                    "Отступы от них — insets.\n" +
                    "• `Scaffold` и Material-компоненты учитывают их сами.\n" +
                    "• Свой экран — `windowInsetsPadding(WindowInsets.safeDrawing)`.\n" +
                    "Фон — до краёв, кнопки и текст — внутри отступов.",
            analogy = "Фото на весь экран: картинка до краёв, а важное — не под вырезом камеры.",
            code = """
                Box(
                    Modifier
                        .background(colorScheme.surface)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing,
                        ),
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "config-changes",
            title = "Смена конфигурации",
            subtitle = "поворот, тема, язык",
            definition = "При повороте, смене темы или языка Activity пересоздаётся, " +
                "и Composition строится заново.\n" +
                "Что переживёт — видно в примере. Проверяй экраны поворотом и сменой темы: " +
                "потерянный ввод — частая жалоба пользователей.",
            analogy = "Переезд в соседний номер: вещи из сейфа поедут с тобой, а с тумбочки — останутся.",
            code = """
                remember { … }          // ✗ сбросится
                rememberSaveable { … }  // ✓ переживёт
                viewModel()             // ✓ переживёт
            """.trimIndent(),
        ),
        TheoryCard(
            id = "accessibility-semantics",
            title = "Accessibility",
            subtitle = "экран для TalkBack",
            definition = "TalkBack читает Semantics Tree — описание экрана для незрячих и слабовидящих.\n" +
                "• У значимых иконок и картинок — `contentDescription`, у декоративных — `null`.\n" +
                "• Связанные элементы объединяй: `semantics(mergeDescendants = true) {}`.\n" +
                "• Пройди главные экраны с включённым TalkBack.",
            analogy = "Надписи шрифтом Брайля на кнопках лифта.",
            code = """
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Удалить",
                )
                Image(bg, contentDescription = null)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "touch-target",
            title = "Зона нажатия 48 dp",
            subtitle = "маленькая иконка — большая зона",
            definition = "Зона нажатия должна быть не меньше 48×48 dp, даже если иконка 24 dp. " +
                "`IconButton`, `Checkbox`, `Switch` уже это соблюдают.\n" +
                "Свой мелкий кликабельный элемент расширь через `minimumInteractiveComponentSize()`.",
            analogy = "Дверную ручку делают под ладонь, а не под кончик пальца.",
            code = """
                // иконка 24 dp, зона нажатия 48 dp
                IconButton(onClose) {
                    Icon(Icons.Default.Close, "Закрыть")
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "string-resources",
            title = "stringResource",
            subtitle = "тексты — в ресурсах",
            definition = "Тексты в UI бери из ресурсов: `stringResource(R.string.inbox)`. " +
                "Так работают переводы, и текст правится в одном месте.\n" +
                "Для \"1 письмо, 5 писем\" — `pluralStringResource`.",
            analogy = "Разговорник: фразу ищут по смыслу, а нужный язык подставится сам.",
            code = """
                Text(stringResource(R.string.inbox))
                Text(
                    pluralStringResource(
                        R.plurals.mails, count, count,
                    ),
                )
            """.trimIndent(),
        ),
    ),
)
