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
import shkurko.lab.coroutines.core.engine.trace.title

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
                description =
                    "Корутина на main. Сначала delay(1 с) — пульс main идёт: корутина ждёт, поток свободен. " +
                        "Потом runBlocking { delay(1 с) } — пульс стоит: delay внутри отпускает поток, но сам " +
                        "runBlocking держит main, пока блок не кончится.",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(title("button")) {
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
                description = "launch возвращает Job — ручку корутины. Загрузка \"orders\" идёт 0,8 с, \"avatar\" — " +
                    "3 с. \"button\" держит оба Job: ждёт orders через join(), потом отменяет avatar через " +
                    "cancel(). В логе — isActive и isCompleted до и после.",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                val orders = scope.launch(title("orders")) {
                    watch()
                    pause(800)
                }
                val avatar = scope.launch(title("avatar")) {
                    watch()
                    pause(3000)
                }
                scope.launch(title("button")) {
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
                description = "«По очереди»: код в корутине идёт по порядку — avatar(), потом orders(), ~2 с. " +
                    "Запрос — ожидание сети: корутина приостановлена (пунктир), поток свободен. " +
                    "«Вместе»: async запускает оба запроса сразу, await() ждёт результаты — ~1 с, " +
                    "дети вложены под \"root\".",
                timeline = Timeline(TimelineMode.COMPARE, startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("По очереди") {
                        // api: запрос 1 с, в логе → ушёл, ← пришёл
                        scope.launch(title("root")) {
                            watch()
                            val avatar = api.avatar(id)
                            val orders = api.orders(id)
                            log("готово: $avatar, $orders")
                        }
                    },
                    ExperimentStep("Вместе") {
                        scope.launch(title("root")) {
                            watch()
                            val avatar = async(title("avatar")) {
                                api.avatar(id)
                            }
                            val orders = async(title("orders")) {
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
                description = "Без сети аватарка падает через 0,5 с. \"whole\" ловит ошибку вокруг " +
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
                scope.launch(title("root")) {
                    watch()
                    log("до coroutineScope")
                    coroutineScope {
                        launch(title("avatar")) {
                            watch()
                            pause(1500)
                        }
                        launch(title("orders")) {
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
