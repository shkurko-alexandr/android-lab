package shkurko.lab.coroutines.experiments.l07_exceptions

import java.io.IOException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExceptionsTest {

    private val ok: suspend () -> String = {
        delay(200)
        "ok"
    }
    private val broken: suspend () -> String = {
        delay(100)
        throw IOException("сеть")
    }

    @Test
    fun loadEachKeepsOtherResultsWhenOneFails() = runTest {
        val results = loadEach(listOf(ok, broken, ok))

        assertEquals(listOf("ok", null, "ok"), results.map { it.getOrNull() })
        assertEquals("сеть", results[1].exceptionOrNull()?.message)
    }

    @Test
    fun loadAllOrFailCancelsOthersAndThrowsFirstError() = runTest {
        var slowFinished = false
        val slow: suspend () -> String = {
            delay(1000)
            slowFinished = true
            "slow"
        }

        val error = runCatching { loadAllOrFail(listOf(slow, broken)) }.exceptionOrNull()

        assertTrue(error is IOException, "$error")
        assertFalse(slowFinished, "медленную загрузку должны были отменить")
    }

    @Test
    fun errorReporterSeesErrorOfRootCoroutine() = runTest {
        val reported = mutableListOf<String?>()
        val scope = CoroutineScope(coroutineContext + SupervisorJob() + errorReporter { reported += it.message })

        scope.launch { throw IOException("корень") }
        advanceUntilIdle()

        assertEquals(listOf("корень"), reported)
    }

    // Тесты-исследования: правила библиотеки, а не наш код.

    @Test
    fun handlerOfChildCoroutineIsIgnoredErrorGoesToParent() = runTest {
        val byChild = mutableListOf<String?>()
        val byRoot = mutableListOf<String?>()
        val scope = CoroutineScope(coroutineContext + SupervisorJob() + errorReporter { byRoot += it.message })

        scope.launch(CoroutineName("parent")) {
            launch(errorReporter { byChild += it.message }) { throw IOException("ребёнок") }
        }
        advanceUntilIdle()

        assertEquals(emptyList<String?>(), byChild)
        assertEquals(listOf("ребёнок"), byRoot)
    }

    @Test
    fun launchWithSupervisorJobDoesNotProtectItsChildren() = runTest {
        var siblingFinished = false
        val scope = CoroutineScope(coroutineContext + SupervisorJob() + errorReporter {})

        @Suppress("DEPRECATION") // проверяем сам антипаттерн из опыта: SupervisorJob в launch не защищает детей
        scope.launch(SupervisorJob()) {
            launch { throw IOException("A") }
            launch {
                delay(1000)
                siblingFinished = true
            }
        }
        advanceUntilIdle()

        assertFalse(siblingFinished, "SupervisorJob стал родителем launch, а не его детей")
    }

    @Test
    fun supervisorScopeKeepsSiblingAlive() = runTest {
        var siblingFinished = false
        val scope = CoroutineScope(coroutineContext + SupervisorJob() + errorReporter {})

        scope.launch {
            supervisorScope {
                launch { throw IOException("A") }
                launch {
                    delay(1000)
                    siblingFinished = true
                }
            }
        }
        advanceUntilIdle()

        assertTrue(siblingFinished)
    }

    @Test
    fun rootAsyncKeepsErrorUntilAwait() = runTest {
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val deferred = scope.async { throw IOException("сеть") }
        advanceUntilIdle()

        val error = runCatching { deferred.await() }.exceptionOrNull()

        assertTrue(error is IOException, "$error")
    }
}
