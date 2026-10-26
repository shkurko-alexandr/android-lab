package shkurko.lab.coroutines.lessons.l09_shared

import java.util.concurrent.locks.ReentrantLock
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer
import shkurko.lab.coroutines.lessons.l06_cancellation.crunch

// Урок 9: опыты для экрана. Что изучаем — в SharedState.kt.

object SharedStateLesson : Lesson(
    number = 9,
    title = "Общее состояние: Mutex, atomic",
    summary = "Корутины на разных потоках, которые меняют одно поле, теряют обновления. Три починки: " +
        "Mutex, atomic и один поток (thread confinement). И чем Mutex лучше synchronized.",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "race",
                title = "Гонка на count++",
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

            Scenario(
                id = "atomic",
                title = "atomic",
                description = "Работа та же, но счётчик — AtomicInteger: incrementAndGet увеличивает " +
                    "за один неделимый шаг. Корутины не мешают друг другу и идут параллельно — " +
                    "в логе ровно 40.",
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

            Scenario(
                id = "mutex",
                title = "Mutex",
                description = "Счётчик тот же, что в гонке, но под Mutex: внутри одна корутина, " +
                    "остальные ждут lock() — пунктир, поток свободен. Полосы чередуются, " +
                    "в логе ровно 40, зато всё идёт по очереди.",
            ) {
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

            Scenario(
                id = "blocking-lock",
                title = "Блокирующий замок",
                description = "То же, но замок обычный — ReentrantLock, как synchronized. Ждущий " +
                    "поток стоит — штриховка: занят и ничего не делает. На Mutex ждущая корутина " +
                    "отпускает поток. И в synchronized нельзя вызвать suspend-функцию.",
            ) {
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

            Scenario(
                id = "confinement",
                title = "Один поток",
                description = "Thread confinement: работа идёт параллельно на Default, а сам счётчик " +
                    "меняют только на потоке \"counter\" через withContext. Короткие вставки " +
                    "другого цвета — переходы на этот поток. В логе ровно 40.",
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

            Scenario(
                id = "nested-lock",
                title = "withLock дважды",
                description = "Mutex не реентерабельный: корутина взяла замок и просит его снова — " +
                    "и ждёт сама себя вечно, пунктир не кончается. Нажми \"Отменить всё\": " +
                    "lock() отменяемый, корутина завершится ✕.",
            ) {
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

    /** Когда все закончат — итог в лог. */
    private fun Tracer.report(
        scope: CoroutineScope,
        jobs: List<Job>,
        value: () -> Int,
    ) = scope.launch {
        jobs.joinAll()
        logPlain("ожидали 40, получили ${value()}")
    }
}
