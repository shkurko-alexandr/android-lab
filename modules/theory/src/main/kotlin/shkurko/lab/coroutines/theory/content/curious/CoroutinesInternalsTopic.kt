package shkurko.lab.coroutines.theory.content.curious

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Необязательные детали реализации: для тех, кому интересно, как это сделано.
 * Порядок: приостановка → диспетчеризация → пулы → состояния Job → редкие режимы запуска и контекста.
 */
val coroutinesInternalsTopic = TheoryTopic(
    id = "curious-coroutines",
    title = "Корутины",
    subtitle = "COROUTINE_SUSPENDED, перехватчик, пулы, состояния Job",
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
            id = "pul-default-i-io",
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
            title = "Job lifecycle",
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
            id = "coroutinestart",
            title = "CoroutineStart",
            subtitle = "LAZY, UNDISPATCHED, ATOMIC",
            definition = "Параметр start у `launch` и `async`:\n" +
                "• DEFAULT — поставить в очередь диспетчера;\n" +
                "• LAZY — не запускать до `start()`, `join()` или `await()`;\n" +
                "• UNDISPATCHED — сразу в текущем потоке до первой приостановки;\n" +
                "• ATOMIC — нельзя отменить до старта (редко).",
            analogy = "Заказ: \"готовьте сейчас\", \"по звонку\" или \"прямо при мне\".",
            code = """
                val d = async(start = LAZY) { load() }
                if (needed) d.await() // только тут
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "\"async(start = LAZY)\""),
            ),
        ),
        TheoryCard(
            id = "threadlocal-i-ascontextelement",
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
