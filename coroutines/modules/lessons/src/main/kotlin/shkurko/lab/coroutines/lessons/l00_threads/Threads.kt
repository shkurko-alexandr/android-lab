package shkurko.lab.coroutines.lessons.l00_threads

import kotlin.concurrent.thread
import shkurko.lab.coroutines.lessons.l01_suspend.SpawnMeter
import shkurko.lab.coroutines.lessons.l01_suspend.SpawnReport

// Урок 0: потоки без корутин — как делали асинхронность до них. Опыты — в ThreadsExperiments.kt.

/** [count] потоков, каждый спит [waitMs]; итог — сколько стало потоков и памяти, пока все живы. */
fun startThreads(
    count: Int,
    waitMs: Long,
): SpawnReport {
    val meter = SpawnMeter(count)
    val threads = List(count) {
        thread { Thread.sleep(waitMs) }
    }
    meter.peak()
    threads.forEach { it.join() }
    return meter.report()
}
