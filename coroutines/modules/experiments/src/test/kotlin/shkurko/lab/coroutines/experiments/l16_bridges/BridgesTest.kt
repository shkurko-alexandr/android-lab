package shkurko.lab.coroutines.experiments.l16_bridges

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BridgesTest {

    /** Ручной источник: тест сам вызывает слушателей. */
    private class FakeSource : LocationSource {
        val listeners = mutableListOf<(String) -> Unit>()

        override fun register(listener: (String) -> Unit) {
            listeners += listener
        }

        override fun unregister(listener: (String) -> Unit) {
            listeners -= listener
        }

        fun push(point: String) = listeners.toList().forEach { it(point) }
    }

    @Test
    fun locationsRegisterOnCollectAndUnregisterOnCancel() = runTest {
        val source = FakeSource()
        val got = mutableListOf<String>()
        val flow = source.locations()
        assertEquals(0, source.listeners.size, "холодный: до collect слушателя нет")

        val job = launch { flow.collect { got += it } }
        runCurrent()
        assertEquals(1, source.listeners.size)

        source.push("A")
        source.push("B")
        runCurrent()
        job.cancel()
        runCurrent()

        assertEquals(listOf("A", "B"), got)
        assertEquals(0, source.listeners.size, "awaitClose снял слушателя")
    }

    @Test
    fun cacheThenNetworkGivesBothFastestFirst() = runTest {
        val result = cacheThenNetwork(
            cache = {
                delay(100)
                "кэш"
            },
            network = {
                delay(500)
                "сеть"
            },
        ).toList()

        assertEquals(listOf("кэш", "сеть"), result)
    }

    // Тесты-исследования: правила callbackFlow и flow.

    @Test
    fun callbackFlowWithoutAwaitCloseFails() = runTest {
        val broken = callbackFlow<Int> { trySend(1) }

        val error = runCatching { broken.toList() }.exceptionOrNull()

        assertTrue(error is IllegalStateException, "$error")
    }

    @Test
    fun plainFlowCannotEmitFromAnotherCoroutine() = runTest {
        val broken = flow {
            kotlinx.coroutines.coroutineScope {
                launch { emit(1) }
            }
        }

        val error = runCatching { broken.toList() }.exceptionOrNull()

        assertTrue(error is IllegalStateException, "$error")
    }
}
