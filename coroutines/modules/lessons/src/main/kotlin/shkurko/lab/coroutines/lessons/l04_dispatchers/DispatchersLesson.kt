package shkurko.lab.coroutines.lessons.l04_dispatchers

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.DispatcherProvider
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// =================================================================================================
// ЛОГИКА (тесты: DispatchersLessonTest.kt)
// =================================================================================================

/**
 * Пример main-safe класса: сам решает, на каком диспетчере выполнять каждую часть работы.
 * Вызывающий код (например, ViewModel на main) просто пишет `generator.generate(path)`.
 *
 * Диспетчеры приходят снаружи (DispatcherProvider) → в тестах подставим тестовый.
 */
class ReportGenerator(private val dispatchers: DispatcherProvider) {

    suspend fun generate(fileContent: () -> String): String {
        val raw = withContext(dispatchers.io) { fileContent() } // блокирующее чтение — на IO
        return withContext(dispatchers.default) {
            // вычисления — на Default
            raw.lines().filter { it.isNotBlank() }.joinToString(" | ") { it.trim().uppercase() }
        }
    }
}

/**
 * Сколько задач реально выполнялось одновременно на [dispatcher].
 * Каждая задача блокирует поток на [blockMs] — так проще всего увидеть лимит потоков.
 */
suspend fun measureMaxParallelism(dispatcher: CoroutineDispatcher, tasks: Int, blockMs: Long): Int {
    val running = AtomicInteger()
    val max = AtomicInteger()
    coroutineScope {
        repeat(tasks) {
            launch(dispatcher) {
                val now = running.incrementAndGet()
                max.accumulateAndGet(now, ::maxOf)
                Thread.sleep(blockMs)
                running.decrementAndGet()
            }
        }
    }
    return max.get()
}

// =================================================================================================
// СЦЕНАРИИ
// =================================================================================================

object DispatchersLesson : Lesson(
    number = 4,
    title = "Dispatchers и потоки",
    summary = "Диспетчер решает, на каком потоке выполняется корутина. Default — для вычислений, IO — для " +
        "блокирующих операций, Main — для UI. Здесь таймлайн красит отрезки по потокам.",
    sourcePath = "modules/lessons · l04_dispatchers/",
    colorByThread = true,
) {
    private val cores = Runtime.getRuntime().availableProcessors()

    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = listOf(
        Scenario(
            title = "Default: вычисления",
            description = "Ядер: $cores. Запускаем ${cores + 2} CPU-задач на Dispatchers.Default. " +
                "Потоков в Default столько же, сколько ядер, поэтому одновременно работают не больше $cores, " +
                "остальные ждут в очереди (начнутся позже). Для вычислений это правильно: больше потоков, " +
                "чем ядер, всё равно не ускорит счёт.",
        ) {
            tracer.logPlain("availableProcessors = $cores")
            repeat(cores + 2) { i ->
                scope.launch(Dispatchers.Default + CoroutineName("cpu-$i")) {
                    tracer.watch()
                    tracer.cpuWork(1000)
                }
            }
        },

        Scenario(
            title = "Блокировка в Default — плохо",
            description = "12 задач, каждая делает Thread.sleep(1000) (имитация блокирующего I/O) на Default. " +
                "Потоки Default спят вместо работы, задачи идут пачками по $cores. " +
                "Так можно \"уронить\" производительность всего приложения: Default общий для всех.",
        ) {
            repeat(12) { i ->
                scope.launch(Dispatchers.Default + CoroutineName("io-$i")) {
                    tracer.watch()
                    tracer.blockThread(1000, "блокирующий I/O")
                }
            }
        },

        Scenario(
            title = "…а на IO — нормально",
            description = "Те же 12 блокирующих задач на Dispatchers.IO. В IO до 64 потоков (или больше, если " +
                "ядер много) — все задачи идут одновременно, ~1 с. IO рассчитан на то, что потоки будут спать.",
        ) {
            repeat(12) { i ->
                scope.launch(Dispatchers.IO + CoroutineName("io-$i")) {
                    tracer.watch()
                    tracer.blockThread(1000, "блокирующий I/O")
                }
            }
        },

        Scenario(
            title = "limitedParallelism(2)",
            description = "Dispatchers.IO.limitedParallelism(2) — \"окно\" не больше 2 потоков. " +
                "6 задач идут парами. Пригодится, например, чтобы не открывать больше 2 соединений к БД " +
                "или к слабому серверу.",
        ) {
            val twoAtATime = Dispatchers.IO.limitedParallelism(2)
            repeat(6) { i ->
                scope.launch(twoAtATime + CoroutineName("task-$i")) {
                    tracer.watch()
                    tracer.blockThread(800)
                }
            }
        },

        Scenario(
            title = "Main vs Main.immediate",
            description = "Мы на main-потоке. launch(Dispatchers.Main) ставит корутину в очередь — она начнётся " +
                "после текущего кода. Main.immediate видит, что мы уже на main, и выполняет корутину сразу. " +
                "Поэтому viewModelScope использует Main.immediate: меньше лишних \"прыжков\".",
        ) {
            tracer.logPlain("A: перед launch(Main)")
            scope.launch(Dispatchers.Main + CoroutineName("main")) { tracer.log("C: внутри launch(Main)") }
            tracer.logPlain("B: после launch(Main)")
            tracer.logPlain("D: перед launch(Main.immediate)")
            scope.launch(Dispatchers.Main.immediate + CoroutineName("immediate")) {
                tracer.log("E: внутри launch(Main.immediate)")
            }
            tracer.logPlain("F: после launch(Main.immediate)")
        },

        Scenario(
            title = "Unconfined — \"где проснулся, там и живу\"",
            description = "Dispatchers.Unconfined стартует на текущем потоке (main), а после delay продолжает на " +
                "том потоке, который его разбудил (DefaultExecutor). Поток непредсказуем, поэтому в обычном коде " +
                "Unconfined не используют.",
        ) {
            scope.launch(Dispatchers.Unconfined + CoroutineName("unconfined")) {
                tracer.watch()
                tracer.log("старт")
                tracer.pause(500)
                tracer.log("после delay — посмотри на поток")
            }
        },

        Scenario(
            title = "Типичный конвейер Main → IO → Default → Main",
            description = "Как выглядит реальная загрузка: стартуем на main, читаем файл на IO, парсим на Default, " +
                "показываем результат на main. Полоса одной корутины меняет цвет — это смена потоков.",
        ) {
            scope.launch(CoroutineName("screen")) {
                tracer.watch()
                tracer.log("показываю прогресс")
                val raw = withContext(Dispatchers.IO) {
                    tracer.log("читаю файл")
                    tracer.blockThread(700, "чтение файла")
                    "data"
                }
                val parsed = withContext(Dispatchers.Default) {
                    tracer.log("парсю")
                    tracer.cpuWork(700)
                    raw.uppercase()
                }
                tracer.log("показываю результат: $parsed")
            }
        },

        Scenario(
            title = "Default и IO — общий пул",
            description = "Default и IO используют один пул потоков worker-N. Переход withContext(Default) → " +
                "withContext(IO) часто вообще не меняет поток — переключение \"дешёвое\". Сравни имена потоков в логе.",
        ) {
            scope.launch(Dispatchers.Default + CoroutineName("worker")) {
                tracer.watch()
                tracer.log("на Default")
                withContext(Dispatchers.IO) { tracer.log("на IO") }
                tracer.log("снова на Default")
            }
        },
    )
}
