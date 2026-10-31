package shkurko.lab.coroutines.theory.content.tricky

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Необязательно: тонкие детали, о которых спрашивают на собеседованиях.
 * Каждая карточка — вопрос; ответ свёрнут, чтобы сначала подумать самому.
 */
val trickyCoroutinesTopic = TheoryTopic(
    id = "tricky-coroutines",
    title = "Корутины",
    subtitle = "приостановка, диспетчеры, пулы, Job",
    about = "Тонкости корутин, которые спрашивают на собеседованиях.",
    cards = listOf(
        TheoryCard(
            id = "coroutine-suspended",
            title = "Возврат suspend-функции",
            subtitle = "после компиляции",
            question = "Что на самом деле возвращает `suspend`-функция после компиляции?",
            definition = "`Any?`: либо готовый результат, либо маркер COROUTINE_SUSPENDED — \"я уснула\".\n" +
                "Получив маркер, вызывающая функция тоже возвращает его — и так до самого низа стека. " +
                "Поток свободен, а продолжит тот, кто позже вызовет `resume()`.",
            analogy = "Табличка \"перерыв\" на окошке: очередь расходится, а окошко откроется, когда позовут.",
            code = """
                suspend fun load(): User
                // после компиляции:
                fun load(c: Continuation<User>): Any?
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "Playground L01: машина состояний, написанная вручную"),
            ),
        ),
        TheoryCard(
            id = "continuationinterceptor",
            title = "Диспетчер и resume",
            subtitle = "ContinuationInterceptor",
            question = "Корутину разбудили вызовом `resume()`. Почему её код не выполняется прямо внутри этого вызова?",
            definition = "Диспетчер лежит в контексте под ключом `ContinuationInterceptor` и оборачивает " +
                "`Continuation` корутины. `resume()` попадает к нему, и он ставит продолжение в очередь своего " +
                "потока через `dispatch()`.\n" +
                "Исключение — когда `isDispatchNeeded()` = `false` (Unconfined, `Main.immediate` уже на main): " +
                "тогда продолжение идёт сразу.",
            analogy = "Секретарь: звонок не идёт прямо к директору, а записывается в очередь.",
            experiments = listOf(
                experimentTopic(4, "Main и Main.immediate: когда продолжение выполняется сразу"),
            ),
        ),
        TheoryCard(
            id = "default-and-io-pool",
            title = "Default и IO",
            subtitle = "один пул на двоих",
            question = "Корутина на Default переходит в `withContext(IO)`. Сменится ли поток?",
            definition = "Обычно нет: Default и IO делят один пул потоков. У Default лимит — по числу ядер, " +
                "у IO — до 64 задач разом.\n" +
                "Переход Default → IO меняет лимит, а не поток.",
            analogy = "Одна бригада и два лимита: сколько людей на тяжёлой работе и сколько — в ожидании.",
            code = """
                launch(Dispatchers.Default) {
                    log(Thread.currentThread().name)
                    withContext(Dispatchers.IO) {
                        log(Thread.currentThread().name)
                    }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "Default и IO: подписи потоков на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "job-lifecycle",
            title = "Состояния Job",
            subtitle = "Active, Completing, Cancelling",
            question = "Тело `launch` уже закончилось, а `job.isActive` всё ещё `true`. Почему?",
            definition = "Job ждёт своих детей — это состояние Completing.\n" +
                "Путь: New → Active → Completing → Completed; при отмене или ошибке — Cancelling → Cancelled.\n" +
                "• `isActive` = `true` в Active и Completing.",
            analogy = "Родитель доел ужин, но из-за стола не встаёт, пока не доедят дети.",
            code = """
                val job = launch {
                    launch { delay(1000) }
                } // тело кончилось сразу
                println(job.isActive) // ?
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "\"Состояния Job\": как меняются isActive, isCompleted, isCancelled"),
            ),
        ),
        TheoryCard(
            id = "dispatchers-unconfined",
            title = "Dispatchers.Unconfined",
            subtitle = "без своего потока",
            question = "На каком потоке выполнится строка после `delay`?",
            definition = "На том, который разбудил корутину: для `delay` это служебный поток `DefaultExecutor`. " +
                "Unconfined продолжает там, где вызвали `resume`, — поток непредсказуем.\n" +
                "Встречается в тестах (`UnconfinedTestDispatcher`). Нужно \"сразу, если уже на потоке\" — " +
                "`Main.immediate`.",
            analogy = "Такси без диспетчера: едешь, куда повёз первый попавшийся водитель.",
            code = """
                launch(Dispatchers.Unconfined) {
                    log("до")    // поток вызова
                    delay(100)
                    log("после") // ?
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "Unconfined: поток меняется после delay"),
            ),
        ),
        TheoryCard(
            id = "dispatchers-main-immediate",
            title = "Main.immediate",
            subtitle = "порядок на главном потоке",
            question = "Код уже на главном потоке. В каком порядке буквы появятся в логе?",
            definition = "B, C, A.\n" +
                "`Main` ставит корутину в очередь главного потока — она выполнится после текущего кода. " +
                "`Main.immediate` видит, что мы уже на main, и выполняет сразу.\n" +
                "На нём работают `viewModelScope` и `lifecycleScope`: UI обновляется в том же кадре.",
            analogy = "Ты уже стоишь у кассы — платишь сразу, а не идёшь в конец очереди.",
            code = """
                // Main = Dispatchers.Main
                launch(Main) { log("A") }
                launch(Main.immediate) { log("B") }
                log("C")
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "\"Main.immediate\": порядок букв A…F в логе"),
            ),
        ),
        TheoryCard(
            id = "visibility",
            title = "Visibility",
            subtitle = "видимость изменений",
            question = "Флаг `running` сбросили из другого потока. Почему цикл может не остановиться никогда?",
            definition = "Поток может не увидеть чужую запись: значение кешируется в ядре процессора, а " +
                "компилятор вправе прочитать его один раз до цикла.\n" +
                "Исправление — `@Volatile var running = true` (или Atomic*). В корутинах свой флаг не нужен: " +
                "останавливай отменой и проверяй `isActive`.",
            analogy = "Коллега правит свою копию документа, а ты всё ещё смотришь в старую.",
            code = """
                var running = true
                // поток A:
                while (running) { work() }
                // поток B:
                running = false
            """.trimIndent(),
        ),
        TheoryCard(
            id = "threadlocal-and-ascontextelement",
            title = "ThreadLocal",
            subtitle = "значение потока в корутине",
            question = "Что напечатает `user.get()` после `delay`?",
            definition = "Что угодно: `null` или чужое значение. После `delay` поток мог смениться, " +
                "а ThreadLocal привязан к потоку. Так теряются MDC в логах и trace-id.\n" +
                "Решение — `user.asContextElement(\"ann\")` в контексте корутины.",
            analogy = "Бейдж, который переносят с куртки на куртку при каждой смене.",
            code = """
                val user = ThreadLocal<String>()
                launch(Dispatchers.Default) {
                    user.set("ann")
                    delay(10)
                    println(user.get()) // ?
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(3, "ThreadLocal теряется после смены потока"),
            ),
        ),
    ),
)
