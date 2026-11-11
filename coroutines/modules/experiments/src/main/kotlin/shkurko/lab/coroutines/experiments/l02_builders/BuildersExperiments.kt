package shkurko.lab.coroutines.experiments.l02_builders

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TimelineMode

// Урок 2: опыты для экрана. Что изучаем — в Builders.kt.

val buildersExperiments = ExperimentTopic(
    number = 2,
    title = "Coroutine builders",
    summary = "launch, async/await, coroutineScope, withContext, runBlocking и режимы старта (CoroutineStart).",
) {
    with(tracer) {
        val api = FakeShopApi(tracer)
        val userId = 7

        listOf(
            Experiment(
                id = "run-blocking",
                title = "launch и runBlocking",
                logThreads = true,
                description =
                    "Корутина на main. Сначала delay(1 с) — пульс main идёт: корутина ждёт, поток свободен. " +
                        "Потом runBlocking { delay(1 с) } — пульс стоит: delay внутри отпускает поток, но сам " +
                        "runBlocking держит main, пока блок не кончится.",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("кнопка")) {
                    watch()
                    log("delay: main свободен")
                    pause(1000)
                    log("runBlocking: main занят")
                    blocking("runBlocking") {
                        runBlocking { delay(1000) }
                    }
                    log("main снова свободен")
                }
            },

            Experiment(
                id = "launch-job",
                title = "launch → Job",
                description = "launch возвращает Job — ручку корутины. Корутина \"A\" работает 0,8 с, \"B\" — 3 с. " +
                    "\"кнопка\" держит оба Job: ждёт A через join(), потом отменяет B через cancel(). В логе — " +
                    "isActive и isCompleted до и после.",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                val a = scope.launch(CoroutineName("A")) {
                    watch()
                    pause(800)
                }
                val b = scope.launch(CoroutineName("B")) {
                    watch()
                    pause(3000)
                }
                scope.launch(CoroutineName("кнопка")) {
                    watch()
                    log("A: isActive=${a.isActive}")
                    suspended("a.join()") { a.join() }
                    log("A: isCompleted=${a.isCompleted}")
                    b.cancel()
                    log("B отменена: isActive=${b.isActive}")
                }
            },

            Experiment(
                id = "sequential",
                title = "По очереди и async",
                description = "«По очереди»: код в корутине идёт по порядку — avatar(), потом orders(), ~2 с. " +
                    "Запрос — ожидание сети: корутина приостановлена (пунктир), поток свободен. " +
                    "«Вместе»: async запускает оба запроса сразу, await() ждёт результаты — ~1 с, " +
                    "дети вложены под \"root\".",
                timeline = Timeline(TimelineMode.COMPARE, startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("По очереди") {
                        // api: запрос 1 с, в логе → ушёл, ← пришёл
                        scope.launch(CoroutineName("root")) {
                            watch()
                            val avatar = api.avatar(userId)
                            val orders = api.orders(userId)
                            log("готово: $avatar, $orders")
                        }
                    },
                    ExperimentStep("Вместе") {
                        scope.launch(CoroutineName("root")) {
                            watch()
                            val a = async(CoroutineName("avatar")) {
                                api.avatar(userId)
                            }
                            val o = async(CoroutineName("orders")) {
                                api.orders(userId)
                            }
                            val both = suspended("await()") {
                                a.await() to o.await()
                            }
                            log("готово: $both")
                        }
                    },
                ),
            ),

            Experiment(
                id = "async-error",
                title = "Ошибка в async",
                description =
                    "Без сети orders падает через 0,5 с. \"целиком\" (всё или ничего): соседний user отменён ✕, " +
                        "родитель упал 💥. \"по частям\": runCatching внутри async — у каждого свой Result, " +
                        "user пришёл ✓. awaitAll — дождаться всех.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("целиком")) {
                    watch()
                    val u = async(CoroutineName("user")) {
                        api.user()
                    }
                    val o = async(CoroutineName("orders")) {
                        api.ordersOffline()
                    }
                    val all = suspended("awaitAll") {
                        awaitAll(u, o)
                    }
                    log("готово: $all") // не напечатается
                }
                scope.launch(CoroutineName("по частям")) {
                    watch()
                    val u = async(CoroutineName("user")) {
                        runCatching { api.user() }
                    }
                    val o = async(CoroutineName("orders")) {
                        runCatching { api.ordersOffline() }
                    }
                    val all = suspended("awaitAll") {
                        awaitAll(u, o)
                    }
                    all.forEach { log("$it") }
                }
            },

            Experiment(
                id = "lazy-async",
                title = "async(start = LAZY)",
                description = "Ленивый async НЕ стартует сразу. Он запустится только при await() (или start()). " +
                    "Смотри: запрос начинается через 1 с — когда мы вызвали await().",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                scope.launch(CoroutineName("root")) {
                    watch()
                    val lazyUser = async(
                        CoroutineName("lazy user"),
                        start = CoroutineStart.LAZY,
                    ) { api.user() }
                    // async создан, но не запущен
                    val active = lazyUser.isActive
                    log("lazyUser.isActive=$active")
                    pause(1000, "думаю…")
                    log("вызываю await()")
                    val user = suspended("await") { lazyUser.await() }
                    log("user = $user")
                }
            },

            Experiment(
                id = "coroutine-scope-waits",
                title = "coroutineScope ждёт",
                description = "coroutineScope { } — suspend-функция, которая не вернётся, пока не закончатся ВСЕ " +
                    "корутины, запущенные внутри. Строка \"после coroutineScope\" появится только через 1.5 с.",
            ) {
                scope.launch(CoroutineName("root")) {
                    watch()
                    log("до coroutineScope")
                    coroutineScope {
                        launch(CoroutineName("avatar")) {
                            watch()
                            pause(1500)
                        }
                        launch(CoroutineName("orders")) {
                            watch()
                            pause(1000)
                        }
                        log("тело готово, дети ещё работают")
                        bodyFinished()
                    }
                    log("после coroutineScope: дети готовы")
                }
            },

            Experiment(
                id = "start-undispatched",
                title = "Старт: UNDISPATCHED",
                description = "Числа в логе — порядок строк. Обычный launch(Main) кладёт корутину в очередь " +
                    "main: она начнётся, когда текущий код доделается (\"4\" — последней). " +
                    "UNDISPATCHED выполняет её сразу, до первой приостановки (\"2\" — за \"1\"). Чем это " +
                    "отличается от Main.immediate и Unconfined — опыт 4.6.",
                timeline = null,
            ) {
                scope.launch(CoroutineName("parent")) {
                    watch()
                    launch(Dispatchers.Main) {
                        log("4: обычный launch — в очередь")
                    }
                    log("1: после launch")
                    launch(
                        Dispatchers.Main,
                        start = CoroutineStart.UNDISPATCHED,
                    ) {
                        log("2: UNDISPATCHED — сразу")
                    }
                    log("3: после launch")
                }
            },
        )
    }
}
