package shkurko.lab.compose.theory.content.basics

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: как описывать экран → экран как функция от данных → куда текут данные и события →
 * чем Compose отличается от View → что происходит при изменении данных (вводно, подробно — «Состояние»).
 */
val declarativeTopic = TheoryTopic(
    id = "declarative",
    title = "Декларативный UI",
    subtitle = "экран описывают, а не собирают командами",
    cards = listOf(
        TheoryCard(
            id = "imperative-vs-declarative",
            title = "Imperative vs Declarative",
            subtitle = "как описывать экран",
            definition = "В View-системе экран меняют командами: найди `TextView`, поставь текст, спрячь кнопку. " +
                "Забыл шаг — и экран разошёлся с данными.\n" +
                "В Compose ты описываешь, **как экран выглядит при текущих данных**. " +
                "Данные изменились — Compose сам обновит нужное.",
            analogy = "Императивно — объяснять таксисту каждый поворот. Декларативно — назвать адрес.",
            code = """
                // View: команда изменить виджет
                counterView.text = count.toString()

                // Compose: описание экрана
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
                    else Text("Товаров: " + items)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "unidirectional-data-flow",
            title = "Unidirectional Data Flow",
            subtitle = "состояние вниз, события вверх",
            definition = "• Состояние идёт сверху вниз: родитель передаёт его в параметрах.\n" +
                "• События идут снизу вверх: ребёнок вызывает лямбду, а состояние меняет его владелец.\n" +
                "Источник данных один — понятно, кто что поменял и где искать ошибку.",
            analogy = "Пульт не меняет картинку сам: он только сообщает телевизору, какую кнопку нажали.",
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
            title = "Compose и View",
            subtitle = "что изменилось",
            definition = "• Нет XML и `findViewById`: UI пишется на Kotlin.\n" +
                "• Нет адаптеров: список — это `LazyColumn` и вызов `items`.\n" +
                "• Состояние не живёт в виджетах: экран строится из данных.\n" +
                "• Compose и View уживаются в одном приложении, переходить можно по экрану.",
            analogy = "Раньше мебель собирали по инструкции и подкручивали винты вручную. " +
                "Теперь отдаёшь чертёж, а мастер сам переделывает по новой версии.",
            code = """
                // View: XML + Adapter + ViewHolder
                // Compose:
                LazyColumn {
                    items(users) { Text(it.name) }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "recomposition",
            title = "Recomposition",
            subtitle = "перерисовка по изменению состояния",
            definition = "Когда меняется состояние, которое читала composable-функция, " +
                "Compose вызывает её снова — это recomposition.\n" +
                "Вызываются не все функции, а только те, что зависят от изменившихся данных.\n" +
                "Подробно — в разделе \"Состояние\".",
            analogy = "Табло на вокзале: при задержке поезда меняется одна строка, а не всё табло.",
            code = """
                var clicks by remember {
                    mutableStateOf(0)
                }
                Button({ clicks++ }) {
                    Text("Клики: " + clicks) // ← заново
                }
            """.trimIndent(),
        ),
    ),
)
