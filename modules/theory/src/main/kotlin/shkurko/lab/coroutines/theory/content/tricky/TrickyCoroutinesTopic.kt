package shkurko.lab.coroutines.theory.content.tricky

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Необязательно: тонкие детали, о которых спрашивают на собеседованиях.
 */
val trickyCoroutinesTopic = TheoryTopic(
    id = "tricky-coroutines",
    title = "Корутины",
    subtitle = "приостановка, диспетчеры, пулы, Job",
    cards = listOf(
        TheoryCard(
            id = "coroutine-suspended",
            title = "COROUTINE_SUSPENDED",
            subtitle = "как функция говорит \"я уснула\"",
            definition = "Скомпилированная `suspend`-функция возвращает Any?: либо результат, " +
                "либо маркер COROUTINE_SUSPENDED.\n" +
                "Получив маркер, вызывающий тоже возвращает его — и так до низа стека: поток свободен. " +
                "Продолжит тот, кто вызовет `resume`.",
            analogy = "Табличка \"скоро вернусь\": каждый, кто её видит, тоже уходит по своим делам.",
            code = """
                val r = fetch(cont) // после компиляции
                if (r === COROUTINE_SUSPENDED)
                    return COROUTINE_SUSPENDED
                // иначе r — готовый результат
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "Playground L01: машина состояний, написанная вручную"),
            ),
        ),
        TheoryCard(
            id = "continuationinterceptor",
            title = "ContinuationInterceptor",
            subtitle = "как диспетчер перехватывает resume",
            definition = "Диспетчер — элемент контекста с ключом ContinuationInterceptor. " +
                "Он оборачивает Continuation корутины: `resume()` не выполняет код, а ставит задачу " +
                "в очередь через `dispatch()`.\n" +
                "Если `isDispatchNeeded()` = `false` (Unconfined, `Main.immediate` на main), продолжение идёт сразу.",
            analogy = "Секретарь: звонок не идёт прямо к директору, а записывается в очередь.",
            code = """
                // упрощённо
                fun resumeWith(r: Result<T>) =
                    if (d.isDispatchNeeded(ctx))
                        d.dispatch(ctx, task)
                    else cont.resumeWith(r)
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Main и Main.immediate: когда продолжение выполняется сразу"),
            ),
        ),
        TheoryCard(
            id = "default-and-io-pool",
            title = "Пул Default и IO",
            subtitle = "один пул, work stealing, лимит 64",
            definition = "Default и IO делят один пул потоков:\n" +
                "• Default — по числу ядер (минимум 2);\n" +
                "• IO — тот же пул, но до 64 задач одновременно;\n" +
                "• свободный поток \"ворует\" задачи из чужих очередей.",
            analogy = "Одна бригада: часть людей на тяжёлой работе, часть ждёт поставки.",
            code = """
                withContext(Default) {
                    log(threadName) // worker-2
                    withContext(IO) {
                        log(threadName) // worker-2
                    }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Default и IO: подписи потоков на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "job-lifecycle",
            title = "Job Lifecycle",
            subtitle = "шесть состояний Job",
            definition = "New → Active → Completing → Completed; при отмене или ошибке — " +
                "Cancelling → Cancelled.\n" +
                "• New — только у start = LAZY;\n" +
                "• Completing — тело закончилось, ждём детей;\n" +
                "• `isActive` = `true` в Active и Completing.",
            analogy = "Заказ: оформлен, в работе, ждём доставку, выполнен — или отменяется, отменён.",
            code = """
                val job = launch(start = LAZY) { … }
                job.isActive // false — New
                job.start()  // Active
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "\"Состояния Job\": как меняются isActive, isCompleted, isCancelled"),
            ),
        ),
        TheoryCard(
            id = "dispatchers-unconfined",
            title = "Dispatchers.Unconfined",
            subtitle = "без своего потока",
            definition = "Начинает корутину в текущем потоке, а после приостановки продолжает в потоке " +
                "того, кто вызвал `resume`.\n" +
                "Поток непредсказуем, поэтому в прикладном коде его не используют. " +
                "Встречается в тестах (UnconfinedTestDispatcher).",
            analogy = "Пассажир без маршрута: садится в любую машину, которая остановилась.",
            code = """
                launch(Dispatchers.Unconfined) {
                    log(threadName) // main
                    delay(10)
                    log(threadName) // DefaultExecutor
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Unconfined: поток меняется после delay"),
            ),
        ),
        TheoryCard(
            id = "dispatchers-main-immediate",
            title = "Dispatchers.Main.immediate",
            subtitle = "немедленный Main",
            definition = "Вариант Main, который не ставит код в очередь, если мы уже на главном потоке, " +
                "а выполняет его сразу.\n" +
                "Его используют `viewModelScope` и `lifecycleScope`: меньше задержек, и UI обновляется в том же кадре.",
            analogy = "Ты уже стоишь у кассы — платишь сразу, а не идёшь в конец очереди.",
            code = """
                // уже на main; Main = Dispatchers.Main
                launch(Main) { log("A") }
                launch(Main.immediate) { log("B") }
                log("C")  // порядок: B, C, A
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "\"Main vs Main.immediate\": порядок букв A…F в логе"),
            ),
        ),
        TheoryCard(
            id = "visibility",
            title = "Visibility",
            subtitle = "видимость изменений",
            definition = "Поток может не увидеть запись другого потока: значения кешируются в ядрах процессора.\n" +
                "@Volatile, `synchronized`, Atomic* и Mutex гарантируют, что изменения станут видны.",
            analogy = "Коллега правит свою копию документа, а ты всё ещё смотришь в старую.",
            code = """
                @Volatile var running = true
                // без @Volatile цикл в другом потоке
                // может не заметить running = false
                while (running) { work() }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "threadlocal-and-ascontextelement",
            title = "ThreadLocal и asContextElement",
            subtitle = "перенести ThreadLocal через приостановку",
            definition = "ThreadLocal привязан к потоку, а корутина меняет потоки: значение теряется " +
                "или попадает в чужую корутину.\n" +
                "`asContextElement` кладёт значение в контекст: оно ставится при каждом возобновлении " +
                "и снимается при приостановке.",
            analogy = "Бейдж, который переносят с куртки на куртку при каждой смене.",
            code = """
                val user = ThreadLocal<String>()
                launch(user.asContextElement("ann")) {
                    delay(10)
                    user.get() // "ann" в любом потоке
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(3, "ThreadLocal теряется после смены потока"),
            ),
        ),
    ),
)
