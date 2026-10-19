package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок повторяет уроки: 1 suspend → 2 builders, Job, Deferred → 3 scope, context → 4 dispatchers.
 * Отмена и ошибки (5–7) — в CancellationTopic, механика suspend — в deep/,
 * Mutex, Semaphore, Channel (8–10) — в troubleshooting/, select — в curious/.
 */
val coroutinesTopic = TheoryTopic(
    id = "coroutines",
    title = "Корутины",
    subtitle = "suspend, Job, scope, контекст, диспетчеры",
    cards = listOf(
        TheoryCard(
            id = "coroutine",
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
                    "\"delay не блокирует\": три корутины на одном потоке; \"10 000 корутин\" — потоков не прибавилось",
                ),
            ),
        ),
        TheoryCard(
            id = "suspend-function",
            title = "suspend function",
            subtitle = "приостанавливаемая функция",
            definition = "Функция, которая может приостановиться: на время ожидания она отпускает поток, " +
                "а потом продолжает с того же места.\n" +
                "Вызывать её можно только из корутины или другой `suspend`-функции. " +
                "Сам модификатор `suspend` не переносит код в фон.",
            analogy = "Звонок с опцией \"перезвоним\": кладёшь трубку и занимаешься делами, " +
                "а разговор потом продолжается с того же места.",
            code = """
                suspend fun profile(id: Int): Profile {
                    val user = api.user(id) // ждём
                    val stats = api.stats(id)
                    return Profile(user, stats)
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "\"suspend ≠ фоновый поток\": suspend-функция с тяжёлым циклом всё равно блокирует main"),
            ),
        ),
        TheoryCard(
            id = "coroutine-builder",
            title = "Coroutine Builder",
            subtitle = "построитель корутин",
            definition = "Функция, которая запускает корутину:\n" +
                "• `launch` — \"запусти и забудь\", возвращает Job;\n" +
                "• `async` — с результатом, возвращает Deferred;\n" +
                "• `runBlocking` — блокирует поток до конца, нужен для `main()` и тестов.",
            analogy = "Поручения: \"сделай\" (launch), \"сделай и принеси результат\" (async), " +
                "\"сделай, а я подожду рядом\" (runBlocking).",
            code = """
                val job = scope.launch { save() }
                val deferred = scope.async { load() }
                val data = deferred.await()
            """.trimIndent(),
            lessons = listOf(
                lesson(
                    2,
                    "\"launch → Job\", \"Параллельно через async\", \"runBlocking на main\" — три билдера подряд",
                ),
            ),
        ),
        TheoryCard(
            id = "launch-vs-async",
            title = "launch vs async",
            subtitle = "когда что выбирать",
            definition = "• `launch` — работа без результата: сохранить, отправить. Ждать — `join()`.\n" +
                "• `async` — нужен результат, часто несколько параллельно. Забрать — `await()`.\n" +
                "Ошибка в обоих случаях сразу отменяет родителя; `await()` ещё и бросит её.",
            analogy = "Отправить письмо или заказать справку: справку потом придётся забрать.",
            code = """
                val a = async { api.prices() }
                val b = async { api.stock() }
                show(a.await(), b.await())
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "\"launch → Job\" и \"Параллельно через async\""),
                lesson(7, "launch и async: где на самом деле ловить ошибки"),
            ),
        ),
        TheoryCard(
            id = "job",
            title = "Job",
            subtitle = "джоб, задача",
            definition = "\"Ручка\" запущенной корутины: по ней видно состояние (`isActive`, `isCompleted`, " +
                "`isCancelled`), её можно отменить (`cancel()`) или дождаться (`join()`).\n" +
                "Job'ы образуют дерево \"родитель → дети\".",
            analogy = "Номер заказа: по нему узнаёшь статус или отменяешь заказ.",
            code = """
                val job = launch { work() }
                job.isActive  // true
                job.cancel()  // попросить остановиться
                job.join()    // дождаться завершения
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "\"launch → Job\": что можно сделать с Job"),
                lesson(5, "\"Состояния Job\": как меняются isActive, isCompleted и isCancelled"),
            ),
        ),
        TheoryCard(
            id = "deferred",
            title = "Deferred",
            subtitle = "отложенный результат",
            definition = "Job с результатом — то, что возвращает `async`.\n" +
                "Значение получают через `await()`: он приостанавливает корутину, пока результат не готов. " +
                "Если `async` упал, `await()` бросит то же исключение.",
            analogy = "Квитанция из химчистки: по ней потом заберёшь вещь.",
            code = """
                val user = async { api.user() }
                val news = async { api.news() }
                show(user.await(), news.await())
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "\"Параллельно через async\" и \"async(start = LAZY)\""),
                lesson(8, "Много async сразу и сбор результатов через awaitAll"),
            ),
        ),
        TheoryCard(
            id = "coroutinescope",
            title = "CoroutineScope",
            subtitle = "скоуп, область корутин",
            definition = "Область, в которой живут корутины: в ней их запускают, и её отмена отменяет их все. " +
                "По сути это обёртка над CoroutineContext.\n" +
                "В Android готовые scope — `viewModelScope` и `lifecycleScope`.",
            analogy = "Начальник смены: может разом распустить всю бригаду.",
            code = """
                class Player {
                    private val scope = CoroutineScope(
                        SupervisorJob() + Main)
                    fun release() = scope.cancel()
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "\"coroutineScope ждёт детей\": функция-scope не вернётся, пока дети работают"),
                lesson(5, "Кнопка \"Отменить всё\" отменяет детей scope экрана — сам scope остаётся рабочим"),
            ),
        ),
        TheoryCard(
            id = "coroutinecontext",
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
                lesson(3, "\"Что внутри контекста\", \"Сложение через +\", \"Наследование\""),
            ),
        ),
        TheoryCard(
            id = "dispatcher",
            title = "Dispatcher",
            subtitle = "диспетчер",
            definition = "Решает, на каком потоке выполняется корутина:\n" +
                "• Main — UI-поток;\n" +
                "• Default — вычисления, потоков столько, сколько ядер;\n" +
                "• IO — задачи, которые подолгу ждут: сеть, диск, база (до 64 потоков);\n" +
                "• Unconfined — \"где разбудили\".",
            analogy = "Диспетчер такси: решает, какая машина повезёт заказ.",
            code = """
                launch(Default) { parse(json) }
                launch(IO) { file.readText() }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Весь урок: включи \"Цвет по потокам\" и сравни сценарии между собой"),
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
            id = "withcontext",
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
                lesson(2, "\"withContext: сходить на другой поток\" — и вернуться с результатом"),
                lesson(4, "\"Типичный конвейер\": полоса одной корутины меняет цвет потока"),
            ),
        ),
        TheoryCard(
            id = "main-safety",
            title = "Main-Safety",
            subtitle = "main-safe функцию можно звать с главного потока",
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
    ),
)
