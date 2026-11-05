package shkurko.lab.coroutines.experiments.l09_shared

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
                title = "Гонка на count++",
                logThreads = true,
                description = "4 корутины на Default, каждая 10 раз увеличивает общий счётчик. Между " +
                    "\"прочитать\" и \"записать\" — 50 мс работы, и соседи успевают прочитать то же " +
                    "значение. Ожидаем 40, в логе — намного меньше.",
            ) {
                val counter = UnsafeCounter()
                val jobs = workers(scope) {
                    repeat(10) {
                        counter.increment { crunch(50) }
                    }
                }
                report(scope, jobs) { counter.value }
            },

            Experiment(
                id = "token-race",
                title = "Токен четыре раза",
                description = "4 корутины на Default просят токен у ленивого кэша: «есть — отдать, нет — " +
                    "загрузить». Загрузка идёт 0,5 с, и все четыре успевают увидеть пустой кэш — в логе 4 " +
                    "загрузки вместо одной.",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                val cache = UnsafeTokenCache {
                    pause(500, "загрузка")
                    "token"
                }
                val jobs = workers(scope) {
                    log("токен: ${cache.token()}")
                }
                scope.launch {
                    jobs.joinAll()
                    logPlain("загрузок: ${cache.loads}")
                }
            },

            Experiment(
                id = "atomic",
                title = "atomic",
                logThreads = true,
                description = "Счётчик из гонки на AtomicInteger: incrementAndGet увеличивает за один " +
                    "неделимый шаг. Корутины идут параллельно, замка нет — в логе ровно 40.",
            ) {
                val counter = AtomicCounter()
                val jobs = workers(scope) {
                    repeat(10) {
                        crunch(50)
                        counter.increment()
                    }
                }
                report(scope, jobs) { counter.value }
            },

            Experiment(
                id = "one-thread",
                title = "Один поток",
                logThreads = true,
                description = "Счётчик меняют только на потоке \"counter\": корутины считают параллельно, а " +
                    "прибавляют через withContext(counterThread) — короткие вставки другого цвета. Гонке " +
                    "неоткуда взяться: в логе ровно 40.",
            ) {
                val counter = ConfinedCounter(counterThread)
                val jobs = workers(scope) {
                    repeat(10) {
                        crunch(50)
                        counter.increment()
                    }
                }
                report(scope, jobs) { counter.value }
            },

            Experiment(
                id = "mutex",
                title = "Mutex против lock",
                logThreads = true,
                description = "Счётчик из гонки под замком — в логе ровно 40, но всё по очереди. «Mutex»: " +
                    "ждущие в lock() корутины приостановлены — пунктир, поток свободен. «ReentrantLock» " +
                    "(как synchronized): ждущий поток стоит — штриховка; и внутри нельзя вызвать suspend.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
                steps = listOf(
                    ExperimentStep("Mutex") {
                        val counter = UnsafeCounter()
                        val mutex = Mutex()
                        val jobs = workers(scope) {
                            repeat(10) {
                                suspended("lock") { mutex.lock() }
                                try {
                                    counter.increment { crunch(50) }
                                } finally {
                                    mutex.unlock()
                                }
                            }
                        }
                        report(scope, jobs) { counter.value }
                    },
                    ExperimentStep("ReentrantLock") {
                        val counter = UnsafeCounter()
                        val lock = ReentrantLock()
                        val jobs = workers(scope) {
                            repeat(10) {
                                blocking("lock()") { lock.lock() }
                                try {
                                    counter.increment { crunch(50) }
                                } finally {
                                    lock.unlock()
                                }
                            }
                        }
                        report(scope, jobs) { counter.value }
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
                    "«Изменяемый»: список меняют посреди обхода — ConcurrentModificationException 💥. " +
                    "«Неизменяемый»: add кладёт новую копию, читатель дочитывает свой снимок ✓.",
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
                            log("прочитал все") // не дойдёт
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
                            log("прочитал ${posts.size} поста")
                            log("в ленте уже ${feed.posts.size}")
                        }
                        writer(scope) { feed.add(it) }
                    },
                ),
            ),
        )
    }
}

/** 4 корутины «C1…C4» на Default с одной и той же работой. */
private fun Tracer.workers(
    scope: CoroutineScope,
    work: suspend () -> Unit,
): List<Job> = List(4) { i ->
    val name = CoroutineName("C${i + 1}")
    scope.launch(Dispatchers.Default + name) {
        watch()
        work()
    }
}
