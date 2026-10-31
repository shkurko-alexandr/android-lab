package shkurko.lab.coroutines.core.engine.trace

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Как дорожка отражает жизнь корутины: отмену, ожидание детей. */
class TracerLaneTest {

    private var clock = 0L
    private val tracer = Tracer { clock }

    private fun lane(name: String? = null) = tracer.snapshot.value.lanes.first { name == null || it.name == name }

    @Test
    fun cancelRequestReachesSnapshotWhileCoroutineIgnoresIt() = runTest {
        val callback = CompletableDeferred<Unit>()
        val job = launch {
            tracer.watch()
            // как suspendCoroutine: отмену не слышит, ждёт колбэка
            withContext(NonCancellable) { callback.await() }
        }
        testScheduler.runCurrent()
        clock = 1_000
        job.cancel()
        testScheduler.runCurrent()

        val lane = lane()
        callback.complete(Unit)
        assertEquals(LaneStatus.ACTIVE, lane.status, "ещё ждёт колбэка")
        assertEquals(1_000L, lane.cancelMs, "без поля в снапшоте экран не узнает про отмену и не нарисует ⊘")
        assertTrue(lane.isCancelling)
    }

    @Test
    fun waitingForChildrenEndsWhenCoroutineScopeReturnsSoFinalWorkIsVisible() = runTest {
        val hold = CompletableDeferred<Unit>()
        launch {
            tracer.watch()
            coroutineScope {
                launch {
                    tracer.watch()
                    tracer.pause(1_000)
                }
                tracer.bodyFinished()
            }
            clock = 1_000
            tracer.log("после coroutineScope")
            hold.await()
        }
        testScheduler.advanceTimeBy(2_000)
        testScheduler.runCurrent()

        val last = tracer.snapshot.value.lanes.first().segments.last()
        hold.complete(Unit)
        assertEquals(SegmentKind.RUNNING, last.kind, "после coroutineScope корутина снова работает, а не «ждёт детей»")
        assertEquals(1_000L, last.startMs)
    }

    @Test
    fun experimentWithLogEndsWritesHowEachCoroutineEndedInOrder() = runTest {
        tracer.logEnds = true
        val parent = launch(CoroutineName("parent")) {
            tracer.watch()
            launch(CoroutineName("child")) {
                tracer.watch()
                tracer.pause(5_000)
            }
            tracer.bodyFinished()
        }
        testScheduler.runCurrent()
        parent.cancel()
        testScheduler.runCurrent()

        assertEquals(
            listOf("child: ✕ отменена", "parent: ✕ отменена"),
            tracer.snapshot.value.log.map { "${it.coroutine}: ${it.text}" },
            "родитель кончается после детей",
        )
    }

    @Test
    fun withoutLogEndsCoroutineEndsAreNotLogged() = runTest {
        launch { tracer.watch() }.join()

        assertTrue(tracer.snapshot.value.log.isEmpty())
    }

    @Test
    fun plainThreadWorkIsRecordedWithItsThreadAndEnd() = runTest {
        launch { tracer.watch() }.join() // ось начинает корутина опыта
        tracer.threadBusy("ждёт сервер") { clock = 2_000 }

        val work = tracer.snapshot.value.threadWork.single()
        assertEquals("ждёт сервер", work.label)
        assertEquals(currentThreadName(), work.thread)
        assertEquals(2_000L, work.endMs)
    }

    @Test
    fun logInsideSuspendedBlockKeepsCoroutineSuspended() = runTest {
        // collect { log() } внутри suspended("collect"): пунктир не должен становиться сплошным
        val hold = CompletableDeferred<Unit>()
        launch {
            tracer.watch()
            tracer.suspended("collect") {
                tracer.log("элемент")
                hold.await()
            }
        }
        testScheduler.runCurrent()

        val kind = lane().segments.last().kind
        hold.complete(Unit)
        assertEquals(SegmentKind.SUSPENDED, kind)
    }
}
