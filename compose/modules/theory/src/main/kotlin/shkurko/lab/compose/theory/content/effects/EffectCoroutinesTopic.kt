package shkurko.lab.compose.theory.content.effects

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: корутина по клику → Flow в State → State из suspend → State в Flow.
 */
val effectCoroutinesTopic = TheoryTopic(
    id = "effect-coroutines",
    title = "Корутины и Flow",
    subtitle = "асинхронная работа рядом с UI",
    about = "Корутины и Flow рядом с UI: запуск по нажатию, сбор Flow в State и обратно.",
    cards = listOf(
        TheoryCard(
            id = "remember-coroutine-scope",
            title = "rememberCoroutineScope",
            subtitle = "корутина по событию",
            definition = "`LaunchedEffect` стартует, когда функция появилась на экране. " +
                "А по клику корутину запускают через `rememberCoroutineScope()`.\n" +
                "Scope отменяется, когда функция уходит с экрана. " +
                "Вызывай `scope.launch` только в обработчиках событий, не в теле функции.",
            analogy = "Лифт едет, когда нажал кнопку, а не когда подошёл к двери.",
            code = """
                val scope = rememberCoroutineScope()
                Button(onClick = {
                    scope.launch { drawer.open() }
                }) { Text("Меню") }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "collect-as-state-with-lifecycle",
            title = "collectAsStateWithLifecycle",
            subtitle = "Flow → State",
            definition = "`collectAsStateWithLifecycle()` превращает Flow в State: новое значение — recomposition.\n" +
                "Сбор останавливается, когда приложение ушло в фон, и продолжается при возврате. " +
                "Это стандартный способ читать `StateFlow` из ViewModel.",
            analogy = "Радио в машине: заглушил мотор — радио молчит, завёл — играет дальше.",
            code = """
                @Composable
                fun ProfileRoute(vm: ProfileVm) {
                    val ui by vm.state
                        .collectAsStateWithLifecycle()
                    ProfileScreen(ui)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "produce-state",
            title = "produceState",
            subtitle = "State из suspend-функции",
            definition = "`produceState(initial, key) { … }` создаёт State и запускает корутину, " +
                "которая кладёт в него значения: `value = …`.\n" +
                "Удобно для разовой загрузки или колбэка, когда ViewModel ради этого — перебор.",
            analogy = "Кофемашина: ставишь пустую чашку, а она сама наполнит её, когда кофе готов.",
            code = """
                val image by produceState<Bitmap?>(
                    null, url,
                ) {
                    value = loader.load(url)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "snapshot-flow",
            title = "snapshotFlow",
            subtitle = "State → Flow",
            definition = "`snapshotFlow { … }` превращает чтение State в Flow: " +
                "новый элемент приходит, когда меняется результат блока.\n" +
                "Дальше работают операторы Flow: `filter`, `debounce`, `first`. " +
                "Пример — один раз отметить в аналитике, что список пролистали далеко.",
            analogy = "Датчик, который пишет в журнал каждое изменение показаний.",
            code = """
                LaunchedEffect(list) {
                    snapshotFlow {
                        list.firstVisibleItemIndex
                    }.first { it > 20 }
                    analytics.scrolledDeep()
                }
            """.trimIndent(),
        ),
    ),
)
