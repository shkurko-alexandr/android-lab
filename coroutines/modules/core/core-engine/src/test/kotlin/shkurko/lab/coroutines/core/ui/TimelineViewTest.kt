package shkurko.lab.coroutines.core.ui

import androidx.compose.ui.unit.dp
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

        assertEquals(1_000L, cancelMarkMs(waiting, minGapMs = 100f), "ещё отменяется")
        assertEquals(1_000L, cancelMarkMs(stoppedLate, minGapMs = 100f), "Thread.sleep доспал после сигнала")
        assertEquals(null, cancelMarkMs(stoppedAtOnce, minGapMs = 100f), "отменилась сразу — хватит ✕ в конце")
        assertEquals(null, cancelMarkMs(lane(), minGapMs = 100f))
    }

    @Test
    fun legendExplainsCancelMarkLeftOnFinishedLane() {
        val stoppedLate = lane(Segment(SegmentKind.BLOCKED, "worker-2", 0, 3_000))
            .copy(status = LaneStatus.CANCELLED, cancelMs = 1_000, endMs = 3_000)

        assertEquals(listOf(LaneMark.CANCELLING, LaneMark.CANCELLED), legendOf(listOf(stoppedLate)).marks)
    }

    @Test
    fun threadAndCoroutineBarsHaveSameCanvasHeight() {
        // полоса потока рисовалась в половине своего холста — тоньше, чем у корутины
        assertEquals(24.dp, barCanvasHeight(42.dp))
        assertEquals(14.dp, barCanvasHeight(18.dp))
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

        assertEquals(510f, drawnEndPx(instantEnd, pxPerMs = 1f, minWidthPx = 10f, now = 0))
        assertEquals(1_000f, drawnEndPx(longEnd, pxPerMs = 1f, minWidthPx = 10f, now = 0))
    }

    @Test
    fun legendListsThreadsByNumberWhileColorsKeepOrderOfAppearance() {
        assertEquals(
            listOf("main", "worker-1", "worker-2", "worker-10"),
            legendThreadOrder(listOf("worker-2", "worker-10", "main", "worker-1")),
        )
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

        assertEquals("приостановлена", laneDetail(sleeping))
        assertEquals("worker", laneDetail(working))
        assertEquals("main", laneDetail(done))
    }

    @Test
    fun markSymbolsInTextBecomeTheSameIconsAsOnTimeline() {
        // описание говорит «✕» и «💥» — на экране те же рисунки, что у дорожек, а не другой шрифтовой знак
        val text = withLaneMarks("остальные ✕, loader 💥, B ⊘")

        assertEquals("остальные ✕, loader 💥, B ⊘", text.text, "без рисунка — сам символ")
        assertEquals(
            listOf("mark:CANCELLED", "mark:FAILED", "mark:CANCELLING"),
            text.getStringAnnotations(0, text.length).map { it.item },
        )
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

        assertEquals("отменяется", laneDetail(waiting))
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
