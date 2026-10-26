package shkurko.lab.coroutines.lessons.l02_builders

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 2: опыты для экрана. Что изучаем — в Builders.kt.

object BuildersLesson : Lesson(
    number = 2,
    title = "Coroutine builders",
    summary = "launch, async/await, coroutineScope, withContext, runBlocking и режимы старта (CoroutineStart).",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        val api = FakeShopApi(tracer)

        listOf(
            Scenario(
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

            Scenario(
                id = "sequential",
                title = "Последовательно 2 с",
                description = "Обычный код внутри корутины выполняется ПОСЛЕДОВАТЕЛЬНО, как в обычной функции. " +
                    "user(), потом orders() — всего ~2 с. Это поведение по умолчанию — и это хорошо: " +
                    "параллельность надо включать явно.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    watch()
                    val dashboard = loadDashboardSequential(api)
                    log("готово: $dashboard")
                }
            },

            Scenario(
                id = "parallel-async",
                title = "async: параллельно",
                description = "async запускает дочернюю корутину и сразу возвращает Deferred (обещание результата). " +
                    "Оба запроса идут одновременно, await() ждёт результат. Итого ~1 с. " +
                    "Обрати внимание: дети вложены под \"screen\".",
            ) {
                scope.launch(CoroutineName("screen")) {
                    watch()
                    val dashboard = suspended("ждёт детей") {
                        loadDashboardParallel(api)
                    }
                    log("готово: $dashboard")
                }
            },

            Scenario(
                id = "lazy-async",
                title = "async(start = LAZY)",
                description = "Ленивый async НЕ стартует сразу. Он запустится только при await() (или start()). " +
                    "Смотри: запрос начинается через 1 с — когда мы вызвали await().",
            ) {
                scope.launch(CoroutineName("screen")) {
                    watch()
                    val lazyUser = async(
                        CoroutineName("lazy user"),
                        start = CoroutineStart.LAZY,
                    ) { api.user() }
                    // async создан, но не запущен
                    log("isActive=${lazyUser.isActive}")
                    pause(1000, "думаю…")
                    log("вызываю await()")
                    val user = suspended("await") { lazyUser.await() }
                    log("user = $user")
                }
            },

            Scenario(
                id = "coroutine-scope-waits",
                title = "coroutineScope ждёт",
                description = "coroutineScope { } — suspend-функция, которая не вернётся, пока не закончатся ВСЕ " +
                    "корутины, запущенные внутри. Строка \"после coroutineScope\" появится только через 1.5 с.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    watch()
                    log("до coroutineScope")
                    coroutineScope {
                        launch(CoroutineName("sync contacts")) {
                            watch()
                            pause(1500)
                        }
                        launch(CoroutineName("sync photos")) {
                            watch()
                            pause(1000)
                        }
                        log("тело готово, дети ещё работают")
                        bodyFinished()
                    }
                    log("после coroutineScope: дети готовы")
                }
            },

            Scenario(
                id = "with-context",
                title = "withContext и поток",
                description = "withContext не создаёт параллельную задачу: он переключает контекст (обычно поток), " +
                    "выполняет блок и ВОЗВРАЩАЕТ результат. Полоса меняет цвет — это другой поток.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    watch()
                    log("на main")
                    val sum = withContext(Dispatchers.Default) {
                        log("считаю на фоне")
                        cpuWork(1000)
                        42
                    }
                    log("снова на main, результат = $sum")
                }
            },

            Scenario(
                id = "run-blocking-main",
                title = "runBlocking на main",
                description = "runBlocking БЛОКИРУЕТ текущий поток, пока корутина внутри не закончится. " +
                    "Вызываем его на main: 2 с интерфейс мёртв (пульс main стоит). runBlocking нужен в main() " +
                    "консольных программ и иногда в мостах к блокирующему коду, но не в Android UI.",
            ) {
                logPlain("runBlocking { delay(2.seconds) } на main")
                runBlocking { delay(2.seconds) }
                logPlain("runBlocking вернулся")
            },

            Scenario(
                id = "start-undispatched",
                title = "Старт: UNDISPATCHED",
                description = "launch(Dispatchers.Main) кладёт корутину в очередь main-потока: сначала " +
                    "доделается текущий код (\"2\"), потом начнётся корутина (\"3\"). " +
                    "Тот же Dispatchers.Main, но start = UNDISPATCHED: корутина выполняется сразу, " +
                    "до первой приостановки (\"4\" перед \"5\").",
            ) {
                scope.launch(
                    CoroutineName("parent"),
                    start = CoroutineStart.UNDISPATCHED,
                ) {
                    watch()
                    val main = Dispatchers.Main
                    log("1: запускаю launch(Main)")
                    launch(main + CoroutineName("dispatched")) {
                        log("3: дочерняя (DEFAULT)")
                    }
                    log("2: строка после launch")
                    pause(300)
                    launch(
                        main + CoroutineName("undispatched"),
                        start = CoroutineStart.UNDISPATCHED,
                    ) {
                        log("4: дочерняя (UNDISPATCHED)")
                    }
                    log("5: строка после launch")
                }
            },
        )
    }
}
