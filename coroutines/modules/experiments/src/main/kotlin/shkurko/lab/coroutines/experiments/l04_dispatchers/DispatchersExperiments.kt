package shkurko.lab.coroutines.experiments.l04_dispatchers

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes

// Урок 4: опыты для экрана. Что изучаем — в Dispatchers.kt.

val dispatchersExperiments = ExperimentTopic(
    number = 4,
    title = "Dispatchers и потоки",
    summary = "Диспетчер решает, на каком потоке выполняется корутина. Default — для вычислений, IO — для " +
        "блокирующих операций, Main — для UI. Цвет полосы на таймлайне — поток.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "default-cpu",
                title = "Фильтры и ядра",
                logThreads = true,
                description = "Фото на 2 больше, чем ядер. Фильтр каждого считает 1 с на Dispatchers.Default — его " +
                    "изображает cpuWork(1000). Дорожки на таймлайне — потоки. Когда будет готов фильтр каждого " +
                    "фото? Предскажи и запусти.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
            ) {
                val cores = Runtime.getRuntime()
                    .availableProcessors()
                logPlain("ядер: $cores")
                repeat(cores + 2) { i ->
                    val name = CoroutineName("photo-${i + 1}")
                    scope.launch(Dispatchers.Default + name) {
                        watch()
                        cpuWork(1000)
                        log("фильтр готов")
                    }
                }
            },

            Experiment(
                id = "default-blocking",
                title = "Чтение фото",
                logThreads = true,
                description = "Столько же фото теперь не считаются, а читаются с диска: чтение изображает " +
                    "Thread.sleep(1000) — блокирующий вызов. За сколько прочитаются все фото на Default и за " +
                    "сколько — на IO? Предскажи и запусти оба шага.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
                steps = listOf(
                    ExperimentStep("На Default") {
                        repeat(cores + 2) { i ->
                            val name = CoroutineName("photo-${i + 1}")
                            scope.launch(Dispatchers.Default + name) {
                                watch()
                                blockThread(1000, "чтение фото")
                                log("фото прочитано")
                            }
                        }
                    },
                    ExperimentStep("На IO") {
                        repeat(cores + 2) { i ->
                            val name = CoroutineName("photo-${i + 1}")
                            scope.launch(Dispatchers.IO + name) {
                                watch()
                                blockThread(1000, "чтение фото")
                                log("фото прочитано")
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "limited-parallelism",
                title = "Шесть фото, окно 3",
                logThreads = true,
                description = "Шесть фото отправляет блокирующая библиотека — её изображает Thread.sleep(800) — " +
                    "через окно в 3 потока. Дорожки на таймлайне — потоки. За сколько уйдут все шесть? " +
                    "Предскажи и запусти.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
            ) {
                val three = Dispatchers.IO.limitedParallelism(3)
                repeat(6) { i ->
                    val name = CoroutineName("photo-${i + 1}")
                    scope.launch(three + name) {
                        watch()
                        blockThread(800, "sdk.upload")
                        log("отправлено")
                    }
                }
            },

            Experiment(
                id = "main-immediate",
                title = "launch(Main) на main",
                logThreads = true,
                description = "Код уже идёт на main и запускает корутину на Dispatchers.Main. Что окажется в " +
                    "логе раньше: строка из корутины или строка после launch? Предскажи и запусти.",
                timeline = null,
            ) {
                logPlain("перед launch(Main)")
                scope.launch(
                    Dispatchers.Main + CoroutineName("refresh"),
                ) {
                    log("внутри launch(Main)")
                }
                logPlain("после launch(Main)")
            },

            Experiment(
                id = "immediate-after-pause",
                title = "immediate и пауза",
                logThreads = true,
                description = "Тот же код на main, но корутина — на Dispatchers.Main.immediate, а внутри — пауза. " +
                    "В каком порядке выйдут четыре строки? Предскажи и запусти.",
                timeline = null,
            ) {
                logPlain("перед launch")
                scope.launch(
                    Dispatchers.Main.immediate +
                        CoroutineName("immediate"),
                ) {
                    watch()
                    log("старт")
                    pause(500)
                    log("после паузы")
                }
                logPlain("после launch")
            },

            Experiment(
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

            Experiment(
                id = "immediate-compare",
                title = "Три «сразу»",
                logThreads = true,
                description =
                    "Все три начинают сразу, на main — без очереди, — а после delay расходятся. UNDISPATCHED: " +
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
                    log("до delay")
                    pause(500)
                    log("после delay")
                }
                scope.launch(
                    Dispatchers.Main.immediate +
                        CoroutineName("immediate"),
                ) {
                    watch()
                    log("до delay")
                    pause(500)
                    log("после delay")
                }
                scope.launch(
                    Dispatchers.Unconfined +
                        CoroutineName("unconfined"),
                ) {
                    watch()
                    log("до delay")
                    pause(500)
                    log("после delay")
                }
            },

            Experiment(
                id = "pipeline",
                title = "Фото с фильтром",
                logThreads = true,
                description = "Корутина \"editor\" запущена в scope экрана: читает фото в withContext(IO), " +
                    "накладывает фильтр в withContext(Default) и показывает результат. Фоновые потоки IO и " +
                    "Default в логе называются одинаково — worker-N. Какие из четырёх строк лога окажутся " +
                    "на main, а какие — на фоновом? Предскажи и запусти.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("editor")) {
                    watch()
                    log("показываю прогресс")
                    val photo = withContext(Dispatchers.IO) {
                        log("читаю фото")
                        blockThread(700, "чтение файла")
                        "photo.jpg"
                    }
                    val done = withContext(
                        Dispatchers.Default,
                    ) {
                        log("накладываю фильтр")
                        cpuWork(700)
                        "$photo + фильтр"
                    }
                    log("показываю: $done")
                }
            },

            Experiment(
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

private val cores =
    Runtime.getRuntime().availableProcessors()
