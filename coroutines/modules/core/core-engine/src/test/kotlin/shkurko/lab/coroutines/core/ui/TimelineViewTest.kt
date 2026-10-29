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
    fun endedLaneSaysCancelledOrErrorInRussianInsteadOfExceptionClass() {
        val cancelled = lane(Segment(SegmentKind.RUNNING, "main", 0, 10)).copy(status = LaneStatus.CANCELLED)
        val failed = lane(Segment(SegmentKind.RUNNING, "main", 0, 10))
            .copy(status = LaneStatus.FAILED, cause = "сеть упала")

        assertEquals("отменена", laneDetail(cancelled))
        assertEquals("ошибка: сеть упала", laneDetail(failed))
    }

    @Test
    fun legendShowsOnlyBarsAndMarksThatTheExperimentHas() {
        val done = lane(Segment(SegmentKind.RUNNING, "main", 0, 10), Segment(SegmentKind.SUSPENDED, "main", 10, 20))
            .copy(status = LaneStatus.COMPLETED)

        assertEquals(LegendContent(listOf(BarStyle.SOLID, BarStyle.DASHED), listOf("✓ готово")), legendOf(listOf(done)))

        val failed = lane(Segment(SegmentKind.BLOCKED, "worker", 0, 10)).copy(status = LaneStatus.FAILED)
        assertEquals(
            LegendContent(listOf(BarStyle.SOLID, BarStyle.HATCHED, BarStyle.DASHED), listOf("✓ готово", "💥 ошибка")),
            legendOf(listOf(done, failed)),
        )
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
        assertEquals(5_000L, timelineWindowMs(listOf(done), now = 9_999), "закончился — «сейчас» не двигает окно")
        assertEquals(2_000L, timelineWindowMs(emptyList(), now = 0))
    }

    @Test
    fun barEndingJustAfterWholeSecondIsNotClippedByWindow() {
        fun done(end: Long) = lane(Segment(SegmentKind.RUNNING, "main", 0, end)).copy(
            status = LaneStatus.COMPLETED,
            endMs = end,
        )
        assertEquals(3_000L, timelineWindowMs(listOf(done(2_050)), now = 2_050), "конец 2050 мс в окне 2 с срезан")
        assertEquals(2_000L, timelineWindowMs(listOf(done(1_800)), now = 1_800))
    }

    @Test
    fun windowStartsAtExperimentStartWindowAndGrowsOnlyIfExperimentRunsLonger() {
        val active = listOf(lane(Segment(SegmentKind.RUNNING, "main", 0)))

        assertEquals(4_000L, timelineWindowMs(emptyList(), now = 0, startMs = 4_000), "до запуска — уже 4 с")
        assertEquals(
            4_000L,
            timelineWindowMs(active, now = 3_100, startMs = 4_000),
            "три корутины по 1 с — без скачков",
        )
        assertEquals(8_000L, timelineWindowMs(active, now = 6_000, startMs = 4_000), "затянулся — растёт дальше")
    }

    @Test
    fun windowGrowsByFibonacciStepsNotEverySecond() {
        val active = listOf(lane(Segment(SegmentKind.RUNNING, "main", 0)))
        val windows = (0..40_000L step 100).map { timelineWindowMs(active, now = it) }.distinct()

        assertEquals(listOf(2L, 3L, 5L, 8L, 13L, 21L, 34L, 55L).map { it * 1000 }, windows)
    }

    private fun lane(vararg segments: Segment) = Lane(
        id = 1,
        name = "c",
        depth = 0,
        job = Job(),
        segments = segments.toList(),
    )
}
