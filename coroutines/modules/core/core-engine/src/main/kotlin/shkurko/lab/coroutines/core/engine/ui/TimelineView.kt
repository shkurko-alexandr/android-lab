package shkurko.lab.coroutines.core.engine.ui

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
import androidx.compose.runtime.ReadOnlyComposable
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
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.timeline.BarStyle
import shkurko.lab.coroutines.core.engine.timeline.LaneMark
import shkurko.lab.coroutines.core.engine.timeline.LegendContent
import shkurko.lab.coroutines.core.engine.timeline.TimelineModel
import shkurko.lab.coroutines.core.engine.timeline.TimelineRow
import shkurko.lab.coroutines.core.engine.timeline.Tone
import shkurko.lab.coroutines.core.engine.timeline.TrackGeometry
import shkurko.lab.coroutines.core.engine.timeline.TrackMetrics
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
import shkurko.lab.coroutines.core.engine.trace.Tracer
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
 * пунктир — приостановлена: лежит в памяти, поток свободен. Что и где рисовать — [TimelineModel]; здесь — только рисунок.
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
    val model = remember(snapshot, view, mode) { TimelineModel.of(snapshot, view, mode) }
    // Пока есть активные корутины, каждый кадр узнаём «текущее время», чтобы их полосы росли. Читают его
    // только рисование полос и шкала (раз в секунду) — иначе экран перекомпоновывался бы 60 раз в секунду.
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(tracer, model.anyActive) {
        if (model.anyActive) while (true) withFrameMillis { now = tracer.now() }
    }
    val windowMs by remember(model, startWindow) {
        derivedStateOf { model.windowMs(now, startWindow.inWholeMilliseconds) }
    }
    val threadPalette = LabTheme.colors.threadPalette
    val threadColor = remember(model.threadColors, threadPalette) {
        { thread: String -> threadPalette[model.threadColors.indexOf(thread).coerceAtLeast(0) % threadPalette.size] }
    }

    Column(modifier) {
        Scale(windowMs, Modifier.padding(vertical = LabTheme.spacing.xs))
        if (model.isEmpty) {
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
            BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                val rowHeight = (maxHeight / model.rows.size).coerceIn(MinRowHeight, FullRowHeight)
                LazyColumn {
                    items(model.rows, key = { it.key }) { row ->
                        when (row) {
                            is TimelineRow.Section -> SectionLabel(row.title)
                            is TimelineRow.RunHeader -> RunHeader(row.label)
                            is TimelineRow.Track -> TrackRow(row, { now }, windowMs, threadColor, rowHeight)
                        }
                    }
                }
            }
            // Под дорожками, а не над: легенда растёт по ходу опыта (новый значок) и не двигает полосы
            Legend(model.legend, model.legendThreads, threadColor, Modifier.padding(top = LabTheme.spacing.m))
        }
    }
}

/** Цвет подписи по тону из модели. */
@Composable
@ReadOnlyComposable
private fun Tone.color(): Color = when (this) {
    Tone.NORMAL -> MaterialTheme.colorScheme.onSurface
    Tone.MUTED -> MaterialTheme.colorScheme.onSurfaceVariant
    Tone.FAILED -> LabTheme.colors.failed
}

/**
 * Дорожка корутины или потока: подпись слева (две строки или одна, когда тесно), справа — сетка секунд, полосы,
 * значки и имена над блоками. Геометрия — [TrackGeometry]: полосы и значки считаются в одном месте.
 */
@Composable
private fun TrackRow(
    track: TimelineRow.Track,
    now: () -> Long,
    windowMs: Long,
    threadColor: (String) -> Color,
    rowHeight: Dp,
) {
    val compact = rowHeight < FullRowHeight
    val label = track.label
    val marks = rememberLaneMarkInlines(MaterialTheme.colorScheme.background)
    val titleColor = label.titleTone.color()
    val detailColor = label.detailTone.color()
    Row(Modifier.height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(LabelWidth).padding(start = (label.indent * 10).dp, end = LabTheme.spacing.xs)) {
            if (compact) {
                // одна строка: «✓ C1 · worker-3»
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = titleColor)) { append(withLaneMarks(label.title)) }
                        if (label.detail.isNotEmpty()) {
                            withStyle(SpanStyle(color = detailColor)) {
                                append(" · ${label.detail}")
                            }
                        }
                    },
                    inlineContent = marks,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = withLaneMarks(label.title),
                    inlineContent = marks,
                    style = MaterialTheme.typography.labelLarge,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = label.detail,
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
        val nameStyle = MaterialTheme.typography.labelSmall.copy(color = neutral)
        val measurer = rememberTextMeasurer()
        val barHeight = barCanvasHeight(rowHeight)
        // у дорожки потока над полосой — имена корутин, поэтому холст выше; полоса — той же толщины внизу
        val canvasHeight = if (track.namesAbove) rowHeight - 4.dp else barHeight
        Canvas(Modifier.weight(1f).height(canvasHeight).clipToBounds()) {
            val pxPerMs = size.width / windowMs
            for (second in 0..windowMs / 1000) {
                val x = second * 1000 * pxPerMs
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height))
            }
            val barTop = size.height - barHeight.toPx()
            val r = minOf(MarkSize.toPx(), barHeight.toPx()) / 2
            val geometry = TrackGeometry.of(
                track,
                pxPerMs,
                now(),
                TrackMetrics(MinBarWidth.toPx(), 2 * r, MarkGap.toPx()),
            )
            var nameEnd = -1f
            geometry.spans.forEach { span ->
                inset(0f, barTop, 0f, 0f) {
                    drawBar(
                        span.bar.style,
                        threadColor(span.bar.thread),
                        neutral,
                        span.startPx,
                        span.endPx - span.startPx,
                    )
                }
                val name = span.bar.name
                if (name != null && !compact && span.startPx >= nameEnd) {
                    val text = measurer.measure(name, nameStyle)
                    if (span.startPx + text.size.width <= size.width) {
                        drawText(text, topLeft = Offset(span.startPx, 0f))
                        nameEnd = span.startPx + text.size.width + 4.dp.toPx()
                    }
                }
            }
            val markY = barTop + barHeight.toPx() / 2
            // итог — сразу за концом полосы, чтобы не искать его в подписи слева; ⊘ — в момент cancel()
            geometry.endMarkX?.let { x -> track.mark?.let { drawLaneMark(it, Offset(x, markY), r, markColors) } }
            geometry.cancelMarkX?.let { x -> drawLaneMark(LaneMark.CANCELLING, Offset(x, markY), r, markColors) }
        }
    }
}

/** Высота холста полосы — одна у дорожки корутины и у дорожки потока: полосы одной толщины. */
internal fun barCanvasHeight(rowHeight: Dp): Dp = (rowHeight - 4.dp).coerceAtMost(24.dp)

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

@Composable
private fun RunHeader(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = LabTheme.spacing.xs),
    )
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
 * Метки секунд над дорожками — у тех же линий сетки, что рисует [TrackRow]. Если все не помещаются,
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
