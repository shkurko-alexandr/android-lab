package shkurko.lab.coroutines.experiments.l10_channels

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// Урок 10: что изучаем. Эту логику проверяют тесты (src/test/.../l10_channels), опыты экрана — в ChannelsExperiments.kt.

/**
 * Источник конвейера: produce запускает корутину и отдаёт
 * её канал. Блок кончился — канал закрыт, for у читателя выйдет.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun CoroutineScope.numbers(
    count: Int,
): ReceiveChannel<Int> = produce {
    for (i in 1..count) send(i)
}

/** Шаг конвейера: читает один канал, пишет в другой. */
@OptIn(ExperimentalCoroutinesApi::class)
fun CoroutineScope.squares(
    input: ReceiveChannel<Int>,
): ReceiveChannel<Int> = produce {
    for (x in input) send(x * x)
}

/**
 * fan-out: несколько работников читают один канал.
 * Каждый элемент достаётся ровно одному — свободному.
 */
suspend fun <T> fanOut(
    input: ReceiveChannel<T>,
    workers: Int,
    handle: suspend (worker: Int, item: T) -> Unit,
): Unit = coroutineScope {
    repeat(workers) { id ->
        launch { for (item in input) handle(id, item) }
    }
}
