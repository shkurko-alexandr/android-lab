package shkurko.lab.coroutines.lessons.l04_dispatchers

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.ExperimentAction
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.lesson.Timeline
import shkurko.lab.coroutines.core.lesson.TimelineLanes
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 4: опыты для экрана. Что изучаем — в Dispatchers.kt.

object DispatchersLesson : Lesson(
    number = 4,
    title = "Dispatchers и потоки",
    summary = "Диспетчер решает, на каком потоке выполняется корутина. Default — для вычислений, IO — для " +
        "блокирующих операций, Main — для UI. Цвет полосы на таймлайне — поток.",
) {
    private val cores = Runtime.getRuntime().availableProcessors()

    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "default-cpu",
                title = "Default: вычисления",
                logThreads = true,
                description = "Ядер: $cores. Запускаем ${cores + 2} CPU-задач на Dispatchers.Default. " +
                    "Потоков в Default столько же, сколько ядер, поэтому одновременно работают не больше $cores, " +
                    "остальные ждут в очереди (начнутся позже). Для вычислений это правильно: больше потоков, " +
                    "чем ядер, всё равно не ускорит счёт.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
            ) {
                val cores = Runtime.getRuntime()
                    .availableProcessors()
                logPlain("ядер: $cores")
                repeat(cores + 2) { i ->
                    val name = CoroutineName("task-${i + 1}")
                    scope.launch(Dispatchers.Default + name) {
                        watch()
                        cpuWork(1000)
                    }
                }
            },

            Scenario(
                id = "default-blocking",
                title = "Блокировка в Default",
                logThreads = true,
                description = "${cores + 2} задач ждут файл: Thread.sleep(1000) держит поток, как чтение с диска. " +
                    "«На Default»: потоков столько, сколько ядер ($cores), они спят вместо счёта — задачи идут " +
                    "пачками. «На IO»: до 64 потоков, все идут сразу, ~1 с — Dispatchers.IO рассчитан на такое.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
                actions = listOf(
                    ExperimentAction("На Default") {
                        repeat(cores + 2) { i ->
                            val name = CoroutineName("default-${i + 1}")
                            scope.launch(Dispatchers.Default + name) {
                                watch()
                                blockThread(1000, "чтение файла")
                                log("файл прочитан")
                            }
                        }
                    },
                    ExperimentAction("На IO") {
                        repeat(cores + 2) { i ->
                            val name = CoroutineName("io-${i + 1}")
                            scope.launch(Dispatchers.IO + name) {
                                watch()
                                blockThread(1000, "чтение файла")
                                log("файл прочитан")
                            }
                        }
                    },
                ),
            ),

            Scenario(
                id = "limited-parallelism",
                title = "limitedParallelism",
                logThreads = true,
                description = "Dispatchers.IO.limitedParallelism(2) — \"окно\" не больше 2 потоков. " +
                    "6 задач идут парами. Пригодится, например, чтобы не открывать больше 2 соединений к БД " +
                    "или к слабому серверу.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
            ) {
                val two = Dispatchers.IO.limitedParallelism(2)
                repeat(6) { i ->
                    val name = CoroutineName("task-${i + 1}")
                    scope.launch(two + name) {
                        watch()
                        blockThread(800)
                        log("готово — смотри поток")
                    }
                }
            },

            Scenario(
                id = "main-immediate",
                title = "Main.immediate",
                logThreads = true,
                description = "Числа в логе — порядок строк. launch(Main) ставит корутину в очередь main (\"5\" — " +
                    "последней). Main.immediate видит, что мы уже на main, и выполняет сразу (\"3\") — и так " +
                    "при каждом возобновлении: UI обновится в том же кадре. Так устроен viewModelScope. " +
                    "Чем это не UNDISPATCHED — опыт 4.6.",
                timeline = null,
            ) {
                logPlain("1: перед launch(Main)")
                scope.launch(
                    Dispatchers.Main + CoroutineName("main"),
                ) {
                    log("5: внутри launch(Main)")
                }
                logPlain("2: между launch")
                scope.launch(
                    Dispatchers.Main.immediate +
                        CoroutineName("immediate"),
                ) {
                    log("3: внутри Main.immediate")
                }
                logPlain("4: после Main.immediate")
            },

            Scenario(
                id = "unconfined",
                title = "Unconfined",
                logThreads = true,
                description = "Dispatchers.Unconfined стартует на текущем потоке (main), а после delay продолжает на " +
                    "том, который его разбудил. Здесь это DefaultExecutor — служебный поток таймеров delay, " +
                    "не Dispatchers.Default. Поток выбирает не наш код, поэтому в обычном коде Unconfined не " +
                    "используют.",
                timeline = Timeline(lanes = TimelineLanes.BOTH),
            ) {
                val name = CoroutineName("unconfined")
                scope.launch(Dispatchers.Unconfined + name) {
                    watch()
                    log("старт")
                    pause(500)
                    log("после delay — посмотри на поток")
                }
                // под вопросом: узкий случай
            },

            Scenario(
                id = "immediate-compare",
                title = "Три «сразу»",
                logThreads = true,
                description =
                    "Все три начинают сразу, на main — три блока подряд, — а после delay расходятся. UNDISPATCHED: " +
                        "начать немедленно (успеть подписаться до первого события), дальше — свой диспетчер, worker. " +
                        "Main.immediate: для UI — и после delay main, без лишнего кадра. Unconfined: где " +
                        "разбудили (DefaultExecutor).",
                timeline = Timeline(lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(
                    Dispatchers.Default +
                        CoroutineName("undispatched"),
                    start = CoroutineStart.UNDISPATCHED,
                ) {
                    watch()
                    cpuWork(150)
                    log("до delay")
                    pause(500)
                    cpuWork(150)
                    log("после delay")
                }
                scope.launch(
                    Dispatchers.Main.immediate +
                        CoroutineName("immediate"),
                ) {
                    watch()
                    cpuWork(150)
                    log("до delay")
                    pause(500)
                    cpuWork(150)
                    log("после delay")
                }
                scope.launch(
                    Dispatchers.Unconfined +
                        CoroutineName("unconfined"),
                ) {
                    watch()
                    cpuWork(150)
                    log("до delay")
                    pause(500)
                    cpuWork(150)
                    log("после delay")
                }
            },

            Scenario(
                id = "pipeline",
                title = "Main → IO → Default",
                logThreads = true,
                description = "Реальная загрузка: стартуем на main, читаем файл на IO, парсим на Default, " +
                    "показываем результат на main. Зачем: тяжёлое не держит UI, а смена потока — одна строка " +
                    "withContext. Полоса одной корутины меняет цвет — это смена потоков.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("root")) {
                    watch()
                    log("показываем прогресс")
                    val raw = withContext(Dispatchers.IO) {
                        log("читаем файл")
                        blockThread(700, "чтение файла")
                        "data"
                    }
                    val dto = withContext(Dispatchers.Default) {
                        log("парсим файл")
                        cpuWork(700)
                        raw.uppercase()
                    }
                    log("показываем результат: $dto")
                }
            },

            Scenario(
                id = "shared-pool",
                title = "Один пул Default/IO",
                logThreads = true,
                description = "Default и IO используют один пул потоков worker-N. Переход withContext(Default) → " +
                    "withContext(IO) часто вообще не меняет поток — сравни имена потоков в логе. Польза: " +
                    "лишний withContext(IO) почти ничего не стоит, можно не экономить на нём.",
                timeline = null,
            ) {
                val worker = CoroutineName("worker")
                scope.launch(Dispatchers.Default + worker) {
                    watch()
                    log("на Default")
                    withContext(Dispatchers.IO) { log("на IO") }
                    log("снова на Default")
                }
                // под вопросом: деталь реализации
            },
        )
    }
}
