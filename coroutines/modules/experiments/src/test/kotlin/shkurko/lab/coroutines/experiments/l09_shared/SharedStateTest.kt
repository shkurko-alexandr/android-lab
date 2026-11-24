package shkurko.lab.coroutines.experiments.l09_shared

import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class SharedStateTest {

    // Гонки — на настоящих потоках Default: в runTest всё идёт на одном потоке, гонки не будет.

    private val workers = 4
    private val times = 1000

    /** Пауза между «прочитать» и «записать» — окно, в которое влезает соседний поток. */
    @Suppress("ForbiddenMethodCall") // окно гонки в 5 мкс: Thread.sleep так коротко не умеет
    private val work = {
        val end = System.nanoTime() + 5_000
        while (System.nanoTime() < end) Unit
    }

    private fun hammer(increment: suspend () -> Unit) {
        runTest {
            repeat(workers) { launch(Dispatchers.Default) { repeat(times) { increment() } } }
        }
    }

    @Test
    fun unsafeCounterLosesUpdatesOnSeveralThreads() {
        val counter = UnsafeCounter()

        hammer { counter.increment(work) }

        assertTrue(counter.value < workers * times, "ожидали потерь, получили ${counter.value}")
    }

    @Test
    fun mutexCounterKeepsEveryUpdate() {
        val counter = MutexCounter()

        hammer { counter.increment(work) }

        assertEquals(workers * times, counter.value)
    }

    @Test
    fun atomicCounterKeepsEveryUpdate() {
        val counter = AtomicCounter()

        hammer {
            work()
            counter.increment()
        }

        assertEquals(workers * times, counter.value)
    }

    @Test
    fun confinedCounterKeepsEveryUpdate() {
        val owner = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        val counter = ConfinedCounter(owner)

        hammer {
            work()
            counter.increment()
        }
        owner.close()

        assertEquals(workers * times, counter.value)
    }

    @Test
    fun unsafeTokenCacheLoadsTokenForEveryoneWhoCameBeforeFirstAnswer() = runTest {
        val cache = UnsafeTokenCache {
            delay(300)
            "token"
        }

        repeat(workers) { launch { cache.current() } }
        testScheduler.advanceUntilIdle()

        assertEquals(workers, cache.loads, "между проверкой и сохранением все увидели null")
    }

    @Test
    fun tokenCacheUnderMutexLoadsOnce() = runTest {
        val mutex = Mutex()
        val cache = UnsafeTokenCache {
            delay(300)
            "token"
        }

        repeat(workers) { launch { mutex.withLock { cache.current() } } }
        testScheduler.advanceUntilIdle()

        assertEquals(1, cache.loads)
    }

    @Test
    fun mutableFeedFailsWhenPostAddedDuringIteration() {
        val feed = MutableFeed()
        repeat(3) { feed.add("пост $it") }

        assertThrows<ConcurrentModificationException> {
            for (post in feed.posts) feed.add("новый")
        }
    }

    @Test
    fun snapshotFeedKeepsReaderSnapshotWhilePostsAreAdded() {
        val feed = SnapshotFeed()
        repeat(3) { feed.add("пост $it") }

        val snapshot = feed.posts
        var read = 0
        for (post in snapshot) {
            feed.add("новый")
            read++
        }

        assertEquals(3, read)
        assertEquals(6, feed.posts.size)
    }

    // Тест-исследование: Mutex не реентерабельный.

    @Test
    fun nestedWithLockOnSameMutexHangs() = runTest {
        val mutex = Mutex()

        val result = withTimeoutOrNull(1000) {
            mutex.withLock { mutex.withLock { "не дойдём" } }
        }

        assertNull(result, "повторный withLock ждёт сам себя")
    }
}
