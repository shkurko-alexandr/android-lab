package shkurko.lab.compose.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Ошибки списков: состояние не у того элемента → падение → медленный список.
 */
val listMistakesTopic = TheoryTopic(
    id = "list-mistakes",
    title = "Ошибки: списки",
    subtitle = "ключи, вложенная прокрутка, Column",
    about = "Ошибки в списках: состояние уезжает к соседу, падение от вложенной прокрутки, медленный Column.",
    cards = listOf(
        TheoryCard(
            id = "index-as-key",
            title = "Список без key",
            subtitle = "состояние уезжает к соседу",
            definition = "Без ключа (или с индексом вместо ключа) состояние элемента привязано к позиции. " +
                "Удалил письмо — раскрытость, отметки и анимации съехали на соседние строки.",
            analogy = "Номерки в гардеробе, которые перевешивают при каждом новом посетителе.",
            bad = """
                items(mails) { mail -> // без key
                    MailRow(mail) // с remember внутри
                }
            """.trimIndent(),
            good = """
                items(mails, key = { it.id }) { mail ->
                    MailRow(mail)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "nested-scroll-same-direction",
            title = "LazyColumn в verticalScroll",
            subtitle = "падение: бесконечная высота",
            definition = "Ленивому списку нужна конечная высота, а `verticalScroll` даёт детям бесконечную. " +
                "Итог — `IllegalStateException` при запуске.\n" +
                "Шапку и другие блоки клади в тот же `LazyColumn` через `item { }`.",
            analogy = "Положить бесконечный рулон в коробку без дна.",
            bad = """
                Column(Modifier.verticalScroll(s)) {
                    Header()
                    LazyColumn { items(mails) { … } }
                }
            """.trimIndent(),
            good = """
                LazyColumn {
                    item { Header() }
                    items(mails) { … }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "column-for-long-list",
            title = "Column для длинного списка",
            subtitle = "все элементы создаются сразу",
            definition = "`Column` с `forEach` создаёт и измеряет все элементы, даже невидимые. " +
                "На сотне строк экран открывается с задержкой, а прокрутка дёргается.\n" +
                "Для длинных списков и списков неизвестной длины — `LazyColumn`.",
            analogy = "Напечатать всю книгу, чтобы прочитать первую страницу.",
            bad = """
                Column(Modifier.verticalScroll(s)) {
                    mails.forEach { MailRow(it) }
                }
            """.trimIndent(),
            good = """
                LazyColumn {
                    items(mails, key = { it.id }) {
                        MailRow(it)
                    }
                }
            """.trimIndent(),
        ),
    ),
)
