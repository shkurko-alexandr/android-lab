package shkurko.lab.coroutines.theory.content.practices

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Порядок: где запускать → как устроить suspend-функцию → параллельность и её пределы →
 * потоки (main-safety, внедрение диспетчеров) → работа с внешним миром (колбэки, таймауты, повторы, дубли).
 * Ошибки («так не делай») — в разделе «Устранение проблем», здесь — как делать.
 */
val coroutinesPracticesTopic = TheoryTopic(
    id = "practices-coroutines",
    title = "Корутины",
    subtitle = "scope, suspend-функции, потоки, внешний мир",
    about = "Рецепты для корутин: какой scope брать, как писать suspend-функции и звать внешний мир.",
    cards = listOf(
        TheoryCard(
            id = "scope-with-lifecycle",
            title = "Scope с жизненным циклом",
            subtitle = "вместо GlobalScope",
            definition = "Корутину запускают в scope, который кто-то отменит: `viewModelScope`, `lifecycleScope`, " +
                "`coroutineScope` внутри функции.\n" +
                "GlobalScope ни к чему не привязан: корутина живёт дольше экрана и держит ссылки на него.",
            bad = """
                GlobalScope.launch { load() } // вечно
            """.trimIndent(),
            good = """
                // отменится вместе с ViewModel
                viewModelScope.launch { load() }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(5, "Утечки: корутина переживает свой экран"),
            ),
        ),
        TheoryCard(
            id = "suspend-without-leftovers",
            title = "suspend-функция без \"хвостов\"",
            subtitle = "вернулась — значит всё сделала",
            definition = "Вернулась — значит работа закончена. Параллельные задачи — в `coroutineScope`: " +
                "функция дождётся всех.",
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
            experiments = listOf(
                experimentTopic(2, "coroutineScope ждёт всех детей"),
            ),
        ),
        TheoryCard(
            id = "explicit-parallelism",
            title = "Параллельно — явно",
            subtitle = "async + awaitAll",
            definition = "Код в корутине последовательный — и это хорошо: его легко читать.\n" +
                "Нужна параллельность — скажи об этом явно: `coroutineScope` + `async`, потом `await` или `awaitAll`.",
            analogy = "Поручить двум людям разные дела и дождаться обоих.",
            code = """
                val (user, orders) = coroutineScope {
                    val u = async { api.user() }
                    val o = async { api.orders() }
                    u.await() to o.await()
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(2, "\"По очереди и async\": 1 с вместо 2"),
                experimentTopic(8, "fan-out / fan-in и awaitAll"),
            ),
        ),
        TheoryCard(
            id = "inject-dispatchers",
            title = "Диспетчеры — через конструктор",
            subtitle = "не хардкодь Dispatchers.IO",
            definition = "Диспетчер, переданный снаружи, в тесте заменяется на StandardTestDispatcher — " +
                "и код работает в виртуальном времени, быстро и стабильно.",
            analogy = "Сменная насадка: в работе — сверло, на тренировке — заглушка.",
            code = """
                class Repo(
                    val io: CoroutineDispatcher =
                        Dispatchers.IO,
                ) {
                    suspend fun load() =
                        withContext(io) { … }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "DispatcherProvider в ReportGenerator"),
                experimentTopic(20, "Тест репозитория с подменённым IO"),
            ),
        ),
        TheoryCard(
            id = "callback-to-suspend",
            title = "Колбэк → suspend",
            subtitle = "suspendCancellableCoroutine",
            definition = "Старое API с колбэком оборачивают в `suspend`-функцию один раз — дальше " +
                "вызывают как обычную.\n" +
                "Именно Cancellable: при отмене корутины отменяется и сам запрос.",
            analogy = "Переходник с европейской вилки: розетка старая, а пользоваться удобно.",
            code = """
                suspend fun Api.await(i: Int) =
                    suspendCancellableCoroutine { c ->
                        val r = load(i) { c.resume(it) }
                        c.invokeOnCancellation {
                            r.cancel()
                        }
                    }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "LegacyWeatherApi.loadAwait: колбэк превращается в suspend"),
            ),
        ),
        TheoryCard(
            id = "timeout-external-calls",
            title = "Таймаут на внешние вызовы",
            subtitle = "сеть может не ответить никогда",
            definition = "Запрос к серверу, датчику, другому процессу может зависнуть.\n" +
                "Оборачивай такие вызовы в `withTimeout(OrNull)`: пользователь увидит ошибку, " +
                "а не вечную загрузку.",
            analogy = "Ждать звонка не весь день, а до обеда — потом перезвонить самому.",
            code = """
                val config = withTimeoutOrNull(2_000) {
                    remote.config()
                } ?: Config.DEFAULT
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(6, "withTimeout и withTimeoutOrNull на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "retry-with-backoff",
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
            experiments = listOf(
                experimentTopic(14, "retryWhen с задержкой для Flow"),
            ),
        ),
    ),
)
