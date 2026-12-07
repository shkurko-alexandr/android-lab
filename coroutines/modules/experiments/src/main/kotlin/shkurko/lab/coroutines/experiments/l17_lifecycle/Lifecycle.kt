package shkurko.lab.coroutines.experiments.l17_lifecycle

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow

// Урок 17: что изучаем. Эту логику проверяют тесты (src/test/.../l17_lifecycle), опыты экрана — в LifecycleExperiments.kt.

/**
 * Пульс с часов по Bluetooth: номер замера раз в секунду, пока flow собирают. Новый сбор — новое подключение,
 * замеры снова с первого.
 */
fun pulse(): Flow<Int> =
    flow {
        var measure = 0
        while (true) {
            delay(1000)
            emit(++measure)
        }
    }

/**
 * One-shot события («показать Snackbar») через Channel: каждое получает один подписчик и ровно один раз.
 * Новый экран после поворота старое событие не увидит — в отличие от StateFlow, который отдаёт последнее значение.
 */
class Events {
    private val channel =
        Channel<String>(Channel.BUFFERED)

    val flow: Flow<String> =
        channel.receiveAsFlow()

    suspend fun send(event: String): Unit =
        channel.send(event)
}
