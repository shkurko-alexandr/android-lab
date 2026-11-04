package shkurko.lab.coroutines.experiments.l07_exceptions

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.supervisorScope

// Урок 7: что изучаем. Эту логику проверяют тесты (src/test/.../l07_exceptions), опыты экрана — в ExceptionsExperiments.kt.

/**
 * Загрузки независимы: supervisorScope не даёт ошибке одной
 * отменить остальные. Каждая ошибка — в своём Result.
 */
suspend fun <T> loadEach(
    loaders: List<suspend () -> T>,
): List<Result<T>> = supervisorScope {
    loaders
        .map { load -> async { load() } }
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
 * То же через coroutineScope: всё или ничего. Первая ошибка
 * отменяет остальные загрузки и вылетает из функции.
 */
suspend fun <T> loadAllOrFail(
    loaders: List<suspend () -> T>,
): List<T> = coroutineScope {
    loaders.map { load -> async { load() } }.awaitAll()
}

/**
 * Обработчик «последней надежды»: срабатывает только у корневой
 * корутины (launch прямо в scope). У дочерней его не спросят —
 * ошибка уходит родителю.
 */
fun errorReporter(
    report: (Throwable) -> Unit,
) = CoroutineExceptionHandler { _, e ->
    report(e)
}
