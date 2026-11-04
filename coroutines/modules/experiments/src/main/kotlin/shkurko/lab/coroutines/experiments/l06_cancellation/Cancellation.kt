package shkurko.lab.coroutines.experiments.l06_cancellation

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible

// Урок 6: что изучаем. Эту логику проверяют тесты (src/test/.../l06_cancellation), опыты экрана — в CancellationExperiments.kt.

/**
 * CPU-работа без проверок отмены. cancel() только ставит флаг «отменена»,
 * а цикл его не читает — работа идёт до конца.
 */
fun crunch(ms: Long): Long {
    val end = System.nanoTime() + ms * 1_000_000
    var steps = 0L
    while (System.nanoTime() < end) steps++
    return steps
}

/** Та же работа, но кооперативная: ensureActive() бросает CancellationException, как только корутину отменили. */
suspend fun crunchCancellable(ms: Long): Long {
    val end = System.nanoTime() + ms * 1_000_000
    var steps = 0L
    while (System.nanoTime() < end) {
        currentCoroutineContext().ensureActive()
        steps++
    }
    return steps
}

/**
 * Блокирующий вызов, который понимает отмену: runInterruptible
 * прерывает поток, InterruptedException становится отменой.
 */
suspend fun sleepInterruptible(ms: Long): Unit =
    runInterruptible { Thread.sleep(ms) }

/**
 * runCatching для корутин: обычные ошибки — в Result,
 * а отмену пробрасывает дальше. Обычный runCatching
 * ловит и CancellationException — корутина не остановится.
 */
suspend fun <T> catching(
    block: suspend () -> T,
): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
