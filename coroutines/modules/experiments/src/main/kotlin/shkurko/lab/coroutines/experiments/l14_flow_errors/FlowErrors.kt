package shkurko.lab.coroutines.experiments.l14_flow_errors

import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retryWhen

// Урок 14: что изучаем. Эту логику проверяют тесты (src/test/.../l14_flow_errors), опыты экрана — в FlowErrorsExperiments.kt.

/**
 * Повтор при сбое сети: до [times] раз, пауза растёт —
 * [baseMs], 2 × [baseMs]… Другие ошибки не повторяем.
 */
fun <T> Flow<T>.retryWithBackoff(
    times: Int,
    baseMs: Long,
    wait: suspend (Long) -> Unit = ::delay,
): Flow<T> = retryWhen { cause, attempt ->
    val retry = cause is IOException &&
        attempt < times
    if (retry) wait(baseMs * (attempt + 1))
    retry
}

/**
 * Ошибка источника → значение-заглушка, и поток
 * завершается нормально. Ловит только то, что выше.
 */
fun <T> Flow<T>.orDefault(default: T): Flow<T> =
    catch { emit(default) }
