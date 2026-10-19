package shkurko.lab.coroutines.theory.content.curious

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Необязательные подробности про каналы и Flow — для тех, кому интересно глубже.
 * Порядок: каналы (типы, produce, select) → буфер SharedFlow → как Flow прерывается → callbackFlow.
 */
val flowChannelsInsideTopic = TheoryTopic(
    id = "curious-flow",
    title = "Flow и каналы",
    subtitle = "типы каналов, produce, select, буфер SharedFlow, прерывание Flow",
    cards = listOf(
        TheoryCard(
            id = "channel-types",
            title = "Channel types",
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
            id = "produce",
            title = "produce",
            subtitle = "корутина-источник с каналом",
            definition = "`produce { }` запускает корутину и отдаёт ReceiveChannel: внутри `send`, снаружи — " +
                "for (x in channel). Канал закроется, когда корутина закончит.\n" +
                "Сегодня чаще берут Flow; `produce` полезен для fan-out — несколько потребителей делят элементы.",
            analogy = "Раздача на кухне: повар ставит тарелки, официанты разбирают.",
            code = """
                val jobs = produce {
                    urls.forEach { send(it) }
                }
                repeat(3) {
                    launch { for (u in jobs) load(u) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(10, "produce и fan-out: три потребителя делят работу"),
            ),
        ),
        TheoryCard(
            id = "select",
            title = "select",
            subtitle = "выбор первого события",
            definition = "Ждёт сразу несколько событий и берёт то, что случится первым: ответ одного из серверов " +
                "или сообщение из одного из каналов.",
            analogy = "Вызвал такси в двух приложениях — садишься в ту машину, что приехала первой.",
            code = """
                val fastest = select {
                    mirrorA.onAwait { it }
                    mirrorB.onAwait { it }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(8, "\"Первый ответ\" из нескольких зеркал, остальные запросы отменяются"),
                lesson(10, "select по нескольким каналам"),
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
