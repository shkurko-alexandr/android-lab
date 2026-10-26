package shkurko.lab.coroutines.core

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.trace.LaneStatus
import shkurko.lab.coroutines.core.trace.SegmentKind
import shkurko.lab.coroutines.core.trace.Tracer

/** Проверяем сам инструмент визуализации: что он правильно видит иерархию и статусы. */
class TracerTest {

    @Test
    fun lanesNestingAndFinalStatuses() = runTest {
        val tracer = Tracer()

        supervisorScope {
            val parent = launch(CoroutineName("parent")) {
                tracer.watch()
                launch(CoroutineName("child")) {
                    tracer.watch()
                    tracer.pause(1000)
                }
            }
            launch(CoroutineName("failing") + CoroutineExceptionHandler { _, _ -> }) {
                tracer.watch()
                error("boom")
            }
            runCurrent()
            val child = tracer.snapshot.value.lanes.first { it.name == "child" }
            assertEquals(1, child.depth)
            assertEquals(SegmentKind.SUSPENDED, child.segments.last().kind)

            parent.cancel()
        }

        val lanes = tracer.snapshot.value.lanes.associateBy { it.name }
        assertEquals(LaneStatus.CANCELLED, lanes.getValue("parent").status)
        assertEquals(LaneStatus.CANCELLED, lanes.getValue("child").status)
        assertEquals(LaneStatus.FAILED, lanes.getValue("failing").status)
    }

    @Test
    fun pauseInsideWithTimeoutAndNonCancellableIsDrawnOnTheLane() = runTest {
        val tracer = Tracer()

        launch(CoroutineName("timeout")) {
            tracer.watch()
            withTimeoutOrNull(5000) { tracer.pause(1000) }
        }
        launch(CoroutineName("cleanup")) {
            tracer.watch()
            withContext(NonCancellable) { tracer.pause(1000) }
        }
        runCurrent()

        val lanes = tracer.snapshot.value.lanes.associateBy { it.name }
        assertEquals(SegmentKind.SUSPENDED, lanes.getValue("timeout").segments.last().kind)
        assertEquals(SegmentKind.SUSPENDED, lanes.getValue("cleanup").segments.last().kind)
    }
}
