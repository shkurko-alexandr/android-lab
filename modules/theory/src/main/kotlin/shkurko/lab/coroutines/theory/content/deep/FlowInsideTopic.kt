package shkurko.lab.coroutines.theory.content.deep

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок: что такое Flow на самом деле → как устроены операторы → почему всё последовательно →
 * как buffer / flowOn это меняют → правило контекста → чем StateFlow отличается от обычного Flow.
 */
val flowInsideTopic = TheoryTopic(
    id = "flow-inside",
    title = "Flow",
    subtitle = "collect и emit, операторы, буферы, контекст",
    cards = listOf(
        TheoryCard(
            id = "flow-eto-odna-funktsiya",
            title = "Flow — это одна функция",
            subtitle = "collect и emit — обычные вызовы",
            definition = "У Flow всего один метод: `suspend fun collect(collector)`.\n" +
                "`flow { }` сохраняет блок. `collect` запускает его, а `emit(x)` — " +
                "прямой вызов лямбды из `collect`.\n" +
                "Ни потоков, ни очередей, ни подписок: один стек и одна корутина.",
            analogy = "Разговор по телефону: каждое слово слышно сразу, посредника нет.",
            code = """
                val f = flow { emit(1); emit(2) }
                f.collect { println(it) }
                // ≈ выполнить блок flow,
                // где emit(x) — это println(x)
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "emit и collect на одной дорожке таймлайна — это одна корутина"),
            ),
        ),
        TheoryCard(
            id = "operator-obyortka",
            title = "Оператор — обёртка",
            subtitle = "как устроен map",
            definition = "`map` создаёт новый Flow. Его `collect` собирает исходный и для каждого значения " +
                "вызывает emit(`transform(it)`).\n" +
                "Цепочка операторов — матрёшка: внешний `collect` запускает внутренние по очереди. " +
                "Без терминального оператора ничего не выполняется.",
            analogy = "Матрёшка: открыл внешнюю — внутри следующая.",
            code = """
                fun <T, R> Flow<T>.map(
                    f: suspend (T) -> R,
                ) = flow {
                    collect { emit(f(it)) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "Цепочка операторов: какой шаг и когда выполняется"),
            ),
        ),
        TheoryCard(
            id = "flow-posledovatelnyy",
            title = "Flow последовательный",
            subtitle = "emit ждёт коллектора",
            definition = "`emit` — прямой вызов, поэтому источник не пойдёт дальше, " +
                "пока коллектор не обработал значение.\n" +
                "Медленный `collect` тормозит и источник — это естественное backpressure.\n" +
                "Развести их по разным корутинам можно через `buffer` или `flowOn`.",
            analogy = "Конвейер без склада: новую деталь не делают, пока не забрали прежнюю.",
            code = """
                flow { emit(1); emit(2) }
                    .collect { delay(1_000) }
                // emit(2) — только через 1 с
            """.trimIndent(),
            lessons = listOf(
                lesson(12, "Медленный коллектор: источник ждёт, пока его не разведут buffer"),
            ),
        ),
        TheoryCard(
            id = "buffer-i-flowon-iznutri",
            title = "buffer и flowOn изнутри",
            subtitle = "Channel и вторая корутина",
            definition = "`buffer()` запускает источник в отдельной корутине: `emit` кладёт значения в Channel, " +
                "`collect` берёт их оттуда. Источник и коллектор работают одновременно.\n" +
                "`flowOn` делает то же, только корутина источника — на другом диспетчере.",
            analogy = "Склад между цехами: первый цех производит, не дожидаясь сборки.",
            code = """
                flow { emit(read()) } // корутина 1
                    .flowOn(Dispatchers.IO)
                    .collect { show(it) } // 2, Main
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "flowOn: источник и коллектор на разных дорожках"),
                lesson(12, "buffer и conflate: что меняется на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "context-preservation",
            title = "Context Preservation",
            subtitle = "сохранение контекста",
            definition = "`collect` выполняется в контексте того, кто его вызвал. Поэтому `emit` из `withContext` " +
                "или `launch` внутри `flow { }` запрещён — IllegalStateException.\n" +
                "Сменить контекст источника — `flowOn`, слать из нескольких корутин — `channelFlow`.",
            analogy = "Посылка с адресом: курьер не может отдать её по другому адресу.",
            code = """
                channelFlow {
                    launch { send(loadA()) }
                    launch { send(loadB()) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "emit из withContext падает, flowOn — работает"),
                lesson(16, "channelFlow: несколько корутин отправляют в один поток"),
            ),
        ),
        TheoryCard(
            id = "stateflow-equality-conflation",
            title = "StateFlow: Equality Conflation",
            subtitle = "одинаковое значение не придёт",
            definition = "StateFlow хранит одно значение и сравнивает новое со старым через equals: " +
                "равное не придёт. Медленный подписчик видит только последнее.\n" +
                "Поэтому состояние — неизменяемый data class: новое значение = новый объект.",
            analogy = "Табло на вокзале: показывает текущее и не мигает, если ничего не поменялось.",
            code = """
                state.value = UiState(loading = true)
                state.value = UiState(loading = true)
                // подписчик получит одно значение
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "StateFlow пропускает одинаковые и промежуточные значения"),
            ),
        ),
    ),
)
