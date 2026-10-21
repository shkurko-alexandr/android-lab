package shkurko.lab.compose.theory.content.basics

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: что такое composable-функция → как её называть → во что складываются вызовы →
 * как передать UI внутрь → почему тело может выполняться часто → что поэтому нельзя делать в теле →
 * как посмотреть результат без запуска.
 */
val composableTopic = TheoryTopic(
    id = "composable",
    title = "Composable",
    subtitle = "функции, из которых строится экран",
    cards = listOf(
        TheoryCard(
            id = "composable-function",
            title = "@Composable",
            subtitle = "функция, которая описывает UI",
            definition = "Аннотация `@Composable` говорит компилятору: эта функция описывает часть экрана.\n" +
                "• Вызвать её можно только из другой composable-функции.\n" +
                "• Она ничего не возвращает: она выпускает UI.\n" +
                "• Параметры — данные для отрисовки.",
            analogy = "Рецепт: по нему готовят сколько угодно раз, а сам рецепт ничего не хранит.",
            code = """
                @Composable
                fun UserRow(user: User) {
                    Row {
                        Avatar(user.photo)
                        Text(user.name)
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "composable-naming",
            title = "Правила имён",
            subtitle = "по имени видно, что рисует UI",
            definition = "• Выпускает UI и возвращает `Unit` — имя с заглавной буквы, существительное: " +
                "`UserCard`, а не `showUserCard`.\n" +
                "• Возвращает значение — имя со строчной, как у обычной функции: `rememberScrollState()`.\n" +
                "Так при чтении кода сразу ясно, где кусок экрана, а где вычисление.",
            analogy = "Вывески: \"Пекарня\" — это место, \"Купить хлеб\" — это действие.",
            code = """
                @Composable fun UserCard() { } // UI
                @Composable fun rememberTimer(): Timer
            """.trimIndent(),
        ),
        TheoryCard(
            id = "composition-tree",
            title = "Дерево UI",
            subtitle = "Composition",
            definition = "Composable-функции вызывают друг друга, и Compose запоминает результат " +
                "в виде дерева — Composition.\n" +
                "По нему Compose понимает, что уже на экране и что изменилось. " +
                "Вложенность вызовов в коде = вложенность узлов в дереве.",
            analogy = "Генеалогическое древо: у каждого узла есть родитель и своё место в семье.",
            code = """
                Column {          // корень
                    Header()      //  ├ ребёнок
                    Row {         //  └ ребёнок
                        Icon()    //     └ внук
                    }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "content-lambda",
            title = "Вложенный контент",
            subtitle = "параметр content",
            definition = "Последний параметр `content: @Composable () -> Unit` позволяет передать внутрь любой UI. " +
                "Так устроены `Column`, `Button`, `Card`.\n" +
                "Компонент с такой лямбдой не знает, что в нём лежит, и подходит для разных случаев. " +
                "Подробнее — Slot API в \"Лучших практиках\".",
            analogy = "Рамка для фото: рамка одна, а вставить можно любой снимок.",
            code = """
                @Composable
                fun Section(
                    content: @Composable () -> Unit,
                ) = Card(Modifier.padding(8.dp)) {
                    content()
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "may-run-often",
            title = "Вызывается часто",
            subtitle = "и не всегда по порядку",
            definition = "Compose может вызывать функцию на каждом кадре анимации, а может пропустить её вовсе. " +
                "Число и порядок вызовов не гарантированы.\n" +
                "Поэтому тело функции должно быть быстрым: тяжёлые вычисления — в `remember` или во ViewModel.",
            analogy = "Черновик, который в любой момент могут переписать: ничего важного в нём не храни.",
            code = """
                @Composable
                fun Report(rows: List<Row>) {
                    // сортировка при каждом вызове!
                    val top = rows.sortedBy { it.date }
                    Table(top)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "no-side-effects",
            title = "Без побочных эффектов",
            subtitle = "тело функции только описывает UI",
            definition = "Запрос в сеть, запись в базу, лог аналитики в теле функции " +
                "повторятся при каждой recomposition — неизвестно сколько раз.\n" +
                "Правило: одни и те же данные — один и тот же UI, и больше ничего. " +
                "Для действий есть Effect API — раздел \"Побочные эффекты\".",
            analogy = "Зеркало только отражает: если бы оно ещё и звонило кому-то при каждом взгляде, " +
                "в ванную было бы страшно заходить.",
            code = """
                var renders = 0 // глобальная

                @Composable
                fun Profile(id: String) {
                    renders++ // сколько раз? неизвестно
                    ProfileContent(id)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "preview",
            title = "@Preview",
            subtitle = "смотреть UI без запуска",
            definition = "`@Preview` показывает composable-функцию прямо в Android Studio.\n" +
                "• Передай тестовые данные: пустой список, ошибку, длинный текст.\n" +
                "• Сделай несколько превью: тёмная тема, крупный шрифт.\n" +
                "Запускать приложение и доходить до нужного экрана не нужно.",
            analogy = "Примерочная: смотришь, как сидит, не выходя на улицу.",
            code = """
                @Preview(fontScale = 1.5f)
                @Composable
                fun UserRowPreview() {
                    UserRow(User("Очень длинное имя"))
                }
            """.trimIndent(),
        ),
    ),
)
