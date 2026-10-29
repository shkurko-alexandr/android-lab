package shkurko.lab.compose.theory.content.layout

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: что такое цепочка и главные звенья → почему важен порядок → как добавить звено по условию.
 * Modifier — первая тема «Компоновки»: он встречается в коде раньше контейнеров.
 */
val modifierTopic = TheoryTopic(
    id = "modifier",
    title = "Modifier",
    subtitle = "размер, отступы, фон и клики",
    about = "Modifier настраивает любой элемент: размер, отступы, фон, клики. Главное — порядок звеньев.",
    cards = listOf(
        TheoryCard(
            id = "modifier-chain",
            title = "Цепочка Modifier",
            subtitle = "настройки элемента по порядку",
            definition = "Modifier — цепочка настроек любого элемента. Каждый вызов добавляет звено в конец. " +
                "Главные звенья:\n" +
                "• `size`, `fillMaxWidth` — размер;\n" +
                "• `padding` — отступ;\n" +
                "• `background`, `border` — оформление;\n" +
                "• `clickable` — нажатие с ripple.\n" +
                "Одну цепочку можно передать и в `Text`, и в `Box`.",
            analogy = "Упаковка подарка: коробка, потом бумага, потом бант — каждый слой оборачивает предыдущий.",
            code = """
                Text(
                    "Привет",
                    Modifier
                        .padding(16.dp)
                        .background(highlight)
                        .clickable { onClick() },
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "modifier-order",
            title = "Порядок важен",
            subtitle = "padding до или после background",
            definition = "Звенья применяются сверху вниз, и каждое видит результат предыдущих.\n" +
                "• `padding` перед `background` — отступ снаружи, фон меньше.\n" +
                "• `background` перед `padding` — фон и под отступом.\n" +
                "Так же `clickable` до или после `padding` меняет зону нажатия.\n" +
                "Отдельного `margin` нет: внешний отступ — это `padding` до фона.",
            analogy = "Подарок: бант на коробку, потом бумага — бант спрятан. " +
                "Сначала бумага, потом бант — бант снаружи.",
            code = """
                // отступ снаружи фона
                Modifier.padding(16.dp).background(c)
                // фон вместе с отступом
                Modifier.background(c).padding(16.dp)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "conditional-modifier",
            title = "Условный Modifier",
            subtitle = "звено только при условии",
            definition = "Задача: рамка нужна только у выбранной карточки.\n" +
                "• `then` приклеивает к цепочке ещё звенья.\n" +
                "• Пустой `Modifier` ничего не добавляет.\n" +
                "Поэтому: выбрана — приклеиваем рамку, нет — пустой `Modifier`. " +
                "Цепочка одна — без двух почти одинаковых веток кода.",
            analogy = "Опция в заказе: \"с сыром\" — добавили, без сыра — заказ тот же.",
            code = """
                val border = if (selected) {
                    Modifier.border(2.dp, accent)
                } else {
                    Modifier // пустой: ничего не меняет
                }
                // then — приклеить звенья к цепочке
                Card(Modifier.then(border)) { … }
            """.trimIndent(),
        ),
    ),
)
