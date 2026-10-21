package shkurko.lab.compose.theory.content.layout

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: три базовых контейнера и как в них разложить детей → каркас экрана.
 */
val layoutsTopic = TheoryTopic(
    id = "layouts",
    title = "Layouts",
    subtitle = "контейнеры и каркас экрана",
    about = "Три контейнера, из которых собирается почти любой экран, и каркас Material-экрана.",
    cards = listOf(
        TheoryCard(
            id = "column-row-box",
            title = "Column, Row, Box",
            subtitle = "три базовых контейнера",
            definition = "`Column` ставит детей сверху вниз, `Row` — слева направо, `Box` — слоями друг на друга. " +
                "Почти любой экран собирается из их вложения. Главное, что стоит знать:\n" +
                "• `Arrangement` — как разложить детей вдоль оси: `spacedBy(8.dp)` даёт отступ между ними;\n" +
                "• `Alignment` — как выровнять поперёк оси;\n" +
                "• `Modifier.weight(1f)` отдаёт ребёнку всё оставшееся место.",
            analogy = "Комната: шкафы стоят вдоль стены, полки — одна над другой, а картина висит поверх обоев.",
            code = """
                Row {
                    Box { // иконка и бейдж — слоями
                        Icon(Icons.Default.Mail, null)
                        Badge { Text("3") }
                    }
                    Text("Почта", Modifier.weight(1f))
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "scaffold",
            title = "Scaffold",
            subtitle = "каркас экрана Material",
            definition = "`Scaffold` расставляет по местам верхнюю и нижнюю панели, кнопку FAB и Snackbar. " +
                "Он нужен почти любому экрану приложения, а диалогу или части экрана — нет.\n" +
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
    ),
)
