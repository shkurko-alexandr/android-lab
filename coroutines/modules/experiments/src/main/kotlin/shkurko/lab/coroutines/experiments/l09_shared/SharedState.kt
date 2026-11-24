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

/**
 * Ленивый токен без защиты: «проверить, загрузить, сохранить» — между проверкой и сохранением другие корутины
 * тоже видят null и грузят свой. [loads] — сколько раз ходили за токеном.
 */
class UnsafeTokenCache(
    private val load: suspend () -> String,
) {
    private var stored: String? = null
    var loads = 0
        private set

    suspend fun current(): String {
        val ready = stored
        if (ready != null) return ready
        loads++
        // пока ждём, другие тоже видят null
        val fresh = load()
        stored = fresh
        return fresh
    }
}

/** Лента в изменяемом списке: пока один обходит, другой добавляет — обход падает. */
class MutableFeed {
    val posts = mutableListOf<String>()

    fun add(post: String) {
        posts += post
    }
}

/**
 * Лента на неизменяемых списках: add кладёт новую копию, а читатель обходит свой снимок — его никто не меняет.
 * Писатель здесь один; несколько писателей — через атомарную замену ссылки.
 */
class SnapshotFeed {
    @Volatile // новую ссылку видят все потоки
    var posts: List<String> = emptyList()
        private set

    fun add(post: String) {
        posts = posts + post
    }
}
