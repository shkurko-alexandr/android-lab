package shkurko.lab.coroutines.experiments.l14_flow_errors

import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen

// Урок 14: что изучаем. Эту логику проверяют тесты (src/test/.../l14_flow_errors), опыты экрана — в FlowErrorsExperiments.kt.

/**
 * Повтор при сбое сети: до [times] раз, пауза растёт —
 * [baseMs], 2 × [baseMs]… Другие ошибки не повторяем.
 */
fun <T> Flow<T>.retryWithBackoff(
    times: Int,
    baseMs: Long,
): Flow<T> = retryWhen { cause, attempt ->
    val retry = cause is IOException &&
        attempt < times
    if (retry) delay(baseMs * (attempt + 1))
    retry
}
