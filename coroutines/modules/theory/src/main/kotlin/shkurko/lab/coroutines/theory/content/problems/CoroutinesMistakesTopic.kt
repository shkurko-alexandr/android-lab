package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lesson

/*
 * Топ ошибок с корутинами: отмена → ошибки → структура → потоки и блокировки → общее состояние. Каждая карточка — «плохо → так лучше».
 */
val coroutinesMistakesTopic = TheoryTopic(
    id = "mistakes-coroutines",
    title = "Ошибки: корутины",
    subtitle = "отмена, исключения, структура, блокировки",
    about = "Частые ошибки с корутинами: сломанная отмена, потерянные исключения, блокировки.",
    cards = listOf(
        TheoryCard(
            id = "swallowed-cancellation",
            title = "Проглоченная отмена",
            subtitle = "catch (e: Exception) и runCatching",
            definition = "Они ловят и CancellationException. Корутина \"забывает\", что её отменили, " +
                "и работает дальше.",
            analogy = "Не услышать свисток судьи и продолжать играть.",
            bad = """
                try { api.load() }
                catch (e: Exception) { show(e) }
            """.trimIndent(),
            good = """
                try { api.load() }
                catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) { show(e) }
            """.trimIndent(),
            lessons = listOf(
                lesson(6, "catch проглатывает отмену, и корутина не останавливается"),
            ),
        ),
        TheoryCard(
            id = "try-catch-around-launch",
            title = "try/catch вокруг launch",
            subtitle = "ошибку не поймает",
            definition = "`launch` возвращается сразу, а ошибка случится позже — внутри корутины. " +
                "Внешний `try` её не увидит: она уйдёт к родителю.",
            analogy = "Подстраховать гимнаста, пока он ещё за кулисами.",
            bad = """
                try {
                    scope.launch { load() }
                } catch (e: IOException) { }
            """.trimIndent(),
            good = """
                scope.launch {
                    try { load() }
                    catch (e: IOException) { … }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(7, "launch и async: где на самом деле ловить ошибки"),
            ),
        ),
        TheoryCard(
            id = "try-around-await",
            title = "try вокруг await",
            subtitle = "родитель уже отменён",
            definition = "Упавший `async` сразу отменяет родителя — ещё до `await`. `try` вокруг `await` " +
                "поймает исключение, но scope уже рушится. Ловить нужно на границе scope.",
            analogy = "Ловить упавшую вазу, когда полка уже рухнула.",
            bad = """
                val d = async { fail() }
                try { d.await() } catch (e: E) { }
            """.trimIndent(),
            good = """
                try {
                    coroutineScope { async { fail() } }
                } catch (e: IOException) { … }
            """.trimIndent(),
            lessons = listOf(
                lesson(7, "async: ошибка отменяет родителя раньше await"),
            ),
        ),
        TheoryCard(
            id = "job-in-launch",
            title = "Job() в launch",
            subtitle = "связь с родителем разорвана",
            definition = "launch(`Job()`) или launch(`SupervisorJob()`) делают новый Job родителем корутины. " +
                "Отмена scope её не остановит, а supervisor не действует на её детей.",
            analogy = "Ребёнка записали в другую семью: родители уехали, а он остался.",
            bad = """
                scope.launch(SupervisorJob()) {
                    launch { a() } // не supervised
                }
            """.trimIndent(),
            good = """
                scope.launch {
                    supervisorScope { launch { a() } }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(7, "Ловушка launch(SupervisorJob())"),
            ),
        ),
        TheoryCard(
            id = "blocking-call-in-coroutine",
            title = "Блокирующий вызов в корутине",
            subtitle = "Thread.sleep, execute(), File",
            definition = "Блокирующий вызов держит поток: на Main — фриз, на Default — отнимает поток " +
                "у вычислений. Нужны `delay`, `suspend`-API или `withContext(IO)`.",
            analogy = "Занять кассу и звонить другу: очередь стоит.",
            bad = """
                launch(Main) {
                    Thread.sleep(1_000)
                    call.execute()
                }
            """.trimIndent(),
            good = """
                launch(Main) {
                    delay(1_000)
                    withContext(io) { call.execute() }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Блокирующий код на Default и на IO"),
            ),
        ),
        TheoryCard(
            id = "loop-without-cancel-check",
            title = "Цикл без проверки отмены",
            subtitle = "отмена \"не работает\"",
            definition = "Цикл без `suspend`-вызовов отмену не замечает: `cancel()` вызван, " +
                "а работа идёт до конца и тратит батарею.",
            analogy = "Выключили свет, а ты дочитываешь книгу с фонариком.",
            bad = """
                launch(Dispatchers.Default) {
                    for (x in big) process(x)
                }
            """.trimIndent(),
            good = """
                launch(Dispatchers.Default) {
                    for (x in big) {
                        ensureActive(); process(x)
                    }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(6, "CPU-цикл без проверок не останавливается; с ensureActive — сразу"),
            ),
        ),
        TheoryCard(
            id = "suspend-call-in-finally",
            title = "suspend-вызов в finally",
            subtitle = "очистка не выполнится",
            definition = "В `finally` отменённой корутины первый же `suspend`-вызов бросит CancellationException " +
                "— очистка оборвётся на полпути.\n" +
                "Короткую очистку (записать в базу, отправить \"отбой\") оборачивай в `withContext(NonCancellable)`.",
            analogy = "Начать уборку после закрытия — охрана уже выключила свет.",
            bad = """
                finally { db.markAborted() }
            """.trimIndent(),
            good = """
                finally {
                    withContext(NonCancellable) {
                        db.markAborted()
                    }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(6, "Очистка в finally с NonCancellable и без"),
            ),
        ),
        TheoryCard(
            id = "coroutinescope-without-cancel",
            title = "CoroutineScope без отмены",
            subtitle = "утечка корутин",
            definition = "`CoroutineScope(…)` в поле класса никто не отменит: корутины переживут " +
                "и экран, и сам объект. Отменяй scope в конце жизни объекта.",
            analogy = "Нанять работника и забыть уволить: зарплата идёт.",
            bad = """
                class Player {
                    val scope = CoroutineScope(io)
                }
            """.trimIndent(),
            good = """
                class Player {
                    val scope = CoroutineScope(io)
                    fun release() = scope.cancel()
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "Утечки: корутина переживает свой экран"),
            ),
        ),
    ),
)
