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
import shkurko.lab.coroutines.experiments.l06_cancellation.crunch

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
                var done = 0
                val jobs = workers(scope, Dispatchers.Default) {
                    repeat(10) {
                        blur((30..70).random().milliseconds)
                        val read = done // done++, растянутый:
                        Thread.sleep(10) // окно для гонки
                        done = read + 1
                    }
                }
                logTotal(scope, jobs) { done }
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
                title = "Лайки на atomic",
                logThreads = true,
                description = "Те же четыре корутины по 10 лайков, но likes — AtomicInteger, а лайк — " +
                    "incrementAndGet(). Сколько лайков будет и ждут ли корутины друг друга? Предскажи и " +
                    "запусти.",
            ) {
                val done = AtomicInteger()
                val jobs = workers(scope, Dispatchers.Default) {
                    repeat(10) {
                        blur(50.milliseconds)
                        done.incrementAndGet()
                    }
                }
                logTotal(scope, jobs) { done.get() }
            },

            Experiment(
                id = "one-thread",
                title = "Один поток",
                logThreads = true,
                description = "Корутины считают параллельно, а лайк ставят только через withContext(one) — " +
                    "окно в 1 поток. Сколько лайков будет в итоге? Предскажи и запусти.",
            ) {
                val one = Dispatchers.Default
                    .limitedParallelism(1)
                var done = 0
                val jobs = workers(scope, Dispatchers.Default) {
                    repeat(10) {
                        blur(50.milliseconds)
                        withContext(one) { done++ }
                    }
                }
                logTotal(scope, jobs) { done }
            },

            Experiment(
                id = "mutex",
                title = "Mutex против lock",
                logThreads = true,
                description = "Гонка с лайками, но чтение, счёт и запись — под замком. «Mutex»: mutex.withLock, " +
                    "«ReentrantLock»: замок потоков. Сколько будет лайков? И чем на таймлайне потоков " +
                    "отличаются ждущие корутины в двух шагах? Предскажи и запусти.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
                steps = listOf(
                    ExperimentStep("Mutex") {
                        var done = 0
                        val mutex = Mutex()
                        val jobs = workers(scope, Dispatchers.Default) {
                            repeat(10) {
                                mutex.withLock {
                                    val read = done
                                    blur(50.milliseconds)
                                    done = read + 1
                                }
                            }
                        }
                        logTotal(scope, jobs) { done }
                    },
                    ExperimentStep("ReentrantLock") {
                        var done = 0
                        val lock = ReentrantLock()
                        val jobs = workers(scope, Dispatchers.Default) {
                            repeat(10) {
                                blocking("lock()") { lock.lock() }
                                try {
                                    val read = done
                                    blur(50.milliseconds)
                                    done = read + 1
                                } finally {
                                    lock.unlock()
                                }
                            }
                        }
                        logTotal(scope, jobs) { done }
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
                description = "\"reader\" обходит ленту 0.6s, \"writer\" тем временем добавляет посты. " +
                    "«Изменяемый» — лента в mutableListOf, «Неизменяемый» — add кладёт новую копию списка. " +
                    "Дочитает ли \"reader\" ленту в каждом шаге? Предскажи и запусти.",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("Изменяемый") {
                        val feed = MutableFeed()
                        repeat(6) { feed.add("пост $it") }
                        val reader = name("reader")
                        scope.launch(Dispatchers.Default + reader) {
                            watch()
                            feed.posts.forEach { crunch(100) } // читаю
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
                            posts.forEach { crunch(100) } // читаю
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
    "снимков. После фильтра blur корутина прибавляет единицу к done. Чтобы гонку было видно сразу, done++ " +
    "растянут на 10ms. logTotal ждёт всех и пишет итог. Сколько из 40 дойдёт? Предскажи и " +
    "запусти несколько раз."
private const val TOKEN_RACE = "Четыре корутины отправки фото upload-1…upload-4 стартуют разом на главном потоке, " +
    "и каждой нужен токен. api.token() — suspend-запрос к серверу на 0.5s: корутина ждёт, а поток свободен. " +
    "Спасёт ли один поток от гонки «проверить и сделать»? Сколько раз сходят за токеном? Предскажи и запусти."
