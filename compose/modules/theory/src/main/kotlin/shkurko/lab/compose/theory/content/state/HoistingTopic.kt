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
    about = "Кто владеет состоянием: как поднять его наверх и сделать компоненты простыми и переиспользуемыми.",
    cards = listOf(
        TheoryCard(
            id = "state-hoisting",
            title = "State Hoisting",
            subtitle = "поднять состояние к родителю",
            definition = "Hoisting — вынести состояние из компонента наверх: " +
                "вместо внутреннего `remember` компонент получает `value` и `onValueChange`.\n" +
                "• Родитель может прочитать и изменить состояние.\n" +
                "• Компонент легко переиспользовать и показать в Preview с любыми данными.",
            analogy = "Пульт от кондиционера: сам кондиционер не решает, какую температуру держать, — ему говорят.",
            code = """
                @Composable
                fun SearchField(
                    query: String,
                    onQueryChange: (String) -> Unit,
                ) = TextField(query, onQueryChange)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "stateless-vs-stateful",
            title = "Stateless и Stateful",
            subtitle = "два варианта одного компонента",
            definition = "• Stateful хранит состояние сам: его просто вызвать, но снаружи им не управлять.\n" +
                "• Stateless получает всё в параметрах: его легко тестировать и переиспользовать.\n" +
                "Частый приём — оба сразу: stateless делает работу, " +
                "а stateful-обёртка с `remember` — для простых случаев.",
            analogy = "Автомат и механика: на автомате проще ехать, механика даёт больше контроля.",
            code = """
                // stateless: всё в параметрах
                @Composable
                fun Counter(n: Int, onInc: () -> Unit)
                // stateful: хранит n и зовёт первую
                @Composable
                fun Counter() { … }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "state-holder-class",
            title = "State Holder",
            subtitle = "класс для сложного UI-состояния",
            definition = "Когда связанного состояния и логики много (поле с подсказками, выделение, раскрытие), " +
                "вынеси их в обычный класс.\n" +
                "Создавай его через `remember` в функции `rememberXxxState()` — " +
                "так же устроен `rememberLazyListState()` в самом Compose.",
            analogy = "Пульт с кнопками вместо десятка отдельных выключателей по всей комнате.",
            code = """
                class SearchState {
                    var query by mutableStateOf("")
                    val isEmpty get() = query.isBlank()
                }
                @Composable
                fun rememberSearchState() =
                    remember { SearchState() }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "where-state-lives",
            title = "Где хранить состояние",
            subtitle = "remember, State Holder или ViewModel",
            definition = "• Касается только вида (раскрыто, анимация, прокрутка) — `remember` в компоненте.\n" +
                "• Сложная логика UI — State Holder.\n" +
                "• Данные экрана и бизнес-логика — ViewModel: она переживает поворот " +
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
