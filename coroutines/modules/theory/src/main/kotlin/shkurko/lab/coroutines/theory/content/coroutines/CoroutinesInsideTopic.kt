package shkurko.lab.coroutines.theory.content.coroutines

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Как корутина засыпает и просыпается → почему это дёшево → как отмена и ошибки идут по дереву.
 */
val coroutinesInsideTopic = TheoryTopic(
    id = "coroutines-inside",
    title = "Под капотом",
    subtitle = "приостановка, цена, возврат в поток, отмена и ошибки",
    about = "Как устроена приостановка и что она стоит: нужно, чтобы понимать поведение корутин, а не угадывать.",
    cards = listOf(
        TheoryCard(
            id = "suspension-point",
            title = "Suspension Point",
            subtitle = "точка приостановки",
            definition =
                "Вызов `suspend`-функции, на котором корутина может \"уснуть\": `delay`, `await`, `withContext`…\n" +
                    "В Android Studio такие строки отмечены значком слева. Только здесь корутина отпускает поток " +
                    "и замечает отмену.",
            analogy = "Остановки автобуса: выйти можно только на них, а не на ходу.",
            code = """
                launch {
                    val user = api.user()   // ⤵ уснёт
                    val text = format(user) // обычный
                    delay(100)              // ⤵ уснёт
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "Пунктир на таймлайне — корутина стоит в точке приостановки"),
                experimentTopic(6, "Почему отмена срабатывает только в точках приостановки"),
            ),
        ),
        TheoryCard(
            id = "continuation-state-machine",
            title = "Continuation / State Machine",
            subtitle = "продолжение и конечный автомат",
            definition = "Компилятор режет `suspend`-функцию на шаги по точкам приостановки — " +
                "получается конечный автомат.\n" +
                "Continuation — \"что делать дальше\": номер шага и переменные. Уснув, корутина отдаёт " +
                "его тому, кто разбудит её через `resume()`.",
            analogy = "Закладка плюс записка \"на чём остановился и что было в руках\".",
            code = """
                // suspend fun f(): Int  превращается в
                fun f(cont: Continuation<Int>): Any?
                // результат или COROUTINE_SUSPENDED
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(
                    1,
                    "Playground L01: машина состояний, написанная вручную, — то, что генерирует компилятор",
                ),
            ),
        ),
        TheoryCard(
            id = "why-coroutine-is-cheap",
            title = "Почему корутина дешёвая",
            subtitle = "объект в куче вместо стека потока",
            definition = "Поток — объект ОС: свой стек (около 1 МБ), создание и переключение через ядро.\n" +
                "Корутина — обычный объект: шаг автомата и локальные переменные, сотни байт. " +
                "Пока спит, она вообще не занимает поток.\n" +
                "100 000 корутин с `delay` — нормально, 100 000 потоков — OutOfMemoryError.",
            analogy = "Поток — отдельный кабинет на сотрудника, корутина — место в опенспейсе на время работы.",
            code = """
                repeat(100_000) {
                    launch { delay(1_000) } // ок
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(
                    1,
                    "\"Потоки и корутины\": шаги \"1000 потоков\" и \"1000 корутин\" — число потоков и память",
                ),
            ),
        ),
        TheoryCard(
            id = "how-coroutine-returns-to-thread",
            title = "Как корутина возвращается в поток",
            subtitle = "dispatch: очередь диспетчера",
            definition = "`resume()` не выполняет продолжение сразу: диспетчер ставит его в очередь — главного " +
                "потока (Looper) или пула.\n" +
                "На Default и IO его возьмёт любой свободный поток: после `delay` код может продолжиться уже на " +
                "другом потоке.",
            analogy = "Электронная очередь: вызовут к свободному окну, не обязательно к прежнему.",
            code = """
                withContext(Dispatchers.Default) {
                    log(threadName) // worker-1
                    delay(10)
                    log(threadName) // worker-3?
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "Подписи потоков на таймлайне меняются после приостановки"),
            ),
        ),
        TheoryCard(
            id = "cooperative-scheduling",
            title = "Cooperative Scheduling",
            subtitle = "кооперативная многозадачность",
            definition = "Потоки вытесняет ОС по таймеру. Корутины — нет: корутина держит поток, " +
                "пока сама не приостановится.\n" +
                "Долгий цикл без `suspend`-вызовов занимает поток целиком, остальные корутины ждут — Starvation.\n" +
                "Лекарство — `yield()` внутри цикла или отдельный диспетчер.",
            analogy = "Микрофон на собрании: пока выступающий сам не передаст, другие молчат.",
            code = """
                launch(Dispatchers.Default) {
                    items.forEach {
                        process(it)
                        yield() // дать шанс другим
                    }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(6, "yield в долгом цикле: соседние корутины снова получают поток"),
            ),
        ),
        TheoryCard(
            id = "how-cancellation-spreads",
            title = "Как отмена проходит по дереву",
            subtitle = "сверху вниз, до точки приостановки",
            definition = "1. `cancel()` помечает Job \"отменяется\" и отменяет всех детей.\n" +
                "2. В ближайшей точке приостановки `suspend`-функция бросает CancellationException.\n" +
                "3. Оно проходит через `finally`; родитель завершится после всех детей.",
            analogy = "Магазин закрывается: каждый отдел сворачивается сам, двери закрывают за последним.",
            code = """
                launch {
                    try { delay(10_000) } // бросит CE
                    finally { log("уборка") }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "\"Отмена идёт вниз\": все дети получили ✕"),
            ),
        ),
        TheoryCard(
            id = "how-error-propagates",
            title = "Как ошибка идёт вверх",
            subtitle = "ребёнок → родитель → братья",
            definition = "1. Ребёнок упал и сообщает родителю.\n" +
                "2. Родитель отменяет себя и остальных детей, ошибка идёт выше.\n" +
                "3. В корне — CoroutineExceptionHandler: не спасает, лишь сообщает.\n" +
                "SupervisorJob на шаге 2 отказывается: ошибка остаётся у ребёнка.",
            analogy = "Доклад по цепочке начальников. Супервайзер отвечает: \"разберись сам\".",
            code = """
                coroutineScope { // бросит boom
                    launch { error("boom") }
                    launch { delay(1_000) } // ✕
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "\"Ошибка идёт вверх\": кто получил ✕, а кто упал"),
                experimentTopic(7, "supervisorScope: ошибка остаётся у ребёнка"),
            ),
        ),
    ),
)
