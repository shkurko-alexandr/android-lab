package shkurko.lab.coroutines.core.engine.run

import java.util.concurrent.CountDownLatch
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

    @Test
    fun plainThreadExperimentIsBusyWhileThreadWorksAndShortlyAfter() {
        var now = 0L
        val clocked = Tracer { now }
        assertTrue(clocked.isThreadWorkBusy(sinceRunMs = 0), "потоки ещё стартуют")
        assertFalse(clocked.isThreadWorkBusy(sinceRunMs = 1_000), "ни один поток не работал")

        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val worker = Thread {
            clocked.threadBusy("wait") {
                started.countDown()
                release.await()
            }
        }.apply { start() }
        started.await()
        assertTrue(clocked.isThreadWorkBusy(sinceRunMs = 1_000), "поток занят")
        release.countDown()
        worker.join()
        now += 50
        assertTrue(clocked.isThreadWorkBusy(sinceRunMs = 1_000), "пауза между задачами одного потока")
        now += 1_000
        assertFalse(clocked.isThreadWorkBusy(sinceRunMs = 2_000))
    }
}
