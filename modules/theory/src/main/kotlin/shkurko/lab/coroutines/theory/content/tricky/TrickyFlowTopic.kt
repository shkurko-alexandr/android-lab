package shkurko.lab.coroutines.theory.content.tricky

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Необязательно: тонкие детали Flow и каналов.
 */
val trickyFlowTopic = TheoryTopic(
    id = "tricky-flow",
    title = "Flow",
    subtitle = "каналы, буферы, как устроены операторы",
    cards = listOf(
        TheoryCard(
            id = "channel-types",
            title = "Channel Types",
            subtitle = "rendezvous, buffered, conflated, unlimited",
            definition = "`Channel(capacity)`:\n" +
                "• RENDEZVOUS (0) — `send` ждёт `receive`;\n" +
                "• BUFFERED (64) — копит, `send` ждёт при полном буфере;\n" +
                "• CONFLATED — хранит только последнее;\n" +
                "• UNLIMITED — копит без предела, риск OutOfMemoryError.",
            analogy = "Из рук в руки, полка, доска с одним листком, бездонный склад.",
            code = """
                val ch = Channel<Int>(Channel.CONFLATED)
                ch.send(1); ch.send(2)
                ch.receive() // 2
            """.trimIndent(),
            lessons = listOf(
                lesson(10, "Типы буферов каналов на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "bufer-sharedflow",
            title = "Буфер SharedFlow",
            subtitle = "replay, extraBufferCapacity, onBufferOverflow",
            definition = "• replay — сколько последних значений получит новый подписчик;\n" +
                "• `extraBufferCapacity` — запас, чтобы `emit` не ждал медленных;\n" +
                "• `onBufferOverflow` — SUSPEND, DROP_OLDEST или DROP_LATEST.\n" +
                "Без подписчиков `emit` не ждёт: значения сверх replay теряются.",
            analogy = "Автоответчик: сколько сообщений помнит и что делать, когда кассета полна.",
            code = """
                MutableSharedFlow<Event>(
                    replay = 0,
                    extraBufferCapacity = 16,
                    onBufferOverflow = DROP_OLDEST,
                )
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "replay, буфер и переполнение SharedFlow"),
            ),
        ),
        TheoryCard(
            id = "kak-first-i-take-preryvayut-istochnik",
            title = "Как first и take прерывают источник",
            subtitle = "исключение-сигнал",
            definition = "`emit` — вызов функции, поэтому остановить источник можно только исключением. " +
                "`first()` и `take()` бросают внутреннее AbortFlowException: оно раскручивает блок `flow` " +
                "до `collect`, где его и ловят.\n" +
                "Поэтому нельзя ловить все исключения вокруг `emit`.",
            analogy = "Стоп-кран: поезд останавливают не просьбой, а рычагом.",
            code = """
                flow {
                    emit(1)
                    emit(2) // сюда не дойдём
                }.first() // 1
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "Терминальные операторы: что запускает поток и когда он останавливается"),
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
            id = "callbackflow-iznutri",
            title = "callbackFlow изнутри",
            subtitle = "channel + awaitClose",
            definition = "Колбэк кладёт значения в канал через `trySend`, коллектор читает из канала.\n" +
                "`awaitClose` держит корутину-источник, пока идёт сбор, и выполняет отписку. " +
                "Без него блок закончился бы сразу — поэтому его отсутствие считается ошибкой.",
            analogy = "Почтовый ящик: письма копятся, пока хозяин не заберёт; съехал — ящик сняли.",
            code = """
                callbackFlow {
                    val l = Listener { trySend(it) }
                    api.register(l)
                    awaitClose { api.unregister(l) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(16, "callbackFlow и awaitClose"),
            ),
        ),
    ),
)
