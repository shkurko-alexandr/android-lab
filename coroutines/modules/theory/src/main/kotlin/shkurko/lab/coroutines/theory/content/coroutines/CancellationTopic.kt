package shkurko.lab.coroutines.theory.content.coroutines

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Дерево корутин → отмена и её границы → ошибки и как их изолировать.
 */
val cancellationTopic = TheoryTopic(
    id = "cancellation",
    title = "Отмена и ошибки",
    subtitle = "structured concurrency, отмена, исключения, supervisor",
    about = "Как корутины отменяются и как в них идут ошибки — то, на чём чаще всего ошибаются.",
    cards = listOf(
        TheoryCard(
            id = "structured-concurrency",
            title = "Structured Concurrency",
            subtitle = "структурная конкурентность",
            definition = "Корутины живут в дереве:\n" +
                "• ребёнок не переживёт родителя;\n" +
                "• родитель ждёт детей;\n" +
                "• отмена идёт вниз, ошибка — вверх.\n" +
                "Поэтому корутины не теряются и не утекают.",
            analogy = "Экскурсия: автобус не уедет, пока все из группы не вернутся.",
            code = """
                coroutineScope {
                    launch { loadA() }
                    launch { loadB() }
                } // сюда дойдём, когда A и B закончатся
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "Вся тема: вложенность дорожек на таймлайне повторяет дерево Job"),
            ),
        ),
        TheoryCard(
            id = "cancellation",
            title = "Cancellation",
            subtitle = "отмена",
            definition = "Просьба остановиться, а не приказ: корутину нельзя \"убить\". Она заметит отмену\n" +
                "• в точке приостановки: `delay`, `await`;\n" +
                "• при проверке: `isActive`, `ensureActive()`, `yield()` — без неё цикл вычислений не остановится.",
            analogy = "Попросить человека остановиться: он остановится, когда услышит.",
            code = """
                while (isActive) {   // проверяем отмену
                    processNextChunk()
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "\"Отмена идёт вниз\": все дети получили ✕"),
                experimentTopic(6, "CPU-цикл без проверок не останавливается; с ensureActive — сразу"),
            ),
        ),
        TheoryCard(
            id = "runinterruptible",
            title = "runInterruptible",
            subtitle = "отмена старого блокирующего кода",
            definition = "Старый SDK качает файл блокирующим вызовом. Пользователь ушёл с экрана, корутину " +
                "отменили, а загрузка идёт: блокирующий код отмену не видит.\n" +
                "`runInterruptible` при отмене прерывает поток (interrupt) — и вызов останавливается, если умеет " +
                "реагировать на прерывание: `Thread.sleep`, `BlockingQueue.take`, NIO-каналы.",
            analogy = "Не ждать, пока собеседник договорит, а тронуть его за плечо.",
            code = """
                val bytes =
                    runInterruptible(Dispatchers.IO) {
                        legacyClient.download(url)
                    }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(6, "Блокирующий вызов: отмена с runInterruptible и без"),
            ),
        ),
        TheoryCard(
            id = "cancellationexception",
            title = "CancellationException",
            subtitle = "исключение отмены",
            definition = "Исключение, которым корутина выходит при отмене. Это нормальное завершение, а не ошибка.\n" +
                "Его не логируют как сбой и не \"проглатывают\" в `catch` — иначе отмена сломается.",
            analogy = "Свисток \"конец игры\": это не травма, лечить её не нужно.",
            code = """
                try { load() }
                catch (e: CancellationException) {
                    throw e // отмену пропускаем дальше
                }
                catch (e: Exception) { showError(e) }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "У отменённых дорожек в подписи видна причина — JobCancellationException"),
                experimentTopic(6, "Сценарий, где catch проглатывает отмену, и корутина не останавливается"),
            ),
        ),
        TheoryCard(
            id = "withtimeout-withtimeoutornull",
            title = "withTimeout / withTimeoutOrNull",
            subtitle = "ограничение по времени",
            definition = "• `withTimeout(5_000) { … }` — не успели: отмена блока и TimeoutCancellationException.\n" +
                "• `withTimeoutOrNull` — вместо исключения вернёт `null`. Удобнее, если таймаут — обычный исход.\n" +
                "Блок отменяется кооперативно — как любая отмена.",
            analogy = "Ждать автобус до 9:00, а потом идти пешком.",
            code = """
                val user = withTimeoutOrNull(3_000) {
                    api.loadUser()
                } ?: cachedUser
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(6, "withTimeout и withTimeoutOrNull на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "exception-propagation",
            title = "Exception Propagation",
            subtitle = "распространение ошибок",
            definition = "Необработанная ошибка в `launch` поднимается к родителю: он отменяет остальных детей " +
                "и падает сам.\n" +
                "• Ловить ошибку нужно `try`/`catch` внутри корутины — вокруг `launch` он не поможет.\n" +
                "• В `async` ошибка ждёт вызова `await()`.",
            analogy = "Пожар в одной квартире: эвакуируют весь подъезд.",
            code = """
                scope.launch {
                    try { api.load() } // ✓ ловим тут
                    catch (e: IOException) { show(e) }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "\"Ошибка идёт вверх\": кто получил ✕ (отменён), а кто 💥 (упал)"),
                experimentTopic(7, "launch и async: где на самом деле ловить ошибки"),
            ),
        ),
        TheoryCard(
            id = "supervisorjob-supervisorscope",
            title = "SupervisorJob / supervisorScope",
            subtitle = "независимые дети",
            definition = "Родитель, у которого падение одного ребёнка не отменяет остальных.\n" +
                "Нужен, когда задачи независимы: виджеты на экране, загрузки файлов. `viewModelScope` устроен " +
                "именно так.",
            analogy = "Квартиры с противопожарными стенами: горит одна, остальные живут дальше.",
            code = """
                supervisorScope {
                    launch { loadWeather() } // упал —
                    launch { loadNews() } // живёт
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "\"SupervisorJob\" — сравни с \"Ошибка идёт вверх\""),
                experimentTopic(7, "Ловушка launch(SupervisorJob()): почему так не работает"),
            ),
        ),
        TheoryCard(
            id = "coroutineexceptionhandler",
            title = "CoroutineExceptionHandler",
            subtitle = "обработчик непойманных ошибок",
            definition = "Последний рубеж для непойманных ошибок корневых `launch`: корутину не спасает, только " +
                "сообщает.\n" +
                "Не для `async`: там ошибка ждёт в Deferred до `await()`. У дочерней корутины её забирает родитель.",
            analogy = "Бортовой самописец: катастрофу не предотвратит, но запишет, что случилось.",
            code = """
                val handler =
                    CoroutineExceptionHandler { _, e ->
                        log(e.message)
                    }
                scope.launch(handler) { risky() }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "красная строка \"💥\" в логе — это он"),
                experimentTopic(7, "где обработчик срабатывает, а где молчит"),
            ),
        ),
    ),
)
