package shkurko.lab.coroutines.lessons.l02_builders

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
import shkurko.lab.coroutines.core.demo.FakeShopApi
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// =================================================================================================
// ЛОГИКА (тесты: BuildersLessonTest.kt)
// =================================================================================================

data class Dashboard(val user: String, val orders: List<String>)

/** Два запроса по очереди: время = сумма (1 с + 1 с). */
suspend fun loadDashboardSequential(api: FakeShopApi): Dashboard {
    val user = api.user()
    val orders = api.orders()
    return Dashboard(user, orders)
}

/**
 * Два запроса параллельно: время = максимум (1 с).
 * coroutineScope создаёт «рамку»: функция не вернётся, пока не закончатся оба async,
 * а если один упадёт — второй будет отменён (structured concurrency, урок 5).
 */
suspend fun loadDashboardParallel(api: FakeShopApi): Dashboard = coroutineScope {
    val user = async(CoroutineName("async user")) { api.user() }
    val orders = async(CoroutineName("async orders")) { api.orders() }
    Dashboard(user.await(), orders.await())
}

// =================================================================================================
// СЦЕНАРИИ
// =================================================================================================

object BuildersLesson : Lesson(
    number = 2,
    title = "Coroutine builders",
    summary = "launch, async/await, coroutineScope, withContext, runBlocking и режимы старта (CoroutineStart).",
    sourcePath = "modules/lessons · l02_builders/",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> {
        val api = FakeShopApi(tracer)

        return listOf(
            Scenario(
                title = "launch → Job",
                description = "launch запускает корутину \"и забывает\": результата нет, возвращается Job — " +
                    "ручка, чтобы ждать (join) или отменить (cancel). Родитель запускает двух детей и ждёт их через join().",
            ) {
                scope.launch(CoroutineName("parent")) {
                    tracer.watch()
                    val a = launch(CoroutineName("child A")) {
                        tracer.watch()
                        tracer.pause(800)
                    }
                    val b = launch(CoroutineName("child B")) {
                        tracer.watch()
                        tracer.pause(1600)
                    }
                    tracer.log("дети запущены. a.isActive=${a.isActive}")
                    tracer.suspended("a.join()") { a.join() }
                    tracer.log("A готов. a.isCompleted=${a.isCompleted}, b.isActive=${b.isActive}")
                    tracer.suspended("b.join()") { b.join() }
                    tracer.log("оба готовы")
                }
            },

            Scenario(
                title = "Последовательно (2 с)",
                description = "Обычный код внутри корутины выполняется ПОСЛЕДОВАТЕЛЬНО, как в обычной функции. " +
                    "user(), потом orders() — всего ~2 с. Это поведение по умолчанию — и это хорошо: " +
                    "параллельность надо включать явно.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    tracer.watch()
                    val dashboard = loadDashboardSequential(api)
                    tracer.log("готово: $dashboard")
                }
            },

            Scenario(
                title = "Параллельно через async (1 с)",
                description = "async запускает дочернюю корутину и сразу возвращает Deferred (обещание результата). " +
                    "Оба запроса идут одновременно, await() ждёт результат. Итого ~1 с. " +
                    "Обрати внимание: дети вложены под \"screen\".",
            ) {
                scope.launch(CoroutineName("screen")) {
                    tracer.watch()
                    val dashboard = loadDashboardParallel(api)
                    tracer.log("готово: $dashboard")
                }
            },

            Scenario(
                title = "async(start = LAZY)",
                description = "Ленивый async НЕ стартует сразу. Он запустится только при await() (или start()). " +
                    "Смотри: запрос начинается через 1 с — когда мы вызвали await().",
            ) {
                scope.launch(CoroutineName("screen")) {
                    tracer.watch()
                    val lazyUser = async(CoroutineName("lazy user"), start = CoroutineStart.LAZY) { api.user() }
                    tracer.log("async создан, но не запущен: isActive=${lazyUser.isActive}")
                    tracer.pause(1000, "думаю…")
                    tracer.log("вызываю await()")
                    val user = tracer.suspended("await") { lazyUser.await() }
                    tracer.log("user = $user")
                }
            },

            Scenario(
                title = "coroutineScope ждёт детей",
                description = "coroutineScope { } — suspend-функция, которая не вернётся, пока не закончатся ВСЕ " +
                    "корутины, запущенные внутри. Строка \"после coroutineScope\" появится только через 1.5 с.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    tracer.watch()
                    tracer.log("до coroutineScope")
                    coroutineScope {
                        launch(CoroutineName("sync contacts")) {
                            tracer.watch()
                            tracer.pause(1500)
                        }
                        launch(CoroutineName("sync photos")) {
                            tracer.watch()
                            tracer.pause(1000)
                        }
                        tracer.log("тело coroutineScope закончилось, но дети ещё работают")
                        tracer.bodyFinished()
                    }
                    tracer.log("после coroutineScope — все дети готовы")
                }
            },

            Scenario(
                title = "withContext: \"сходить\" на другой поток",
                description = "withContext не создаёт параллельную задачу: он переключает контекст (обычно поток), " +
                    "выполняет блок и ВОЗВРАЩАЕТ результат. Включи \"Цвет по потокам\" — полоса меняет цвет.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    tracer.watch()
                    tracer.log("на main")
                    val sum = withContext(Dispatchers.Default) {
                        tracer.log("считаю на фоне")
                        tracer.cpuWork(1000)
                        42
                    }
                    tracer.log("снова на main, результат = $sum")
                }
            },

            Scenario(
                title = "runBlocking на main — НЕ делай так",
                description = "runBlocking БЛОКИРУЕТ текущий поток, пока корутина внутри не закончится. " +
                    "Вызываем его на main: 2 с интерфейс мёртв (индикатор замер). runBlocking нужен в main() " +
                    "консольных программ и иногда в мостах к блокирующему коду, но не в Android UI.",
            ) {
                tracer.logPlain("вызываю runBlocking { delay(2000) } на main")
                runBlocking { delay(2000) }
                tracer.logPlain("runBlocking вернулся")
            },

            Scenario(
                title = "Порядок старта: DEFAULT vs UNDISPATCHED",
                description = "launch(Dispatchers.Main) кладёт корутину в очередь main-потока: сначала " +
                    "доделается текущий код (\"2\"), потом начнётся корутина (\"3\"). " +
                    "Тот же Dispatchers.Main, но start = UNDISPATCHED: корутина выполняется сразу, " +
                    "до первой приостановки (\"4\" перед \"5\").",
            ) {
                scope.launch(CoroutineName("parent"), start = CoroutineStart.UNDISPATCHED) {
                    tracer.watch()
                    tracer.log("1: запускаю launch(Dispatchers.Main)")
                    launch(Dispatchers.Main + CoroutineName("dispatched")) { tracer.log("3: дочерняя (DEFAULT)") }
                    tracer.log("2: строка после launch")
                    tracer.pause(300)
                    launch(Dispatchers.Main + CoroutineName("undispatched"), start = CoroutineStart.UNDISPATCHED) {
                        tracer.log("4: дочерняя (UNDISPATCHED)")
                    }
                    tracer.log("5: строка после launch")
                }
            },
        )
    }
}
