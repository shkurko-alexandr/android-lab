package shkurko.lab.compose.theory.content.styling

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: что это и когда не надо → как задать значение для части экрана → два вида.
 */
val compositionLocalTopic = TheoryTopic(
    id = "composition-local",
    title = "CompositionLocal",
    subtitle = "значение для всего поддерева",
    about = "Как передать значение всему поддереву без параметров — так работает сама тема.",
    cards = listOf(
        TheoryCard(
            id = "composition-local",
            title = "CompositionLocal",
            subtitle = "данные без параметров",
            definition = "CompositionLocal передаёт значение всем потомкам без параметра в каждой функции. " +
                "Так работают `MaterialTheme`, `LocalContext`, `LocalDensity`. Читают через `.current`.\n" +
                "Но это скрытая зависимость: компонент становится непредсказуемым. " +
                "Данные экрана передавай параметрами.",
            analogy = "Отопление в доме: тепло есть в каждой комнате, хотя трубу к каждому стулу никто не тянул.",
            code = """
                @Composable
                fun Hint() {
                    val context = LocalContext.current
                    val tint = LocalContentColor.current
                    …
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "provide-local",
            title = "CompositionLocalProvider",
            subtitle = "своё значение для части экрана",
            definition = "`CompositionLocalProvider(LocalX provides value) { … }` меняет значение для всего, " +
                "что внутри блока. Снаружи остаётся прежнее.\n" +
                "Так переопределяют тему для части экрана: например, иконки другого цвета на яркой плашке.",
            analogy = "Отдельный кондиционер в серверной: в одной комнате свой климат, в остальном доме — общий.",
            code = """
                CompositionLocalProvider(
                    LocalContentColor provides
                        colorScheme.onPrimary,
                ) {
                    Icon(Icons.Default.Star, null)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "static-vs-dynamic-local",
            title = "static или обычный",
            subtitle = "два вида CompositionLocal",
            definition =
                "• `compositionLocalOf` — при смене значения перезапускаются только те, кто читал `.current`.\n" +
                    "• `staticCompositionLocalOf` — перезапускается всё поддерево, зато чтение дешевле.\n" +
                    "Static — для того, что почти не меняется: тема, `Context`. Меняется часто — обычный.",
            analogy = "Объявление по громкой связи для всех или звонок только тем, кто подписан.",
            code = """
                val LocalUser =
                    compositionLocalOf<User?> { null }
                val LocalGap =
                    staticCompositionLocalOf { 8.dp }
            """.trimIndent(),
        ),
    ),
)
