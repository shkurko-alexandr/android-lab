package shkurko.lab.compose.theory.content.practices

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: экран до краёв → пересоздание Activity → доступность.
 */
val androidTopic = TheoryTopic(
    id = "android",
    title = "Android",
    subtitle = "Compose на стыке с платформой",
    about = "Compose на стыке с платформой: экран до краёв, смена конфигурации, доступность.",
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
    ),
)
