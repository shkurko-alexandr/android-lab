package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок повторяет уроки: 1 suspend → 2 builders, Job, Deferred → 3 scope, context → 4 dispatchers →
 * 8 Semaphore → 9 Mutex → 10 Channel. Отмена и ошибки (5–7) — в CancellationTopic,
 * механика suspend (Continuation, CPS) — в deep/, select — в curious/.
 */
val coroutinesTopic = TheoryTopic(
    id = "coroutines",
    title = "Корутины",
    subtitle = "suspend, Job, scope, контекст, диспетчеры, синхронизация",
    cards = listOf(
        TheoryCard(
            title = "Coroutine",
            subtitle = "корутина, сопрограмма",
            definition = "Вычисление, которое можно приостановить и продолжить позже, не занимая поток во время " +
                "ожидания.\n" +
                "Это не поток: тысячи корутин работают на нескольких потоках, и каждая весит десятки байт, " +
                "а не мегабайт.",
            analogy = "Закладка в книге: отложил, почитал другую и вернулся на ту же страницу.",
            code = """
                repeat(100_000) {
                    launch { delay(1000) }
                } // ок: это не 100 000 потоков
            """.trimIndent(),
            lessons = listOf(
                lesson(
                    1,
                    "«delay не блокирует»: три корутины на одном потоке; «10 000 корутин» — потоков не прибавилось",
                ),
            ),
        ),
        TheoryCard(
            title = "suspend function",
            subtitle = "приостанавливаемая функция",
            definition = "Функция, которая может приостановиться. Вызывать её можно только из корутины или другой " +
                "suspend-функции.\n" +
                "Сам модификатор suspend не переносит код в фон и не делает его асинхронным.",
            analogy = "Пометка в рецепте «здесь можно отойти»: сама по себе она плиту не включает.",
            code = """
                suspend fun loadUser(id: Int): User {
                    delay(300)        // точка приостановки
                    return User(id)
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "«suspend ≠ фоновый поток»: suspend-функция с тяжёлым циклом всё равно блокирует main"),
            ),
        ),
        TheoryCard(
            title = "Coroutine builder",
            subtitle = "построитель корутин",
            definition = "Функция, которая запускает корутину:\n" +
                "• launch — «запусти и забудь», возвращает Job;\n" +
                "• async — с результатом, возвращает Deferred;\n" +
                "• runBlocking — блокирует поток до конца, нужен для main() и тестов.",
            analogy = "Бланки заказа: «без ответа», «с квитанцией» и «жду у стойки».",
            code = """
                val job = scope.launch { save() }
                val deferred = scope.async { load() }
                val data = deferred.await()
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "«launch → Job», «Параллельно через async», «runBlocking на main» — три билдера подряд"),
            ),
        ),
        TheoryCard(
            title = "Job",
            subtitle = "задача",
            definition = "«Ручка» запущенной корутины: её состояние (active, completed, cancelled), а также cancel() " +
                "и join().\n" +
                "Job'ы образуют дерево «родитель → дети».",
            analogy = "Номер заказа: по нему узнаёшь статус или отменяешь заказ.",
            code = """
                val job = launch { work() }
                job.isActive  // true
                job.cancel()  // попросить остановиться
                job.join()    // дождаться завершения
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "«launch → Job»: что можно сделать с Job"),
                lesson(5, "«Состояния Job»: как меняются isActive, isCompleted и isCancelled"),
            ),
        ),
        TheoryCard(
            title = "Deferred",
            subtitle = "отложенный результат",
            definition = "Job с результатом — то, что возвращает async.\n" +
                "Значение получают через await(): он приостанавливает корутину, пока результат не готов. " +
                "Если async упал, await() бросит то же исключение.",
            analogy = "Квитанция из химчистки: по ней потом заберёшь вещь.",
            code = """
                val user = async { api.user() }
                val news = async { api.news() }
                show(user.await(), news.await())
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "«Параллельно через async» и «async(start = LAZY)»"),
                lesson(8, "Много async сразу и сбор результатов через awaitAll"),
            ),
        ),
        TheoryCard(
            title = "launch vs async",
            subtitle = "когда что выбирать",
            definition = "• launch — работа без результата: сохранить, отправить. Ждать — join().\n" +
                "• async — нужен результат, часто несколько параллельно. Забрать — await().\n" +
                "Ошибка в обоих случаях сразу отменяет родителя; await() ещё и бросит её.",
            analogy = "Отправить письмо или заказать справку: справку потом придётся забрать.",
            code = """
                val a = async { api.prices() }
                val b = async { api.stock() }
                show(a.await(), b.await())
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "«launch → Job» и «Параллельно через async»"),
                lesson(7, "launch и async: где на самом деле ловить ошибки"),
            ),
        ),
        TheoryCard(
            title = "CoroutineScope",
            subtitle = "область корутин",
            definition = "«Хозяин» корутин: в нём их запускают, и его отмена отменяет их все. По сути это обёртка " +
                "над CoroutineContext.\n" +
                "В Android готовые scope — viewModelScope и lifecycleScope.",
            analogy = "Начальник смены: может разом распустить всю бригаду.",
            code = """
                class Player {
                    private val scope = CoroutineScope(
                        SupervisorJob() + Dispatchers.Main)
                    fun release() = scope.cancel()
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "«coroutineScope ждёт детей»: функция-scope не вернётся, пока дети работают"),
                lesson(5, "Кнопка «Отменить всё» отменяет детей scope экрана — сам scope остаётся рабочим"),
            ),
        ),
        TheoryCard(
            title = "CoroutineContext",
            subtitle = "контекст корутины",
            definition = "Набор настроек корутины, похожий на Map по ключам: Job, Dispatcher, CoroutineName, " +
                "CoroutineExceptionHandler и свои элементы.\n" +
                "Контексты складываются через +, дети наследуют контекст родителя.",
            analogy = "Паспорт корутины: имя, место работы и кому звонить, если что-то случилось.",
            code = """
                val ctx = Dispatchers.IO +
                    CoroutineName("sync")
                launch(ctx) {
                    log(coroutineContext[CoroutineName])
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(3, "«Что внутри контекста», «Сложение через +», «Наследование»"),
            ),
        ),
        TheoryCard(
            title = "Dispatcher",
            subtitle = "диспетчер",
            definition = "Решает, на каком потоке выполняется корутина:\n" +
                "• Main — UI-поток;\n" +
                "• Default — вычисления, потоков столько, сколько ядер;\n" +
                "• IO — блокирующие вызовы, до 64 потоков;\n" +
                "• Unconfined — «где разбудили».",
            analogy = "Диспетчер такси: решает, какая машина повезёт заказ.",
            code = """
                launch(Dispatchers.Default) { parse(json) }
                launch(Dispatchers.IO) { file.readText() }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Весь урок: включи «Цвет по потокам» и сравни сценарии между собой"),
            ),
        ),
        TheoryCard(
            title = "Dispatchers.Main.immediate",
            subtitle = "немедленный Main",
            definition = "Вариант Main, который не ставит код в очередь, если мы уже на главном потоке, " +
                "а выполняет его сразу.\n" +
                "Его используют viewModelScope и lifecycleScope: меньше задержек, и UI обновляется в том же кадре.",
            analogy = "Ты уже стоишь у кассы — платишь сразу, а не идёшь в конец очереди.",
            code = """
                // уже на main; Main = Dispatchers.Main
                launch(Main) { log("A") }
                launch(Main.immediate) { log("B") }
                log("C")  // порядок: B, C, A
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "«Main vs Main.immediate»: порядок букв A…F в логе"),
            ),
        ),
        TheoryCard(
            title = "withContext",
            subtitle = "выполнить в другом контексте",
            definition = "Выполняет блок в другом контексте (обычно на другом диспетчере) и возвращает результат.\n" +
                "Это не параллельная задача: вызывающая корутина ждёт, а потом продолжает на своём потоке.",
            analogy = "Сходить в соседний отдел за справкой и вернуться к своему столу.",
            code = """
                val text = withContext(Dispatchers.IO) {
                    file.readText()
                }
                label.text = text // снова на main
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "«withContext: сходить на другой поток» — и вернуться с результатом"),
                lesson(4, "«Типичный конвейер»: полоса одной корутины меняет цвет потока"),
            ),
        ),
        TheoryCard(
            title = "Main-safety",
            subtitle = "безопасность для главного потока",
            definition = "Main-safe функцию можно смело вызывать с главного потока: она сама уходит на нужный " +
                "диспетчер.\n" +
                "Правило для репозиториев и use case'ов: вызывающий не думает о потоках.",
            analogy = "Курьер сам выбирает маршрут: тебе нужно только дождаться посылку.",
            code = """
                suspend fun readConfig(): String =
                    withContext(Dispatchers.IO) {
                        File("config.json").readText()
                    }
                // можно звать прямо из viewModelScope
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Класс ReportGenerator в коде урока — образец main-safe класса"),
            ),
        ),
        TheoryCard(
            title = "Semaphore",
            subtitle = "семафор",
            definition = "Пропускает не больше N корутин одновременно, остальные ждут приостановленными.\n" +
                "Удобно, чтобы ограничить число параллельных загрузок или запросов к слабому серверу.",
            analogy = "Охранник у клуба: внутри не больше 50 человек, остальные ждут у входа.",
            code = """
                val permits = Semaphore(3)
                urls.map { url ->
                    async {
                        permits.withPermit { load(url) }
                    }
                }.awaitAll()
            """.trimIndent(),
            lessons = listOf(
                lesson(8, "Загрузки «не больше 3 одновременно»: полосы идут тройками"),
            ),
        ),
        TheoryCard(
            title = "Mutex",
            subtitle = "взаимное исключение",
            definition = "Замок для корутин: внутри withLock в один момент только одна корутина. Ждущие не " +
                "блокируют поток, а приостанавливаются.\n" +
                "Mutex не реентерабельный: повторный lock() из той же корутины зависнет навсегда.",
            analogy = "Та же очередь в примерочную, но ждёшь не у двери, а в кафе: тебя позовут.",
            code = """
                val mutex = Mutex()
                suspend fun add(x: Int) = mutex.withLock {
                    total += x
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(9, "Починка гонки через Mutex: ждущие корутины серые, а не оранжевые"),
            ),
        ),
        TheoryCard(
            title = "Channel",
            subtitle = "канал",
            definition = "Труба между корутинами: одна отправляет (send), другая получает (receive).\n" +
                "Каждое значение получает ровно один получатель. send приостанавливается, если буфер полон.",
            analogy = "Конвейерная лента между цехами.",
            code = """
                val channel = Channel<Int>()
                launch {
                    repeat(3) { channel.send(it) }
                    channel.close()
                }
                for (x in channel) println(x) // 0 1 2
            """.trimIndent(),
            lessons = listOf(
                lesson(10, "Типы буферов и конвейер «производитель → потребитель»"),
            ),
        ),
    ),
)
