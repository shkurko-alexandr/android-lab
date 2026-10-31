package shkurko.lab.coroutines.core.engine.timeline

/** Размеры экрана, от которых зависит геометрия дорожки, px: самый короткий отрезок, значок и зазор до него. */
data class TrackMetrics(val minBarPx: Float, val markPx: Float, val gapPx: Float)

/** Отрезок [bar] на экране: от [startPx] до [endPx]. */
data class Span(val bar: Bar, val startPx: Float, val endPx: Float)

/**
 * Где на дорожке что рисуется, px — одно место для полос и значков. Всё — по общей оси [TimelineAxis]: засечка —
 * ровно одной ширины, даже если внутри неё кончились другие корутины; следующий отрезок — за ней. Значок итога —
 * сразу за своей полосой. [endMarkX], [cancelMarkX] — центры значков.
 */
data class TrackGeometry(val spans: List<Span>, val endMarkX: Float?, val cancelMarkX: Float?) {
    companion object {
        fun of(track: TimelineRow.Track, axis: TimelineAxis, now: Long, metrics: TrackMetrics): TrackGeometry {
            val spans = track.bars.map { bar ->
                val start = axis.x(bar.startMs, bar.seq, bar.run)
                val end = when {
                    // идущий отрезок растёт до «сейчас»; только начался — уже видно черту
                    bar.endMs == null -> maxOf(start + metrics.minBarPx, axis.x(now, TimelineAxis.AFTER, bar.run))

                    axis.isTick(bar) -> start + axis.tickPx

                    else -> axis.x(bar.endMs, bar.endSeq, bar.run)
                }
                Span(bar, start, end)
            }
            val run = track.bars.firstOrNull()?.run ?: 0
            val drawnEnd = spans.maxOfOrNull { it.endPx } ?: axis.gridX(track.endMs ?: now)
            val endMarkX = (drawnEnd + metrics.gapPx + metrics.markPx / 2).takeIf { track.mark?.isFinal == true }
            val markGapMs = (metrics.markPx + metrics.gapPx) / axis.pxPerMs
            val cancelMs = cancelMarkMs(track.cancelMs, track.endMs, minGapMs = markGapMs)
            return TrackGeometry(spans, endMarkX, cancelMs?.let { axis.x(it, TimelineAxis.BEFORE, run) })
        }
    }
}
