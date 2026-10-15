package shkurko.coroutinelab.theory.content

import shkurko.coroutinelab.theory.TheoryCard
import shkurko.coroutinelab.theory.TheoryTopic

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
            term = "Coroutine",
            translation = "корутина, сопрограмма",
            definition = "Вычисление, которое можно приостановить и продолжить позже, не занимая поток во время " +
                "ожидания. Это не поток: тысячи корутин работают на нескольких потоках, и каждая весит " +
                "десятки байт, а не мегабайт.",
            analogy = "Закладка в книге: отложил, почитал другую и вернулся на ту же страницу.",
            code = """
                repeat(100_000) {
                    launch { delay(1000) }
                } // ок: это не 100 000 потоков
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "suspend function",
            translation = "приостанавливаемая функция",
            definition = "Функция, которая может приостановиться. Вызывать её можно только из корутины или другой " +
                "suspend-функции. Сам модификатор suspend не переносит код в фон и не делает его асинхронным.",
            analogy = "Пометка в рецепте «здесь можно отойти»: сама по себе она плиту не включает.",
            code = """
                suspend fun loadUser(id: Int): User {
                    delay(300)        // точка приостановки
                    return User(id)
                }
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "Suspension point",
            translation = "точка приостановки",
            definition = "Вызов suspend-функции, на котором корутина может «уснуть»: delay, await, withContext… " +
                "В Android Studio такие строки отмечены значком слева. Только здесь корутина отпускает поток " +
                "и замечает отмену.",
            analogy = "Остановки автобуса: выйти можно только на них, а не на ходу.",
            code = """
                launch {
                    val user = api.user() // ⤵ уснёт
                    val text = format(user) // обычный
                    delay(100)              // ⤵ уснёт
                }
            """.trimIndent(),
            lessons = listOf(1, 6),
        ),
        TheoryCard(
            term = "Continuation",
            translation = "продолжение",
            definition = "Объект «что делать дальше»: номер шага и локальные переменные. При приостановке " +
                "корутина отдаёт свою Continuation тому, кто её разбудит вызовом resume().",
            analogy = "Закладка плюс записка «на чём остановился и что было в руках».",
            code = """
                suspend fun awaitClick() =
                    suspendCancellableCoroutine { cont ->
                        button.setOnClickListener {
                            cont.resume(Unit)
                        }
                    }
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "CPS / State machine",
            translation = "передача продолжений / конечный автомат",
            definition = "Компилятор добавляет каждой suspend-функции скрытый параметр Continuation " +
                "(continuation-passing style), а тело режет на шаги по точкам приостановки. JVM ничего " +
                "не знает о корутинах — всё делает компилятор Kotlin.",
            analogy = "Рецепт с пронумерованными шагами: вернулся на кухню, глянул номер и продолжил.",
            code = """
                // suspend fun f(): Int  превращается в
                fun f(cont: Continuation<Int>): Any?
                // Any? = результат или COROUTINE_SUSPENDED
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "Coroutine builder",
            translation = "построитель корутин",
            definition = "Функция, которая запускает корутину. launch — «запусти и забудь», возвращает Job. " +
                "async — с результатом, возвращает Deferred. runBlocking — блокирует поток до конца, " +
                "нужен для main() и тестов.",
            analogy = "Бланки заказа: «без ответа», «с квитанцией» и «жду у стойки».",
            code = """
                val job = scope.launch { save() }
                val deferred = scope.async { load() }
                val data = deferred.await()
            """.trimIndent(),
            lessons = listOf(2),
        ),
        TheoryCard(
            term = "Job",
            translation = "задача",
            definition = "«Ручка» запущенной корутины: её состояние (active, completed, cancelled), а также " +
                "cancel() и join(). Job'ы образуют дерево «родитель → дети».",
            analogy = "Номер заказа: по нему узнаёшь статус или отменяешь заказ.",
            code = """
                val job = launch { work() }
                job.isActive  // true
                job.cancel()  // попросить остановиться
                job.join()    // дождаться завершения
            """.trimIndent(),
            lessons = listOf(2, 5),
        ),
        TheoryCard(
            term = "Deferred",
            translation = "отложенный результат",
            definition = "Job с результатом — то, что возвращает async. Значение получают через await(): он " +
                "приостанавливает корутину, пока результат не готов. Если async упал, await() бросит " +
                "то же исключение.",
            analogy = "Квитанция из химчистки: по ней потом заберёшь вещь.",
            code = """
                val user = async { api.user() }
                val news = async { api.news() }
                show(user.await(), news.await())
            """.trimIndent(),
            lessons = listOf(2, 8),
        ),
        TheoryCard(
            term = "CoroutineScope",
            translation = "область корутин",
            definition = "«Хозяин» корутин: в нём их запускают, и его отмена отменяет их все. По сути это обёртка " +
                "над CoroutineContext. В Android готовые scope — viewModelScope и lifecycleScope.",
            analogy = "Начальник смены: может разом распустить всю бригаду.",
            code = """
                class Player {
                    private val scope = CoroutineScope(
                        SupervisorJob() + Dispatchers.Main)
                    fun release() = scope.cancel()
                }
            """.trimIndent(),
            lessons = listOf(2, 5),
        ),
        TheoryCard(
            term = "CoroutineContext",
            translation = "контекст корутины",
            definition = "Набор настроек корутины, похожий на Map по ключам: Job, Dispatcher, CoroutineName, " +
                "CoroutineExceptionHandler и свои элементы. Складывается через +, дети наследуют " +
                "контекст родителя.",
            analogy = "Паспорт корутины: имя, место работы и кому звонить, если что-то случилось.",
            code = """
                val ctx = Dispatchers.IO +
                    CoroutineName("sync")
                launch(ctx) {
                    println(coroutineContext[CoroutineName])
                }
            """.trimIndent(),
            lessons = listOf(3),
        ),
        TheoryCard(
            term = "Dispatcher",
            translation = "диспетчер",
            definition = "Решает, на каком потоке выполняется корутина. Main — UI-поток. Default — вычисления " +
                "(потоков столько, сколько ядер). IO — блокирующие вызовы (до 64 потоков). " +
                "Unconfined — «где разбудили».",
            analogy = "Диспетчер такси: решает, какая машина повезёт заказ.",
            code = """
                launch(Dispatchers.Default) { parse(json) }
                launch(Dispatchers.IO) { file.readText() }
            """.trimIndent(),
            lessons = listOf(4),
        ),
        TheoryCard(
            term = "Dispatchers.Main.immediate",
            translation = "немедленный Main",
            definition = "Вариант Main, который не ставит код в очередь, если мы уже на главном потоке, а выполняет " +
                "его сразу. Его используют viewModelScope и lifecycleScope: меньше задержек, и UI обновляется " +
                "в том же кадре.",
            analogy = "Ты уже стоишь у кассы — платишь сразу, а не идёшь в конец очереди.",
            code = """
                // уже на main; Main = Dispatchers.Main
                launch(Main) { log("A") }
                launch(Main.immediate) { log("B") }
                log("C")  // порядок: B, C, A
            """.trimIndent(),
            lessons = listOf(4),
        ),
        TheoryCard(
            term = "withContext",
            translation = "выполнить в другом контексте",
            definition = "Выполняет блок в другом контексте (обычно на другом диспетчере) и возвращает результат. " +
                "Это не параллельная задача: вызывающая корутина ждёт, а потом продолжает на своём потоке.",
            analogy = "Сходить в соседний отдел за справкой и вернуться к своему столу.",
            code = """
                val text = withContext(Dispatchers.IO) {
                    file.readText()
                }
                label.text = text // снова на main
            """.trimIndent(),
            lessons = listOf(2, 4),
        ),
        TheoryCard(
            term = "Main-safety",
            translation = "безопасность для главного потока",
            definition = "Main-safe функцию можно смело вызывать с главного потока: она сама уходит на нужный " +
                "диспетчер. Правило для репозиториев и use case'ов — вызывающий не думает о потоках.",
            analogy = "Курьер сам выбирает маршрут: тебе нужно только дождаться посылку.",
            code = """
                suspend fun readConfig(): String =
                    withContext(Dispatchers.IO) {
                        File("config.json").readText()
                    }
                // можно звать прямо из viewModelScope
            """.trimIndent(),
            lessons = listOf(4),
        ),
        TheoryCard(
            term = "Structured concurrency",
            translation = "структурная конкурентность",
            definition = "Корутины живут в дереве: ребёнок не переживёт родителя, родитель ждёт детей, отмена идёт " +
                "вниз, а ошибка — вверх. Поэтому корутины не теряются и не утекают.",
            analogy = "Экскурсия: автобус не уедет, пока все из группы не вернутся.",
            code = """
                coroutineScope {
                    launch { loadA() }
                    launch { loadB() }
                } // сюда дойдём, когда A и B закончатся
            """.trimIndent(),
            lessons = listOf(5),
        ),
        TheoryCard(
            term = "Cancellation",
            translation = "отмена",
            definition = "Просьба остановиться. Она кооперативная: корутина заметит её только в точке приостановки " +
                "или при явной проверке — isActive, ensureActive(), yield(). Цикл с вычислениями без проверок " +
                "отмену не услышит.",
            analogy = "Попросить человека остановиться: он остановится, когда услышит.",
            code = """
                while (isActive) {   // проверяем отмену
                    processNextChunk()
                }
                // или ensureActive() внутри цикла
            """.trimIndent(),
            lessons = listOf(6),
        ),
        TheoryCard(
            term = "CancellationException",
            translation = null,
            definition = "Исключение, которым корутина выходит при отмене. Это нормальное завершение, а не ошибка: " +
                "его не логируют как сбой и не «проглатывают» в catch, иначе отмена сломается.",
            analogy = "Свисток «конец игры»: это не травма, лечить её не нужно.",
            code = """
                try { load() }
                catch (e: CancellationException) { throw e }
                catch (e: Exception) { showError(e) }
            """.trimIndent(),
            lessons = listOf(6),
        ),
        TheoryCard(
            term = "Exception propagation",
            translation = "распространение ошибок",
            definition = "Необработанная ошибка в launch поднимается к родителю: он отменяет остальных детей и " +
                "падает сам. Ловить ошибку нужно try/catch внутри корутины — вокруг launch он не поможет. " +
                "В async ошибка ждёт вызова await().",
            analogy = "Пожар в одной квартире: эвакуируют весь подъезд.",
            code = """
                scope.launch {
                    try { api.load() }      // ✓ ловим тут
                    catch (e: IOException) { showError(e) }
                }
            """.trimIndent(),
            lessons = listOf(5, 7),
        ),
        TheoryCard(
            term = "SupervisorJob / supervisorScope",
            translation = "надзирающий Job",
            definition = "Родитель, у которого падение одного ребёнка не отменяет остальных. Нужен, когда задачи " +
                "независимы: виджеты на экране, загрузки файлов. viewModelScope устроен именно так.",
            analogy = "Квартиры с противопожарными стенами: горит одна, остальные живут дальше.",
            code = """
                supervisorScope {
                    launch { loadWeather() } // упал —
                    launch { loadNews() }    // а этот живёт
                }
            """.trimIndent(),
            lessons = listOf(5, 7),
        ),
        TheoryCard(
            term = "CoroutineExceptionHandler",
            translation = "обработчик необработанных ошибок",
            definition = "Последний рубеж для непойманных исключений в корневых launch. Корутину он не спасает — " +
                "только логирует или показывает ошибку. Для async и дочерних корутин не срабатывает.",
            analogy = "Бортовой самописец: катастрофу не предотвратит, но запишет, что случилось.",
            code = """
                val handler =
                    CoroutineExceptionHandler { _, e ->
                        log(e.message)
                    }
                scope.launch(handler) { risky() }
            """.trimIndent(),
            lessons = listOf(7),
        ),
        TheoryCard(
            term = "Semaphore",
            translation = "семафор",
            definition = "Пропускает не больше N корутин одновременно, остальные ждут приостановленными. Удобно, " +
                "чтобы ограничить число параллельных загрузок или запросов к слабому серверу.",
            analogy = "Охранник у клуба: внутри не больше 50 человек, остальные ждут у входа.",
            code = """
                val permits = Semaphore(3)
                urls.map { url ->
                    async {
                        permits.withPermit { load(url) }
                    }
                }.awaitAll()
            """.trimIndent(),
            lessons = listOf(8),
        ),
        TheoryCard(
            term = "Mutex",
            translation = "взаимное исключение",
            definition = "Замок для корутин: внутри withLock в один момент только одна корутина. Ждущие не " +
                "блокируют поток, а приостанавливаются. Mutex не реентерабельный: повторный lock() из той же " +
                "корутины зависнет навсегда.",
            analogy = "Та же очередь в примерочную, но ждёшь не у двери, а в кафе: тебя позовут.",
            code = """
                val mutex = Mutex()
                suspend fun add(x: Int) = mutex.withLock {
                    total += x
                }
            """.trimIndent(),
            lessons = listOf(9),
        ),
        TheoryCard(
            term = "Channel",
            translation = "канал",
            definition = "Труба между корутинами: одна отправляет (send), другая получает (receive). Каждое " +
                "значение получает ровно один получатель. send приостанавливается, если буфер полон.",
            analogy = "Конвейерная лента между цехами.",
            code = """
                val channel = Channel<Int>()
                launch {
                    repeat(3) { channel.send(it) }
                    channel.close()
                }
                for (x in channel) println(x) // 0 1 2
            """.trimIndent(),
            lessons = listOf(10),
        ),
        TheoryCard(
            term = "select",
            translation = "выбор первого события",
            definition = "Ждёт сразу несколько событий и берёт то, что случится первым: ответ одного из серверов " +
                "или сообщение из одного из каналов.",
            analogy = "Вызвал такси в двух приложениях — садишься в ту машину, что приехала первой.",
            code = """
                val fastest = select {
                    mirrorA.onAwait { it }
                    mirrorB.onAwait { it }
                }
            """.trimIndent(),
            lessons = listOf(8, 10),
        ),
    ),
)
