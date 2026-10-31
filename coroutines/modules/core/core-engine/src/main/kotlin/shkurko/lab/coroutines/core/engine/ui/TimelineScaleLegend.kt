package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.seconds
import shkurko.lab.coroutines.core.engine.timeline.BarStyle
import shkurko.lab.coroutines.core.engine.timeline.LegendContent
import shkurko.lab.coroutines.core.engine.timeline.TimelineAxis
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Метки секунд над дорожками — у тех же линий сетки, что рисует [TrackRow]. Если все не помещаются,
 * подписана каждая 2-я, 5-я… ([scaleStepSeconds]).
 */
@Composable
internal fun Scale(axis: () -> TimelineAxis, modifier: Modifier = Modifier) {
    val seconds = axis().windowMs / 1000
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
                    val x = axis().x(second * 1000L, TimelineAxis.BEFORE).toInt() - label.width / 2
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
internal fun Legend(
    content: LegendContent,
    threads: List<String>,
    threadColor: (String) -> Color,
    modifier: Modifier = Modifier,
) {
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
                        LaneMarkIcon(mark, Modifier.size(MarkSize))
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
