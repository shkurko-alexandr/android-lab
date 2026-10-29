package shkurko.lab.coroutines.core.ui

import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.trace.Lane
import shkurko.lab.coroutines.core.trace.LaneStatus
import shkurko.lab.coroutines.core.trace.Segment
import shkurko.lab.coroutines.core.trace.SegmentKind

class TimelineViewTest {

    @Test
    fun everySecondIsLabeledWhileLabelsFit() {
        assertEquals(1L, scaleStepSeconds(seconds = 4, fits = 8))
    }

    @Test
    fun longScaleLabelsEverySecondOrFifthSecond() {
        assertEquals(2L, scaleStepSeconds(seconds = 10, fits = 6))
        assertEquals(5L, scaleStepSeconds(seconds = 20, fits = 6))
    }

    @Test
    fun barStyleShowsThreadWorkSolidBlockedHatchedAndSuspendedDashed() {
        assertEquals(BarStyle.SOLID, barStyle(SegmentKind.RUNNING))
        assertEquals(BarStyle.HATCHED, barStyle(SegmentKind.BLOCKED))
        assertEquals(BarStyle.DASHED, barStyle(SegmentKind.SUSPENDED))
    }

    @Test
    fun mainTakesFirstThreadColorOthersKeepOrderOfAppearance() {
        assertEquals(listOf("main", "worker-2", "worker-1"), threadOrder(listOf("worker-2", "main", "worker-1")))
    }

    @Test
    fun sleepingCoroutineIsLabeledSuspendedInsteadOfLastThread() {
        val sleeping = lane(Segment(SegmentKind.RUNNING, "main", 0), Segment(SegmentKind.SUSPENDED, "main", 10))
        val working = lane(Segment(SegmentKind.SUSPENDED, "main", 0), Segment(SegmentKind.RUNNING, "worker", 10))
        val done = lane(Segment(SegmentKind.SUSPENDED, "main", 0, 10)).copy(status = LaneStatus.COMPLETED)

        assertEquals("приостановлена", laneDetail(sleeping))
        assertEquals("worker", laneDetail(working))
        assertEquals("main", laneDetail(done))
    }

    @Test
    fun windowFollowsNowWhileActiveAndStopsAtLastEndWhenAllFinished() {
        val active = lane(Segment(SegmentKind.RUNNING, "main", 0))
        val done = lane(
            Segment(SegmentKind.RUNNING, "main", 0, 3_200),
        ).copy(status = LaneStatus.COMPLETED, endMs = 3_200)

        assertEquals(5_000L, timelineWindowMs(listOf(active, done), now = 4_300))
        assertEquals(4_000L, timelineWindowMs(listOf(done), now = 9_999), "закончился — «сейчас» не двигает окно")
        assertEquals(2_000L, timelineWindowMs(emptyList(), now = 0))
    }

    @Test
    fun scaleDoesNotJumpToNextSecondForLaunchCostAtTheEnd() {
        fun done(end: Long) = lane(Segment(SegmentKind.RUNNING, "main", 0, end)).copy(
            status = LaneStatus.COMPLETED,
            endMs = end,
        )
        assertEquals(2_000L, timelineWindowMs(listOf(done(2_040)), now = 2_040), "40 мс запуска — не повод для 3 с")
        assertEquals(3_000L, timelineWindowMs(listOf(done(2_150)), now = 2_150))
    }

    private fun lane(vararg segments: Segment) = Lane(
        id = 1,
        name = "c",
        depth = 0,
        job = Job(),
        segments = segments.toList(),
    )
}
