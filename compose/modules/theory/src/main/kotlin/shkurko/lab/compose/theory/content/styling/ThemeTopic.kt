package shkurko.lab.compose.theory.content.styling

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: тема и роли цветов и шрифтов → тёмная тема и цвета из обоев → свои значения сверх Material.
 */
val themeTopic = TheoryTopic(
    id = "theme",
    title = "Тема",
    subtitle = "цвета, шрифты и формы из одного места",
    about = "Цвета и шрифты из одного места: тема, тёмный режим, Dynamic Color и свои токены.",
    cards = listOf(
        TheoryCard(
            id = "material-theme",
            title = "MaterialTheme",
            subtitle = "цвета и шрифты по ролям",
            definition = "`MaterialTheme` раздаёт цвета, шрифты и формы всем компонентам. Значения — по ролям:\n" +
                "• цвета: `primary`, `surface`, `error` и пары `on…` для текста поверх них;\n" +
                "• шрифты: `titleMedium`, `bodyLarge`, `labelSmall`.\n" +
                "В экранах — только роли из темы, без `Color(0xFF…)` и `18.sp`. " +
                "Поменял тему — поменялось всё приложение, включая тёмный режим.",
            analogy = "Фирменный стиль: цвета меняют в брендбуке, а не на каждой визитке отдельно.",
            code = """
                Text(
                    "Готово",
                    color = colorScheme.onPrimary,
                    style = typography.titleMedium,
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
