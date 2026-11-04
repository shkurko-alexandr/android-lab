package shkurko.lab.coroutines.experiments.l09_shared

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Урок 9: что изучаем. Эту логику проверяют тесты (src/test/.../l09_shared), опыты экрана — в SharedStateExperiments.kt.

/**
 * Счётчик без защиты. increment — это три шага:
 * прочитать, посчитать, записать. Два потока читают одно
 * и то же значение — одно обновление теряется.
 */
class UnsafeCounter {
    var value = 0
        private set

    fun increment(work: () -> Unit) {
        val read = value
        work()
        value = read + 1
    }
}

/** Mutex пускает внутрь по одной корутине; ждущие приостановлены и поток не держат. */
class MutexCounter {
    private val mutex = Mutex()
    var value = 0
        private set

    suspend fun increment(work: () -> Unit) {
        mutex.withLock {
            val read = value
            work()
            value = read + 1
        }
    }
}

/**
 * Атомарный счётчик: incrementAndGet — один неделимый шаг.
 * Годится, когда общее состояние — одно число или ссылка.
 */
class AtomicCounter {
    private val counter = AtomicInteger()
    val value: Int get() = counter.get()

    fun increment() {
        counter.incrementAndGet()
    }
}

/**
 * Thread confinement: состояние меняют только на одном
 * потоке [owner] — гонкам неоткуда взяться.
 */
class ConfinedCounter(
    private val owner: CoroutineDispatcher,
) {
    var value = 0
        private set

    suspend fun increment() =
        withContext(owner) { value++ }
}
