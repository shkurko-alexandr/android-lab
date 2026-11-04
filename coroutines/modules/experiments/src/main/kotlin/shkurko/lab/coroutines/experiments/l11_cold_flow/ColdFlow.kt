package shkurko.lab.coroutines.experiments.l11_cold_flow

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

// Урок 11: что изучаем. Эту логику проверяют тесты (src/test/.../l11_cold_flow), опыты экрана — в ColdFlowExperiments.kt.

/**
 * Холодный источник: пока никто не вызвал collect, блок
 * не выполняется. Каждый collect запускает его заново.
 */
fun ticks(count: Int, periodMs: Long): Flow<Int> = flow {
    repeat(count) { i ->
        delay(periodMs)
        emit(i + 1)
    }
}

/**
 * Чтение «файла» на IO. flowOn меняет контекст только
 * у того, что выше него, — коллектор остаётся, где был.
 */
fun readLines(
    lines: List<String>,
    io: CoroutineDispatcher,
): Flow<String> = flow {
    lines.forEach { emit(it) }
}.flowOn(io)
