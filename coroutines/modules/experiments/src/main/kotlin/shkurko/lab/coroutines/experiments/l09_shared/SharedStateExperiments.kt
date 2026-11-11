package shkurko.lab.coroutines.experiments.l09_shared

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantLock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.joinAll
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
import shkurko.lab.coroutines.core.engine.trace.Tracer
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
                title = "Гонка на лайках",
                logThreads = true,
                description = "Четыре корутины на Default, каждая 10 раз ставит лайк: читает likes, 50 мс " +
                    "считает и записывает read + 1. Сколько лайков будет в итоге? Предскажи и запусти.",
            ) {
                var likes = 0
                val jobs = workers(scope) {
                    repeat(10) {
                        val read = likes // прочитать
                        crunch(50) // 50 мс счёта, поток занят
                        likes = read + 1 // записать
                    }
                }
                report(scope, jobs) { likes }
            },

            Experiment(
                id = "token-race",
                title = "Токен четыре раза",
                description = "Четыре корутины ленты просят токен: «нет — загрузить и сохранить». Загрузка " +
                    "идёт 0,5 с. Сколько раз токен загрузят? Предскажи и запусти.",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                var saved: String? = null
                var loadCount = 0
                val jobs = workers(scope) {
                    if (saved == null) { // проверить
                        loadCount++
                        pause(500, "загрузка")
                        saved = "token-$loadCount" // сделать
                    }
                    log("токен: $saved")
                }
                scope.launch {
                    jobs.joinAll()
                    logPlain("загрузок: $loadCount")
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
                val likes = AtomicInteger()
                val jobs = workers(scope) {
                    repeat(10) {
                        crunch(50)
                        likes.incrementAndGet()
                    }
                }
                report(scope, jobs) { likes.get() }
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
                var likes = 0
                val jobs = workers(scope) {
                    repeat(10) {
                        crunch(50)
                        withContext(one) { likes++ }
                    }
                }
                report(scope, jobs) { likes }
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
                        var likes = 0
                        val mutex = Mutex()
                        val jobs = workers(scope) {
                            repeat(10) {
                                mutex.withLock {
                                    val read = likes
                                    crunch(50)
                                    likes = read + 1
                                }
                            }
                        }
                        report(scope, jobs) { likes }
                    },
                    ExperimentStep("ReentrantLock") {
                        var likes = 0
                        val lock = ReentrantLock()
                        val jobs = workers(scope) {
                            repeat(10) {
                                blocking("lock()") { lock.lock() }
                                try {
                                    val read = likes
                                    crunch(50)
                                    likes = read + 1
                                } finally {
                                    lock.unlock()
                                }
                            }
                        }
                        report(scope, jobs) { likes }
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
                        scope.launch(CoroutineName("twice")) {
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
                description = "\"reader\" обходит ленту 0,6 с, \"writer\" тем временем добавляет посты. " +
                    "«Изменяемый» — лента в mutableListOf, «Неизменяемый» — add кладёт новую копию списка. " +
                    "Дочитает ли \"reader\" ленту в каждом шаге? Предскажи и запусти.",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("Изменяемый") {
                        val feed = MutableFeed()
                        repeat(6) { feed.add("пост $it") }
                        val reader = Dispatchers.Default +
                            CoroutineName("reader")
                        scope.launch(reader) {
                            watch()
                            feed.posts.forEach { crunch(100) } // читаю
                            log("прочитал все")
                        }
                        writer(scope) { feed.add(it) }
                    },
                    ExperimentStep("Неизменяемый") {
                        val feed = SnapshotFeed()
                        repeat(6) { feed.add("пост $it") }
                        val reader = Dispatchers.Default +
                            CoroutineName("reader")
                        scope.launch(reader) {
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

/** 4 корутины «user-1…4» на Default с одной и той же работой. */
private fun Tracer.workers(
    scope: CoroutineScope,
    work: suspend () -> Unit,
): List<Job> = List(4) { i ->
    val name = CoroutineName("user-${i + 1}")
    scope.launch(Dispatchers.Default + name) {
        watch()
        work()
    }
}

/** Когда все закончат — итог в лог. */
private fun Tracer.report(
    scope: CoroutineScope,
    jobs: List<Job>,
    value: () -> Int,
) = scope.launch {
    jobs.joinAll()
    logPlain("ожидали 40, получили ${value()}")
}

/** Писатель ленты на своём потоке: три поста по одному раз в 150 мс, пока читатель обходит ленту. */
private fun Tracer.writer(
    scope: CoroutineScope,
    add: (String) -> Unit,
) = scope.launch(
    Dispatchers.Default +
        CoroutineName("writer"),
) {
    watch()
    repeat(3) { i ->
        pause(150)
        add("новый $i")
        log("добавил пост")
    }
}
