package shkurko.lab.coroutines.experiments.l13_combining

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CombiningTest {

    /** Детали пользователя: два значения через 100 мс. */
    private fun details(id: Int): Flow<String> = flow {
        delay(100)
        emit("$id: имя")
        delay(100)
        emit("$id: заказы")
    }

    @Test
    fun resultsShowOnlyAnswerForLastQuery() = runTest {
        val queries = flow {
            emit("ko")
            delay(100)
            emit("kot")
            delay(100)
            emit("kotlin")
        }
        val search = { q: String ->
            flow {
                delay(300)
                emit("найдено по $q")
            }
        }

        assertEquals(listOf("найдено по kotlin"), results(queries, search).toList())
    }

    @Test
    fun uiStateCombinesLatestOfBoth() = runTest {
        val user = flow {
            emit("Аня")
            delay(250)
            emit("Боря")
        }
        val cart = flow {
            delay(100)
            emit(1)
            delay(100)
            emit(2)
        }

        val states = uiState(user, cart).toList()

        assertEquals(listOf("Аня: в корзине 1", "Аня: в корзине 2", "Боря: в корзине 2"), states)
    }

    // Тесты-исследования: три flatMap и zip.

    @Test
    fun flatMapConcatRunsInnerFlowsOneByOne() = runTest {
        val all = flowOf(1, 2, 3).flatMapConcat { details(it) }.toList()

        assertEquals("1: имя", all.first())
        assertEquals(600, currentTime, "по очереди: 3 × 200 мс")
    }

    @Test
    fun flatMapMergeRunsInnerFlowsAtOnce() = runTest {
        val all = flowOf(1, 2, 3).flatMapMerge { details(it) }.toList()

        assertEquals(6, all.size)
        assertEquals(200, currentTime, "все сразу: 200 мс")
    }

    @Test
    fun zipPairsValuesAndWaitsForSlower() = runTest {
        val fast = flow {
            for (i in 1..3) {
                delay(100)
                emit(i)
            }
        }
        val slow = flow {
            for (c in listOf("a", "b")) {
                delay(300)
                emit(c)
            }
        }

        assertEquals(listOf("1a", "2b"), fast.zip(slow) { n, c -> "$n$c" }.toList())
        assertEquals(600, currentTime)
    }
}
