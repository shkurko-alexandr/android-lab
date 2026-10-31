package shkurko.lab.coroutines.lessons.l09_shared

import java.util.concurrent.locks.ReentrantLock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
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
import shkurko.lab.coroutines.lessons.l06_cancellation.crunch

// Урок 9: опыты для экрана. Что изучаем — в SharedState.kt.

object SharedStateExperiments : ExperimentTopic(
    number = 9,
    title = "Общее состояние: Mutex, atomic",
    summary = "Корутины на разных потоках, которые меняют одно поле, теряют обновления. Три починки: " +
        "Mutex, atomic и один поток (thread confinement). И чем Mutex лучше synchronized.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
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
                id = "atomic",
                title = "atomic и один поток",
                logThreads = true,
                description = "Два способа без замка. «atomic»: AtomicInteger увеличивает за один неделимый " +
                    "шаг — корутины идут параллельно, в логе ровно 40. «Один поток»: счётчик меняют " +
                    "только на потоке \"counter\" через withContext — короткие вставки другого цвета, тоже 40.",
                steps = listOf(
                    ExperimentStep("atomic") {
                        val counter = AtomicCounter()
                        val jobs = workers(scope) {
                            repeat(10) {
                                crunch(50)
                                counter.increment()
                            }
                        }
                        report(scope, jobs) { counter.value }
                    },
                    ExperimentStep("Один поток") {
                        val counter = ConfinedCounter(counterThread)
                        val jobs = workers(scope) {
                            repeat(10) {
                                crunch(50)
                                counter.increment()
                            }
                        }
                        report(scope, jobs) { counter.value }
                    },
                ),
            ),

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
        )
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
}
