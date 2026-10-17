package shkurko.lab.coroutines.theory.content

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок повторяет уроки:
 * 1 suspend и Continuation → 2 builders, Job, Deferred → 3 scope, context → 4 dispatchers →
 * 5 structured concurrency → 6 отмена → 7 ошибки → 8 Semaphore → 9 Mutex → 10 Channel, select.
 */
val coroutinesTopic = TheoryTopic(
    title = "Корутины",
    subtitle = "suspend, Job, scope, контекст, диспетчеры, отмена и ошибки",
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
            title = "Suspension point",
            subtitle = "точка приостановки",
            definition = "Вызов suspend-функции, на котором корутина может «уснуть»: delay, await, withContext…\n" +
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
            title = "Continuation",
            subtitle = "продолжение",
            definition = "Объект «что делать дальше»: номер шага и локальные переменные.\n" +
                "При приостановке корутина отдаёт свою Continuation тому, кто её разбудит вызовом resume().",
            analogy = "Закладка плюс записка «на чём остановился и что было в руках».",
            code = """
                suspend fun awaitClick() =
                    suspendCancellableCoroutine { cont ->
                        button.setOnClickListener {
                            cont.resume(Unit)
                        }
                    }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "«Continuation: ждём звонка», затем «Позвонить (resume)»: ты сам будишь корутину"),
            ),
        ),
        TheoryCard(
            title = "CPS / State machine",
            subtitle = "передача продолжений / конечный автомат",
            definition = "Компилятор добавляет каждой suspend-функции скрытый параметр Continuation " +
                "(continuation-passing style) и режет тело на шаги по точкам приостановки.\n" +
                "JVM ничего не знает о корутинах — всё делает компилятор Kotlin.",
            analogy = "Рецепт с пронумерованными шагами: вернулся на кухню, глянул номер и продолжил.",
            code = """
                // suspend fun f(): Int  превращается в
                fun f(cont: Continuation<Int>): Any?
                // Any? = результат или COROUTINE_SUSPENDED
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "Playground L01: машина состояний, написанная вручную, — то, что генерирует компилятор"),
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
            title = "Structured concurrency",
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
            lessons = listOf(
                lesson(5, "Весь урок: вложенность дорожек на таймлайне повторяет дерево Job"),
            ),
        ),
        TheoryCard(
            title = "Cancellation",
            subtitle = "отмена",
            definition = "Просьба остановиться. Кооперативная: корутина заметит её только\n" +
                "• в точке приостановки;\n" +
                "• при явной проверке: isActive, ensureActive(), yield().\n" +
                "Цикл с вычислениями без проверок отмену не услышит.",
            analogy = "Попросить человека остановиться: он остановится, когда услышит.",
            code = """
                while (isActive) {   // проверяем отмену
                    processNextChunk()
                }
                // или ensureActive() внутри цикла
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "«Отмена идёт вниз»: все дети получили ✕"),
                lesson(6, "CPU-цикл без проверок, NonCancellable, таймауты"),
            ),
        ),
        TheoryCard(
            title = "CancellationException",
            subtitle = "исключение отмены",
            definition = "Исключение, которым корутина выходит при отмене. Это нормальное завершение, а не ошибка.\n" +
                "Его не логируют как сбой и не «проглатывают» в catch — иначе отмена сломается.",
            analogy = "Свисток «конец игры»: это не травма, лечить её не нужно.",
            code = """
                try { load() }
                catch (e: CancellationException) {
                    throw e // отмену пропускаем дальше
                }
                catch (e: Exception) { showError(e) }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "У отменённых дорожек в подписи видна причина — JobCancellationException"),
                lesson(6, "Сценарий, где catch проглатывает отмену, и корутина не останавливается"),
            ),
        ),
        TheoryCard(
            title = "Exception propagation",
            subtitle = "распространение ошибок",
            definition = "Необработанная ошибка в launch поднимается к родителю: он отменяет остальных детей " +
                "и падает сам.\n" +
                "• Ловить ошибку нужно try/catch внутри корутины — вокруг launch он не поможет.\n" +
                "• В async ошибка ждёт вызова await().",
            analogy = "Пожар в одной квартире: эвакуируют весь подъезд.",
            code = """
                scope.launch {
                    try { api.load() }      // ✓ ловим тут
                    catch (e: IOException) { showError(e) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "«Ошибка идёт вверх»: кто получил ✕ (отменён), а кто 💥 (упал)"),
                lesson(7, "launch и async: где на самом деле ловить ошибки"),
            ),
        ),
        TheoryCard(
            title = "SupervisorJob / supervisorScope",
            subtitle = "независимые дети",
            definition = "Родитель, у которого падение одного ребёнка не отменяет остальных.\n" +
                "Нужен, когда задачи независимы: виджеты на экране, загрузки файлов. viewModelScope устроен " +
                "именно так.",
            analogy = "Квартиры с противопожарными стенами: горит одна, остальные живут дальше.",
            code = """
                supervisorScope {
                    launch { loadWeather() } // упал —
                    launch { loadNews() }    // этот живёт
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "«SupervisorJob: дети независимы» — сравни с «Ошибка идёт вверх»"),
                lesson(7, "Ловушка launch(SupervisorJob()): почему так не работает"),
            ),
        ),
        TheoryCard(
            title = "CoroutineExceptionHandler",
            subtitle = "обработчик непойманных ошибок",
            definition = "Последний рубеж для непойманных исключений в корневых launch.\n" +
                "Корутину он не спасает — только логирует или показывает ошибку. Для async и дочерних корутин " +
                "не срабатывает.",
            analogy = "Бортовой самописец: катастрофу не предотвратит, но запишет, что случилось.",
            code = """
                val handler =
                    CoroutineExceptionHandler { _, e ->
                        log(e.message)
                    }
                scope.launch(handler) { risky() }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "красная строка «💥» в логе — это он"),
                lesson(7, "где обработчик срабатывает, а где молчит"),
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
        TheoryCard(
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
                lesson(8, "«Первый ответ» из нескольких зеркал, остальные запросы отменяются"),
                lesson(10, "select по нескольким каналам"),
            ),
        ),
    ),
)
