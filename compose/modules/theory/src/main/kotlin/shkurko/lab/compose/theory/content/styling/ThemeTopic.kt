package shkurko.lab.compose.theory.content.styling

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: тема как источник стиля → цвета по ролям → шрифты по ролям →
 * тёмная тема и цвета из обоев → свои значения сверх Material.
 */
val themeTopic = TheoryTopic(
    id = "theme",
    title = "Тема",
    subtitle = "цвета, шрифты и формы из одного места",
    cards = listOf(
        TheoryCard(
            id = "material-theme",
            title = "MaterialTheme",
            subtitle = "единый источник стиля",
            definition = "`MaterialTheme` оборачивает приложение и раздаёт цвета, шрифты и формы всем компонентам.\n" +
                "В экранах бери значения из темы: `MaterialTheme.colorScheme.primary`, а не `Color(0xFF…)`. " +
                "Поменял тему — поменялось всё приложение, включая тёмный режим.",
            analogy = "Фирменный стиль: цвета меняют в брендбуке, а не на каждой визитке отдельно.",
            code = """
                MaterialTheme(
                    colorScheme = colors,
                    typography = AppTypography,
                ) {
                    AppNavHost()
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "color-scheme",
            title = "ColorScheme",
            subtitle = "цвета по ролям",
            definition = "В Material 3 цвет задаётся ролью, а не оттенком: `primary`, `surface`, `error`. " +
                "У каждой роли есть пара `on…` — цвет текста и иконок поверх неё.\n" +
                "Бери роли парами: `errorContainer` и `onErrorContainer`. " +
                "Тогда контраст будет правильным и в светлой, и в тёмной теме.",
            analogy = "Роли в спектакле: актёры меняются от состава к составу, а роль \"злодей\" остаётся.",
            code = """
                Surface(
                    color = colorScheme.errorContainer,
                    contentColor =
                        colorScheme.onErrorContainer,
                ) { Text("Нет сети") }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "typography",
            title = "Typography",
            subtitle = "шрифты по ролям",
            definition = "Шрифты тоже по ролям: `titleMedium`, `bodyLarge`, `labelSmall`. " +
                "Размер, вес и межстрочный интервал задаются в теме один раз.\n" +
                "В экранах — `style = MaterialTheme.typography.titleMedium`, без `fontSize = 18.sp`. " +
                "Так все заголовки одинаковы, а дизайн меняется в одном месте.",
            analogy = "Стили в Word: поменял \"Заголовок 1\" — обновились все заголовки документа.",
            code = """
                Text(
                    "Входящие",
                    style = MaterialTheme.typography
                        .titleMedium,
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "dark-dynamic-color",
            title = "Тёмная тема и Dynamic Color",
            subtitle = "две схемы и цвета из обоев",
            definition = "• `isSystemInDarkTheme()` — включена ли тёмная тема. Под неё нужна вторая `ColorScheme`.\n" +
                "• `dynamicDarkColorScheme()` — схема из цветов обоев, это Dynamic Color (Android 12+).\n" +
                "Экраны при этом не меняются: они берут цвета из темы по ролям.",
            analogy = "Хамелеон меняет окрас под обстановку, а сам остаётся тем же.",
            code = """
                val colors = when {
                    dynamic && dark ->
                        dynamicDarkColorScheme(ctx)
                    dark -> DarkColors
                    else -> LightColors
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "custom-tokens",
            title = "Свои токены",
            subtitle = "когда Material не хватает",
            definition = "Дизайну бывают нужны значения, которых нет в Material: отступы, цвета статусов, градиенты. " +
                "Заведи свой объект темы и раздай его через CompositionLocal.\n" +
                "Экран пишет `AppTheme.spacing.m`, а не `16.dp`, и правка дизайна — в одном месте.",
            analogy = "Своя палитра художника рядом со стандартной коробкой красок.",
            code = """
                data class Spacing(val s: Dp, val m: Dp)

                object AppTheme {
                    val spacing: Spacing
                        @Composable get() =
                            LocalSpacing.current
                }
            """.trimIndent(),
        ),
    ),
)
