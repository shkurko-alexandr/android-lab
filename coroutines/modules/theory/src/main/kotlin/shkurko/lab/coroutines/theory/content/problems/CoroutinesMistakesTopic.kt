package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lessonLink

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
            bad = """
                // ловит и CancellationException
                try { api.load() }
                catch (e: Exception) { show(e) }
            """.trimIndent(),
            good = """
                try { api.load() }
                catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) { show(e) }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(15, "catch проглатывает отмену, и корутина не останавливается"),
            ),
        ),
        TheoryCard(
            id = "try-catch-around-launch",
            title = "try/catch вокруг launch",
            subtitle = "ошибку не поймает",
            definition = "`launch` возвращается сразу, а ошибка случится позже — внутри корутины. " +
                "Внешний `try` её не увидит: она уйдёт к родителю.",
            bad = """
                // launch не бросает: catch не сработает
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
            experiments = listOf(
                lessonLink(18, "launch и async: где на самом деле ловить ошибки"),
            ),
        ),
        TheoryCard(
            id = "try-around-await",
            title = "try вокруг await",
            subtitle = "родитель уже отменён",
            definition = "Упавший `async` сразу отменяет родителя — ещё до `await`. `try` вокруг `await` " +
                "поймает исключение, но scope уже рушится. Ловить нужно на границе scope.",
            bad = """
                // ошибка уйдёт в scope раньше await
                val d = async { fail() }
                try { d.await() } catch (e: E) { }
            """.trimIndent(),
            good = """
                try {
                    coroutineScope { async { fail() } }
                } catch (e: IOException) { … }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(19, "async: ошибка отменяет родителя раньше await"),
            ),
        ),
        TheoryCard(
            id = "job-in-launch",
            title = "Job() в launch",
            subtitle = "связь с родителем разорвана",
            definition = "launch(`Job()`) или launch(`SupervisorJob()`) делают новый Job родителем корутины. " +
                "Отмена scope её не остановит, а supervisor не действует на её детей. С 1.11 IDE это подсвечивает.",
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
            experiments = listOf(
                lessonLink(20, "Ловушка launch(SupervisorJob())"),
            ),
        ),
        TheoryCard(
            id = "blocking-call-in-coroutine",
            title = "Блокирующий вызов в корутине",
            subtitle = "Thread.sleep, execute(), File",
            definition = "Блокирующий вызов держит поток: на Main — фриз, на Default — отнимает поток " +
                "у вычислений. Нужны `delay`, `suspend`-API или `withContext(IO)`.",
            bad = """
                launch(Main) {
                    Thread.sleep(1_000) // UI замёрз
                    call.execute()
                }
            """.trimIndent(),
            good = """
                launch(Main) {
                    delay(1_000)
                    withContext(io) { call.execute() }
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(12, "Блокирующий код на Default и на IO"),
            ),
        ),
        TheoryCard(
            id = "loop-without-cancel-check",
            title = "Цикл без проверки отмены",
            subtitle = "отмена \"не работает\"",
            definition = "Цикл без `suspend`-вызовов отмену не замечает: `cancel()` вызван, " +
                "а работа идёт до конца и тратит батарею.",
            bad = """
                // cancel() не остановит цикл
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
            experiments = listOf(
                lessonLink(14, "Цикл без проверок не останавливается; с ensureActive — на следующем шаге"),
            ),
        ),
        TheoryCard(
            id = "blocking-call-ignores-cancel",
            title = "Блокирующий вызов и отмена",
            subtitle = "старый SDK, Thread.sleep",
            definition = "Блокирующий вызов флаг отмены не видит: корутина досидит в нём до конца. " +
                "`runInterruptible` при отмене прерывает поток — вызов бросит `InterruptedException`, и " +
                "корутина остановится. Помогает, если код слышит прерывание потока.",
            bad = """
                // cancel() ждёт конца вызова
                withContext(Dispatchers.IO) {
                    legacy.download(file)
                }
            """.trimIndent(),
            good = """
                runInterruptible(Dispatchers.IO) {
                    legacy.download(file)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "suspend-call-in-finally",
            title = "suspend-вызов в finally",
            subtitle = "очистка не выполнится",
            definition = "В `finally` отменённой корутины первый же `suspend`-вызов бросит CancellationException " +
                "— очистка оборвётся на полпути.\n" +
                "Короткую очистку (записать в базу, отправить \"отбой\") оборачивай в `withContext(NonCancellable)`.",
            bad = """
                // после отмены не выполнится
                finally { db.markAborted() }
            """.trimIndent(),
            good = """
                finally {
                    withContext(NonCancellable) {
                        db.markAborted()
                    }
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(15, "Очистка в finally с NonCancellable и без"),
            ),
        ),
        TheoryCard(
            id = "coroutinescope-without-cancel",
            title = "CoroutineScope без отмены",
            subtitle = "утечка корутин",
            definition = "`CoroutineScope(…)` в поле класса никто не отменит: корутины переживут " +
                "и экран, и сам объект. Отменяй scope в конце жизни объекта.",
            bad = """
                class Player {
                    val scope = CoroutineScope(io)
                } // корутины живут вечно
            """.trimIndent(),
            good = """
                class Player {
                    val scope = CoroutineScope(io)
                    fun release() = scope.cancel()
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(17, "Утечки: корутина переживает свой экран"),
            ),
        ),
        TheoryCard(
            id = "fan-out-loses-order",
            title = "Загрузчики путают порядок",
            subtitle = "фото в альбоме вперемешку",
            definition = "Три загрузчика читают один канал, и лёгкое фото загрузится раньше тяжёлого. Порядок " +
                "альбома собьётся.\n" +
                "Фото отправляют в канал вместе с номером — его даёт `withIndex()`. По номеру результат " +
                "кладут на своё место.",
            bad = """
                for (photo in photos) {
                    // в порядке конца загрузки
                    results.send(api.upload(photo))
                }
            """.trimIndent(),
            good = """
                val urls = arrayOfNulls<Url>(album.size)
                // в каждом загрузчике
                for ((i, photo) in photos) {
                    urls[i] = api.upload(photo)
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(39, "Три загрузчика читают один канал"),
            ),
        ),
    ),
)
