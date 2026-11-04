package shkurko.lab.coroutines.experiments.l16_bridges

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

// Урок 16: что изучаем. Эту логику проверяют тесты (src/test/.../l16_bridges), опыты экрана — в BridgesExperiments.kt.

/** «Старый» API со слушателем — так устроены датчики, локация, Bluetooth. */
interface LocationSource {
    fun register(listener: (String) -> Unit)
    fun unregister(listener: (String) -> Unit)
}

/**
 * Мост «слушатель → Flow»: подписались — зарегистрировали
 * слушателя, отписались — awaitClose снимает его.
 */
fun LocationSource.locations(): Flow<String> =
    callbackFlow {
        val listener: (String) -> Unit = {
            trySend(it)
        }
        register(listener)
        awaitClose { unregister(listener) }
    }

/**
 * channelFlow: в один поток шлют несколько корутин.
 * Кэш и сеть грузятся параллельно — что пришло, то и отдаём.
 */
fun cacheThenNetwork(
    cache: suspend () -> String,
    network: suspend () -> String,
): Flow<String> = channelFlow {
    launch { send(cache()) }
    launch { send(network()) }
}
