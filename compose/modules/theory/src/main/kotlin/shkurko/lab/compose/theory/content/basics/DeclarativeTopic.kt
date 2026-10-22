package shkurko.lab.compose.theory.content.basics

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: как описывать экран → экран как функция от данных → куда текут данные и события →
 * чем Compose отличается от View. Recomposition — в теме «Composable», после @Composable.
 */
val declarativeTopic = TheoryTopic(
    id = "declarative",
    title = "Декларативный UI",
    subtitle = "экран описывают, а не собирают командами",
    about = "Главная идея Compose: экран описывают по данным, а не меняют командами. Отсюда всё остальное в курсе.",
    cards = listOf(
        TheoryCard(
            id = "imperative-vs-declarative",
            title = "Imperative vs Declarative",
            subtitle = "как описывать экран",
            definition = "Во View-системе экран меняют командами: найди `TextView`, поставь текст, спрячь кнопку. " +
                "Забыл шаг — и экран разошёлся с данными.\n" +
                "В Compose ты описываешь, **как экран выглядит при текущих данных**. " +
                "Данные изменились — Compose сам обновит нужное.",
            analogy = "Императивно — говорить художнику: \"сотри глаз, нарисуй новый\". " +
                "Декларативно — показать фото: \"нарисуй так\".",
            code = """
                // ── View: команда виджету ──
                counterView.text = count.toString()

                // ── Compose: описание экрана ──
                Text(count.toString())
            """.trimIndent(),
        ),
        TheoryCard(
            id = "ui-as-function-of-state",
            title = "UI = f(state)",
            subtitle = "экран — функция от данных",
            definition = "Composable-функция получает данные и описывает для них UI. " +
                "Одни и те же данные — один и тот же экран.\n" +
                "Поэтому всё, что меняется на экране (текст, видимость, цвет), приходит из состояния, " +
                "а не хранится в самих виджетах.",
            analogy = "Термометр показывает температуру сейчас и не помнит, какой она была вчера.",
            code = """
                @Composable
                fun Cart(items: Int) {
                    if (items == 0) Text("Пусто")
                    else Text("Товаров: ${'$'}items")
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "unidirectional-data-flow",
            title = "Unidirectional Data Flow",
            subtitle = "состояние вниз, события вверх",
            definition = "UDF — архитектурный принцип: данные и события движутся в разные стороны.\n" +
                "• Состояние идёт вниз: функция передаёт его в параметрах тем, кого вызывает.\n" +
                "• События идут вверх: вызванная функция дёргает лямбду, а состояние меняет владелец — " +
                "тот, кто его хранит: функция выше или ViewModel.\n" +
                "Источник данных один — понятно, кто что поменял и где искать ошибку.",
            analogy = "Телевизор сам решает, какой канал показать, а пульт только сообщает, какую кнопку нажали.",
            code = """
                @Composable
                fun Counter(
                    count: Int,          // вниз
                    onClick: () -> Unit, // вверх
                ) = Button(onClick) {
                    Text(count.toString())
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "compose-vs-views",
            title = "Чем Compose удобнее View",
            subtitle = "что изменилось для разработчика",
            definition = "• Нет XML и `findViewById`: UI пишется на Kotlin.\n" +
                "• Нет адаптеров: список — это `LazyColumn` и вызов `items`.\n" +
                "• Состояние не живёт в виджетах: экран строится из данных.\n" +
                "• UI и логика рядом, на одном языке: меньше кода и мест для ошибки.\n" +
                "На экран Compose попадает через один View — `ComposeView`. " +
                "Кнопки и тексты внутри — не View, а узлы Compose: он сам их меряет и рисует.",
            analogy = "Раньше — письмо от руки: ошибку зачёркиваешь и вписываешь сам. " +
                "Теперь — текстовый редактор: поменял текст, страница перерисовалась.",
            code = """
                // View: XML + Adapter + ViewHolder
                // Compose:
                LazyColumn {
                    items(users) { Text(it.name) }
                }
            """.trimIndent(),
        ),
    ),
)
