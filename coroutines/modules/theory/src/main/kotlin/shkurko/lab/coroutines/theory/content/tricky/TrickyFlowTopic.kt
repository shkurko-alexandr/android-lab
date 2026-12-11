package shkurko.lab.coroutines.theory.content.tricky

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lessonLink

/*
 * Необязательно: тонкие детали Flow и каналов. Каждая карточка — вопрос со свёрнутым ответом.
 */
val trickyFlowTopic = TheoryTopic(
    id = "tricky-flow",
    title = "Flow",
    subtitle = "каналы, буферы, как устроены операторы",
    about = "Тонкости Flow: каналы, буферы и как устроены операторы.",
    cards = listOf(
        TheoryCard(
            id = "channel-types",
            title = "Ёмкость Channel",
            subtitle = "сколько копит канал",
            question = "Никто не читает канал. Сколько `send` успеют завершиться?",
            definition = "Ни одного: по умолчанию канал RENDEZVOUS (ёмкость 0) — `send` ждёт получателя.\n" +
                "• BUFFERED — копит 64;\n" +
                "• CONFLATED — хранит только последнее, `send` не ждёт;\n" +
                "• UNLIMITED — копит без предела, риск OutOfMemoryError.",
            analogy = "Из рук в руки, полка, одна ячейка или бездонный склад.",
            code = """
                val ch = Channel<Int>()
                launch { repeat(5) { ch.send(it) } }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(38, "Канал без буфера и с буфером: когда событие теряется"),
            ),
        ),
        TheoryCard(
            id = "sharedflow-buffer",
            title = "Буфер SharedFlow",
            subtitle = "replay и переполнение",
            question = "Подписчиков ещё нет, а в SharedFlow отправили 1. Что увидит подписчик?",
            definition = "Ничего: без подписчиков `emit` не ждёт, а хранится только replay — по умолчанию 0.\n" +
                "• `replay` — сколько последних значений получит новый подписчик;\n" +
                "• `extraBufferCapacity` и `onBufferOverflow` — запас и что делать при переполнении.",
            analogy = "Радиоэфир: что сказали до включения приёмника, уже не услышишь.",
            code = """
                val events = MutableSharedFlow<Int>()
                events.emit(1)
                events.collect { println(it) } // ?
            """.trimIndent(),
            experiments = listOf(
                lessonLink(36, "replay, буфер и переполнение SharedFlow"),
            ),
        ),
        TheoryCard(
            id = "how-first-and-take-stop-source",
            title = "first() и take()",
            subtitle = "как остановить источник",
            question = "Напечатается ли строка между двумя `emit`?",
            definition = "Нет: остановить источник можно только исключением. `first()` получил 1 и бросил " +
                "AbortFlowException — оно вылетает из `emit(1)`, а `first()` ловит его и возвращает 1.\n" +
                "Поэтому не глотай все исключения вокруг `emit`.",
            analogy = "Докладчику можно только выключить микрофон.",
            code = """
                flow {
                    emit(1)
                    println("дойдём сюда?")
                    emit(2)
                }.first()
            """.trimIndent(),
            experiments = listOf(
                lessonLink(28, "Терминальные операторы: что запускает поток и когда он останавливается"),
            ),
        ),
        TheoryCard(
            id = "operator-is-wrapper",
            title = "Что делает map внутри",
            subtitle = "оператор — обёртка",
            question = "Цепочку из `map` и `filter` создали, но не собрали. Что будет в логе?",
            definition = "Ничего. `map` и `filter` только заворачивают исходный Flow в новый.\n" +
                "Когда вызвали `collect`, внешний Flow собирает внутренний и для каждого значения вызывает " +
                "`emit(transform(it))`. Цепочка — матрёшка: без терминального оператора ничего не выполняется.",
            analogy = "Матрёшка: пока не открыл внешнюю, до внутренних не добраться.",
            code = """
                val f = flow {
                    println("старт"); emit(1)
                }.map { it * 2 }.filter { it > 0 }
                // collect не вызывали
            """.trimIndent(),
            experiments = listOf(
                lessonLink(28, "Цепочка операторов: какой шаг и когда выполняется"),
            ),
        ),
        TheoryCard(
            id = "callbackflow-inside",
            title = "Зачем awaitClose",
            subtitle = "callbackFlow изнутри",
            question = "Почему `callbackFlow` без `awaitClose` падает с ошибкой?",
            definition = "Внутри `callbackFlow` — канал: `trySend` кладёт в него, сбор читает. Блок — " +
                "корутина-источник: зарегистрировала слушателя и закончилась бы сразу, закрыв канал.\n" +
                "`awaitClose` держит её, пока идёт сбор, потом отписывается. Без него блок кончается " +
                "при открытом канале — падает с IllegalStateException.",
            analogy = "Повесить трубку сразу после \"алло\": разговора не будет.",
            code = """
                callbackFlow {
                    client.register { trySend(it) }
                    // awaitClose забыли
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(37, "callbackFlow и awaitClose"),
            ),
        ),
    ),
)
