package shkurko.lab.coroutines.theory.content.deep

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Механика корутин без деталей реализации: как функция приостанавливается и продолжается,
 * почему это дёшево, как корутина попадает обратно в поток и как по дереву идут отмена и ошибки.
 */
val coroutinesInsideTopic = TheoryTopic(
    id = "coroutines-inside",
    title = "Корутины",
    subtitle = "приостановка, цена, возврат в поток, отмена и ошибки",
    cards = listOf(
        TheoryCard(
            id = "suspension-point",
            title = "Suspension point",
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
            lessons = listOf(
                lesson(1, "Тонкие серые полосы на таймлайне — корутина стоит в точке приостановки"),
                lesson(6, "Почему отмена срабатывает только в точках приостановки"),
            ),
        ),
        TheoryCard(
            id = "continuation",
            title = "Continuation",
            subtitle = "продолжение",
            definition = "Объект \"что делать дальше\": номер шага и локальные переменные.\n" +
                "При приостановке корутина отдаёт свою Continuation тому, кто её разбудит вызовом `resume()`.",
            analogy = "Закладка плюс записка \"на чём остановился и что было в руках\".",
            code = """
                suspend fun awaitClick() =
                    suspendCancellableCoroutine { c ->
                        button.setOnClickListener {
                            c.resume(Unit)
                        }
                    }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "\"Continuation: ждём звонка\", затем \"Позвонить (resume)\": ты сам будишь корутину"),
            ),
        ),
        TheoryCard(
            id = "cps-state-machine",
            title = "CPS / State machine",
            subtitle = "передача продолжений / конечный автомат",
            definition = "Компилятор добавляет каждой `suspend`-функции скрытый параметр Continuation " +
                "(continuation-passing style) и режет тело на шаги по точкам приостановки.\n" +
                "JVM ничего не знает о корутинах — всё делает компилятор Kotlin.",
            analogy = "Рецепт с пронумерованными шагами: вернулся на кухню, глянул номер и продолжил.",
            code = """
                // suspend fun f(): Int  превращается в
                fun f(cont: Continuation<Int>): Any?
                // результат или COROUTINE_SUSPENDED
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "Playground L01: машина состояний, написанная вручную, — то, что генерирует компилятор"),
            ),
        ),
        TheoryCard(
            id = "pochemu-korutina-deshyovaya",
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
            lessons = listOf(
                lesson(1, "\"1000 потоков\" и \"1000 корутин\": сравни число потоков и память"),
            ),
        ),
        TheoryCard(
            id = "kak-korutina-vozvraschaetsya-v-potok",
            title = "Как корутина возвращается в поток",
            subtitle = "dispatch: очередь диспетчера",
            definition = "`resume()` не выполняет продолжение сразу: диспетчер ставит его задачей в очередь.\n" +
                "• Main — в очередь главного потока (Looper);\n" +
                "• Default и IO — к любому свободному потоку пула, поэтому поток может смениться.",
            analogy = "Электронная очередь: вызовут к свободному окну, не обязательно к прежнему.",
            code = """
                withContext(Dispatchers.Default) {
                    log(threadName) // worker-1
                    delay(10)
                    log(threadName) // worker-3?
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Подписи потоков на таймлайне меняются после приостановки"),
            ),
        ),
        TheoryCard(
            id = "cooperative-scheduling",
            title = "Cooperative scheduling",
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
            lessons = listOf(
                lesson(6, "yield в долгом цикле: соседние корутины снова получают поток"),
            ),
        ),
        TheoryCard(
            id = "kak-otmena-prohodit-po-derevu",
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
            lessons = listOf(
                lesson(5, "\"Отмена идёт вниз\": все дети получили ✕"),
            ),
        ),
        TheoryCard(
            id = "kak-oshibka-idyot-vverh",
            title = "Как ошибка идёт вверх",
            subtitle = "ребёнок → родитель → братья",
            definition = "1. Ребёнок упал и сообщает родителю.\n" +
                "2. Родитель отменяет себя и других детей, передаёт ошибку выше.\n" +
                "3. В корне её ловит CoroutineExceptionHandler, иначе — краш.\n" +
                "SupervisorJob на шаге 2 отказывается: ошибка остаётся у ребёнка.",
            analogy = "Доклад по цепочке начальников. Супервайзер отвечает: \"разберись сам\".",
            code = """
                coroutineScope { // бросит boom
                    launch { error("boom") }
                    launch { delay(1_000) } // ✕
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "\"Ошибка идёт вверх\": кто получил ✕, а кто упал"),
                lesson(7, "supervisorScope: ошибка остаётся у ребёнка"),
            ),
        ),
    ),
)
