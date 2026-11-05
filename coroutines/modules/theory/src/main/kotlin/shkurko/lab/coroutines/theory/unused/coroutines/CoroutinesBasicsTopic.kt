package shkurko.lab.coroutines.theory.content.coroutines

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Зачем корутины → что это → как запустить → чем управлять → где выполняется.
 */
val coroutinesBasicsTopic = TheoryTopic(
    id = "coroutines-basics",
    title = "Основы корутин",
    subtitle = "suspend, launch и async, Job, scope, контекст, диспетчеры",
    about = "Главные инструменты, с которых начинается любой код на корутинах.",
    cards = listOf(
        TheoryCard(
            id = "why-coroutines",
            title = "Сила корутин",
            subtitle = "что дают и почему это эффективно",
            definition = "• Код сверху вниз: обычные `try`/`catch` и циклы, без колбэков.\n" +
                "• Дёшево: тысячи корутин на паре потоков, ожидание поток не занимает.\n" +
                "• Отмена встроена: закрыл экран — работа остановилась.",
            analogy = "Колбэк — записка \"закончишь — сделай X\". Корутина — рецепт, где \"подожди\" не держит повара.",
            code = """
                // колбэки
                api.user { api.orders(it) { show(it) } }
                // корутины
                show(api.orders(api.user()))
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "\"Потоки и корутины\": шаги \"1000 потоков\" и \"1000 корутин\" — сравни память"),
            ),
        ),
        TheoryCard(
            id = "coroutine",
            title = "Coroutine",
            subtitle = "корутина, сопрограмма",
            definition = "Вычисление, которое можно приостановить и продолжить позже, не занимая поток во время " +
                "ожидания.\n" +
                "Это не поток: тысячи корутин работают на нескольких потоках, и каждая весит сотни байт, а не " +
                "мегабайт.",
            analogy = "Закладка в книге: отложил, почитал другую и вернулся на ту же страницу.",
            code = """
                launch {
                    val user = api.user()     // пауза 1
                    val feed = api.feed(user) // пауза 2
                    show(feed)
                } // во время пауз поток свободен
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(
                    1,
                    "\"delay не блокирует\": три корутины на одном потоке; \"Потоки и корутины\" — 1000 корутин без новых потоков",
                ),
            ),
        ),
        TheoryCard(
            id = "suspend-function",
            title = "suspend function",
            subtitle = "приостанавливаемая функция",
            definition = "Функция, которая может приостановиться: на время ожидания она отпускает поток, а потом " +
                "продолжает с того же места.\n" +
                "Вызывать её можно только из корутины или другой `suspend`-функции. **Сам модификатор `suspend` " +
                "не переносит код в фон.**",
            analogy = "Повар поставил тесто подходить и занялся другими блюдами, " +
                "потом вернулся к тесту на том же шаге.",
            code = """
                suspend fun profile(id: Int): Profile {
                    val user = api.user(id) // ждём
                    val stats = api.stats(id)
                    return Profile(user, stats)
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "\"suspend — не фон\": suspend-функция с тяжёлым циклом всё равно блокирует main"),
            ),
        ),
        TheoryCard(
            id = "launch-vs-async",
            title = "launch vs async",
            subtitle = "чем запустить корутину",
            definition =
                "Корутину создаёт builder — функция у `CoroutineScope`:\n" +
                    "• `launch` — работа без результата: сохранить, отправить. Вернёт Job, дождаться — `join()`.\n" +
                    "• `async` — нужен результат. Вернёт Deferred, забрать — `await()`.\n" +
                    "• `runBlocking` — блокирует поток: только для `main()` и старого блокирующего кода; в тестах — `runTest`.",
            analogy = "Отправить письмо или заказать справку: справку потом придётся забрать.",
            code = """
                launch { analytics.send(event) }
                val user = async { api.user() }
                show(user.await())
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(2, "\"launch → Job\", \"По очереди и async\""),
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
            experiments = listOf(
                experimentTopic(2, "\"launch → Job\": что можно сделать с Job"),
                experimentTopic(5, "\"Состояния Job\": как меняются isActive, isCompleted и isCancelled"),
            ),
        ),
        TheoryCard(
            id = "coroutinescope",
            title = "CoroutineScope",
            subtitle = "скоуп, область корутин",
            definition = "Область, в которой живут корутины: в ней их запускают, и её отмена отменяет их все.\n" +
                "Свой scope заводят редко: в Android есть готовые `viewModelScope` и `lifecycleScope`.",
            analogy = "Начальник смены: может разом распустить всю бригаду.",
            code = """
                class Player {
                    private val scope = CoroutineScope(
                        SupervisorJob() + Main)
                    fun release() = scope.cancel()
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(2, "\"coroutineScope ждёт\": функция-scope не вернётся, пока дети работают"),
                experimentTopic(5, "\"Отменить всё\" отменяет детей scope экрана — сам scope остаётся рабочим"),
            ),
        ),
        TheoryCard(
            id = "coroutinecontext",
            title = "CoroutineContext",
            subtitle = "контекст корутины",
            definition = "Настройки корутины, как Map по ключам:\n" +
                "• Job — жизнь и отмена;\n" +
                "• ContinuationInterceptor — обычно диспетчер: на каком потоке;\n" +
                "• CoroutineName — имя для логов;\n" +
                "• CoroutineExceptionHandler — непойманные ошибки.\n" +
                "Складываются через +, дети наследуют контекст родителя.",
            analogy = "Паспорт корутины: имя, работа и кому звонить.",
            code = """
                val ctx = IO + CoroutineName("sync")
                launch(ctx) {
                    log(coroutineContext[CoroutineName])
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(3, "\"Контекст по ключам\", \"Наследование\""),
            ),
        ),
        TheoryCard(
            id = "dispatcher",
            title = "Dispatcher",
            subtitle = "диспетчер",
            definition =
                "Решает, на каком потоке продолжится корутина: после паузы ставит её в очередь своих потоков. " +
                    "В контексте лежит под ключом `ContinuationInterceptor` (ключ `CoroutineDispatcher` " +
                    "устарел в 1.11).\n" +
                    "• Main — UI-поток, его очередь — event loop (Looper);\n" +
                    "• Default — вычисления, потоков по числу ядер;\n" +
                    "• IO — ожидание: сеть, диск, база (до 64 задач).",
            analogy = "Диспетчер такси: решает, какая машина повезёт заказ.",
            code = """
                launch(Default) { parse(json) }
                launch(IO) { file.readText() }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "Вся тема: сравни цвета полос — на каком потоке шла корутина"),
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
            experiments = listOf(
                experimentTopic(1, "\"suspend — не фон\", шаг \"Через withContext\": на фон и обратно"),
                experimentTopic(4, "\"Main → IO → Default\": полоса одной корутины меняет цвет потока"),
            ),
        ),
        TheoryCard(
            id = "main-safety",
            title = "Main-Safe Function",
            subtitle = "можно звать с главного потока",
            definition = "Main-safe функцию можно смело вызывать с главного потока: она сама уходит на нужный " +
                "диспетчер.\n" +
                "Переключает тот, кто блокирует: репозиторий или DAO. Тогда ViewModel и use\u00A0case " +
                "не думают о потоках и не пишут `withContext`.",
            analogy = "Курьер сам выбирает маршрут: тебе нужно только дождаться посылку.",
            code = """
                suspend fun readConfig(): String =
                    withContext(Dispatchers.IO) {
                        File("config.json").readText()
                    }
                // можно звать прямо из viewModelScope
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "Класс ReportGenerator в коде темы — образец main-safe класса"),
            ),
        ),
        TheoryCard(
            id = "coroutinestart",
            title = "CoroutineStart",
            subtitle = "когда запускать корутину",
            definition = "Параметр `start` у `launch` и `async`:\n" +
                "• LAZY — запустится только по `start()`, `join()` или `await()`: для дорогой работы, которая " +
                "может не понадобиться;\n" +
                "• UNDISPATCHED — сразу в текущем потоке до первой приостановки: подписаться без задержки, не " +
                "пропустив первое событие;\n" +
                "• DEFAULT — обычно: в очередь диспетчера.",
            analogy = "Заказ: \"готовьте сейчас\", \"по звонку\" или \"прямо при мне\".",
            code = """
                val d = async(start = LAZY) { load() }
                if (needed) d.await() // только тут
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(2, "\"async(start = LAZY)\""),
            ),
        ),
    ),
)
