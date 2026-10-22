package shkurko.lab.coroutines.theory.content.migration

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Ошибки на стыке старого и нового кода. Каждая карточка — «плохо → так лучше».
 */
val migrationMistakesTopic = TheoryTopic(
    id = "migration-mistakes",
    title = "Ошибки",
    subtitle = "блокирующие мосты, потоки, отмена, null, тесты",
    about = "Ошибки при переходе: блокирующие мосты, не тот поток, потерянная отмена.",
    cards = listOf(
        TheoryCard(
            id = "blockingget-at-boundary",
            title = "blockingGet на стыке",
            subtitle = "фриз и deadlock",
            definition = "`blockingGet()` и `runBlocking` на стыке блокируют поток. На main — фриз и ANR; " +
                "если ответ должен прийти на тот же поток — deadlock.",
            analogy = "Стоять в дверях и ждать курьера: никто не войдёт и не выйдет.",
            bad = """
                val user = api.user().blockingGet()
            """.trimIndent(),
            good = """
                val user = api.user().await()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "double-thread-switch",
            title = "Двойное переключение потоков",
            subtitle = "subscribeOn плюс withContext",
            definition = "Rx-цепочка уже уходит на io, а сверху ещё `withContext(IO)` — лишний переход. " +
                "На стыке оставь одно: Rx-цепочка сама main-safe, снаружи ничего не нужно.",
            analogy = "Пересесть на другой автобус, который едет тем же маршрутом.",
            bad = """
                withContext(IO) {
                    api.user().subscribeOn(io()).await()
                }
            """.trimIndent(),
            good = """
                api.user()
                    .subscribeOn(Schedulers.io())
                    .await() // main-safe
            """.trimIndent(),
        ),
        TheoryCard(
            id = "bridge-loses-cancellation",
            title = "Мост теряет отмену",
            subtitle = "запрос живёт после закрытия экрана",
            definition = "`suspendCoroutine` не знает об отмене: корутину отменили, а сетевой запрос " +
                "продолжается и тратит трафик. Нужен Cancellable-вариант с отменой запроса.",
            analogy = "Отменить заказ на сайте, а курьер всё равно едет.",
            bad = """
                suspendCoroutine { c ->
                    api.load { c.resume(it) }
                }
            """.trimIndent(),
            good = """
                suspendCancellableCoroutine { c ->
                    val r = api.load { c.resume(it) }
                    c.invokeOnCancellation { r.stop() }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "null-and-errors-differ",
            title = "null и ошибки по-разному",
            subtitle = "Maybe, Completable, onError",
            definition = "В Rx нет `null`: \"пусто\" — это Maybe, ошибка — `onError`. В корутинах пусто — `null`, " +
                "ошибка — исключение. `awaitSingle()` на пустом Maybe бросит исключение.",
            analogy = "\"Нет в наличии\" и \"магазин закрыт\" — разные ответы.",
            bad = """
                val user = cache.user().awaitSingle()
                // пустой кэш → NoSuchElementException
            """.trimIndent(),
            good = """
                val user = cache.user()
                    .awaitSingleOrNull() ?: api.user()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "subject-to-wrong-flow",
            title = "Subject → Flow не того типа",
            subtitle = "события теряются или повторяются",
            definition = "PublishSubject даёт только новые значения, BehaviorSubject — ещё и последнее. " +
                "Перепутаешь при переводе — потеряешь события или покажешь старые.",
            analogy = "Перепутать новости и архив: либо пропустишь свежее, либо прочтёшь вчерашнее.",
            bad = """
                // был PublishSubject (события)
                val events =
                    MutableStateFlow<Event?>(null)
            """.trimIndent(),
            good = """
                val events = MutableSharedFlow<Event>()
                // или событие в UiState
            """.trimIndent(),
        ),
        TheoryCard(
            id = "rx-time-in-coroutine-tests",
            title = "Rx-время в тестах корутин",
            subtitle = "двое часов",
            definition = "В смешанном коде задержки Rx (timer, `delay`) не подчиняются `advanceTimeBy` из `runTest`. " +
                "Подменяй Rx-шедулеры через RxJavaPlugins и двигай их часы отдельно.",
            analogy = "Двое часов в разных часовых поясах: перевёл одни — другие отстают.",
            bad = """
                runTest {
                    vm.refresh() // внутри Rx timer
                    advanceUntilIdle() // не поможет
                }
            """.trimIndent(),
            good = """
                rxScheduler.advanceTimeBy(1, SECONDS)
                advanceUntilIdle()
            """.trimIndent(),
        ),
    ),
)
