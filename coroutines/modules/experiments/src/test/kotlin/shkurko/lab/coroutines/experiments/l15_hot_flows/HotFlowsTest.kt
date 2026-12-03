package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HotFlowsTest {

    @Test
    fun counterModelSkipsRepeatsAndIntermediateValues() = runTest {
        val model = CounterModel()
        val seen = mutableListOf<Int>()
        val screen = launch { model.count.collect { seen += it } }
        runCurrent()

        model.set(1)
        runCurrent()
        model.set(1) // то же значение — не придёт
        runCurrent()
        model.set(2)
        model.set(3) // без паузы: экран увидит только последнее
        runCurrent()
        screen.cancel()

        assertEquals(listOf(0, 1, 3), seen)
    }

    @Test
    fun counterModelIncrementIsAtomic() = runTest {
        val model = CounterModel()
        repeat(5) { model.increment() }

        assertEquals(5, model.count.value)
    }

    @Test
    fun whileSubscribedStartsOnceAndStopsAfterLastSubscriberLeaves() = runTest {
        var starts = 0
        var running = false
        val source = flow {
            starts++
            running = true
            try {
                var i = 0
                while (true) {
                    delay(100)
                    emit(i++)
                }
            } finally {
                running = false
            }
        }
        val shared = source.shareIn(backgroundScope, SharingStarted.WhileSubscribed(500))

        val a = launch { shared.collect { } }
        val b = launch { shared.collect { } }
        advanceTimeBy(300)
        assertEquals(1, starts, "два подписчика — один источник")

        a.cancel()
        b.cancel()
        advanceTimeBy(400)
        assertEquals(true, running, "ещё не прошло 500ms")
        advanceTimeBy(200)
        assertEquals(false, running, "заснул через 500ms после ухода всех")

        shared.first()
        assertEquals(2, starts, "новый подписчик — источник снова стартует")
    }

    // Тест-исследование: replay у SharedFlow.

    @Test
    fun lateSubscriberGetsOnlyReplayedValues() = runTest {
        val events = MutableSharedFlow<Int>(replay = 2)
        for (i in 1..5) events.emit(i)

        assertEquals(listOf(4, 5), events.take(2).toList())
    }

    // Гонка — на настоящих потоках Default: в runTest всё на одном потоке.

    @Suppress("ForbiddenMethodCall") // окно гонки в 5 мкс: Thread.sleep так коротко не умеет
    private val work = {
        val end = System.nanoTime() + 5_000
        while (System.nanoTime() < end) continue
    }

    private fun hammer(add: () -> Unit) = runTest {
        repeat(4) { launch(Dispatchers.Default) { repeat(1000) { add() } } }
    }

    @Test
    fun readThenWriteStateFlowLosesUpdatesOnSeveralThreads() {
        val likes = MutableStateFlow(0)

        hammer {
            val read = likes.value
            work()
            likes.value = read + 1
        }

        assertTrue(likes.value < 4000, "ожидали потерь, получили ${likes.value}")
    }

    @Test
    fun updateKeepsEveryChangeOnSeveralThreads() {
        val likes = MutableStateFlow(0)

        hammer {
            likes.update { count ->
                work()
                count + 1
            }
        }

        assertEquals(4000, likes.value)
    }
}
