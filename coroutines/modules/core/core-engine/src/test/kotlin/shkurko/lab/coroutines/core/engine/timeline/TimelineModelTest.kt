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
import shkurko.lab.coroutines.core.engine.trace.ThreadWork
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot

class TimelineModelTest {

    @Test
    fun plainThreadWorkWithoutCoroutinesIsDrawnAndStretchesWindow() {
        val work = listOf(
            ThreadWork(1, "loader", "Thread.sleep(1000)", startMs = 0, endMs = 4_500),
            ThreadWork(2, "main", "показ", startMs = 4_500),
        )
        val model = TimelineModel.of(TraceSnapshot(threadWork = work), TimelineLanes.THREADS, TimelineMode.SEPARATE)

        assertTrue(!model.isEmpty, "опыт на обычных потоках: дорожек корутин нет, а работа потоков есть")
        assertTrue(model.anyActive, "работа на main ещё идёт")
        assertTrue(model.windowMs(now = 4_600, startMs = 2_000) >= 5_000, "шкала дотягивается до конца работы")
    }

    @Test
    fun computingThreadIsSolidNotBlockedInLegend() {
        val work = listOf(ThreadWork(1, "cpu-1", "фото 1", startMs = 0, endMs = 1_000, kind = SegmentKind.RUNNING))
        val model = TimelineModel.of(TraceSnapshot(threadWork = work), TimelineLanes.THREADS, TimelineMode.SEPARATE)

        assertEquals(listOf(BarStyle.SOLID), model.legend.bars, "поток считает — работает, а не заблокирован")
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
        // опыт dispatchers/unconfined: «после delay» длится миллисекунды, но рисуется 10 px — значок не должен лечь на неё
        val lane = lane(
            Segment(SegmentKind.SUSPENDED, "main", 0, 500, seq = 1, endSeq = 2),
            Segment(SegmentKind.RUNNING, "DefaultExecutor", 500, 501, seq = 2, endSeq = 3),
        ).copy(status = LaneStatus.COMPLETED, endMs = 501)

        val g = geometries(listOf(lane), widthPx = 1_000f, windowMs = 1_000).single()

        val last = g.spans.last()
        assertTrue(last.endPx - last.startPx >= metrics.minBarPx, "черта не уже 10 px: $last")
        assertEquals(last.endPx + metrics.gapPx + metrics.markPx / 2, g.endMarkX, "значок — сразу за чертой")
    }

    @Test
    fun nextSegmentStartsAfterShortSegmentDrawnWiderThanItLasts() {
        // опыт suspension/suspend-not-background, шаг «Через withContext»: старт на main длится миллисекунды, рисуется 10 px — работа на worker начинается
        // за ним, а не поверх, иначе старт на main не виден
        val lane = lane(
            Segment(SegmentKind.RUNNING, "main", 0, 2, seq = 1, endSeq = 2),
            Segment(SegmentKind.RUNNING, "worker-1", 2, 2_000, seq = 2, endSeq = 3),
            Segment(SegmentKind.RUNNING, "main", 2_000, 2_001, seq = 3, endSeq = 4),
        ).copy(status = LaneStatus.COMPLETED, endMs = 2_001)

        val spans = geometries(listOf(lane), widthPx = 200f, windowMs = 2_000).single().spans

        assertTrue(spans.first().endPx - spans.first().startPx >= metrics.minBarPx, "${spans.first()}")
        spans.zipWithNext().forEach { (previous, next) ->
            assertEquals(previous.endPx, next.startPx, "следующий — сразу за предыдущим: $previous / $next")
        }
    }

    @Test
    fun startsAtSameMomentStandAtSameXOnThreadAndOnCoroutineRows() {
        // три корутины стартуют на main в 0ms и засыпают — засечки на потоке встали лесенкой,
        // а у корутин все в 0: дорожки потоков и корутин разошлись
        val lanes = (1..3).map { i ->
            lane(
                Segment(SegmentKind.RUNNING, "main", 0, 0, seq = 2L * i - 1, endSeq = 2L * i),
                Segment(SegmentKind.SUSPENDED, "main", 0, 500, seq = 2L * i, endSeq = 10L + i),
            ).copy(id = i, name = "c$i")
        }

        // сверху — дорожка потока main, под ней — корутины
        val rows = geometries(lanes, widthPx = 500f, windowMs = 1_000, TimelineLanes.BOTH)
        val onThread = rows.first().spans.map { it.startPx to it.endPx }
        val onCoroutines = rows.drop(1).map { g -> g.spans.first().let { it.startPx to it.endPx } }

        assertEquals(onCoroutines, onThread)
        assertEquals(3, onThread.map { it.first }.distinct().size, "засечки одного момента — лесенкой: $onThread")
    }

    @Test
    fun instantWorkNextToBlockOnSameThreadMergesIntoBlockInsteadOfTick() {
        // опыт context/with-context-temporary: перед и после Thread.sleep на IO — засечки по 0ms, читались как работа
        // посреди ожидания. Старт на main и конец на main — события, они остаются.
        val lane = lane(
            Segment(SegmentKind.RUNNING, "main", 0, 1),
            Segment(SegmentKind.RUNNING, "io-1", 1, 2),
            Segment(SegmentKind.BLOCKED, "io-1", 2, 602),
            Segment(SegmentKind.RUNNING, "io-1", 602, 603),
            Segment(SegmentKind.RUNNING, "main", 603, 604),
        ).copy(status = LaneStatus.COMPLETED, endMs = 604)

        val bars = TimelineModel.of(TraceSnapshot(lanes = listOf(lane)), TimelineLanes.BOTH, TimelineMode.SEPARATE)
            .rows.filterIsInstance<TimelineRow.Track>().map { track -> track.bars.map { it.startMs to it.endMs } }

        assertEquals(
            listOf(
                listOf(0L to 1L, 603L to 604L), // main
                listOf(1L to 603L), // io-1: одна штриховка
                listOf(0L to 1L, 1L to 603L, 603L to 604L), // корутина
            ),
            bars,
        )
    }

    @Test
    fun wakeUpAtCancelGivesWayToCancelMarkWhenCoroutineGoesOn() {
        // job-states «Отмена»: в момент cancel() корутина просыпается в finally — засечка ложилась под ⊘
        val lane = lane(
            Segment(SegmentKind.RUNNING, "main", 0, 0),
            Segment(SegmentKind.SUSPENDED, "main", 0, 300),
            Segment(SegmentKind.RUNNING, "main", 300, 300),
            Segment(SegmentKind.SUSPENDED, "main", 300, 1_100),
            Segment(SegmentKind.RUNNING, "main", 1_100, 1_100),
        ).copy(status = LaneStatus.CANCELLED, endMs = 1_100, cancelMs = 300)

        val bars = TimelineModel.of(
            TraceSnapshot(lanes = listOf(lane)),
            TimelineLanes.COROUTINES,
            TimelineMode.SEPARATE,
        )
            .rows.filterIsInstance<TimelineRow.Track>().single().bars

        assertEquals(
            listOf(BarStyle.SOLID, BarStyle.DASHED, BarStyle.DASHED, BarStyle.SOLID),
            bars.map { it.style },
            "старт и конец — засечки, в момент отмены — только ⊘",
        )
        assertEquals(300L, bars[2].startMs)
    }

    @Test
    fun secondsStayEvenWhenManyTicksHappenAtOneMoment() {
        // опыт structured/broken-tree: засечки около 1s растягивали ось — секунда 1→2 была на треть шире
        val lanes = (1..3).map { i ->
            lane(
                Segment(SegmentKind.SUSPENDED, "main", 0, 1_000, seq = i * 10L, endSeq = i * 10L + 1),
                Segment(SegmentKind.RUNNING, "main", 1_000, 1_000, seq = i * 10L + 1, endSeq = i * 10L + 2),
            ).copy(id = i, name = "c$i")
        }
        val tracks = TimelineModel.of(TraceSnapshot(lanes = lanes), TimelineLanes.COROUTINES, TimelineMode.SEPARATE)
            .rows.filterIsInstance<TimelineRow.Track>()
        val axis = TimelineAxis.of(tracks, widthPx = 300f, windowMs = 3_000, minBarPx = metrics.minBarPx)

        val seconds = (0..3).map { axis.x(it * 1_000L, TimelineAxis.BEFORE) }

        assertEquals(listOf(0f, 100f, 200f, 300f), seconds, "сетка — по настоящему времени")
    }

    @Test
    fun tickStaysOneTickWideWhenOtherCoroutinesEndInsideIt() {
        // опыт structured/cancel-down: с Main.immediate дети отменяются прямо внутри cancel() у canceller — его засечка
        // вбирала их засечки и становилась «жирной»
        val canceller = lane(
            Segment(SegmentKind.SUSPENDED, "main", 0, 1_000, seq = 1, endSeq = 2),
            Segment(SegmentKind.RUNNING, "main", 1_000, 1_002, seq = 2, endSeq = 9),
        ).copy(id = 1, name = "canceller", status = LaneStatus.COMPLETED, endMs = 1_002)
        val children = (2..4).map { i ->
            lane(
                Segment(SegmentKind.SUSPENDED, "main", 0, 1_001, seq = 10L + i, endSeq = i * 2L - 1),
                Segment(SegmentKind.RUNNING, "main", 1_001, 1_001, seq = i * 2L - 1, endSeq = i * 2L),
            ).copy(id = i, name = "c$i", status = LaneStatus.CANCELLED, endMs = 1_001)
        }

        val tick = geometries(listOf(canceller) + children, widthPx = 300f, windowMs = 3_000).first().spans.last()

        assertEquals(metrics.minBarPx, tick.endPx - tick.startPx, 0.01f, "засечка — одна ширина: $tick")
    }

    @Test
    fun endMarkStandsRightAfterOwnBarNotAfterAllEventsOfThatMoment() {
        // 5.2: значок child B «отъезжал» за засечки соседей той же миллисекунды
        val first = lane(
            Segment(SegmentKind.SUSPENDED, "main", 0, 1_000, seq = 1, endSeq = 3),
            Segment(SegmentKind.RUNNING, "main", 1_000, 1_000, seq = 3, endSeq = 4),
        ).copy(id = 1, name = "b", status = LaneStatus.CANCELLED, endMs = 1_000)
        val later = lane(
            Segment(SegmentKind.SUSPENDED, "main", 0, 1_000, seq = 2, endSeq = 5),
            Segment(SegmentKind.RUNNING, "main", 1_000, 1_000, seq = 5, endSeq = 6),
        ).copy(id = 2, name = "c", status = LaneStatus.CANCELLED, endMs = 1_000)

        val g = geometries(listOf(first, later), widthPx = 300f, windowMs = 3_000).first()

        assertEquals(g.spans.last().endPx + metrics.gapPx + metrics.markPx / 2, g.endMarkX)
    }

    @Test
    fun secondRunOfComparisonStartsAtZero() {
        // опыт suspension/cancel-suspend: засечки первого запуска в те же миллисекунды сдвигали второй вправо
        fun run(run: Int, seq: Long) = lane(
            Segment(SegmentKind.RUNNING, "main", 0, 0, seq = seq, endSeq = seq + 1),
            Segment(SegmentKind.SUSPENDED, "main", 0, 500, seq = seq + 1, endSeq = seq + 2),
        ).copy(id = run + 1, name = "r$run", run = run)

        val second = geometries(listOf(run(0, seq = 1), run(1, seq = 10)), widthPx = 300f, windowMs = 3_000)[1]

        assertEquals(0f, second.spans.first().startPx)
    }

    @Test
    fun threadBlocksAreNotLabeledWhenCoroutineRowsAreBelowExceptThreadWithoutCoroutine() {
        // опыт suspension/delay-not-blocking: «C1» над засечками потока смущал — чья работа, видно по дорожкам корутин внизу.
        // Поток старого API (1.6 «ждёт сервер») корутиной не подписан — его подпись остаётся.
        val lane = lane(
            Segment(SegmentKind.RUNNING, "worker", 0, 0),
            Segment(SegmentKind.SUSPENDED, "worker", 0, 1_000),
        )
        val snapshot =
            TraceSnapshot(lanes = listOf(lane), threadWork = listOf(ThreadWork(9, "legacy-api", "ждёт сервер", 0, 900)))
        fun names(view: TimelineLanes) = TimelineModel.of(snapshot, view, TimelineMode.SEPARATE).rows
            .filterIsInstance<TimelineRow.Track>().filter { it.key.startsWith("thread-") }
            .associate { track -> track.label.title to track.bars.mapNotNull { it.name } }

        assertEquals(mapOf("worker" to emptyList(), "legacy-api" to listOf("ждёт сервер")), names(TimelineLanes.BOTH))
        assertEquals(listOf("c"), names(TimelineLanes.THREADS)["worker"], "без дорожек корутин — подписаны")
    }

    private val metrics = TrackMetrics(minBarPx = 10f, markPx = 14f, gapPx = 2f)

    /** Геометрия всех дорожек по общей оси — как их рисует таймлайн. */
    private fun geometries(
        lanes: List<Lane>,
        widthPx: Float,
        windowMs: Long,
        view: TimelineLanes = TimelineLanes.COROUTINES,
    ): List<TrackGeometry> {
        val tracks = TimelineModel.of(TraceSnapshot(lanes = lanes), view, TimelineMode.SEPARATE)
            .rows.filterIsInstance<TimelineRow.Track>()
        val axis = TimelineAxis.of(tracks, widthPx, windowMs, metrics.minBarPx)
        return tracks.map { TrackGeometry.of(it, axis, now = 0, metrics) }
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
        assertEquals(3_000L, timelineWindowMs(listOf(done(2_050)), now = 2_050), "конец 2050ms в окне 2s срезан")
        assertEquals(2_000L, timelineWindowMs(listOf(done(1_800)), now = 1_800))
    }

    @Test
    fun windowStartsAtExperimentStartWindowAndGrowsOnlyIfExperimentRunsLonger() {
        val active = listOf(lane(Segment(SegmentKind.RUNNING, "main", 0)))

        assertEquals(4_000L, timelineWindowMs(emptyList(), now = 0, startMs = 4_000), "до запуска — уже 4s")
        assertEquals(
            4_000L,
            timelineWindowMs(active, now = 3_100, startMs = 4_000),
            "три корутины по 1s — без скачков",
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
