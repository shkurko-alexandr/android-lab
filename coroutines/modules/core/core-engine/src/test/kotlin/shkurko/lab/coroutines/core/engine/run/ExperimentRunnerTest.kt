package shkurko.lab.coroutines.core.engine.run

import kotlinx.coroutines.CompletableDeferred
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

class ExperimentRunnerTest {

    private val tracer = Tracer()
    private val scopeJob = Job()

    @Test
    fun busyWhileScopeHasLiveChildrenEvenWithoutTimeline() = runTest {
        val done = CompletableDeferred<Unit>()
        launch(scopeJob) { done.await() }
        testScheduler.runCurrent()
        assertTrue(tracer.isBusy(scopeJob), "опыт без watch() — дорожек нет, а корутина жива")

        done.complete(Unit)
        testScheduler.runCurrent()
        assertFalse(tracer.isBusy(scopeJob))
    }

    @Test
    fun scopeHelperJobOutlivingLanesDoesNotKeepExperimentBusy() = runTest {
        launch(scopeJob) { tracer.watch() }
        testScheduler.runCurrent()
        // SupervisorJob-родитель опыта в scope не кончается сам — а дорожки кончились
        SupervisorJob(scopeJob)

        assertFalse(tracer.isBusy(scopeJob))
    }

    @Test
    fun busyWhileWatchedCoroutineOutsideScopeIsAlive() = runTest {
        val done = CompletableDeferred<Unit>()
        @Suppress("OPT_IN_USAGE")
        GlobalScope.launch(coroutineContext[kotlinx.coroutines.CoroutineDispatcher]!!) {
            tracer.watch()
            done.await()
        }
        testScheduler.runCurrent()
        assertTrue(tracer.isBusy(scopeJob), "сирота GlobalScope — не ребёнок scope, но её дорожка идёт")

        done.complete(Unit)
        testScheduler.runCurrent()
        assertFalse(tracer.isBusy(scopeJob))
    }
}
