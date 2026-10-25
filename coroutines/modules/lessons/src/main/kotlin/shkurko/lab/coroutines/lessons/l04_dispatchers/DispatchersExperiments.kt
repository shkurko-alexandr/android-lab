package shkurko.lab.coroutines.lessons.l04_dispatchers

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 4: опыты для экрана. Что изучаем — в Dispatchers.kt.

object DispatchersLesson : Lesson(
    number = 4,
    title = "Dispatchers и потоки",
    summary = "Диспетчер решает, на каком потоке выполняется корутина. Default — для вычислений, IO — для " +
        "блокирующих операций, Main — для UI. Здесь таймлайн красит отрезки по потокам.",
    colorByThread = true,
) {
    private val cores = Runtime.getRuntime().availableProcessors()

    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "default-cpu",
                title = "Default: вычисления",
                description = "Ядер: $cores. Запускаем ${cores + 2} CPU-задач на Dispatchers.Default. " +
                    "Потоков в Default столько же, сколько ядер, поэтому одновременно работают не больше $cores, " +
                    "остальные ждут в очереди (начнутся позже). Для вычислений это правильно: больше потоков, " +
                    "чем ядер, всё равно не ускорит счёт.",
            ) {
                logPlain("availableProcessors = $cores")
                repeat(cores + 2) { i ->
                    val name = CoroutineName("cpu-$i")
                    scope.launch(Dispatchers.Default + name) {
                        watch()
                        cpuWork(1000)
                    }
                }
            },

            Scenario(
                id = "default-blocking",
                title = "Блокировка в Default",
                description = "12 задач, каждая делает Thread.sleep(1000) (имитация блокирующего I/O) на Default. " +
                    "Потоки Default спят вместо работы, задачи идут пачками по $cores. " +
                    "Так можно \"уронить\" производительность всего приложения: Default общий для всех.",
            ) {
                repeat(12) { i ->
                    val name = CoroutineName("io-$i")
                    scope.launch(Dispatchers.Default + name) {
                        watch()
                        blockThread(1000, "блокирующий I/O")
                    }
                }
            },

            Scenario(
                id = "io-blocking",
                title = "…а на IO — нормально",
                description = "Те же 12 блокирующих задач на Dispatchers.IO. В IO до 64 потоков (или больше, если " +
                    "ядер много) — все задачи идут одновременно, ~1 с. IO рассчитан на то, что потоки будут спать.",
            ) {
                repeat(12) { i ->
                    val name = CoroutineName("io-$i")
                    scope.launch(Dispatchers.IO + name) {
                        watch()
                        blockThread(1000, "блокирующий I/O")
                    }
                }
            },

            Scenario(
                id = "limited-parallelism",
                title = "limitedParallelism(2)",
                description = "Dispatchers.IO.limitedParallelism(2) — \"окно\" не больше 2 потоков. " +
                    "6 задач идут парами. Пригодится, например, чтобы не открывать больше 2 соединений к БД " +
                    "или к слабому серверу.",
            ) {
                val two = Dispatchers.IO.limitedParallelism(2)
                repeat(6) { i ->
                    val name = CoroutineName("task-$i")
                    scope.launch(two + name) {
                        watch()
                        blockThread(800)
                    }
                }
            },

            Scenario(
                id = "main-immediate",
                title = "Main vs Main.immediate",
                description = "Мы на main-потоке. launch(Dispatchers.Main) ставит корутину в очередь — она начнётся " +
                    "после текущего кода. Main.immediate видит, что мы уже на main, и выполняет корутину сразу. " +
                    "Поэтому viewModelScope использует Main.immediate: меньше лишних \"прыжков\".",
            ) {
                logPlain("A: перед launch(Main)")
                scope.launch(
                    Dispatchers.Main + CoroutineName("main"),
                ) {
                    log("C: внутри launch(Main)")
                }
                logPlain("B: после launch(Main)")
                logPlain("D: перед launch(Main.immediate)")
                scope.launch(
                    Dispatchers.Main.immediate +
                        CoroutineName("immediate"),
                ) {
                    log("E: внутри launch(Main.immediate)")
                }
                logPlain("F: после launch(Main.immediate)")
            },

            Scenario(
                id = "unconfined",
                title = "Unconfined",
                description = "Dispatchers.Unconfined стартует на текущем потоке (main), а после delay продолжает на " +
                    "том потоке, который его разбудил (DefaultExecutor). Поток непредсказуем, поэтому в обычном коде " +
                    "Unconfined не используют.",
            ) {
                val name = CoroutineName("unconfined")
                scope.launch(Dispatchers.Unconfined + name) {
                    watch()
                    log("старт")
                    pause(500)
                    log("после delay — посмотри на поток")
                }
            },

            Scenario(
                id = "pipeline",
                title = "Main → IO → Default",
                description = "Как выглядит реальная загрузка: стартуем на main, читаем файл на IO, парсим на " +
                    "Default, " +
                    "показываем результат на main. Полоса одной корутины меняет цвет — это смена потоков.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    watch()
                    log("показываю прогресс")
                    val raw = withContext(Dispatchers.IO) {
                        log("читаю файл")
                        blockThread(700, "чтение файла")
                        "data"
                    }
                    val dto = withContext(Dispatchers.Default) {
                        log("парсю")
                        cpuWork(700)
                        raw.uppercase()
                    }
                    log("показываю результат: $dto")
                }
            },

            Scenario(
                id = "shared-pool",
                title = "Default и IO: один пул",
                description = "Default и IO используют один пул потоков worker-N. Переход withContext(Default) → " +
                    "withContext(IO) часто вообще не меняет поток — переключение \"дешёвое\". Сравни имена " +
                    "потоков в логе.",
            ) {
                val worker = CoroutineName("worker")
                scope.launch(Dispatchers.Default + worker) {
                    watch()
                    log("на Default")
                    withContext(Dispatchers.IO) { log("на IO") }
                    log("снова на Default")
                }
            },
        )
    }
}
