package shkurko.lab.compose.theory.content.state

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: наблюдаемое значение → пережить recomposition → пережить поворот →
 * пересчитать при смене входа → коллекции → значение из другого состояния.
 */
val stateBasicsTopic = TheoryTopic(
    id = "state-basics",
    title = "Основы State",
    subtitle = "MutableState, remember и их родня",
    about = "Как хранить данные, которые меняют экран, и пережить recomposition, поворот и выгрузку процесса.",
    cards = listOf(
        TheoryCard(
            id = "mutable-state",
            title = "MutableState",
            subtitle = "значение, за которым следит Compose",
            definition = "`mutableStateOf(x)` — контейнер со значением. Compose запоминает, кто читал `value`, " +
                "и при записи нового значения перезапускает только этих читателей.\n" +
                "Обычный `var` так не умеет: поменял — экран не узнал.",
            analogy = "Подписка на рассылку: изменилось — пришло письмо. " +
                "Обычная переменная — объявление на столбе, которое никто не перечитывает.",
            code = """
                val name = mutableStateOf("")
                name.value = "Аня" // читатели обновятся

                // то же через by — без .value
                var city by mutableStateOf("")
                city = "Казань"
            """.trimIndent(),
        ),
        TheoryCard(
            id = "remember",
            title = "remember",
            subtitle = "пережить recomposition",
            definition = "При recomposition тело функции выполняется заново. " +
                "Без `remember` состояние создаётся заново и сбрасывается.\n" +
                "`remember { … }` вычисляет значение один раз и возвращает его же при следующих вызовах — " +
                "пока функция на экране.",
            analogy = "Блокнот официанта: не нужно заново спрашивать заказ каждый раз, когда подходишь к столику.",
            code = """
                @Composable
                fun Counter() {
                    var count by remember {
                        mutableStateOf(0)
                    }
                    Button({ count++ }) { Text("+") }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "remember-saveable",
            title = "rememberSaveable",
            subtitle = "пережить поворот и смерть процесса",
            definition =
                "`remember` забывает значение, когда Activity пересоздаётся: поворот, смена темы или языка.\n" +
                    "`rememberSaveable` сохраняет его в `Bundle` и переживает и поворот, и выгрузку процесса.\n" +
                    "Подходит для простого UI-состояния: текст в поле, выбранная вкладка. " +
                    "Данные экрана — во ViewModel.",
            analogy = "Записка в кармане и заметка в облаке: записку потеряешь при переезде, заметку — нет.",
            code = """
                var query by rememberSaveable {
                    mutableStateOf("")
                }
                TextField(query, { query = it })
            """.trimIndent(),
        ),
        TheoryCard(
            id = "remember-key",
            title = "remember(key)",
            subtitle = "пересчитать при смене входа",
            definition = "`remember(key) { … }` пересчитывает значение, когда меняется `key`. " +
                "Без ключа останется старое значение, даже если пришли новые параметры.\n" +
                "Ключи — всё, от чего зависит вычисление.",
            analogy = "Перевод текста: поменялся оригинал — переводим заново, не поменялся — берём готовый.",
            code = """
                @Composable
                fun Report(rows: List<Row>) {
                    val top = remember(rows) {
                        rows.sortedBy { it.date }
                    }
                    Table(top)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "state-collections",
            title = "mutableStateListOf",
            subtitle = "список, за которым следит Compose",
            definition = "Случай: список дел, куда добавляют пункты.\n" +
                "`mutableStateListOf()` сообщает Compose о каждом изменении:\n" +
                "• `add` и `remove`;\n" +
                "• замене элемента по индексу.\n" +
                "Для словаря — `mutableStateMapOf()`. Другой путь — неизменяемый `List` в `mutableStateOf` " +
                "и замена целиком: `items = items + x`.\n" +
                "Почему обычный `MutableList` не работает — в \"Устранении проблем\".",
            analogy = "Список гостей на доске в зале: дописал имя — все сразу видят.",
            code = """
                val todos = remember {
                    mutableStateListOf<Todo>()
                }
                Button({ todos.add(Todo("Новое")) }) {
                    Text("Добавить")
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "derived-state",
            title = "derivedStateOf",
            subtitle = "вычислить из другого состояния",
            definition = "Случай: кнопка \"Наверх\" в ленте появляется, когда первый пост ушёл за экран.\n" +
                "Позиция ленты меняется на каждом пикселе, а кнопке важно одно — пролистали или нет. " +
                "`derivedStateOf { … }` считает это из позиции и сообщает, только когда меняется результат: " +
                "экран перестраивается два раза, а не на каждый пиксель.",
            analogy = "Шлагбаум у переезда: поезд движется непрерывно, а шлагбаум опускается и поднимается один раз.",
            code = """
                val showUp by remember {
                    derivedStateOf {
                        // индекс меняется постоянно,
                        state.firstVisibleItemIndex > 0
                    } // а true/false — один раз
                }
                if (showUp) UpButton()
            """.trimIndent(),
        ),
    ),
)
