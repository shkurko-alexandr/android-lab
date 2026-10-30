package shkurko.lab.coroutines.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import shkurko.lab.coroutines.core.lesson.Timeline
import shkurko.lab.coroutines.core.lesson.TimelineLanes
import shkurko.lab.coroutines.core.lesson.TimelineMode
import shkurko.lab.coroutines.core.trace.Lane
import shkurko.lab.coroutines.core.trace.LaneStatus
import shkurko.lab.coroutines.core.trace.SegmentKind
import shkurko.lab.coroutines.core.trace.TraceSnapshot
import shkurko.lab.coroutines.core.trace.Tracer
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Ширина подписи дорожки слева: шкала секунд начинается там же, где полосы. */
private val LabelWidth = 124.dp

/** Дорожка с подписью в две строки (имя + поток). */
private val FullRowHeight = 42.dp

/** Самый короткий отрезок: мгновенная работа на потоке (лог, возврат на main) — заметный блок, а не волосок. */
private val MinBarWidth = 4.dp

/** Значок итога — на этом расстоянии за концом полосы. */
private val MarkGap = 2.dp

/** Самая компактная дорожка: подпись в одну строку, полоса потоньше. */
private val MinRowHeight = 18.dp

/**
 * Таймлайн: каждая строка — корутина, поток или оба вида ([view]), по горизонтали — время.
 * Сплошная полоса цветом потока — корутина работает на нём, штриховка — заблокировала его,
 * пунктир — приостановлена: лежит в памяти, поток свободен.
 */
@Composable
fun TimelineView(
    tracer: Tracer,
    snapshot: TraceSnapshot,
    started: Boolean,
    modifier: Modifier = Modifier,
    startWindow: Duration = 2.seconds,
    view: TimelineLanes = TimelineLanes.COROUTINES,
    mode: TimelineMode = TimelineMode.SEPARATE,
) {
    val lanes = laneTreeOrder(snapshot.lanes)
    val anyActive = lanes.any { it.status == LaneStatus.ACTIVE }
    // Пока есть активные корутины, каждый кадр узнаём «текущее время», чтобы их полосы росли. Читают его
    // только рисование полос и шкала (раз в секунду) — иначе экран перекомпоновывался бы 60 раз в секунду.
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(tracer, anyActive) {
        if (anyActive) while (true) withFrameMillis { now = tracer.now() }
    }
    val windowMs by remember(lanes, startWindow) {
        derivedStateOf { timelineWindowMs(lanes, now, startWindow.inWholeMilliseconds) }
    }

    // поток без корутины виден только на дорожках потоков — иначе в легенде был бы цвет, которого нет на экране
    val work = if (view == TimelineLanes.COROUTINES) emptyList() else snapshot.threadWork
    val threads =
        threadOrder((lanes.flatMap { lane -> lane.segments.map { it.thread } } + work.map { it.thread }).distinct())
    val threadPalette = LabTheme.colors.threadPalette
    val threadColor = remember(threads, threadPalette) {
        { thread: String -> threadPalette[threads.indexOf(thread).coerceAtLeast(0) % threadPalette.size] }
    }

    Column(modifier) {
        Scale(windowMs, Modifier.padding(vertical = LabTheme.spacing.xs))
        if (lanes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // Опыт, блокирующий main, замораживает экран на этом кадре: подпись объясняет, чего ждём.
                Text(
                    if (started) {
                        "Опыт запущен — ждём корутины.\nЕсли пульс main стоит, поток занят: " +
                            "таймлайн появится, когда он освободится."
                    } else {
                        "Запусти опыт — здесь появятся корутины"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            // Высота дорожки подстраивается под их число: пока места хватает — подпись в две строки,
            // когда тесно — в одну. Если не влезают и компактные — список прокручивается.
            val showThreads = view != TimelineLanes.COROUTINES
            val showCoroutines = view != TimelineLanes.THREADS
            val both = showThreads && showCoroutines
            val headers = if (showCoroutines) {
                runHeaders(
                    lanes,
                    snapshot.runs,
                    mode == TimelineMode.COMPARE,
                )
            } else {
                emptyMap()
            }
            val threadRows = if (showThreads) threadRows(lanes, work) else emptyList()
            val rows = threadRows.size + (if (showCoroutines) lanes.size else 0) + headers.size + (if (both) 2 else 0)
            BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                val rowHeight = (maxHeight / rows).coerceIn(MinRowHeight, FullRowHeight)
                LazyColumn {
                    if (both) item(key = "threads") { SectionLabel("Потоки") }
                    threadRows.forEach { row ->
                        item(key = "thread-${row.thread}") {
                            ThreadRowView(row, { now }, windowMs, threadColor(row.thread), rowHeight)
                        }
                    }
                    if (both) item(key = "coroutines") { SectionLabel("Корутины") }
                    if (showCoroutines) {
                        lanes.forEach { lane ->
                            headers[lane.id]?.let { label ->
                                item(key = "run-${lane.run}") { RunHeader(label) }
                            }
                            item(key = lane.id) { LaneRow(lane, { now }, windowMs, threadColor, rowHeight) }
                        }
                    }
                }
            }
            // Под дорожками, а не над: легенда растёт по ходу опыта (новый значок) и не двигает полосы
            Legend(
                legendOf(lanes, showCoroutines, threadWork = work.isNotEmpty()),
                legendThreadOrder(threads),
                threadColor,
                Modifier.padding(top = LabTheme.spacing.m),
            )
        }
    }
}

@Composable
private fun LaneRow(
    lane: Lane,
    now: () -> Long,
    windowMs: Long,
    threadColor: (String) -> Color,
    rowHeight: Dp,
) {
    val colors = LabTheme.colors
    val compact = rowHeight < FullRowHeight
    val mark = laneMark(lane)
    val labelColor = when (mark) {
        LaneMark.CANCELLED, LaneMark.CANCELLING -> MaterialTheme.colorScheme.onSurfaceVariant
        LaneMark.FAILED -> colors.failed
        else -> MaterialTheme.colorScheme.onSurface
    }
    val title = (if (lane.depth > 0) "└ " else "") + "${mark.symbol} ${lane.name}"
    val detail = laneDetail(lane)
    val detailColor = when (lane.status) {
        LaneStatus.FAILED -> colors.failed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val marks = rememberLaneMarkInlines(MaterialTheme.colorScheme.background)
    Row(Modifier.height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(LabelWidth).padding(start = (lane.depth * 10).dp, end = LabTheme.spacing.xs)) {
            if (compact) {
                // одна строка: «✓ C1 · worker-3»
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = labelColor)) { append(withLaneMarks(title)) }
                        if (detail.isNotEmpty()) withStyle(SpanStyle(color = detailColor)) { append(" · $detail") }
                    },
                    inlineContent = marks,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = withLaneMarks(title),
                    inlineContent = marks,
                    style = MaterialTheme.typography.labelLarge,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = detailColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val gridColor = MaterialTheme.colorScheme.outlineVariant
        val neutral = MaterialTheme.colorScheme.onSurfaceVariant
        val markColors = markColors(MaterialTheme.colorScheme.background)
        Canvas(Modifier.weight(1f).height(barCanvasHeight(rowHeight)).clipToBounds()) {
            val pxPerMs = size.width / windowMs
            val now = now()
            for (second in 0..windowMs / 1000) {
                val x = second * 1000 * pxPerMs
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height))
            }
            lane.segments.forEach { segment ->
                val start = segment.startMs * pxPerMs
                val end = (segment.endMs ?: now) * pxPerMs
                drawBar(
                    barStyle(segment.kind),
                    threadColor(segment.thread),
                    neutral,
                    start,
                    maxOf(
                        MinBarWidth.toPx(),
                        end - start,
                    ),
                )
            }
            // итог — сразу за концом полосы, чтобы не искать его в подписи слева; ⊘ — в момент cancel()
            val r = minOf(MarkSize.toPx(), size.height) / 2
            if (mark != LaneMark.RUNNING && mark != LaneMark.CANCELLING) {
                val x = drawnEndPx(lane, pxPerMs, MinBarWidth.toPx(), now) + MarkGap.toPx() + r
                drawLaneMark(mark, Offset(x, size.height / 2), r, markColors)
            }
            cancelMarkMs(lane, minGapMs = (2 * r + MarkGap.toPx()) / pxPerMs)?.let { cancelMs ->
                drawLaneMark(LaneMark.CANCELLING, Offset(cancelMs * pxPerMs, size.height / 2), r, markColors)
            }
        }
    }
}

/** Дорожка потока: блоки корутин, которые его занимали, — цветом потока, как те же отрезки на дорожках корутин. */
@Composable
private fun ThreadRowView(row: ThreadRow, now: () -> Long, windowMs: Long, color: Color, rowHeight: Dp) {
    val compact = rowHeight < FullRowHeight
    val detail = threadDetail(row)
    Row(Modifier.height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(LabelWidth).padding(end = LabTheme.spacing.xs)) {
            Text(
                if (compact) "${row.thread} · $detail" else row.thread,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!compact) {
                Text(
                    detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val gridColor = MaterialTheme.colorScheme.outlineVariant
        val neutral = MaterialTheme.colorScheme.onSurfaceVariant
        val nameStyle = MaterialTheme.typography.labelSmall.copy(color = neutral)
        val measurer = rememberTextMeasurer()
        Canvas(Modifier.weight(1f).height(rowHeight - 4.dp).clipToBounds()) {
            val pxPerMs = size.width / windowMs
            val now = now()
            for (second in 0..windowMs / 1000) {
                val x = second * 1000 * pxPerMs
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height))
            }
            // имя корутины — над блоком, если влезает; полоса — в нижней половине, той же толщины, что у корутин
            // полоса — той же высоты, что у дорожки корутины: внизу холста, имя — над ней
            val barTop = size.height - barCanvasHeight(rowHeight).toPx()
            var nameEnd = -1f
            row.blocks.forEach { block ->
                val start = block.startMs * pxPerMs
                val end = (block.endMs ?: now) * pxPerMs
                inset(0f, barTop, 0f, 0f) {
                    drawBar(barStyle(block.kind), color, neutral, start, maxOf(MinBarWidth.toPx(), end - start))
                }
                if (!compact && block.labeled && start >= nameEnd) {
                    val name = measurer.measure(block.coroutine, nameStyle)
                    if (start + name.size.width <= size.width) {
                        drawText(name, topLeft = Offset(start, 0f))
                        nameEnd = start + name.size.width + 4.dp.toPx()
                    }
                }
            }
        }
    }
}

/** «Потоки» / «Корутины» — когда на таймлайне оба вида дорожек. */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = LabTheme.spacing.s, bottom = LabTheme.spacing.xs),
    )
}

/**
 * Ширина окна таймлайна, мс: до «сейчас», пока есть активные корутины, иначе до конца последней.
 * Начинается с [startMs] — окна, которое опыт задал с первого кадра ([Timeline.startWindow]), вверх до секунды.
 */
fun timelineWindowMs(lanes: List<Lane>, now: Long, startMs: Long = 2_000L): Long {
    val visibleEnd = if (lanes.any { it.status == LaneStatus.ACTIVE }) {
        now
    } else {
        lanes.maxOfOrNull { it.endMs ?: 0L }
            ?: 0L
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

internal enum class BarStyle { SOLID, HATCHED, DASHED }

internal fun barStyle(kind: SegmentKind): BarStyle = when (kind) {
    SegmentKind.RUNNING -> BarStyle.SOLID
    SegmentKind.BLOCKED -> BarStyle.HATCHED
    SegmentKind.SUSPENDED -> BarStyle.DASHED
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

@Composable
private fun RunHeader(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = LabTheme.spacing.xs),
    )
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

/** Отмена, после которой корутина работала дольше этого, видна меткой ⊘ — её объясняет легенда. */
private const val LEGEND_CANCEL_GAP_MS = 100f

/**
 * Правый край нарисованной полосы, px: короткий отрезок рисуется шириной [minWidthPx] от своего начала и может
 * выйти за конец корутины — значок итога ставится за ним, а не поверх.
 */
internal fun drawnEndPx(lane: Lane, pxPerMs: Float, minWidthPx: Float, now: Long): Float {
    val end = (lane.endMs ?: now) * pxPerMs
    val segments = lane.segments.maxOfOrNull { segment ->
        val start = segment.startMs * pxPerMs
        start + maxOf(minWidthPx, (segment.endMs ?: now) * pxPerMs - start)
    }
    return maxOf(end, segments ?: end)
}

/** Высота холста полосы — одна у дорожки корутины и у дорожки потока: полосы одной толщины. */
internal fun barCanvasHeight(rowHeight: Dp): Dp = (rowHeight - 4.dp).coerceAtMost(24.dp)

/**
 * Где на полосе метка ⊘ — момент `cancel()`: пока корутина отменяется и после, если она доработала заметно
 * позже сигнала (дольше [minGapMs]) — видно, что отмену получила, а остановилась только в конце. Отменилась
 * сразу — метки нет: её закрыл бы значок ✕ в конце.
 */
internal fun cancelMarkMs(lane: Lane, minGapMs: Float): Long? {
    val cancelMs = lane.cancelMs ?: return null
    val end = lane.endMs ?: return cancelMs
    return cancelMs.takeIf { end - cancelMs >= minGapMs }
}

/** Потоки в легенде — как дорожки потоков: main, потом по номеру; цвет при этом — по появлению ([threadOrder]). */
internal fun legendThreadOrder(threads: List<String>): List<String> = threads.sortedWith(threadRowOrder)

/** Порядок цветов потоков: main всегда первым цветом — во всех опытах один и тот же, остальные — по появлению. */
internal fun threadOrder(threads: List<String>): List<String> = threads.sortedBy { if (it == "main") 0 else 1 }

/** Подпись под именем дорожки: чем кончилась, «отменяется», «приостановлена», пока корутина спит, иначе — поток. */
internal fun laneDetail(lane: Lane): String {
    val last = lane.segments.lastOrNull()
    return when {
        lane.status == LaneStatus.CANCELLED -> "отменена"
        lane.status == LaneStatus.FAILED -> "ошибка: ${lane.cause ?: "?"}"
        lane.isCancelling -> "отменяется"
        lane.status == LaneStatus.ACTIVE && last?.kind == SegmentKind.SUSPENDED -> "приостановлена"
        else -> last?.thread.orEmpty()
    }
}

/** Полоса отрезка от [start] шириной [width] — та же отрисовка в дорожке и в легенде. */
private fun DrawScope.drawBar(style: BarStyle, color: Color, neutral: Color, start: Float, width: Float) {
    val h = size.height * 0.8f
    val top = (size.height - h) / 2
    val corner = CornerRadius(h / 4)
    when (style) {
        BarStyle.SOLID -> drawRoundRect(color, Offset(start, top), Size(width, h), corner)

        BarStyle.HATCHED -> clipPath(
            Path().apply {
                addRoundRect(RoundRect(start, top, start + width, top + h, corner))
            },
        ) {
            drawRect(color.copy(alpha = 0.3f), Offset(start, top), Size(width, h))
            val step = h / 2
            var x = start - h
            while (x < start + width) {
                drawLine(color, Offset(x, top + h), Offset(x + h, top), strokeWidth = step / 2)
                x += step
            }
        }

        BarStyle.DASHED -> drawLine(
            neutral,
            Offset(start, size.height / 2),
            Offset(start + width, size.height / 2),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(h / 3, h / 4)),
        )
    }
}

/**
 * Метки секунд над дорожками — у тех же линий сетки, что рисует [LaneRow]. Если все не помещаются,
 * подписана каждая 2-я, 5-я… ([scaleStepSeconds]).
 */
@Composable
private fun Scale(windowMs: Long, modifier: Modifier = Modifier) {
    val seconds = windowMs / 1000
    val gap = LabTheme.spacing.s
    Row(modifier) {
        Spacer(Modifier.width(LabelWidth))
        Layout(
            content = {
                for (second in 0..seconds) {
                    Text(
                        "$second с",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            modifier = Modifier.weight(1f),
        ) { measurables, constraints ->
            val labels = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val width = constraints.maxWidth
            val widest = labels.maxOf { it.width } + gap.roundToPx()
            val step = scaleStepSeconds(seconds, fits = (width / widest).coerceAtLeast(1))
            layout(width, labels.maxOf { it.height }) {
                labels.forEachIndexed { second, label ->
                    if (second % step != 0L) return@forEachIndexed
                    // метка по центру своей линии, крайние не выходят за края
                    val x = (second * width / seconds).toInt() - label.width / 2
                    label.place(x.coerceIn(0, width - label.width), 0)
                }
            }
        }
    }
}

/** Шаг подписей шкалы: каждая секунда, а если [fits] меток не хватает — каждые 2, 5, 10… */
internal fun scaleStepSeconds(seconds: Long, fits: Int): Long =
    listOf(1L, 2L, 5L, 10L, 20L, 30L, 60L).firstOrNull { seconds / it + 1 <= fits } ?: 60L

/** Что показать в легенде: только виды полос и значки, которые встретились в дорожках опыта. */
internal data class LegendContent(val bars: List<BarStyle>, val marks: List<LaneMark>)

internal fun legendOf(lanes: List<Lane>, coroutineLanes: Boolean = true, threadWork: Boolean = false): LegendContent {
    // на дорожках потоков нет ни пунктира (приостановленная корутина — ни на одном потоке), ни значков корутин;
    // поток без корутины ([threadWork]) — штриховка
    val styles = (
        lanes.flatMap { lane -> lane.segments.map { barStyle(it.kind) } } +
            listOfNotNull(BarStyle.HATCHED.takeIf { threadWork })
        )
        .toSet()
        .filter { coroutineLanes || it != BarStyle.DASHED }
    if (!coroutineLanes) return LegendContent(BarStyle.entries.filter { it in styles }, emptyList())
    // «идёт» не объясняем: точка видна только пока опыт идёт, а итог — у каждой дорожки
    // ⊘ на полосе остаётся и у закончившейся дорожки — объясняем его и тогда
    val marks = lanes.map(::laneMark).toSet() +
        listOfNotNull(LaneMark.CANCELLING.takeIf { lanes.any { cancelMarkMs(it, LEGEND_CANCEL_GAP_MS) != null } })
    return LegendContent(
        BarStyle.entries.filter { it in styles },
        LaneMark.entries.filter { it in marks && it != LaneMark.RUNNING },
    )
}

/** Легенда переносится на новые строки, а не уезжает вбок: прокрутку вбок никто не замечал. */
@Composable
private fun Legend(content: LegendContent, threads: List<String>, threadColor: (String) -> Color, modifier: Modifier) {
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    // Потоки — последней строкой: их бывает много, и они переносятся, не сдвигая остальное.
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
        LegendRow("Полоса") {
            content.bars.forEach { LegendItem(neutral, it.label, it) }
        }
        if (content.marks.isNotEmpty()) {
            LegendRow("Значки") {
                content.marks.forEach { mark ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LaneMarkIcon(mark)
                        Spacer(Modifier.width(LabTheme.spacing.xs))
                        Text(mark.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        LegendRow("Потоки") {
            threads.forEach { LegendItem(threadColor(it), it, BarStyle.SOLID) }
        }
    }
}

private val BarStyle.label: String
    get() = when (this) {
        BarStyle.SOLID -> "работает"
        BarStyle.HATCHED -> "поток заблокирован"
        BarStyle.DASHED -> "приостановлена, поток свободен"
    }

@Composable
private fun LegendRow(label: String, items: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        items()
    }
}

@Composable
private fun LegendItem(color: Color, label: String, style: BarStyle) {
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = 16.dp, height = 12.dp)) { drawBar(style, color, neutral, 0f, size.width) }
        Spacer(Modifier.width(LabTheme.spacing.xs))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
