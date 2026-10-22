package shkurko.lab.compose.theory.content.state

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: поднять состояние → два варианта компонента → класс для сложного состояния →
 * где что хранить → один владелец у данных.
 */
val hoistingTopic = TheoryTopic(
    id = "hoisting",
    title = "Hoisting",
    subtitle = "кто владеет состоянием",
    about = "Hoisting — «поднятие»: состояние выносят из компонента выше по дереву, к тому, кто им управляет. " +
        "Когда и зачем — на примере экрана поиска.",
    cards = listOf(
        TheoryCard(
            id = "state-hoisting",
            title = "State Hoisting",
            subtitle = "поднять состояние к родителю",
            definition = "Случай: экран поиска. Поле ввода и кнопка \"Очистить\" рядом " +
                "должны видеть один и тот же текст. " +
                "Если текст в `remember` внутри поля, кнопка до него не дотянется.\n" +
                "Hoisting (поднятие) — хранить текст у общего родителя, а полю передать `query` и `onQueryChange`. " +
                "Теперь текст видят все, а поле можно показать в Preview с любым текстом.",
            analogy = "Пульт от кондиционера: сам кондиционер не решает, какую температуру держать, — ему говорят.",
            code = """
                // родитель хранит текст
                var query by rememberSaveable {
                    mutableStateOf("")
                }
                SearchField(query) { query = it }
                ClearButton { query = "" }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "stateless-vs-stateful",
            title = "Stateless и Stateful",
            subtitle = "два варианта одного компонента",
            definition = "Случай: счётчик товаров в корзине.\n" +
                "• Stateful `Counter()` хранит число сам: вставил и забыл, но снаружи его не сбросить.\n" +
                "• Stateless `Counter(n, onInc)` получает число в параметрах: корзина может его сбросить, " +
                "Preview — показать 99, тест — проверить.\n" +
                "Частый приём — оба: stateful-обёртка с `remember` вызывает stateless.",
            analogy = "Обычный термостат и термостат умного дома: первый проще поставить, " +
                "вторым можно управлять из приложения.",
            code = """
                // stateless: число снаружи
                @Composable
                fun Counter(n: Int, onInc: () -> Unit)
                // stateful: хранит число сам
                // и вызывает версию выше
                @Composable
                fun Counter() { … }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "state-holder-class",
            title = "State Holder",
            subtitle = "класс для сложного UI-состояния",
            definition = "Случай: у поиска текст, подсказки, флаг \"можно очистить\" и логика между ними. " +
                "Пять `remember` прямо в экране — запутанно.\n" +
                "Вынеси их в обычный класс — State Holder — и создавай через `remember` в функции " +
                "`rememberSearchState()`. Так же устроен `rememberLazyListState()` в самом Compose.",
            analogy = "Пульт с кнопками вместо десятка отдельных выключателей по всей комнате.",
            code = """
                class SearchState {
                    var query by mutableStateOf("")
                    val canClear get() = query != ""
                }
                // на экране:
                val s = rememberSearchState()
                SearchField(s.query) { s.query = it }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "where-state-lives",
            title = "Где хранить состояние",
            subtitle = "remember, State Holder или ViewModel",
            definition = "На примере экрана поиска:\n" +
                "• раскрыт ли фильтр — касается только вида: `remember` в компоненте;\n" +
                "• текст, подсказки, \"можно очистить\" — логика UI: State Holder;\n" +
                "• результаты из сети — данные экрана: ViewModel. Она переживает поворот " +
                "и живёт, пока экран в стеке навигации.",
            analogy = "Ключи — в кармане, документы — в шкафу, сбережения — в банке.",
        ),
        TheoryCard(
            id = "single-source-of-truth",
            title = "Single Source of Truth",
            subtitle = "у данных один владелец",
            definition = "У каждого значения должен быть один владелец. " +
                "Остальные получают его для чтения и шлют владельцу события.\n" +
                "Если одно и то же лежит и во ViewModel, и в `remember`, копии рано или поздно разойдутся: " +
                "на экране одно, в логике другое.",
            analogy = "Один общий семейный календарь вместо трёх бумажных: никто не перепутает дату.",
            code = """
                // две копии — разойдутся
                var text by remember {
                    mutableStateOf(vm.text)
                }
                // один владелец — ViewModel
                TextField(vm.text, vm::onText)
            """.trimIndent(),
        ),
    ),
)
