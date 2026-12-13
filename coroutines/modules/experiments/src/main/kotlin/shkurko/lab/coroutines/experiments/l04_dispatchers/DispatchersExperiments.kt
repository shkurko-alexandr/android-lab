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
import shkurko.lab.coroutines.core.engine.trace.name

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
                id = "default-busy",
                title = "Чтение и фильтры",
                logThreads = true,
                description = "Проверим, что станет с фильтрами, если блокирующие чтения займут `Default`. Чтения " +
                    "фото read-N — по одному на ядро, каждое блокирует поток на 1s. Следом на `Default` — два " +
                    "фильтра blur-N по 0.5s. Дорожки на таймлайне — потоки.\n" +
                    "Предскажи: через сколько будут готовы фильтры?",
                timeline = Timeline(startWindow = 2.seconds, lanes = TimelineLanes.THREADS),
            ) {
                val cores = Runtime.getRuntime()
                    .availableProcessors()
                logPlain("ядер: $cores")
                repeat(cores) { i ->
                    val n = name("read", i)
                    scope.launch(Dispatchers.Default + n) {
                        watch()
                        blockThread(1000, "чтение фото")
                        log("фото прочитано")
                    }
                }
                repeat(2) { i ->
                    val n = name("blur", i)
                    scope.launch(Dispatchers.Default + n) {
                        watch()
                        blur(500)
                        log("фильтр готов")
                    }
                }
            },

            Experiment(
                id = "reads-on-io",
                title = "Чтение уходит на IO",
                logThreads = true,
                description = "Проверим, помогут ли фильтрам чтения на `IO`. Те же чтения read-N и те же фильтры " +
                    "blur-N, но чтения теперь на `Dispatchers.IO`, а фильтры остались на `Default`. Дорожки на " +
                    "таймлайне — потоки.\n" +
                    "Предскажи: через сколько будут готовы фильтры на этот раз?",
                timeline = Timeline(startWindow = 2.seconds, lanes = TimelineLanes.THREADS),
            ) {
                val cores = Runtime.getRuntime()
                    .availableProcessors()
                repeat(cores) { i ->
                    val n = name("read", i)
                    scope.launch(Dispatchers.IO + n) {
                        watch()
                        blockThread(1000, "чтение фото")
                        log("фото прочитано")
                    }
                }
                repeat(2) { i ->
                    val n = name("blur", i)
                    scope.launch(Dispatchers.Default + n) {
                        watch()
                        blur(500)
                        log("фильтр готов")
                    }
                }
            },

            Experiment(
                id = "limited-parallelism",
                title = "Восемь фото, окно 2",
                logThreads = true,
                description = "Сравним, как окно в 2 потока держит блокирующую и suspend-отправку. Восемь фото " +
                    "photo-N уходят через окно `limitedParallelism(2)`, отправка — 0.5s. «Блокирующая» ждёт через " +
                    "`Thread.sleep`, «Suspend» — через `delay`. Дорожки — корутины.\n" +
                    "Предскажи: за сколько уйдут все восемь в каждом варианте?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("Блокирующая") {
                        // Thread.sleep держит поток всё ожидание
                        val twoThreads = Dispatchers.IO
                            .limitedParallelism(2)
                        repeat(8) { i ->
                            scope.launch(
                                twoThreads + name("photo", i),
                            ) {
                                watch()
                                blockThread(500, "sdk.upload")
                                log("отправлено")
                            }
                        }
                    },
                    ExperimentStep("Suspend") {
                        // delay на ожидании отпускает поток
                        val twoThreads = Dispatchers.IO
                            .limitedParallelism(2)
                        repeat(8) { i ->
                            scope.launch(
                                twoThreads + name("photo", i),
                            ) {
                                watch()
                                pause(500, "api.upload")
                                log("отправлено")
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "main-immediate",
                title = "Кнопка «Отправить»",
                logThreads = true,
                description = "Проверим, когда начнётся корутина на `Dispatchers.Main`, если `launch` уже на " +
                    "главном потоке: сразу или после обработчика. Обработчик кнопки «Отправить» запускает " +
                    "корутину send: она показывает спиннер и отправляет фото.\n" +
                    "Предскажи: в каком порядке выйдут строки?",
                timeline = null,
            ) {
                logPlain("нажали «Отправить»")
                scope.launch(
                    Dispatchers.Main + name("send"),
                ) {
                    watch()
                    log("показываю спиннер")
                    pause(500, "api.upload") // отправка
                    log("отправлено")
                }
                logPlain("обработчик закончился")
            },

            Experiment(
                id = "immediate-after-pause",
                title = "Кнопка на immediate",
                logThreads = true,
                description = "Проверим, что меняет `Dispatchers.Main.immediate` — до паузы и после неё. Тот же " +
                    "обработчик кнопки «Отправить», но корутина send — на `Main.immediate`.\n" +
                    "Предскажи: в каком порядке выйдут четыре строки на этот раз?",
                timeline = null,
            ) {
                logPlain("нажали «Отправить»")
                scope.launch(
                    Dispatchers.Main.immediate +
                        name("send"),
                ) {
                    watch()
                    log("показываю спиннер")
                    pause(500, "api.upload") // отправка
                    log("отправлено")
                }
                logPlain("обработчик закончился")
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
                description = "Проверим, на каком потоке идёт корутина в `withContext` и после него. Корутина editor " +
                    "из scope экрана читает фото в `withContext(IO)`, фильтрует в `withContext(Default)` и " +
                    "показывает результат. Потоки `IO` и `Default` в логе — worker-N.\n" +
                    "Предскажи: какие строки окажутся на main, а какие — на фоне?",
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
                        blur(700)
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
