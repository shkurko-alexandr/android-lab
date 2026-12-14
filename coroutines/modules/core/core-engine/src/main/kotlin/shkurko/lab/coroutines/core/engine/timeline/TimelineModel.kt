package shkurko.lab.coroutines.core.engine.timeline

import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.SegmentKind
import shkurko.lab.coroutines.core.engine.trace.ThreadWork
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot

/**
 * Что рисует таймлайн — готовая модель вида из снимка Tracer: строки сверху вниз, легенда, порядок цветов потоков.
 * Здесь все решения (порядок дорожек, подписи, значки, что объяснять в легенде); Composable только рисует.
 * Правила — `docs/product/specs/experiments.md`, правило 14.
 */
data class TimelineModel(
    val rows: List<TimelineRow>,
    val legend: LegendContent,
    /** Потоки в порядке цветов палитры: main — первым, остальные — по появлению, чтобы не перекрашивались. */
    val threadColors: List<String>,
    /** Потоки в легенде — как дорожки потоков: main, потом по номеру. */
    val legendThreads: List<String>,
    private val lanes: List<Lane>,
    /** Работа обычных потоков, которую видно на дорожках потоков: в опыте без корутин — всё, что есть на таймлайне. */
    private val work: List<ThreadWork> = emptyList(),
) {
    val isEmpty: Boolean get() = lanes.isEmpty() && work.isEmpty()
    val anyActive: Boolean get() = anyActive(lanes, work)

    fun windowMs(now: Long, startMs: Long): Long = timelineWindowMs(lanes, now, startMs, work)

    companion object {
        fun of(snapshot: TraceSnapshot, view: TimelineLanes, mode: TimelineMode): TimelineModel {
            val lanes = laneTreeOrder(snapshot.lanes).map { it.copy(segments = eventSegments(it)) }
            val showThreads = view != TimelineLanes.COROUTINES
            val showCoroutines = view != TimelineLanes.THREADS
            // поток без корутины виден только на дорожках потоков — иначе в легенде был бы цвет, которого нет на экране
            val work = if (showThreads) snapshot.threadWork else emptyList()
            val threads = threadOrder(
                (
                    lanes.flatMap { lane -> lane.segments.map { it.thread } } +
                        work.map { it.thread }
                    ).distinct(),
            )
            val rows = buildList {
                if (showThreads && showCoroutines) add(TimelineRow.Section("Потоки"))
                // чья работа на потоке, видно по дорожкам корутин внизу — подпись над блоком была бы лишней
                if (showThreads) {
                    threadRows(lanes, work).forEach {
                        add(threadTrack(it, labelCoroutines = !showCoroutines))
                    }
                }
                if (showThreads && showCoroutines) add(TimelineRow.Section("Корутины"))
                if (showCoroutines) {
                    val headers = runHeaders(lanes, snapshot.runs, mode == TimelineMode.COMPARE)
                    lanes.forEach { lane ->
                        headers[lane.id]?.let { add(TimelineRow.RunHeader(it, lane.run)) }
                        add(laneTrack(lane))
                    }
                }
            }
            return TimelineModel(
                rows = rows,
                legend = legendOf(lanes, showCoroutines, threadKinds = work.map { it.kind }.toSet()),
                threadColors = threads,
                legendThreads = threads.sortedWith(threadRowOrder),
                lanes = lanes,
                work = work,
            )
        }
    }
}

/** Строка таймлайна. */
sealed interface TimelineRow {
    val key: String

    /** «Потоки» / «Корутины» — когда на таймлайне оба вида дорожек. */
    data class Section(val title: String) : TimelineRow {
        override val key get() = "section-$title"
    }

    /** «▶ Параллельно» — над первой дорожкой запуска в сравнении. */
    data class RunHeader(val label: String, val run: Int) : TimelineRow {
        override val key get() = "run-$run"
    }

    /**
     * Дорожка корутины или потока. [mark] — значок итога и подписи (у потока — нет); [endMs] — конец корутины;
     * [cancelMs] — момент `cancel()`, метка ⊘; [namesAbove] — над блоками имена корутин (дорожка потока).
     */
    data class Track(
        override val key: String,
        val label: TrackLabel,
        val bars: List<Bar>,
        val mark: LaneMark? = null,
        val endMs: Long? = null,
        val cancelMs: Long? = null,
        val namesAbove: Boolean = false,
    ) : TimelineRow
}

/** Подпись дорожки слева: [title] с символом значка (рисуется значком), [detail] — строкой ниже, [indent] — глубина. */
data class TrackLabel(
    val title: String,
    val detail: String,
    val titleTone: Tone,
    val detailTone: Tone,
    val indent: Int = 0,
)

/** Тон подписи — цвет выбирает экран: обычный, приглушённый (отмена), ошибка. */
enum class Tone { NORMAL, MUTED, FAILED }

/**
 * Как выглядит отрезок: сплошной — работает на потоке, штриховка — заблокировал поток, пунктир — приостановлен,
 * точки — тело кончилось, Job ждёт детей.
 */
enum class BarStyle(val label: String) {
    SOLID("работает"),
    HATCHED("поток заблокирован"),
    DASHED("приостановлена, поток свободен"),
    DOTTED("ждёт детей (Completing)"),
}

/**
 * Отрезок полосы, мс: [endMs] null — ещё идёт; цвет — поток [thread]; [name] — подпись над блоком дорожки потока.
 * [seq], [endSeq] — события Tracer на его концах ([shkurko.lab.coroutines.core.engine.trace.Segment.seq]);
 * [run] — запуск опыта: в сравнении у каждого запуска своя раскладка засечек.
 */
data class Bar(
    val startMs: Long,
    val endMs: Long?,
    val style: BarStyle,
    val thread: String,
    val name: String? = null,
    val seq: Long = 0,
    val endSeq: Long = 0,
    val run: Int = 0,
)

internal fun barStyle(kind: SegmentKind): BarStyle = when (kind) {
    SegmentKind.RUNNING -> BarStyle.SOLID
    SegmentKind.BLOCKED -> BarStyle.HATCHED
    SegmentKind.SUSPENDED -> BarStyle.DASHED
    SegmentKind.COMPLETING -> BarStyle.DOTTED
}

private fun laneTrack(lane: Lane): TimelineRow.Track {
    val view = laneView(lane)
    return TimelineRow.Track(
        key = "lane-${lane.id}",
        label = TrackLabel(
            title = (if (lane.depth > 0) "└ " else "") + "${view.mark.symbol} ${lane.name}",
            detail = view.detail,
            titleTone = view.titleTone,
            detailTone = view.detailTone,
            indent = lane.depth,
        ),
        bars = lane.segments.map {
            Bar(it.startMs, it.endMs, barStyle(it.kind), it.thread, seq = it.seq, endSeq = it.endSeq, run = lane.run)
        },
        mark = view.mark,
        endMs = lane.endMs,
        cancelMs = lane.cancelMs,
    )
}

private fun threadTrack(row: ThreadRow, labelCoroutines: Boolean): TimelineRow.Track {
    val bars = row.blocks.map { block ->
        Bar(
            block.startMs,
            block.endMs,
            barStyle(block.kind),
            row.thread,
            block.coroutine.takeIf { block.labeled && (labelCoroutines || block.plain) },
            block.seq,
            block.endSeq,
            block.run,
        )
    }
    return TimelineRow.Track(
        key = "thread-${row.thread}",
        label = TrackLabel(row.thread, threadDetail(row), Tone.NORMAL, Tone.MUTED),
        bars = bars,
        namesAbove = bars.any { it.name != null },
    )
}

/** Опыт на таймлайне ещё идёт: жива корутина или занят обычный поток — полосы растут до «сейчас». */
private fun anyActive(lanes: List<Lane>, work: List<ThreadWork>): Boolean =
    lanes.any { it.status == LaneStatus.ACTIVE } || work.any { it.endMs == null }

/**
 * Ширина окна таймлайна, мс: до «сейчас», пока есть активные корутины, иначе до конца последней.
 * Начинается с [startMs] — окна, которое опыт задал с первого кадра ([Timeline.startWindow]), вверх до секунды.
 */
fun timelineWindowMs(lanes: List<Lane>, now: Long, startMs: Long = 2_000L, work: List<ThreadWork> = emptyList()): Long {
    val visibleEnd = if (anyActive(lanes, work)) {
        now
    } else {
        maxOf(lanes.maxOfOrNull { it.endMs ?: 0L } ?: 0L, work.maxOfOrNull { it.endMs ?: 0L } ?: 0L)
    }
    // Ступени Фибоначчи: окно растёт в ~1,6 раза — редко и без большой пустоты справа. Конец — не дальше 90 % окна:
    // полоса видна целиком, с меткой конца, а не срезана краем.
    var window = (startMs + 999) / 1000
    var (step, next) = 2L to 3L
    while (visibleEnd * 10 > window * 1000 * 9) {
        while (step <= window) step = next.also { next += step }
        window = step
    }
    return window * 1000
}

/**
 * Подписи запусков над их первыми дорожками: id дорожки → «▶ Параллельно». В сравнении ([compare]) — с первого
 * запуска, чтобы второй не сдвигал дорожки первого; в остальных режимах — только если дорожки из нескольких запусков.
 */
internal fun runHeaders(lanes: List<Lane>, runs: List<String>, compare: Boolean = false): Map<Int, String> {
    if (!compare && lanes.map { it.run }.distinct().size < 2) return emptyMap()
    return lanes.filterIndexed { i, lane -> i == 0 || lanes[i - 1].run != lane.run }
        .associate { it.id to "▶ " + runs.getOrElse(it.run) { "" } }
}

/**
 * Дорожки деревом: дети — сразу под своим родителем, соседи — в порядке появления, запуски сравнения — по очереди.
 * В порядке `watch()` ребёнок, появившийся позже соседнего корня, вставал бы под чужую корутину.
 */
internal fun laneTreeOrder(lanes: List<Lane>): List<Lane> {
    val ids = lanes.map { it.id }.toSet()
    val children = lanes.groupBy { lane -> lane.parentId?.takeIf { it in ids } }
    fun subtree(lane: Lane): List<Lane> = listOf(lane) + children[lane.id].orEmpty().flatMap(::subtree)
    return children[null].orEmpty().sortedBy { it.run }.flatMap(::subtree)
}

/** Порядок цветов потоков: main всегда первым цветом — во всех опытах один и тот же, остальные — по появлению. */
internal fun threadOrder(threads: List<String>): List<String> = threads.sortedBy { if (it == "main") 0 else 1 }

/** Что показать в легенде: только виды полос и значки, которые встретились в дорожках опыта. */
data class LegendContent(val bars: List<BarStyle>, val marks: List<LaneMark>)

/** Отмена, после которой корутина работала дольше этого, видна меткой ⊘ — её объясняет легенда. */
internal const val LEGEND_CANCEL_GAP_MS = 100L

internal fun legendOf(
    lanes: List<Lane>,
    coroutineLanes: Boolean = true,
    threadKinds: Set<SegmentKind> = emptySet(),
): LegendContent {
    // на дорожках потоков нет ни пунктира (приостановленная корутина — ни на одном потоке), ни значков корутин;
    // поток без корутины ([threadKinds]) — штриховка, если ждёт, и сплошная, если считает
    val styles = (
        lanes.flatMap { lane -> lane.segments.map { barStyle(it.kind) } } +
            threadKinds.map(::barStyle)
        )
        .toSet()
        .filter { coroutineLanes || it.onThreadRows }
    if (!coroutineLanes) return LegendContent(BarStyle.entries.filter { it in styles }, emptyList())
    // «идёт» не объясняем: точка видна только пока опыт идёт, а итог — у каждой дорожки
    // ⊘ на полосе остаётся и у закончившейся дорожки — объясняем его и тогда
    val marks = lanes.map { laneView(it).mark }.toSet() +
        listOfNotNull(
            LaneMark.CANCELLING.takeIf {
                lanes.any { lane -> cancelMarkMs(lane.cancelMs, lane.endMs, LEGEND_CANCEL_GAP_MS.toFloat()) != null }
            },
        )
    return LegendContent(
        BarStyle.entries.filter { it in styles },
        LaneMark.entries.filter { it in marks && it != LaneMark.RUNNING },
    )
}
