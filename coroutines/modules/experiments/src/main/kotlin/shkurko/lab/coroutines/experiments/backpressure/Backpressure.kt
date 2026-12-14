package shkurko.lab.coroutines.experiments.backpressure

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.sample

// Что изучаем. Эту логику проверяют тесты (src/test/.../backpressure), опыты экрана — в BackpressureExperiments.kt.

/**
 * Поиск по мере набора: запрос уходит, когда человек
 * перестал печатать на 300ms.
 */
@OptIn(FlowPreview::class)
fun searchQueries(
    typed: Flow<String>,
): Flow<String> = typed
    .debounce(300)

/**
 * Прогресс загрузки для экрана: не чаще раза в [periodMs],
 * чтобы не перерисовывать на каждый байт.
 */
@OptIn(FlowPreview::class)
fun progressUpdates(
    progress: Flow<Int>,
    periodMs: Long,
): Flow<Int> = progress.sample(periodMs)
