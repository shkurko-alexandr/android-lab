package shkurko.lab.coroutines.experiments.l08_parallel

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

// Урок 8: что изучаем. Эту логику проверяют тесты (src/test/.../l08_parallel), опыты экрана — в ParallelExperiments.kt.

/**
 * fan-out / fan-in: запустить все задачи сразу, собрать
 * результаты в исходном порядке. Одна ошибка — отмена всех.
 */
suspend fun <T, R> List<T>.mapParallel(
    transform: suspend (T) -> R,
): List<R> = coroutineScope {
    map { item -> async { transform(item) } }
        .awaitAll()
}

/**
 * То же, но одновременно — не больше [limit]: Semaphore
 * выдаёт разрешения, остальные ждут, не занимая поток.
 */
suspend fun <T, R> List<T>.mapLimited(
    limit: Int,
    transform: suspend (T) -> R,
): List<R> = coroutineScope {
    val permits = Semaphore(limit)
    map { item ->
        async {
            permits.withPermit {
                transform(item)
            }
        }
    }.awaitAll()
}

/**
 * Частичные ошибки: каждая задача — сама по себе,
 * результат или ошибка — в своём Result (как loadEach из урока 7).
 */
suspend fun <T, R> List<T>.mapSettled(
    transform: suspend (T) -> R,
): List<Result<R>> = supervisorScope {
    map { item -> async { transform(item) } }
        .map { deferred ->
            try {
                Result.success(deferred.await())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}

/**
 * Первый ответ: спросить все источники сразу, взять
 * самый быстрый, остальные отменить.
 */
suspend fun <T> firstOf(
    sources: List<suspend () -> T>,
): T = coroutineScope {
    val all = sources.map { async { it() } }
    val winner = select {
        all.forEach { d -> d.onAwait { it } }
    }
    all.forEach { it.cancel() }
    winner
}
