package shkurko.lab.coroutines.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/** Самая компактная дорожка: подпись в одну строку, полоса потоньше. */
private val MinRowHeight = 18.dp

/**
 * Таймлайн: каждая строка — корутина, по горизонтали — время.
 * Толстая полоса — корутина выполняется на потоке, тонкая — приостановлена (поток свободен).
 */
@Composable
fun TimelineView(
    tracer: Tracer,
    snapshot: TraceSnapshot,
    colorByThread: Boolean,
    started: Boolean,
    modifier: Modifier = Modifier,
) {
    // Каждый кадр узнаём «текущее время», чтобы полосы активных корутин росли.
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(tracer) {
        while (true) withFrameMillis { now = tracer.now() }
    }

    val lanes = snapshot.lanes
    val anyActive = lanes.any { it.status == LaneStatus.ACTIVE }
    val visibleEnd = if (anyActive) now else lanes.maxOfOrNull { it.endMs ?: 0L } ?: 0L
    val windowMs = maxOf(2_000L, (visibleEnd + 999) / 1000 * 1000) // округляем вверх до секунды

    val threads = lanes.flatMap { lane -> lane.segments.map { it.thread } }.distinct()
    val threadPalette = LabTheme.colors.threadPalette
    val threadColor = { thread: String -> threadPalette[threads.indexOf(thread).coerceAtLeast(0) % threadPalette.size] }

    Column(modifier) {
        Legend(colorByThread, threads, threadColor)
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
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val rowHeight = (maxHeight / lanes.size).coerceIn(MinRowHeight, FullRowHeight)
                LazyColumn(Modifier.fillMaxSize()) {
                    items(lanes, key = { it.id }) { lane ->
                        LaneRow(lane, now, windowMs, colorByThread, threadColor, rowHeight)
                    }
                }
            }
        }
    }
}

@Composable
private fun LaneRow(
    lane: Lane,
    now: Long,
    windowMs: Long,
    colorByThread: Boolean,
    threadColor: (String) -> Color,
    rowHeight: Dp,
) {
    val colors = LabTheme.colors
    val compact = rowHeight < FullRowHeight
    val (icon, labelColor) = when {
        lane.isCancelling -> "⊘" to colors.blocked
        lane.status == LaneStatus.ACTIVE -> "●" to colors.running
        lane.status == LaneStatus.COMPLETED -> "✓" to MaterialTheme.colorScheme.onSurface
        lane.status == LaneStatus.CANCELLED -> "✕" to MaterialTheme.colorScheme.onSurfaceVariant
        else -> "💥" to colors.failed
    }
    val title = (if (lane.depth > 0) "└ " else "") + "$icon ${lane.name}"
    val detail = lane.cause ?: lane.segments.lastOrNull()?.thread.orEmpty()
    val detailColor = if (lane.status ==
        LaneStatus.FAILED
    ) {
        colors.failed
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(Modifier.height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(LabelWidth).padding(start = (lane.depth * 10).dp, end = LabTheme.spacing.xs)) {
            if (compact) {
                // одна строка: «✓ C1 · worker-3»
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = labelColor)) { append(title) }
                        if (detail.isNotEmpty()) withStyle(SpanStyle(color = detailColor)) { append(" · $detail") }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = title,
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
        val cancelMarkColor = MaterialTheme.colorScheme.onSurfaceVariant
        Canvas(Modifier.weight(1f).height((rowHeight - 4.dp).coerceAtMost(24.dp))) {
            val pxPerMs = size.width / windowMs
            for (second in 0..windowMs / 1000) {
                val x = second * 1000 * pxPerMs
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height))
            }
            lane.segments.forEach { segment ->
                val start = segment.startMs * pxPerMs
                val end = (segment.endMs ?: now) * pxPerMs
                val width = maxOf(2f, end - start)
                val thin = segment.kind == SegmentKind.SUSPENDED
                val color = when (barColor(segment.kind, colorByThread)) {
                    BarColor.THREAD -> threadColor(segment.thread)
                    BarColor.SUSPENDED -> colors.suspended
                    BarColor.BLOCKED -> colors.blocked
                    BarColor.RUNNING -> colors.running
                }
                val h = if (thin) size.height * 0.25f else size.height * 0.8f
                drawRoundRect(color, Offset(start, (size.height - h) / 2), Size(width, h), CornerRadius(h / 4))
            }
            if (lane.status == LaneStatus.FAILED || lane.status == LaneStatus.CANCELLED) {
                val x = (lane.endMs ?: now) * pxPerMs
                val color = if (lane.status == LaneStatus.FAILED) colors.failed else cancelMarkColor
                drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = 4f)
            }
        }
    }
}

internal enum class BarColor { THREAD, RUNNING, SUSPENDED, BLOCKED }

/** Цвет полосы: по статусу или по потоку. По потоку и приостановка цветная — что она приостановка, видно по толщине. */
internal fun barColor(kind: SegmentKind, colorByThread: Boolean): BarColor = when {
    colorByThread -> BarColor.THREAD
    kind == SegmentKind.SUSPENDED -> BarColor.SUSPENDED
    kind == SegmentKind.BLOCKED -> BarColor.BLOCKED
    else -> BarColor.RUNNING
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

/** Легенда переносится на новые строки, а не уезжает вбок: прокрутку вбок никто не замечал. */
@Composable
private fun Legend(colorByThread: Boolean, threads: List<String>, threadColor: (String) -> Color) {
    val colors = LabTheme.colors
    // По строке на смысл: цвет, толщина, значки — раньше всё шло подряд, а толщину не объясняли вовсе.
    Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
        LegendRow(if (colorByThread) "Потоки" else "Цвет") {
            if (colorByThread) {
                threads.forEach { LegendItem(threadColor(it), it) }
                if (threads.isEmpty()) Text("появятся при запуске", style = MaterialTheme.typography.labelMedium)
            } else {
                LegendItem(colors.running, "выполняется")
                LegendItem(colors.blocked, "поток заблокирован")
                LegendItem(colors.suspended, "приостановлена")
            }
        }
        val neutral = MaterialTheme.colorScheme.onSurfaceVariant
        LegendRow("Толщина") {
            LegendItem(neutral, "на потоке")
            LegendItem(neutral, "поток свободен", thin = true)
        }
        LegendRow("Значки") {
            listOf("✓ готово", "✕ отменена", "⊘ отменяется", "💥 ошибка").forEach {
                Text(it, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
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
private fun LegendItem(color: Color, label: String, thin: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(
                width = 14.dp,
                height = if (thin) 3.dp else 10.dp,
            ).background(color, MaterialTheme.shapes.extraSmall),
        )
        Spacer(Modifier.width(LabTheme.spacing.xs))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
