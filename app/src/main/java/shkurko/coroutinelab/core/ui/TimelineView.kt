package shkurko.coroutinelab.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shkurko.coroutinelab.core.trace.Lane
import shkurko.coroutinelab.core.trace.LaneStatus
import shkurko.coroutinelab.core.trace.SegmentKind
import shkurko.coroutinelab.core.trace.TraceSnapshot
import shkurko.coroutinelab.core.trace.Tracer

val RunningColor = Color(0xFF43A047)
val SuspendedColor = Color(0xFF90A4AE)
val BlockedColor = Color(0xFFFB8C00)
val FailedColor = Color(0xFFE53935)

private val threadPalette = listOf(
    Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFF00897B), Color(0xFFF4511E),
    Color(0xFF6D4C41), Color(0xFFC0CA33), Color(0xFFD81B60), Color(0xFF3949AB),
    Color(0xFF00ACC1), Color(0xFF7CB342),
)

/**
 * Таймлайн: каждая строка — корутина, по горизонтали — время.
 * Толстая полоса — корутина выполняется на потоке, тонкая — приостановлена (поток свободен).
 */
@Composable
fun TimelineView(
    tracer: Tracer,
    snapshot: TraceSnapshot,
    colorByThread: Boolean,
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
    val threadColor = { thread: String -> threadPalette[threads.indexOf(thread).coerceAtLeast(0) % threadPalette.size] }

    Column(modifier) {
        Legend(colorByThread, threads, threadColor)
        Text(
            "шкала 0…${windowMs / 1000} с, вертикальные линии — каждую секунду",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.outline,
        )
        if (lanes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Запусти сценарий — здесь появятся корутины", color = MaterialTheme.colorScheme.outline)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(lanes, key = { it.id }) { lane ->
                    LaneRow(lane, now, windowMs, colorByThread, threadColor)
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
) {
    val (icon, labelColor) = when {
        lane.isCancelling -> "⊘" to BlockedColor
        lane.status == LaneStatus.ACTIVE -> "●" to RunningColor
        lane.status == LaneStatus.COMPLETED -> "✓" to MaterialTheme.colorScheme.onSurface
        lane.status == LaneStatus.CANCELLED -> "✕" to MaterialTheme.colorScheme.outline
        else -> "💥" to FailedColor
    }
    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(118.dp).padding(start = (lane.depth * 10).dp)) {
            Text(
                text = (if (lane.depth > 0) "└ " else "") + "$icon ${lane.name}",
                fontSize = 12.sp,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = lane.cause ?: lane.segments.lastOrNull()?.thread.orEmpty(),
                fontSize = 9.sp,
                color = if (lane.status == LaneStatus.FAILED) FailedColor else MaterialTheme.colorScheme.outline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val gridColor = MaterialTheme.colorScheme.outlineVariant
        Canvas(Modifier.weight(1f).height(22.dp)) {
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
                val color = when {
                    thin -> SuspendedColor
                    colorByThread -> threadColor(segment.thread)
                    segment.kind == SegmentKind.BLOCKED -> BlockedColor
                    else -> RunningColor
                }
                val h = if (thin) size.height * 0.25f else size.height * 0.8f
                drawRect(color, Offset(start, (size.height - h) / 2), Size(width, h))
            }
            if (lane.status == LaneStatus.FAILED || lane.status == LaneStatus.CANCELLED) {
                val x = (lane.endMs ?: now) * pxPerMs
                val color = if (lane.status == LaneStatus.FAILED) FailedColor else Color.DarkGray
                drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = 4f)
            }
        }
    }
}

@Composable
private fun Legend(colorByThread: Boolean, threads: List<String>, threadColor: (String) -> Color) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (colorByThread) {
            items(threads) { LegendItem(threadColor(it), it) }
            item { LegendItem(SuspendedColor, "приостановлена", thin = true) }
        } else {
            item { LegendItem(RunningColor, "выполняется") }
            item { LegendItem(SuspendedColor, "приостановлена", thin = true) }
            item { LegendItem(BlockedColor, "поток заблокирован") }
        }
        item { Text("✓ готово  ✕ отменена  ⊘ отменяется  💥 ошибка", fontSize = 10.sp) }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, thin: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 14.dp, height = if (thin) 3.dp else 10.dp).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.sp)
    }
}
