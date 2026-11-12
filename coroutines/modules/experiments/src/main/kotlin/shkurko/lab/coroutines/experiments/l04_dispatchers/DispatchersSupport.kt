package shkurko.lab.coroutines.experiments.l04_dispatchers

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 4: подставки для опытов (фейковые API, замеры). Смотреть не обязательно.

/** Фильтр размытия из сквозного примера: [ms] миллисекунд вычислений, поток занят. */
suspend fun Tracer.blur(ms: Long): Unit = cpuWork(ms)

/**
 * Сколько задач реально выполнялось одновременно на [dispatcher].
 * Каждая задача блокирует поток на [blockMs] — так проще всего увидеть лимит потоков.
 */
suspend fun measureMaxParallelism(dispatcher: CoroutineDispatcher, tasks: Int, blockMs: Long): Int {
    val running = AtomicInteger()
    val max = AtomicInteger()
    coroutineScope {
        repeat(tasks) {
            launch(dispatcher) {
                val now = running.incrementAndGet()
                max.accumulateAndGet(now, ::maxOf)
                Thread.sleep(blockMs)
                running.decrementAndGet()
            }
        }
    }
    return max.get()
}
