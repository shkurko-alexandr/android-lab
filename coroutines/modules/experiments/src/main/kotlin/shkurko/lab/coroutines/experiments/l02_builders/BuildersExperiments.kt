package shkurko.lab.coroutines.experiments.l02_builders

import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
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
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 2: опыты для экрана. Что изучаем — в Builders.kt.

val buildersExperiments = ExperimentTopic(
    number = 2,
    title = "Coroutine builders",
    summary = "launch, async/await, coroutineScope, withContext, runBlocking и режимы старта (CoroutineStart).",
) {
    with(tracer) {
        val api = FakeShopApi(tracer)
        val id = 7

        listOf(
            Experiment(
                id = "run-blocking",
                title = "launch и runBlocking",
                logThreads = true,
                description = "Проверим, держит ли `runBlocking` поток, на котором его вызвали. Корутина button " +
                    "запущена на main: сначала ждёт секунду через `delay`, потом ещё секунду внутри " +
                    "`runBlocking { delay(…) }`. Пульс main отмечает каждый кадр.\n" +
                    "Предскажи: на каком из двух ожиданий пульс остановится?",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(name("button")) {
                    watch()
                    log("сейчас delay")
                    pause(1000)
                    log("сейчас runBlocking")
                    blocking("runBlocking") {
                        runBlocking { delay(1000) }
                    }
                    log("готово")
                }
            },

            Experiment(
                id = "launch-job",
                title = "launch → Job",
                description = "Проверим, что можно сделать с корутиной через её `Job`. orders и avatar — " +
                    "две загрузки, avatar дольше. button держит Job обеих: ждёт orders через `join()`, " +
                    "отменяет avatar через `cancel()` и пишет `isActive` и `isCompleted`.\n" +
                    "Предскажи: что button напишет до `join()`, после него и после `cancel()`?",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                val orders = scope.launch(name("orders")) {
                    watch()
                    pause(800)
                }
                val avatar = scope.launch(name("avatar")) {
                    watch()
                    pause(3000)
                }
                scope.launch(name("button")) {
                    watch()
                    log("orders active: ${orders.isActive}")
                    suspended("orders.join()") { orders.join() }
                    log("orders done: ${orders.isCompleted}")
                    avatar.cancel()
                    log("avatar active: ${avatar.isActive}")
                }
            },

            Experiment(
                id = "sequential",
                title = "По очереди и async",
                description = "Сравним, сколько ждёт экран: два независимых запроса по очереди или вместе. " +
                    "root грузит `api.avatar(id)` и `api.orders(id)`, по 1s на запрос. «По очереди» — " +
                    "один за другим; «Вместе» — каждый в своём `async` (avatar, orders), root ждёт оба " +
                    "через `await()`.\n" +
                    "Предскажи: сколько займёт каждый вариант?",
                timeline = Timeline(TimelineMode.COMPARE, startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("По очереди") {
                        // api: запрос 1s, в логе → ушёл, ← пришёл
                        scope.launch(name("root")) {
                            watch()
                            val avatar = api.avatar(id)
                            val orders = api.orders(id)
                            log("готово: $avatar, $orders")
                        }
                    },
                    ExperimentStep("Вместе") {
                        scope.launch(name("root")) {
                            watch()
                            val avatar = async(name("avatar")) {
                                api.avatar(id)
                            }
                            val orders = async(name("orders")) {
                                api.orders(id)
                            }
                            val both = suspended("await()") {
                                avatar.await() to orders.await()
                            }
                            log("готово: $both")
                        }
                    },
                ),
            ),

            Experiment(
                id = "async-error",
                title = "Профиль без аватарки",
                description = "Без сети аватарка падает через 0.5s. \"whole\" ловит ошибку вокруг " +
                    "coroutineScope, \"parts\" — внутри async аватарки. Что каждая корутина напишет про профиль " +
                    "и придут ли данные пользователя? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                val user = CoroutineName("user")
                val avatar = CoroutineName("avatar")
                scope.launch(CoroutineName("whole")) {
                    watch()
                    val profile = try {
                        coroutineScope {
                            val u = async(user) { api.user() }
                            val a = async(avatar) {
                                api.avatarOffline()
                            }
                            u.await() to a.await()
                        }
                    } catch (e: IOException) {
                        log("поймали: ${e.message}")
                        null
                    }
                    log("профиль: $profile")
                    bodyFinished()
                }
                scope.launch(CoroutineName("parts")) {
                    watch()
                    val u = async(user) { api.user() }
                    val a = async(avatar) {
                        try {
                            api.avatarOffline()
                        } catch (e: IOException) {
                            "заглушка"
                        }
                    }
                    log("профиль: ${u.await() to a.await()}")
                    bodyFinished()
                }
            },

            Experiment(
                id = "lazy-async",
                title = "async(start = LAZY)",
                description = "Ленивый async НЕ стартует сразу. Он запустится только при await() (или start()). " +
                    "Смотри: запрос начинается через 1s — когда мы вызвали await().",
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
                description = "Проверим, когда `coroutineScope` возвращает управление. Корутина root вызывает " +
                    "`coroutineScope`, внутри запускает загрузки avatar и orders (avatar дольше), и тело блока сразу " +
                    "кончается — это отмечено точкой.\n" +
                    "Предскажи: когда в логе появится \"после coroutineScope\"?",
            ) {
                scope.launch(name("root")) {
                    watch()
                    log("до coroutineScope")
                    coroutineScope {
                        launch(name("avatar")) {
                            watch()
                            pause(1500)
                        }
                        launch(name("orders")) {
                            watch()
                            pause(1000)
                        }
                        log("тело coroutineScope закончилось")
                        bodyFinished()
                    }
                    log("после coroutineScope")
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
