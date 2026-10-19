package shkurko.lab.coroutines.theory.content.migration

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Мосты между старым и новым кодом — готовые адаптеры из библиотек.
 * Порядок: RxJava → LiveData → колбэки → Future → Java-клиенты → свои потоки → отмена через мост.
 */
val bridgesTopic = TheoryTopic(
    id = "migration-bridges",
    title = "Мосты",
    subtitle = "RxJava, LiveData, колбэки, Future, Java",
    cards = listOf(
        TheoryCard(
            id = "rx-suspend",
            title = "Rx ↔ suspend",
            subtitle = "await и rxSingle",
            definition = "Библиотека kotlinx-coroutines-rx3 (или rx2):\n" +
                "• `single.await()` — получить значение в корутине; для Completable тоже `await()`;\n" +
                "• `rxSingle { }` — отдать `suspend`-функцию старому Rx-коду.",
            analogy = "Переводчик на встрече: каждый говорит на своём языке.",
            code = """
                val user = api.userSingle().await()

                fun userRx(): Single<User> =
                    rxSingle { repo.user() }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "observable-flow",
            title = "Observable ↔ Flow",
            subtitle = "asFlow и asObservable",
            definition = "• `observable.asFlow()` — собирать Rx-поток как Flow;\n" +
                "• `flow.asObservable()` / `asFlowable()` — отдать Flow в Rx-код.\n" +
                "Отмена проходит в обе стороны: `dispose()` отменяет сбор, отмена корутины — подписку.",
            analogy = "Переходник между трубами разного диаметра.",
            code = """
                rxPrices.asFlow().collect { show(it) }

                val legacy: Observable<Price> =
                    prices.asObservable()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "livedata-flow",
            title = "LiveData ↔ Flow",
            subtitle = "asLiveData, asFlow, liveData { }",
            definition = "Библиотека lifecycle-livedata-ktx:\n" +
                "• `flow.asLiveData()` — для старых экранов, подписанных на LiveData;\n" +
                "• `liveData.asFlow()` — использовать LiveData в новом коде;\n" +
                "• `liveData` { emit(`load()`) } — LiveData с корутиной внутри.",
            analogy = "Адаптер для старого зарядника.",
            code = """
                val user: LiveData<User> =
                    repo.userFlow().asLiveData()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "kolbeki-suspend-i-flow",
            title = "Колбэки → suspend и Flow",
            subtitle = "один ответ или поток событий",
            definition = "• Один ответ (запрос, диалог) → `suspendCancellableCoroutine`.\n" +
                "• Много событий (локация, датчик) → `callbackFlow`, а в `awaitClose` — отписка.",
            analogy = "Разовый звонок или подписка на рассылку.",
            code = """
                fun locations() = callbackFlow {
                    val l = Listener { trySend(it) }
                    client.add(l)
                    awaitClose { client.remove(l) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "LegacyWeatherApi.loadAwait: колбэк превращается в suspend"),
                lesson(16, "callbackFlow и awaitClose"),
            ),
        ),
        TheoryCard(
            id = "future-suspend",
            title = "Future → suspend",
            subtitle = "ListenableFuture и CompletableFuture",
            definition = "• `future.await()` — дождаться без блокировки (Guava — kotlinx-coroutines-guava, " +
                "CompletableFuture — уже в core);\n" +
                "• `scope.future { }` — отдать корутину тому, кто ждёт Future.\n" +
                "`future.get()` в корутине — это блокировка потока.",
            analogy = "Номерок в гардеробе: ждёшь в зале, а не у стойки.",
            code = """
                val photo = camera.capture().await()
                fun loadAsync() =
                    scope.future { load() }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "suspend-iz-java",
            title = "suspend из Java",
            subtitle = "Java не умеет ждать корутину",
            definition = "Из Java `suspend`-функцию нормально не вызвать: у неё скрытый параметр Continuation.\n" +
                "Для Java-клиентов делают обёртку: CompletableFuture через `scope.future { }` или колбэк.",
            analogy = "Для гостя без смартфона распечатать билет на бумаге.",
            code = """
                fun userAsync() =
                    scope.future { loadUser() }
                // Java: userAsync().thenAccept(…)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "executor-i-handler",
            title = "Executor и Handler",
            subtitle = "старые потоки → диспетчеры",
            definition = "• Свой пул — `executor.asCoroutineDispatcher()`: корутины пойдут в те же потоки, " +
                "что и старый код;\n" +
                "• `handler.postDelayed(r, 500)` → `delay(500)`;\n" +
                "• AsyncTask → `viewModelScope.launch` + `withContext(IO)`.",
            analogy = "Новые машины ездят по старым дорогам.",
            code = """
                val db = dbPool.asCoroutineDispatcher()
                withContext(db) { dao.insert(item) }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "otmena-cherez-most",
            title = "Отмена через мост",
            subtitle = "проверь, что она проходит",
            definition = "Мост должен передавать отмену: закрыли экран → отменили корутину → отписались " +
                "от Rx или отменили запрос.\n" +
                "Готовые адаптеры это делают. В самописных — проверь `invokeOnCancellation` или `awaitClose`.",
            analogy = "Переходник должен пропускать и ток, и заземление.",
        ),
    ),
)
