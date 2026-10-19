package shkurko.lab.coroutines.theory.content.practices

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок: где запускать → как устроить suspend-функцию → параллельность и её пределы →
 * потоки (main-safety, внедрение диспетчеров) → работа с внешним миром (колбэки, таймауты, повторы, дубли).
 * Ошибки («так не делай») — в разделе «Подводные камни», здесь — как делать.
 */
val coroutinesPracticesTopic = TheoryTopic(
    id = "practices-coroutines",
    title = "Корутины",
    subtitle = "scope, suspend-функции, параллельность, потоки, внешний мир",
    cards = listOf(
        TheoryCard(
            title = "Scope с жизненным циклом",
            subtitle = "вместо GlobalScope",
            definition = "Корутину запускают в scope, который кто-то отменит: viewModelScope, lifecycleScope, " +
                "coroutineScope внутри функции.\n" +
                "GlobalScope ни к чему не привязан: корутина живёт дольше экрана и держит ссылки на него.",
            analogy = "Шарик на нитке: когда уходишь, забираешь его с собой.",
            bad = """
                GlobalScope.launch { load() }
            """.trimIndent(),
            good = """
                viewModelScope.launch { load() }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "Утечки: корутина переживает свой экран"),
            ),
        ),
        TheoryCard(
            title = "suspend-функция без «хвостов»",
            subtitle = "вернулась — значит всё сделала",
            definition = "Вернулась — значит работа закончена. Параллельные задачи — в coroutineScope: " +
                "функция дождётся всех.",
            analogy = "Уходя с кухни, выключи плиту — или скажи, кто за ней следит.",
            bad = """
                suspend fun sync() {
                    scope.launch { upload() }
                } // а upload ещё идёт
            """.trimIndent(),
            good = """
                suspend fun sync() = coroutineScope {
                    launch { upload() }
                    launch { download() }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "coroutineScope ждёт всех детей"),
            ),
        ),
        TheoryCard(
            title = "Параллельно — явно",
            subtitle = "async + awaitAll",
            definition = "Код в корутине последовательный — и это хорошо: его легко читать.\n" +
                "Нужна параллельность — скажи об этом явно: coroutineScope + async, потом await или awaitAll.",
            analogy = "Поручить двум людям разные дела и дождаться обоих.",
            code = """
                val (user, orders) = coroutineScope {
                    val u = async { api.user() }
                    val o = async { api.orders() }
                    u.await() to o.await()
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "«Параллельно через async»: 1 с вместо 2"),
                lesson(8, "fan-out / fan-in и awaitAll"),
            ),
        ),
        TheoryCard(
            title = "Ограничивай параллельность",
            subtitle = "Semaphore и limitedParallelism",
            definition = "10 000 корутин — нормально, 10 000 одновременных запросов к серверу — нет.\n" +
                "• Semaphore(n) — не больше n одновременных вызовов;\n" +
                "• dispatcher.limitedParallelism(n) — не больше n потоков под задачу.",
            analogy = "Турникет: проходят все, но не больше трёх за раз.",
            code = """
                val gate = Semaphore(3)
                urls.map { url ->
                    async { gate.withPermit { get(url) } }
                }.awaitAll()
            """.trimIndent(),
            lessons = listOf(
                lesson(8, "Semaphore: не больше трёх загрузок одновременно"),
                lesson(4, "limitedParallelism"),
            ),
        ),
        TheoryCard(
            title = "suspend-функции — main-safe",
            subtitle = "поток переключает тот, кто блокирует",
            definition = "На IO переключает тот, кто блокирует: репозиторий или DAO.\n" +
                "Тогда suspend-функцию можно звать с main без withContext.",
            analogy = "Кухня сама решает, на какой плите готовить; официант просто приносит заказ.",
            bad = """
                // во ViewModel
                withContext(IO) { repo.readFile() }
            """.trimIndent(),
            good = """
                // в репозитории
                suspend fun readFile() =
                    withContext(io) { file.readText() }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Main-safety: ReportGenerator сам уходит на нужный диспетчер"),
            ),
        ),
        TheoryCard(
            title = "Диспетчеры — через конструктор",
            subtitle = "не хардкодь Dispatchers.IO",
            definition = "Диспетчер, переданный снаружи, в тесте заменяется на StandardTestDispatcher — " +
                "и код работает в виртуальном времени, быстро и стабильно.",
            analogy = "Сменная насадка: в работе — сверло, на тренировке — заглушка.",
            code = """
                class Repo(
                    private val io: CoroutineDispatcher =
                        Dispatchers.IO,
                ) {
                    suspend fun load() =
                        withContext(io) { … }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "DispatcherProvider в ReportGenerator"),
                lesson(20, "Тест репозитория с подменённым IO"),
            ),
        ),
        TheoryCard(
            title = "Колбэк → suspend",
            subtitle = "suspendCancellableCoroutine",
            definition = "Старое API с колбэком оборачивают в suspend-функцию один раз — дальше " +
                "вызывают как обычную.\n" +
                "Именно Cancellable: при отмене корутины отменяется и сам запрос.",
            analogy = "Переходник с европейской вилки: розетка старая, а пользоваться удобно.",
            code = """
                suspend fun Api.await(id: Int) =
                    suspendCancellableCoroutine { c ->
                        val r = load(id) { c.resume(it) }
                        c.invokeOnCancellation {
                            r.cancel()
                        }
                    }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "LegacyWeatherApi.loadAwait: колбэк превращается в suspend"),
            ),
        ),
        TheoryCard(
            title = "Таймаут на внешние вызовы",
            subtitle = "сеть может не ответить никогда",
            definition = "Запрос к серверу, датчику, другому процессу может зависнуть.\n" +
                "Оборачивай такие вызовы в withTimeout(OrNull): пользователь увидит ошибку, " +
                "а не вечную загрузку.",
            analogy = "Ждать звонка не весь день, а до обеда — потом перезвонить самому.",
            code = """
                val config = withTimeoutOrNull(2_000) {
                    remote.config()
                } ?: Config.DEFAULT
            """.trimIndent(),
            lessons = listOf(
                lesson(6, "withTimeout и withTimeoutOrNull на таймлайне"),
            ),
        ),
        TheoryCard(
            title = "Повтор с паузой",
            subtitle = "retry с экспоненциальной задержкой",
            definition = "Сетевой сбой часто временный — стоит повторить.\n" +
                "Пауза растёт (1, 2, 4 с), число попыток ограничено, отмену не глотаем: " +
                "ловим только IOException.",
            analogy = "Не дозвонился — перезвони через минуту, потом через две, а не каждую секунду.",
            code = """
                repeat(3) { attempt ->
                    try { return api.load() }
                    catch (e: IOException) {
                        delay(1_000L shl attempt)
                    }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(14, "retryWhen с задержкой для Flow"),
            ),
        ),
        TheoryCard(
            title = "Один запрос на всех",
            subtitle = "single-flight",
            definition = "Пять экранов одновременно просят токен — запрос должен уйти один.\n" +
                "Первый вызов запускает async и запоминает Deferred, остальные ждут его же await().\n" +
                "Доступ к общему полю — под Mutex.",
            analogy = "Один человек идёт за пиццей на весь офис.",
            code = """
                private var job: Deferred<Token>? = null
                suspend fun token() = mutex.withLock {
                    job ?: scope.async { api.token() }
                        .also { job = it }
                }.await()
            """.trimIndent(),
            lessons = listOf(
                lesson(9, "Mutex вокруг общего состояния"),
            ),
        ),
    ),
)
