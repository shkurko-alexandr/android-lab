package shkurko.lab.coroutines.experiments.l09_shared

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantLock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 9: опыты для экрана. Что изучаем — в SharedState.kt.

val sharedStateExperiments = ExperimentTopic(
    number = 9,
    title = "Общее состояние: Mutex, atomic",
    summary = "Корутины на разных потоках, которые меняют одно поле, теряют обновления. Три починки: " +
        "Mutex, atomic и один поток (thread confinement). И чем Mutex лучше synchronized.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "race",
                title = "Гонка на счётчике",
                logThreads = true,
                description = RACE,
            ) {
                var count = 0
                val jobs = workers(scope, Dispatchers.Default) {
                    repeat(10) {
                        blur((30..70).random().milliseconds)
                        val read = count // count++, растянутый
                        holdThread(10.milliseconds)
                        count = read + 1
                    }
                }
                logTotal(scope, jobs) { count }
            },

            Experiment(
                id = "token-race",
                title = "Токен четыре раза",
                description = TOKEN_RACE,
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                var saved: String? = null
                repeat(4) { i ->
                    scope.launch(name("upload-${i + 1}")) {
                        watch()
                        if (saved == null) { // проверить
                            log("токена нет, иду на сервер")
                            saved = api.token() // сделать
                        }
                        log("токен есть, отправляю")
                    }
                }
            },

            Experiment(
                id = "atomic",
                title = "Счётчик на atomic",
                logThreads = true,
                description = ATOMIC,
            ) {
                val count = AtomicInteger()
                val jobs = workers(scope, Dispatchers.Default) {
                    repeat(10) {
                        blur((30..70).random().milliseconds)
                        count.incrementAndGet()
                    }
                }
                logTotal(scope, jobs) { count.get() }
            },

            Experiment(
                id = "one-thread",
                title = "Один поток",
                logThreads = true,
                description = ONE_THREAD,
            ) {
                val single = Dispatchers.Default
                    .limitedParallelism(1)
                var count = 0
                val jobs = workers(scope, Dispatchers.Default) {
                    repeat(10) {
                        blur((30..70).random().milliseconds)
                        withContext(single) {
                            val read = count
                            holdThread(10.milliseconds)
                            count = read + 1
                        }
                    }
                }
                logTotal(scope, jobs) { count }
            },

            Experiment(
                id = "mutex",
                title = "Mutex против lock",
                logThreads = true,
                description = MUTEX,
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
                steps = listOf(
                    ExperimentStep("Mutex") {
                        var count = 0
                        val mutex = Mutex()
                        val jobs = workers(scope, Dispatchers.Default) {
                            repeat(10) {
                                mutex.withLock {
                                    val read = count
                                    holdThread(50.milliseconds)
                                    count = read + 1
                                }
                            }
                        }
                        logTotal(scope, jobs) { count }
                    },
                    ExperimentStep("ReentrantLock") {
                        var count = 0
                        val lock = ReentrantLock()
                        val jobs = workers(scope, Dispatchers.Default) {
                            repeat(10) {
                                blocking("lock()") { lock.lock() }
                                try {
                                    val read = count
                                    holdThread(50.milliseconds)
                                    count = read + 1
                                } finally {
                                    lock.unlock()
                                }
                            }
                        }
                        logTotal(scope, jobs) { count }
                    },
                ),
            ),

            Experiment(
                id = "nested-lock",
                title = "withLock дважды",
                description = "Mutex не реентерабельный: корутина взяла замок и просит его снова — " +
                    "и ждёт сама себя вечно, пунктир не кончается. «Отменить всё»: lock() отменяемый, " +
                    "корутина завершится ✕.",
                timeline = Timeline(TimelineMode.CHRONOLOGY),
                steps = listOf(
                    ExperimentStep("Запустить") {
                        val mutex = Mutex()
                        scope.launch(name("twice")) {
                            watch()
                            mutex.withLock {
                                log("взял замок, прошу ещё раз")
                                suspended("lock") {
                                    mutex.withLock { log("не дойдём") }
                                }
                            }
                        }
                    },
                    ExperimentStep("Отменить всё", cancels = true) {
                        scope.coroutineContext.cancelChildren()
                    },
                ),
            ),

            Experiment(
                id = "immutable-snapshot",
                title = "Неизменяемый снимок",
                description = SNAPSHOT,
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("Изменяемый") {
                        val feed = MutableFeed()
                        repeat(6) { feed.add("пост $it") }
                        val reader = name("reader")
                        scope.launch(Dispatchers.Default + reader) {
                            watch()
                            val posts = feed.posts
                            posts.forEach { blur(100.milliseconds) }
                            log("прочитал все")
                        }
                        writer(scope) { feed.add(it) }
                    },
                    ExperimentStep("Неизменяемый") {
                        val feed = SnapshotFeed()
                        repeat(6) { feed.add("пост $it") }
                        val reader = name("reader")
                        scope.launch(Dispatchers.Default + reader) {
                            watch()
                            val posts = feed.posts
                            posts.forEach { blur(100.milliseconds) }
                            log("прочитал постов: ${posts.size}")
                            log("в ленте уже ${feed.posts.size}")
                        }
                        writer(scope) { feed.add(it) }
                    },
                ),
            ),
        )
    }
}

private const val RACE = "Фильтр для 40 фото: workers запускает четыре корутины filter-1…filter-4, у каждой 10 " +
    "снимков. После фильтра blur корутина прибавляет единицу к общему count. count++ растянут, чтобы гонку " +
    "было видно сразу. logTotal пишет итог. Сколько из 40 дойдёт? Предскажи и запусти несколько раз."

private const val TOKEN_RACE = "Четыре корутины отправки фото upload-1…upload-4 стартуют разом на главном потоке, " +
    "и каждой нужен токен. api.token() — suspend-запрос к серверу на 0.5s: корутина ждёт, а поток свободен. " +
    "Спасёт ли один поток от гонки «проверить и сделать»? Сколько раз сходят за токеном? Предскажи и запусти."

private const val MUTEX = "Тот же счётчик: filter-1…filter-4 на Default, logTotal пишет итог. Теперь растянутый " +
    "count++ под замком: Mutex — замок корутин, ReentrantLock — замок потоков. Сколько дойдёт до счётчика? И как " +
    "ждут остальные, пока одна внутри, — посмотри на таймлайне потоков. Предскажи и запусти."

private const val ATOMIC = "Те же filter-1…filter-4 на Default, но count — AtomicInteger, и единицу прибавляет " +
    "incrementAndGet(): без замка, а растянуть этот шаг нельзя — он неделимый. Проверяем, хватит ли atomic для " +
    "одного числа. Сколько дойдёт до счётчика? Предскажи и запусти."

private const val ONE_THREAD = "Те же filter-1…filter-4 на Default и тот же растянутый count++, что терял обновления " +
    "в опыте гонки. Только теперь его делают внутри withContext(single) — диспетчера, который пускает одну " +
    "корутину за раз. Спасёт ли он без замка? Сколько дойдёт до счётчика? Предскажи и запусти."

private const val SNAPSHOT =
    "Лента из 6 постов. Фоновая корутина reader готовит превью к каждому, по 100ms, а загрузка " +
        "writer раз в 150ms добавляет пост. «Изменяемый» — лента в mutableListOf, «Неизменяемый» — добавление " +
        "кладёт новую копию. В конце reader сравнит своё с лентой. Дойдёт ли reader до конца? Предскажи и запусти."
