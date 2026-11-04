package shkurko.lab.coroutines.experiments.l18_search

import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SearchTest {

    /** Набор по букве раз в [everyMs]. */
    private fun typing(word: String, everyMs: Long = 100): Flow<String> = flow {
        for (i in 1..word.length) {
            delay(everyMs)
            emit(word.take(i))
        }
    }

    @Test
    fun fastTypingSendsOneRequestForTheFinishedWord() = runTest {
        val requests = mutableListOf<String>()
        val answers = typing("поток").searchAs { q ->
            requests += q
            flowOf(Answer(q, listOf("x")))
        }.toList()

        assertEquals(listOf("поток"), requests)
        assertEquals(listOf("поток"), answers.map { it.query })
    }

    @Test
    fun shortAndRepeatedQueriesAreDropped() = runTest {
        val queries = flow {
            for (q in listOf("п", "по", "по")) {
                emit(q)
                delay(400)
            }
        }
        val requests = mutableListOf<String>()
        queries.searchAs { q ->
            requests += q
            flowOf(Answer(q))
        }.toList()

        assertEquals(listOf("по"), requests)
    }

    @Test
    fun errorInsideOneRequestDoesNotEndSearch() = runTest {
        val queries = flow {
            emit("кот")
            delay(600)
            emit("поток")
        }
        val answers = queries.searchAs { q ->
            flow<Answer> {
                if (q == "кот") throw IOException("сеть упала")
                emit(Answer(q, listOf("x")))
            }.orError(q)
        }.toList()

        assertEquals(listOf(Answer("кот", error = "сеть упала"), Answer("поток", listOf("x"))), answers)
    }

    @Test
    fun secondSearchShowsCacheFirstThenFreshNetwork() = runTest {
        val cache = mutableMapOf<String, List<String>>()
        var version = 0
        val network: suspend (String) -> List<String> = {
            delay(300)
            listOf("v${++version}")
        }

        val first = cachedSearch("поток", cache, network).toList()
        val second = cachedSearch("поток", cache, network).toList()

        assertEquals(listOf(Answer("поток", listOf("v1"))), first)
        assertEquals(listOf(Answer("поток", listOf("v1"), fromCache = true), Answer("поток", listOf("v2"))), second)
    }

    @Test
    fun stateIsLoadingUntilAnswerForThisQueryArrives() = runTest {
        val queries = flow {
            emit("по")
            delay(500)
        }
        val answers = flow {
            delay(300)
            emit(Answer("по", listOf("поток")))
        }

        val states = searchState(queries, answers).toList()

        assertEquals(listOf(true, false), states.map { it.loading })
        assertEquals(listOf("поток"), states.last().items)
    }
}
