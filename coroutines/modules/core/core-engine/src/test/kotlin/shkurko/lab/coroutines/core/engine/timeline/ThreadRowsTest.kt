package shkurko.lab.coroutines.core.engine.timeline

import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.Segment
import shkurko.lab.coroutines.core.engine.trace.SegmentKind
import shkurko.lab.coroutines.core.engine.trace.ThreadWork

class ThreadRowsTest {

    private fun lane(name: String, vararg segments: Segment) =
        Lane(id = name.hashCode(), name = name, depth = 0, job = Job(), segments = segments.toList())

    @Test
    fun plainThreadOfLegacyApiGetsOwnRowNextToCoroutineThreads() {
        // колбэк-API на своём потоке: корутина ждёт в памяти, а поток legacy-api занят — его видно рядом с main
        val weather =
            lane("weather", Segment(SegmentKind.RUNNING, "main", 0, 5), Segment(SegmentKind.SUSPENDED, "main", 5, 2005))
        val api = ThreadWork(id = 1, thread = "legacy-api", label = "ждёт сервер", startMs = 3, endMs = 2003)

        val rows = threadRows(listOf(weather), listOf(api))

        assertEquals(listOf("main", "legacy-api"), rows.map { it.thread })
        assertEquals(
            listOf(ThreadBlock("ждёт сервер", SegmentKind.BLOCKED, 3, 2003, labeled = true, plain = true)),
            rows[1].blocks,
        )
    }

    @Test
    fun coroutineMovesBetweenThreadsAsBlocksOnEachThreadRowMainFirst() {
        // 4.6: main → IO → Default → main
        val screen = lane(
            "screen",
            Segment(SegmentKind.RUNNING, "main", 0, 8),
            Segment(SegmentKind.BLOCKED, "worker-2", 8, 710),
            Segment(SegmentKind.RUNNING, "worker-3", 712, 1412),
            Segment(SegmentKind.RUNNING, "main", 1415, 1420),
        )

        val rows = threadRows(listOf(screen))

        assertEquals(listOf("main", "worker-2", "worker-3"), rows.map { it.thread })
        assertEquals(listOf(0L, 1415L), rows[0].blocks.map { it.startMs }, "короткие отрезки на main — свои блоки")
        assertEquals(ThreadBlock("screen", SegmentKind.BLOCKED, 8, 710, labeled = true), rows[1].blocks.single())
    }

    @Test
    fun suspendedCoroutineIsOnNoThreadSoThreadStaysFree() {
        // 1.1: три корутины на одном worker спят в delay
        val lanes = (1..3).map {
            lane(
                "C$it",
                Segment(SegmentKind.RUNNING, "worker", 0, 2),
                Segment(SegmentKind.SUSPENDED, "worker", 2, 1002),
                Segment(SegmentKind.RUNNING, "worker", 1002, 1004),
            ).copy(status = LaneStatus.COMPLETED)
        }

        val worker = threadRows(lanes).single()

        assertEquals(6, worker.blocks.size, "старт и пробуждение каждой, сна на потоке нет")
        assertEquals(true, worker.blocks.none { it.kind == SegmentKind.SUSPENDED })
        assertEquals("свободен", threadDetail(worker))
    }

    @Test
    fun threadRowsGoMainFirstThenByWorkerNumberNotByAppearance() {
        val lanes = listOf("worker-3", "worker-10", "worker-1", "main").map {
            lane(it, Segment(SegmentKind.RUNNING, it, 0, 1))
        }

        assertEquals(listOf("main", "worker-1", "worker-3", "worker-10"), threadRows(lanes).map { it.thread })
    }

    @Test
    fun coroutineNameStandsOnlyWhereThreadSwitchesToAnotherCoroutine() {
        // отрезок рвётся на строке лога — подпись «C1 C1» сбивала
        val c1 =
            lane(
                "C1",
                Segment(SegmentKind.BLOCKED, "worker", 0, 400),
                Segment(SegmentKind.BLOCKED, "worker", 400, 1000),
            )
        val c2 = lane("C2", Segment(SegmentKind.BLOCKED, "worker", 1000, 2000))

        assertEquals(listOf(true, false, true), threadRows(listOf(c1, c2)).single().blocks.map { it.labeled })
    }

    @Test
    fun threadSaysWhoHoldsItNow() {
        val sleeping = lane("C1", Segment(SegmentKind.BLOCKED, "worker", 0))
        val working = lane("C2", Segment(SegmentKind.RUNNING, "main", 0))

        assertEquals("C1 · заблокирован", threadDetail(threadRows(listOf(sleeping)).single()))
        assertEquals("C2", threadDetail(threadRows(listOf(working)).single()))
    }
}
