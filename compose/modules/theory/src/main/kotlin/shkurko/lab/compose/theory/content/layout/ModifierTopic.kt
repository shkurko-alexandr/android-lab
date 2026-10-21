package shkurko.lab.compose.theory.content.layout

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: что такое цепочка → почему важен порядок → размеры → отступы без margin →
 * клики → как добавить звено по условию.
 */
val modifierTopic = TheoryTopic(
    id = "modifier",
    title = "Modifier",
    subtitle = "размер, отступы, фон и клики",
    cards = listOf(
        TheoryCard(
            id = "modifier-chain",
            title = "Цепочка Modifier",
            subtitle = "настройки элемента по порядку",
            definition = "Modifier — упорядоченная цепочка настроек элемента: размер, отступы, фон, клики. " +
                "Каждый вызов добавляет звено в конец.\n" +
                "Modifier не привязан к типу элемента: одну и ту же цепочку можно передать " +
                "и в `Text`, и в `Box`.",
            analogy = "Бусы: бусины нанизаны по порядку, и этот порядок видно.",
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
                "Так же `clickable` до или после `padding` меняет зону нажатия.",
            analogy = "Сначала куртка, потом рюкзак — или наоборот: выглядит по-разному.",
            code = """
                // отступ снаружи фона
                Modifier.padding(16.dp).background(c)
                // фон вместе с отступом
                Modifier.background(c).padding(16.dp)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "size-modifiers",
            title = "Размеры",
            subtitle = "size, fillMaxWidth, widthIn",
            definition = "• `size(64.dp)` — точный размер.\n" +
                "• `fillMaxWidth()` — вся ширина родителя.\n" +
                "• `widthIn(max = 600.dp)` — граница: не шире, даже на планшете.\n" +
                "• Без модификатора — по содержимому.\n" +
                "Размер — это просьба: родитель может её урезать, подробнее — в \"Под капотом\".",
            analogy = "Заказ шкафа: точно два метра, во всю стену или по размеру вещей.",
            code = """
                Column(Modifier.fillMaxWidth()) {
                    Avatar(Modifier.size(64.dp))
                    Bio(Modifier.widthIn(max = 600.dp))
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "padding-no-margin",
            title = "padding без margin",
            subtitle = "внешний отступ — тоже padding",
            definition = "В Compose нет `margin`. Внешний отступ — это `padding` до фона и клика, " +
                "внутренний — после.\n" +
                "Отступы между детьми удобнее задать у родителя: `Arrangement.spacedBy` " +
                "или `contentPadding` у списков.",
            analogy = "Поля листа и отступ абзаца: оба — пустое место, разница только в том, где граница.",
            code = """
                Modifier
                    .padding(8.dp)    // как margin
                    .background(card)
                    .padding(16.dp)   // как padding
            """.trimIndent(),
        ),
        TheoryCard(
            id = "clickable",
            title = "clickable",
            subtitle = "клик, ripple и доступность",
            definition = "`clickable` делает элемент нажимаемым: даёт ripple, фокус и описание для TalkBack.\n" +
                "• Ставь его до `padding`, чтобы нажималась вся область.\n" +
                "• Для иконки бери `IconButton`: у неё уже зона нажатия 48 dp.",
            analogy = "Звонок с подсветкой: видно, куда жать, и понятно, что нажал.",
            code = """
                Row(
                    Modifier
                        .clickable { onOpen(mail) }
                        .padding(16.dp),
                ) { Text(mail.subject) }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "conditional-modifier",
            title = "Условный Modifier",
            subtitle = "звено только при условии",
            definition = "Пустой `Modifier` ничего не меняет. Поэтому звено по условию — это " +
                "`if (x) Modifier.border(…) else Modifier`, а дальше `then` в цепочку.\n" +
                "Цепочка остаётся одна — без двух почти одинаковых веток кода.",
            analogy = "Опция в заказе: \"с сыром\" — добавили, без сыра — заказ тот же.",
            code = """
                val border = if (selected) {
                    Modifier.border(2.dp, accent)
                } else {
                    Modifier
                }
                Card(Modifier.then(border)) { … }
            """.trimIndent(),
        ),
    ),
)
