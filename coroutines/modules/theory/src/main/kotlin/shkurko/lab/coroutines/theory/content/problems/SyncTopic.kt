package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lessonLink

/*
 * Замки → атомики → один поток → неизменяемость → типовые задачи → ловушки → ограничение нагрузки.
 */
val syncTopic = TheoryTopic(
    id = "sync",
    title = "Синхронизация",
    subtitle = "Mutex, atomic, один поток, лимиты",
    about = "Когда данные общие: Mutex, атомики, один поток и ограничение параллельности.",
    cards = listOf(
        TheoryCard(
            id = "mutex",
            title = "Mutex",
            subtitle = "взаимное исключение",
            definition = "Замок для корутин: внутри `withLock` в один момент только одна корутина. Ждущие не " +
                "блокируют поток, а приостанавливаются.",
            analogy = "Та же очередь в примерочную, но ждёшь не у двери, а в кафе: тебя позовут.",
            code = """
                val mutex = Mutex()
                suspend fun add(x: Int) =
                    mutex.withLock {
                        total += x
                    }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(25, "Mutex: за токеном ходит одна корутина, остальные ждут"),
            ),
        ),
        TheoryCard(
            id = "atomic",
            title = "Atomic",
            subtitle = "атомарные переменные",
            definition = "AtomicInteger, AtomicBoolean, AtomicReference меняют значение одной неделимой операцией " +
                "— без замков и без приостановки.\n" +
                "Подходят для счётчика или флага. Меняется несколько полей сразу — нужен Mutex.",
            analogy = "Турникет: пропускает ровно одного, вдвоём не проскочить.",
            code = """
                val started = AtomicBoolean()
                fun start() {
                    if (started.getAndSet(true)) return
                    scope.launch { sync() } // один раз
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(25, "AtomicInteger: стресс-тест без потерь"),
            ),
        ),
        TheoryCard(
            id = "thread-confinement",
            title = "Thread Confinement",
            subtitle = "данные — в одном потоке",
            definition = "Все изменения общих данных выполняются строго по одному — тогда гонки нет без всяких " +
                "замков.\n" +
                "Для корутин это диспетчер `limitedParallelism(1)`: задачи идут по очереди, а потоки берутся из " +
                "общего пула. Внутри — без `suspend`-вызовов: на них войдёт другая корутина.",
            analogy = "Одна касса: очередь, зато деньги никто не перепутает.",
            code = """
                val serial = Dispatchers.Default
                    .limitedParallelism(1)
                suspend fun put(k: String, v: Int) =
                    withContext(serial) { cache[k] = v }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(26, "Thread confinement: все изменения на одном потоке"),
            ),
        ),
        TheoryCard(
            id = "immutable-data",
            title = "Неизменяемые данные",
            subtitle = "immutable + update",
            definition = "Неизменяемые данные не испортит никакая гонка: новое значение — это новый объект.\n" +
                "Для состояния — data class из `val` и `MutableStateFlow.update { it.copy(…) }`: " +
                "`update` пересчитывает значение атомарно, даже если его меняют из разных корутин.",
            analogy = "Новая версия документа вместо правок поверх старой: прежнюю никто не испортит.",
            code = """
                data class Cart(val items: List<Item>)
                _cart.update { cart ->
                    cart.copy(items = cart.items + item)
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(35, "MutableStateFlow внутри, StateFlow наружу"),
            ),
        ),
        TheoryCard(
            id = "single-flight",
            title = "Один запрос на всех",
            subtitle = "single-flight",
            definition = "Пять экранов одновременно просят токен — запрос должен уйти один.\n" +
                "Первый вызов запускает `async` и запоминает Deferred, остальные ждут его же `await()`.\n" +
                "Доступ к общему полю — под Mutex.",
            analogy = "Один человек идёт за пиццей на весь офис.",
            code = """
                private var job: Deferred<Token>? = null
                suspend fun token() = mutex.withLock {
                    job ?: scope.async { api.token() }
                        .also { job = it }
                }.await()
            """.trimIndent(),
            experiments = listOf(
                lessonLink(25, "Mutex вокруг общего состояния"),
            ),
        ),
        TheoryCard(
            id = "lock-across-suspension",
            title = "Лок через приостановку",
            subtitle = "ReentrantLock и synchronized",
            definition = "`suspend` внутри `synchronized` компилятор не пустит, а `lock()` вручную держит " +
                "поток и лок всё время сна — и после `resume` может оказаться в другом потоке. " +
                "Для корутин — Mutex.",
            bad = """
                lock.lock()
                delay(100) // лок держится
                lock.unlock()
            """.trimIndent(),
            good = """
                mutex.withLock {
                    delay(100) // поток свободен
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(25, "Mutex вместо synchronized"),
            ),
        ),
        TheoryCard(
            id = "mutex-reentry",
            title = "Повторный вход в Mutex",
            subtitle = "Mutex не реентерабельный",
            definition = "Корутина, уже владеющая Mutex, на втором `withLock` будет ждать сама себя " +
                "вечно — deadlock. `synchronized` так умеет, Mutex — нет.",
            bad = """
                mutex.withLock {
                    save() // внутри тоже withLock
                }
            """.trimIndent(),
            good = """
                mutex.withLock { saveLocked() }
                // saveLocked — без своего лока
            """.trimIndent(),
            experiments = listOf(
                lessonLink(25, "Mutex: замок для корутин"),
            ),
        ),
        TheoryCard(
            id = "limitedparallelism-is-not-lock",
            title = "limitedParallelism(1) — не замок",
            subtitle = "на suspend войдёт другая корутина",
            definition = "`limitedParallelism(1)` выполняет по одной корутине, но на `suspend`-вызове место " +
                "освобождается. Пока первая ждёт токен, вторая видит `null` и запрашивает ещё один.\n" +
                "Если посреди изменения надо ждать, нужен `Mutex`: он держит остальных до конца блока.",
            bad = """
                withContext(single) {
                    if (token == null)
                        token = api.token() // войдёт другая
                }
            """.trimIndent(),
            good = """
                mutex.withLock {
                    if (token == null)
                        token = api.token() // другие ждут
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(26, "Thread confinement: все изменения на одном потоке"),
            ),
        ),
        TheoryCard(
            id = "semaphore",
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
            experiments = listOf(
                lessonLink(13, "\"Восемь фото, лимит 2\": отправки идут тройками"),
            ),
        ),
        TheoryCard(
            id = "limitedparallelism",
            title = "limitedParallelism",
            subtitle = "свой лимит поверх общего пула",
            definition = "`dispatcher.limitedParallelism(n)` — диспетчер, где одновременно идёт не больше n задач. " +
                "Новых потоков он не создаёт, а берёт их из общего пула.\n" +
                "Так база данных получает не больше 4 запросов разом и не занимает весь IO.",
            analogy = "Отдельные 4 окна для одной услуги в общем зале банка.",
            code = """
                val db = Dispatchers.IO
                    .limitedParallelism(4)
                suspend fun load(id: Int) =
                    withContext(db) { dao.get(id) }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(13, "limitedParallelism: свой лимит потоков"),
            ),
        ),
    ),
)
