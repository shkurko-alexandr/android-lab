package shkurko.lab.compose.theory.content.practices

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: читать State позже → не злоупотреблять derivedStateOf → параметры для пропуска →
 * лёгкие элементы списка → быстрый первый запуск.
 */
val performanceTopic = TheoryTopic(
    id = "performance",
    title = "Performance",
    subtitle = "плавный UI без лишней работы",
    about = "Как не делать лишней работы: поздно читать State, держать параметры стабильными, ускорить запуск.",
    cards = listOf(
        TheoryCard(
            id = "lambda-modifiers",
            title = "Лямбда-модификаторы",
            subtitle = "читай State как можно позже",
            definition = "Часто меняющийся State (прокрутку, анимацию) читай в лямбде модификатора: " +
                "`offset { }`, `graphicsLayer { }`, `drawBehind { }`.\n" +
                "Тогда чтение попадает в фазу Layout или Drawing, и recomposition не будет вовсе — " +
                "только перерасстановка или перерисовка.",
            analogy = "Передвинуть картину на стене, а не перестраивать комнату.",
            code = """
                // каждый кадр — recomposition
                Modifier.offset(y = scroll.value.dp)
                // каждый кадр — только Layout
                Modifier.offset {
                    IntOffset(0, scroll.value)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "derived-only-when-rarer",
            title = "derivedStateOf — не всегда",
            subtitle = "только если результат меняется реже",
            definition = "`derivedStateOf` полезен, когда вход меняется часто, а результат — редко: " +
                "позиция прокрутки → \"показать кнопку\".\n" +
                "Если результат меняется так же часто, как вход, `derivedStateOf` только добавляет работы. " +
                "Тогда хватит простого вычисления или `remember(key)`.",
            analogy = "Не нужен диспетчер, который просто пересказывает каждое слово.",
            code = """
                // лишнее: меняется вместе с входом
                val full by remember {
                    derivedStateOf { first + last }
                }
                // достаточно
                val full = first + last
            """.trimIndent(),
        ),
        TheoryCard(
            id = "stable-params",
            title = "Стабильные параметры",
            subtitle = "чтобы пропуск работал",
            definition = "Пропуск функции надёжен, когда параметры стабильны и их ссылки не меняются зря.\n" +
                "• Отдавай в UI свои модели из `val`, а не сущности из базы или сети.\n" +
                "• Не создавай новые списки при каждой recomposition: `map` и `filter` — во ViewModel.\n" +
                "Что нестабильно, покажут Compiler Reports.",
            analogy = "Охранник пропустит по знакомому пропуску быстрее, чем по новой бумажке каждый раз.",
            code = """
                // новый список при каждом вызове
                Tags(user.tags.filter { it.visible })
                // посчитан во ViewModel
                Tags(ui.visibleTags)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "light-list-items",
            title = "Лёгкие элементы списка",
            subtitle = "прокрутка без рывков",
            definition = "Элемент списка создаётся при каждом появлении на экране — он должен быть дешёвым.\n" +
                "• Даты и суммы форматируй заранее, во ViewModel.\n" +
                "• Картинки грузи библиотекой с кешем, например Coil.\n" +
                "• Указывай `key` и `contentType`.",
            analogy = "Конвейер: если одна деталь задерживается, встаёт вся линия.",
            code = """
                // форматирование при каждом показе
                Text(formatter.format(mail.date))
                // строка уже готова в UiState
                Text(mail.dateText)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "baseline-profiles",
            title = "Baseline Profiles",
            subtitle = "быстрый первый запуск",
            definition = "Compose — библиотека, и после установки его код поначалу работает медленнее, " +
                "пока система не скомпилирует горячие места.\n" +
                "Baseline Profile — список таких мест, который едет вместе с APK. " +
                "С ним запуск и первая прокрутка заметно плавнее.",
            analogy = "Заранее прогретый двигатель: машина едет ровно с первой минуты.",
            code = """
                // app/build.gradle.kts
                plugins {
                    id("androidx.baselineprofile")
                }
                dependencies {
                    baselineProfile(project(":bp"))
                }
            """.trimIndent(),
        ),
    ),
)
