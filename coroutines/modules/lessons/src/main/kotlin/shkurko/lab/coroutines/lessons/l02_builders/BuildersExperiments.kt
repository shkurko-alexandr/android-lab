package shkurko.lab.coroutines.lessons.l02_builders

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 2: опыты для экрана. Что изучаем — в Builders.kt.

object BuildersExperiments : ExperimentTopic(
    number = 2,
    title = "Coroutine builders",
    summary = "launch, async/await, coroutineScope, withContext, runBlocking и режимы старта (CoroutineStart).",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        val api = FakeShopApi(tracer)

        listOf(
            Experiment(
                id = "launch-job",
                title = "launch → Job",
                description = "launch запускает корутину \"и забывает\": результата нет, возвращается Job — " +
                    "ручка, чтобы ждать (join) или отменить (cancel). Родитель запускает двух детей и ждёт их через join().",
            ) {
                scope.launch(CoroutineName("parent")) {
                    watch()
                    val a = launch(CoroutineName("child A")) {
                        watch()
                        pause(800)
                    }
                    val b = launch(CoroutineName("child B")) {
                        watch()
                        pause(1600)
                    }
                    log("запущены: a.isActive=${a.isActive}")
                    suspended("a.join()") { a.join() }
                    log("A: isCompleted=${a.isCompleted}")
                    log("B: isActive=${b.isActive}")
                    suspended("b.join()") { b.join() }
                    log("оба готовы")
                }
            },

            Experiment(
                id = "sequential",
                title = "По очереди и async",
                description = "«Последовательно»: код в корутине идёт по порядку — user(), потом orders(), ~2 с. " +
                    "Запрос — ожидание сети: корутина приостановлена (пунктир), поток свободен. " +
                    "«Параллельно»: async запускает оба запроса сразу, await() ждёт результаты — ~1 с, " +
                    "дети вложены под \"root\".",
                timeline = Timeline(TimelineMode.COMPARE, startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("Последовательно") {
                        // api: запрос 1 с, в логе → ушёл, ← пришёл
                        scope.launch(CoroutineName("root")) {
                            watch()
                            val dashboard = loadDashboardSequential(api)
                            log("готово: $dashboard")
                        }
                    },
                    ExperimentStep("Параллельно") {
                        scope.launch(CoroutineName("root")) {
                            watch()
                            val dashboard = suspended("ждёт детей") {
                                loadDashboardParallel(api)
                            }
                            log("готово: $dashboard")
                        }
                    },
                ),
            ),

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
                        launch(CoroutineName("contacts")) {
                            watch()
                            pause(1500)
                        }
                        launch(CoroutineName("photos")) {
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
