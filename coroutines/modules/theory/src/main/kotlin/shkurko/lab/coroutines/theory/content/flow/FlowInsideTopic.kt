package shkurko.lab.coroutines.theory.content.flow

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * collect и emit — вызовы функций → отсюда последовательность → буферы → правило контекста.
 */
val flowInsideTopic = TheoryTopic(
    id = "flow-inside",
    title = "Под капотом",
    subtitle = "collect и emit, буферы, контекст",
    about = "Как collect и emit связаны внутри, зачем буферы и в каком потоке что выполняется.",
    cards = listOf(
        TheoryCard(
            id = "flow-is-one-function",
            title = "Flow — это одна функция",
            subtitle = "collect и emit — обычные вызовы",
            definition = "Flow — это не очередь и не подписка, а одна функция `collect`.\n" +
                "`collect` запускает блок `flow { }`, а каждый `emit(x)` сразу вызывает твою лямбду с x — в той " +
                "же корутине, без посредников.",
            analogy = "Разговор по телефону: каждое слово слышно сразу, посредника нет.",
            code = """
                val f = flow { emit(1); emit(2) }
                f.collect { println(it) }
                // ≈ выполнить блок flow,
                // где emit(x) — это println(x)
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(11, "emit и collect на одной дорожке таймлайна — это одна корутина"),
            ),
        ),
        TheoryCard(
            id = "flow-is-sequential",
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
            experiments = listOf(
                experimentTopic(12, "Медленный коллектор: источник ждёт, пока его не разведут buffer"),
            ),
        ),
        TheoryCard(
            id = "buffer-and-flowon-inside",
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
            experiments = listOf(
                experimentTopic(11, "flowOn: источник и коллектор на разных дорожках"),
                experimentTopic(12, "buffer и conflate: что меняется на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "context-preservation",
            title = "Context Preservation",
            subtitle = "сохранение контекста",
            definition = "`collect` выполняется в контексте того, кто его вызвал. Поэтому `emit` из `withContext` " +
                "или `launch` внутри `flow { }` запрещён.\n" +
                "Увидел IllegalStateException \"Flow invariant is violated\" — ищи такой `emit`. Сменить поток " +
                "источника — `flowOn`, слать из нескольких корутин — `channelFlow`.",
            analogy = "Посылка с адресом: курьер не может отдать её по другому адресу.",
            code = """
                channelFlow {
                    launch { send(loadA()) }
                    launch { send(loadB()) }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(11, "emit из withContext падает, flowOn — работает"),
                experimentTopic(16, "channelFlow: несколько корутин шлют в один поток"),
            ),
        ),
    ),
)
