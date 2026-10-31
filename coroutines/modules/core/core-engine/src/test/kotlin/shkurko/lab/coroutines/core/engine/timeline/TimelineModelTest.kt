package shkurko.lab.coroutines.core.engine.timeline

import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.Segment
import shkurko.lab.coroutines.core.engine.trace.SegmentKind
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot

class TimelineModelTest {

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
    fun childStartedLaterStandsUnderItsParentNotUnderLaterRootSibling() {
        // cancelChildren: parent, child A, B, canceller — потом parent запускает «new child»
        val parent = lane().copy(id = 1, name = "parent")
        val a = lane().copy(id = 2, name = "child A", depth = 1, parentId = 1)
        val b = lane().copy(id = 3, name = "child B", depth = 1, parentId = 1)
        val canceller = lane().copy(id = 4, name = "canceller")
        val newChild = lane().copy(id = 5, name = "new child", depth = 1, parentId = 1)

        assertEquals(
            listOf("parent", "child A", "child B", "new child", "canceller"),
            laneTreeOrder(listOf(parent, a, b, canceller, newChild)).map { it.name },
        )
    }

    @Test
    fun treeOrderKeepsRunsApartInComparison() {
        val first = lane().copy(id = 1, name = "root", run = 0)
        val second = lane().copy(id = 2, name = "root", run = 1)
        val firstChild = lane().copy(id = 3, name = "user", depth = 1, parentId = 1, run = 0)

        assertEquals(listOf(1, 3, 2), laneTreeOrder(listOf(first, second, firstChild)).map { it.id })
    }

    @Test
    fun cancelMarkStaysWhenCoroutineStoppedLongAfterSignal() {
        val waiting = lane().copy(cancelMs = 1_000)
        val stoppedLate = waiting.copy(status = LaneStatus.CANCELLED, endMs = 3_000)
        val stoppedAtOnce = waiting.copy(status = LaneStatus.CANCELLED, endMs = 1_005)

        assertEquals(1_000L, cancelMarkMs(waiting.cancelMs, waiting.endMs, minGapMs = 100f), "ещё отменяется")
        assertEquals(
            1_000L,
            cancelMarkMs(stoppedLate.cancelMs, stoppedLate.endMs, minGapMs = 100f),
            "Thread.sleep доспал после сигнала",
        )
        assertEquals(
            null,
            cancelMarkMs(stoppedAtOnce.cancelMs, stoppedAtOnce.endMs, minGapMs = 100f),
            "отменилась сразу — хватит ✕ в конце",
        )
        assertEquals(null, cancelMarkMs(lane().cancelMs, lane().endMs, minGapMs = 100f))
    }

    @Test
    fun legendExplainsCancelMarkLeftOnFinishedLane() {
        val stoppedLate = lane(Segment(SegmentKind.BLOCKED, "worker-2", 0, 3_000))
            .copy(status = LaneStatus.CANCELLED, cancelMs = 1_000, endMs = 3_000)

        assertEquals(listOf(LaneMark.CANCELLING, LaneMark.CANCELLED), legendOf(listOf(stoppedLate)).marks)
    }

    @Test
    fun endMarkGoesAfterShortLastSegmentDrawnWiderThanItLasts() {
        // 4.5 Unconfined: «после delay» длится миллисекунды, но рисуется 4 dp — значок не должен лечь на неё
        val instantEnd = lane(
            Segment(SegmentKind.SUSPENDED, "main", 0, 500),
            Segment(SegmentKind.RUNNING, "DefaultExecutor", 500, 501),
        )
            .copy(status = LaneStatus.COMPLETED, endMs = 501)
        val longEnd = lane(
            Segment(SegmentKind.RUNNING, "main", 0, 1_000),
        ).copy(status = LaneStatus.COMPLETED, endMs = 1_000)

        val metrics = TrackMetrics(minBarPx = 10f, markPx = 14f, gapPx = 2f)
        fun markX(lane: Lane) = TrackGeometry.of(track(lane), pxPerMs = 1f, now = 0, metrics).endMarkX

        assertEquals(510f + 2f + 7f, markX(instantEnd), "за чертой 10 px, а не за концом 501")
        assertEquals(1_000f + 2f + 7f, markX(longEnd))
    }

    @Test
    fun nextSegmentStartsAfterShortSegmentDrawnWiderThanItLasts() {
        // 1.4 «Через withContext»: старт на main длится миллисекунды, рисуется 10 px — работа на worker начинается
        // за ним, а не поверх, иначе старт на main не виден
        val lane = lane(
            Segment(SegmentKind.RUNNING, "main", 0, 2),
            Segment(SegmentKind.RUNNING, "worker-1", 2, 2_000),
            Segment(SegmentKind.RUNNING, "main", 2_000, 2_001),
        ).copy(status = LaneStatus.COMPLETED, endMs = 2_001)
        val metrics = TrackMetrics(minBarPx = 10f, markPx = 14f, gapPx = 2f)

        val spans = TrackGeometry.of(track(lane), pxPerMs = 0.1f, now = 0, metrics).spans

        assertEquals(listOf(0f, 10f, 200f), spans.map { it.startPx })
        spans.zipWithNext().forEach { (previous, next) ->
            assertTrue(next.startPx >= previous.endPx, "$previous / $next")
        }
    }

    @Test
    fun legendListsThreadsByNumberWhileColorsKeepOrderOfAppearance() {
        assertEquals(
            listOf("main", "worker-1", "worker-2", "worker-10"),
            listOf("worker-2", "worker-10", "main", "worker-1").sortedWith(threadRowOrder),
        )
    }

    @Test
    fun endedLaneSaysCancelledOrErrorInRussianInsteadOfExceptionClass() {
        val cancelled = lane(Segment(SegmentKind.RUNNING, "main", 0, 10)).copy(status = LaneStatus.CANCELLED)
        val failed = lane(Segment(SegmentKind.RUNNING, "main", 0, 10))
            .copy(status = LaneStatus.FAILED, cause = "сеть упала")

        assertEquals("отменена", laneView(cancelled).detail)
        assertEquals("ошибка: сеть упала", laneView(failed).detail)
    }

    @Test
    fun legendShowsOnlyBarsAndMarksThatTheExperimentHas() {
        val done = lane(Segment(SegmentKind.RUNNING, "main", 0, 10), Segment(SegmentKind.SUSPENDED, "main", 10, 20))
            .copy(status = LaneStatus.COMPLETED)

        assertEquals(
            LegendContent(listOf(BarStyle.SOLID, BarStyle.DASHED), listOf(LaneMark.COMPLETED)),
            legendOf(listOf(done)),
        )

        val failed = lane(Segment(SegmentKind.BLOCKED, "worker", 0, 10)).copy(status = LaneStatus.FAILED)
        assertEquals(
            LegendContent(
                listOf(BarStyle.SOLID, BarStyle.HATCHED, BarStyle.DASHED),
                listOf(LaneMark.COMPLETED, LaneMark.FAILED),
            ),
            legendOf(listOf(done, failed)),
        )
    }

    @Test
    fun runHeaderStandsOverFirstLaneOfEachRunOnlyWhenRunsAreCompared() {
        val first = lane(Segment(SegmentKind.RUNNING, "main", 0)).copy(id = 1, run = 0)
        val child = first.copy(id = 2)
        val second = first.copy(id = 3, run = 1)
        val runs = listOf("Последовательно", "Параллельно")

        assertEquals(
            mapOf(1 to "▶ Последовательно", 3 to "▶ Параллельно"),
            runHeaders(listOf(first, child, second), runs),
        )
        assertEquals(emptyMap<Int, String>(), runHeaders(listOf(first, child), runs), "один запуск — без подписи")
    }

    @Test
    fun compareShowsRunHeaderFromFirstRunSoLanesDoNotJumpOnSecond() {
        // иначе подпись появлялась только со вторым запуском и сдвигала дорожки первого
        val first = lane(Segment(SegmentKind.RUNNING, "main", 0)).copy(id = 1, run = 0)

        assertEquals(
            mapOf(1 to "▶ Последовательно"),
            runHeaders(listOf(first), listOf("Последовательно"), compare = true),
        )
    }

    @Test
    fun threadOnlyLegendHasNoDashesAndNoCoroutineMarks() {
        val done = lane(Segment(SegmentKind.RUNNING, "main", 0, 10), Segment(SegmentKind.SUSPENDED, "main", 10, 20))
            .copy(status = LaneStatus.COMPLETED)

        assertEquals(LegendContent(listOf(BarStyle.SOLID), emptyList()), legendOf(listOf(done), coroutineLanes = false))
    }

    @Test
    fun sleepingCoroutineIsLabeledSuspendedInsteadOfLastThread() {
        val sleeping = lane(Segment(SegmentKind.RUNNING, "main", 0), Segment(SegmentKind.SUSPENDED, "main", 10))
        val working = lane(Segment(SegmentKind.SUSPENDED, "main", 0), Segment(SegmentKind.RUNNING, "worker", 10))
        val done = lane(Segment(SegmentKind.SUSPENDED, "main", 0, 10)).copy(status = LaneStatus.COMPLETED)

        assertEquals("приостановлена", laneView(sleeping).detail)
        assertEquals("worker", laneView(working).detail)
        assertEquals("main", laneView(done).detail)
    }

    @Test
    fun legendExplainsEachEndMarkOnceAndSkipsRunningDot() {
        val running = lane(Segment(SegmentKind.RUNNING, "main", 0))
        val cancelled = running.copy(status = LaneStatus.CANCELLED)

        assertEquals(listOf(LaneMark.CANCELLED), legendOf(listOf(running, cancelled, cancelled)).marks)
    }

    @Test
    fun cancelledButStillWaitingCoroutineIsLabeledCancellingNotSuspended() {
        // suspendCoroutine не слышит отмену: дорожка ещё ждёт колбэка, но её уже отменяют
        val waiting = lane(Segment(SegmentKind.SUSPENDED, "main", 0)).copy(cancelMs = 1_000)

        assertEquals("отменяется", laneView(waiting).detail)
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

    /** Дорожка корутины из модели — как её рисует таймлайн. */
    private fun track(lane: Lane) =
        TimelineModel.of(TraceSnapshot(lanes = listOf(lane)), TimelineLanes.COROUTINES, TimelineMode.SEPARATE)
            .rows.filterIsInstance<TimelineRow.Track>().single()

    private fun lane(vararg segments: Segment) = Lane(
        id = 1,
        name = "c",
        depth = 0,
        job = Job(),
        segments = segments.toList(),
    )
}
