package shkurko.lab.compose.theory.content.layout

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: три фазы кадра → как родитель ограничивает детей → правило одного замера →
 * своя раскладка → узнать размер заранее → Composition внутри замера.
 */
val layoutInsideTopic = TheoryTopic(
    id = "layout-inside",
    title = "Под капотом",
    subtitle = "как Compose измеряет и рисует",
    about = "Как Compose измеряет и рисует кадр. Нужно, чтобы понимать производительность и писать свои layout.",
    cards = listOf(
        TheoryCard(
            id = "three-phases",
            title = "Composition, Layout, Drawing",
            subtitle = "три фазы кадра",
            definition = "Каждый кадр проходит три фазы:\n" +
                "1. Composition — какой UI показать: вызов composable-функций.\n" +
                "2. Layout — измерить и расставить элементы.\n" +
                "3. Drawing — нарисовать пиксели.\n" +
                "Состояние, прочитанное в поздней фазе, перезапускает только её. " +
                "На этом держатся советы из \"Performance\".",
            analogy = "Ремонт: выбрать мебель, расставить её, покрасить стены. " +
                "Перекрасить стену — не значит покупать новый диван.",
            code = """
                Text(name)              // Composition
                Modifier.padding(8.dp)  // Layout
                Modifier.background(c)  // Drawing
            """.trimIndent(),
        ),
        TheoryCard(
            id = "constraints",
            title = "Constraints",
            subtitle = "пределы вниз, размеры вверх",
            definition = "Родитель передаёт детям Constraints — минимум и максимум по ширине и высоте. " +
                "Ребёнок выбирает размер в этих пределах и сообщает его наверх, " +
                "а родитель решает, где его поставить.\n" +
                "Поэтому `width(500.dp)` в узком родителе не даст 500 dp.",
            analogy = "Шкаф в нише: ниша задаёт пределы, шкаф выбирает размер в них, " +
                "а куда его подвинуть — решает хозяин.",
            code = """
                Box(Modifier.width(200.dp)) {
                    // получит не больше 200 dp
                    Box(Modifier.width(500.dp))
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "single-measure",
            title = "Один замер",
            subtitle = "вложенность не тормозит",
            definition = "В Compose каждого ребёнка можно измерить только один раз за проход.\n" +
                "Во View вложенные `LinearLayout` с весами мерились по нескольку раз, " +
                "и глубокая вложенность тормозила. В Compose она почти бесплатна: " +
                "`Row` внутри `Column` внутри `Box` — нормально.",
            analogy = "Портной снимает мерку один раз и шьёт по ней, а не меряет заново на каждом шве.",
            code = """
                Column {          // вложенность
                    Row {         // не проблема
                        Column { Text("a") }
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "custom-layout",
            title = "Свой Layout",
            subtitle = "когда Row и Column мало",
            definition = "`Layout` даёт ручной контроль: измерить детей (`measure`) и расставить их (`place`). " +
                "Нужен редко — для необычной раскладки.\n" +
                "Сначала проверь готовые: `FlowRow` переносит элементы на новую строку, " +
                "`ConstraintLayout` связывает элементы между собой.",
            analogy = "Своя расстановка мебели вместо типовой планировки.",
            code = """
                // все дети — в угол, друг на друга
                Layout(content) { items, c ->
                    val ps = items.map { it.measure(c) }
                    layout(c.maxWidth, c.maxHeight) {
                        ps.forEach { it.place(0, 0) }
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "intrinsics",
            title = "Intrinsic Measurements",
            subtitle = "узнать размер до замера",
            definition = "Случай: в `Row` два текста и вертикальная черта между ними. " +
                "Черта должна быть высотой с самый высокий текст, а при замере эта высота ещё неизвестна.\n" +
                "`height(IntrinsicSize.Min)` у `Row` решает это: ряд сначала спрашивает детей, " +
                "какая высота им нужна, и берёт её — черта растягивается на всю высоту.",
            analogy = "Спросить гостей, сколько их придёт, до того как раздвигать стол.",
            code = """
                Row(
                    Modifier.height(IntrinsicSize.Min),
                ) {
                    Text(left)
                    VerticalDivider() // во всю высоту
                    Text(right)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "subcompose-layout",
            title = "SubcomposeLayout",
            subtitle = "что показать, решает размер",
            definition = "Случай: в панели помещаются две кнопки — показываем их, не помещаются — одно меню \"⋯\". " +
                "Что показать, зависит от ширины, а её знают только при замере.\n" +
                "`SubcomposeLayout` вызывает composable-функции прямо во время замера. " +
                "Удобная обёртка — `BoxWithConstraints`; на нём же построен `LazyColumn`. " +
                "Он дороже обычного Layout — без нужды не бери.",
            analogy = "Меню, которое печатают после того, как узнали число гостей.",
            code = """
                BoxWithConstraints {
                    // ширина уже известна
                    if (maxWidth > 360.dp) {
                        ShareButton(); EditButton()
                    } else MoreMenu()
                }
            """.trimIndent(),
        ),
    ),
)
