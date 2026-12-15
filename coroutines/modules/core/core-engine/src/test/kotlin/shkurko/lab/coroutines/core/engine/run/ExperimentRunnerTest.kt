package shkurko.lab.coroutines.core.engine.run

import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.isBusy
import shkurko.lab.coroutines.core.engine.trace.isThreadWorkBusy

class ExperimentRunnerTest {

    private val tracer = Tracer()
    private val scopeJob = Job()

    @Test
    fun busyWhileScopeHasLiveChildrenEvenWithoutTimeline() = runTest {
        val done = CompletableDeferred<Unit>()
        CoroutineScope(coroutineContext + scopeJob).launch { done.await() }
        testScheduler.runCurrent()
        assertTrue(tracer.isBusy(scopeJob), "опыт без watch() — дорожек нет, а корутина жива")

        done.complete(Unit)
        testScheduler.runCurrent()
        assertFalse(tracer.isBusy(scopeJob))
    }

    @Test
    fun scopeHelperJobOutlivingLanesDoesNotKeepExperimentBusy() = runTest {
        CoroutineScope(coroutineContext + scopeJob).launch { tracer.watch() }
        testScheduler.runCurrent()
        // SupervisorJob-родитель опыта в scope не кончается сам — а дорожки кончились
        SupervisorJob(scopeJob)

        assertFalse(tracer.isBusy(scopeJob))
    }

    @Test
    fun busyWhileWatchedCoroutineOutsideScopeIsAlive() = runTest {
        val done = CompletableDeferred<Unit>()
        @Suppress("OPT_IN_USAGE")
        GlobalScope.launch(coroutineContext[ContinuationInterceptor]!!) {
            tracer.watch()
            done.await()
        }
        testScheduler.runCurrent()
        assertTrue(tracer.isBusy(scopeJob), "сирота GlobalScope — не ребёнок scope, но её дорожка идёт")

        done.complete(Unit)
        testScheduler.runCurrent()
        assertFalse(tracer.isBusy(scopeJob))
    }

    // Опыт на обычных потоках: занятость — по записям threadBusy, часы трейсера подставные
    private var now = 0L
    private val clocked = Tracer { now }

    @Test
    fun plainThreadExperimentIsBusyWhileThreadsAreStarting() {
        assertTrue(clocked.isThreadWorkBusy(sinceRunMs = 0))
    }

    @Test
    fun plainThreadExperimentIsIdleWhenNoThreadWorked() {
        assertFalse(clocked.isThreadWorkBusy(sinceRunMs = 1_000))
    }

    @Test
    fun plainThreadExperimentIsBusyWhileThreadWorks() {
        val busy = clocked.threadBusy("wait") { clocked.isThreadWorkBusy(sinceRunMs = 1_000) }

        assertTrue(busy)
    }

    @Test
    fun plainThreadExperimentIsBusyInShortPauseBetweenTasks() {
        clocked.threadBusy("wait") {}
        now += 50

        assertTrue(clocked.isThreadWorkBusy(sinceRunMs = 1_000))
    }

    @Test
    fun plainThreadExperimentIsIdleAfterLongQuiet() {
        clocked.threadBusy("wait") {}
        now += 1_050

        assertFalse(clocked.isThreadWorkBusy(sinceRunMs = 2_000))
    }
}
