package shkurko.lab.compose.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Ошибки состояния: сброс → изменение не замечено → бесконечный цикл → устаревшее значение.
 */
val stateMistakesTopic = TheoryTopic(
    id = "state-mistakes",
    title = "Ошибки: State",
    subtitle = "сброс, незамеченные изменения, циклы",
    about = "Частые ошибки со State: состояние сбрасывается, изменения не видны, recomposition зацикливается.",
    cards = listOf(
        TheoryCard(
            id = "state-without-remember",
            title = "State без remember",
            subtitle = "сбрасывается при каждой recomposition",
            definition = "`mutableStateOf` прямо в теле функции создаётся заново при каждом вызове — " +
                "значение возвращается к начальному.\n" +
                "Android Studio подсвечивает это предупреждением.",
            bad = """
                var n by mutableStateOf(0) // сброс
                Button({ n++ }) { Text("+${'$'}n") }
            """.trimIndent(),
            good = """
                var n by remember {
                    mutableStateOf(0)
                } // переживёт recomposition
                Button({ n++ }) { Text("+${'$'}n") }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "mutable-list-not-observed",
            title = "MutableList в State",
            subtitle = "add не вызывает recomposition",
            definition = "`mutableStateOf(список)` следит только за заменой самого списка. " +
                "`add` меняет список внутри, ссылка та же — Compose ничего не замечает, " +
                "и экран не обновляется.",
            bad = """
                val items = remember {
                    mutableStateOf(ArrayList<Todo>())
                }
                items.value.add(todo) // экран не узнает
            """.trimIndent(),
            good = """
                val items = remember {
                    mutableStateListOf<Todo>()
                }
                items.add(todo) // экран обновится
            """.trimIndent(),
        ),
        TheoryCard(
            id = "backwards-write",
            title = "Запись в State после чтения",
            subtitle = "бесконечная recomposition",
            definition = "Функция читает State, а потом в своём же теле его меняет. " +
                "Запись вызывает новую recomposition, та снова пишет — и так по кругу.\n" +
                "Это backwards write: экран тормозит или зависает.",
            bad = """
                @Composable
                fun Badge(count: MutableState<Int>) {
                    Text(count.value.toString())
                    count.value++ // снова и снова
                }
            """.trimIndent(),
            good = """
                Text(count.toString())
                LaunchedEffect(Unit) {
                    onSeen() // один раз, после показа
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "stale-remember",
            title = "remember без ключа",
            subtitle = "значение от старых параметров",
            definition = "`remember { }` без ключа считает значение один раз. " +
                "Пришёл новый параметр, а на экране старый результат: вычисление не повторилось.",
            bad = """
                val initials = remember {
                    initialsOf(name) // name сменится,
                }                    // initials — нет
            """.trimIndent(),
            good = """
                val initials = remember(name) {
                    initialsOf(name)
                }
            """.trimIndent(),
        ),
    ),
)
