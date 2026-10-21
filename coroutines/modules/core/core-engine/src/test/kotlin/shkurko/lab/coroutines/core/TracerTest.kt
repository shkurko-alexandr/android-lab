package shkurko.lab.coroutines.core

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.trace.LaneStatus
import shkurko.lab.coroutines.core.trace.SegmentKind
import shkurko.lab.coroutines.core.trace.Tracer

/** Проверяем сам инструмент визуализации: что он правильно видит иерархию и статусы. */
class TracerTest {

    @Test
    fun `дорожки, вложенность и финальные статусы`() = runTest {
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
}
