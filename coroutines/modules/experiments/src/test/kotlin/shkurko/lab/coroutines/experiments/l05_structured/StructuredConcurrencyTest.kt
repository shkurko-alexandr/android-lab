package shkurko.lab.coroutines.experiments.l05_structured

import java.io.IOException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * «Тесты-исследования»: они проверяют не наш код, а ПРАВИЛА библиотеки.
 * Хороший способ учиться: сформулируй гипотезу → напиши тест → запусти.
 * Попробуй поменять ожидания и посмотри, как тест упадёт.
 */
class StructuredConcurrencyTest {

    @Test
    fun parentCompletesOnlyAfterChildren() = runTest {
        val parent = launch {
            launch { delay(1000) }
            launch { delay(3000) }
        }

        parent.join()

        assertEquals(3000, currentTime)
    }

    @Test
    fun cancellingParentCancelsAllDescendants() = runTest {
        lateinit var child: Job
        lateinit var grandchild: Job
        val parent = launch {
            child = launch {
                grandchild = launch { delay(10_000) }
                delay(10_000)
            }
        }
        runCurrent()

        parent.cancel()

        assertTrue(child.isCancelled)
        assertTrue(grandchild.isCancelled)
    }

    @Test
    fun childFailureCancelsSiblingsAndReachesParent() = runTest {
        lateinit var sibling: Job

        val result = runCatching {
            coroutineScope {
                sibling = launch { delay(10_000) }
                launch {
                    delay(100)
                    throw IOException("сеть упала")
                }
            }
        }

        assertTrue(result.exceptionOrNull() is IOException) // coroutineScope перебросил ошибку ребёнка
        assertTrue(sibling.isCancelled)
        assertEquals(100, currentTime) // никто не ждал 10 секунд брата
    }

    @Test
    fun cancellingChildDoesNotAffectParentOrSiblings() = runTest {
        lateinit var victim: Job
        lateinit var sibling: Job
        val parent = launch {
            victim = launch { delay(10_000) }
            sibling = launch { delay(1_000) }
        }
        runCurrent()

        victim.cancel()
        runCurrent()

        assertTrue(parent.isActive)
        assertTrue(sibling.isActive)
        parent.join()
        assertFalse(parent.isCancelled)
    }

    @Test
    fun inSupervisorScopeChildFailureDoesNotAffectSiblings() = runTest {
        var caught: Throwable? = null
        // В supervisorScope ошибка ребёнка не идёт к родителю, поэтому её нужно где-то обработать.
        val handler = CoroutineExceptionHandler { _, e -> caught = e }
        lateinit var sibling: Job

        supervisorScope {
            sibling = launch { delay(1000) }
            launch(handler) { throw IOException("boom") }
        }

        assertTrue(caught is IOException)
        assertTrue(sibling.isCompleted)
        assertFalse(sibling.isCancelled)
    }

    @Test
    fun launchWithNewJobLeavesTreeAndIsNotCancelledWithParent() = runTest {
        lateinit var orphan: Job
        val parent = launch {
            @Suppress("DEPRECATION") // проверяем сам антипаттерн из опыта: Job() рвёт дерево
            orphan = launch(Job()) { delay(10_000) }
        }
        runCurrent()

        parent.cancel()
        runCurrent()

        assertTrue(orphan.isActive, "сирота продолжает работать — утечка")
        orphan.cancel() // прибираем за собой
    }

    @Test
    fun jobStates() = runTest {
        val job = launch(start = CoroutineStart.LAZY) {
            launch { delay(1000) }
        }
        // New
        assertFalse(job.isActive)
        assertFalse(job.isCompleted)

        job.start()
        runCurrent()
        // Тело закончилось, но ребёнок работает → Completing: снаружи выглядит как Active
        assertTrue(job.isActive)

        job.join()
        // Completed
        assertTrue(job.isCompleted)
        assertFalse(job.isCancelled)
    }
}
