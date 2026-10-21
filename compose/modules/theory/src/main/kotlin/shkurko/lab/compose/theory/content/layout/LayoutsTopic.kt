package shkurko.lab.compose.theory.content.layout

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: три базовых контейнера → как разложить детей → как поделить место →
 * каркас экрана → разная ширина экрана.
 */
val layoutsTopic = TheoryTopic(
    id = "layouts",
    title = "Layouts",
    subtitle = "контейнеры и каркас экрана",
    cards = listOf(
        TheoryCard(
            id = "column-row-box",
            title = "Column, Row, Box",
            subtitle = "три базовых контейнера",
            definition = "• `Column` ставит элементы сверху вниз.\n" +
                "• `Row` — слева направо.\n" +
                "• `Box` — друг на друга, как слои.\n" +
                "Почти любой экран собирается из их вложения. " +
                "Нужен элемент поверх другого, например бейдж на иконке, — бери `Box`.",
            analogy = "Стопка книг, книжная полка и пачка листов на столе.",
            code = """
                Row {
                    Box {
                        Icon(Icons.Default.Mail, null)
                        Badge { Text("3") }
                    }
                    Text("Почта")
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "arrangement-alignment",
            title = "Arrangement и Alignment",
            subtitle = "как разложить детей",
            definition = "• Arrangement — вдоль главной оси: у `Column` по вертикали, у `Row` по горизонтали.\n" +
                "• Alignment — поперёк оси: прижать к краю или выровнять по центру.\n" +
                "Отступы между детьми через `Arrangement.spacedBy` чище, чем `Spacer` после каждого.",
            analogy = "Книги на полке: Arrangement — как расставить их вдоль полки, " +
                "Alignment — прижать к задней стенке или к краю.",
            code = """
                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp),
                    verticalAlignment =
                        Alignment.CenterVertically,
                ) { Avatar(); Text(name) }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "weight",
            title = "weight",
            subtitle = "поделить свободное место",
            definition = "`Modifier.weight(1f)` внутри `Row` или `Column` отдаёт элементу оставшееся место.\n" +
                "Сначала измеряются дети без веса, потом остаток делится по весам.\n" +
                "Типичный случай: текст занимает всё свободное место, а кнопка справа — сколько ей нужно.",
            analogy = "Пицца на компанию: сначала каждый берёт свой кусок, остаток делят поровну.",
            code = """
                Row {
                    Text(title, Modifier.weight(1f))
                    IconButton(onDelete) {
                        Icon(Icons.Default.Delete, null)
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "scaffold",
            title = "Scaffold",
            subtitle = "каркас экрана Material",
            definition = "`Scaffold` расставляет по местам верхнюю и нижнюю панели, кнопку FAB и Snackbar.\n" +
                "В контент приходит `padding` — отступы под панели. " +
                "Не применишь его — контент уедет под панель.",
            analogy = "Каркас дома: где окна и двери, уже решено, ты обставляешь комнаты.",
            code = """
                Scaffold(
                    topBar = { MailTopBar() },
                    floatingActionButton = { Fab() },
                ) { padding ->
                    Inbox(Modifier.padding(padding))
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "adaptive-layout",
            title = "Адаптивная вёрстка",
            subtitle = "телефон, планшет, складной",
            definition = "Ширина экрана меняется: поворот, планшет, складной телефон, multi-window.\n" +
                "• Под весь экран — Window Size Class: compact, medium, expanded.\n" +
                "• Под место внутри родителя — `BoxWithConstraints`, он знает `maxWidth`.\n" +
                "Проверяй на превью с разной шириной.",
            analogy = "Газета и её мобильная версия: текст тот же, колонки разные.",
            code = """
                BoxWithConstraints {
                    if (maxWidth < 600.dp) {
                        MailList()
                    } else {
                        MailListWithDetails()
                    }
                }
            """.trimIndent(),
        ),
    ),
)
