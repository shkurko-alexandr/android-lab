package shkurko.lab.coroutines.experiments.l12_backpressure

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BackpressureTest {

    /** Быстрый источник: 1..6 раз в 100 мс. */
    private val fast = flow {
        for (i in 1..6) {
            delay(100)
            emit(i)
        }
    }

    @Test
    fun searchQueriesWaitForPauseInTyping() = runTest {
        val typed = flow {
            for (text in listOf("k", "ko", "kot")) {
                emit(text)
                delay(100)
            }
            delay(400)
            emit("kotl")
            emit("kotlin")
            delay(400)
            emit("kotlin")
        }

        assertEquals(listOf("kot", "kotlin"), searchQueries(typed).toList())
    }

    @Test
    fun progressUpdatesSkipFrequentValues() = runTest {
        val progress = flow {
            for (p in 0..100 step 10) {
                emit(p)
                delay(50)
            }
        }

        val shown = progressUpdates(progress, 200).toList()

        assertEquals(listOf(30, 70), shown)
    }

    // Тесты-исследования: четыре стратегии на медленном коллекторе (300 мс на значение).

    @Test
    fun withoutBufferSourceWaitsForCollector() = runTest {
        fast.collect { delay(300) }

        assertEquals(6 * 400, currentTime, "источник и коллектор по очереди: 100 + 300 на значение")
    }

    @Test
    fun bufferLetsSourceRunAhead() = runTest {
        fast.buffer().collect { delay(300) }

        assertEquals(100 + 6 * 300, currentTime)
    }

    @Test
    fun conflateDropsValuesCollectorDidNotTake() = runTest {
        val got = mutableListOf<Int>()

        fast.conflate().collect {
            got += it
            delay(300)
        }

        assertEquals(listOf(1, 3, 6), got)
    }

    @Test
    fun collectLatestFinishesOnlyLastValue() = runTest {
        val finished = mutableListOf<Int>()

        fast.collectLatest {
            delay(300)
            finished += it
        }

        assertEquals(listOf(6), finished)
    }
}
