package shkurko.lab.coroutines.core.engine.timeline

/** Размеры экрана, от которых зависит геометрия дорожки, px: самый короткий отрезок, значок и зазор до него. */
data class TrackMetrics(val minBarPx: Float, val markPx: Float, val gapPx: Float)

/** Отрезок [bar] на экране: от [startPx] до [endPx]. */
data class Span(val bar: Bar, val startPx: Float, val endPx: Float)

/**
 * Где на дорожке что рисуется, px — одно место для полос и значков. Короткий отрезок нарисован шире своей
 * длительности, поэтому всё, что за ним, — следующий отрезок и значок итога — стоит за его нарисованным концом.
 * [endMarkX], [cancelMarkX] — центры значков.
 */
data class TrackGeometry(val spans: List<Span>, val endMarkX: Float?, val cancelMarkX: Float?) {
    companion object {
        fun of(track: TimelineRow.Track, pxPerMs: Float, now: Long, metrics: TrackMetrics): TrackGeometry {
            // Короткий отрезок рисуется шире своей длительности — следующий начинается за ним, а не поверх
            var drawnTo = Float.NEGATIVE_INFINITY
            val spans = track.bars.map { bar ->
                val start = maxOf(bar.startMs * pxPerMs, drawnTo)
                val end = maxOf(start + metrics.minBarPx, (bar.endMs ?: now) * pxPerMs)
                Span(bar, start, end).also { drawnTo = end }
            }
            val drawnEnd = maxOf((track.endMs ?: now) * pxPerMs, spans.maxOfOrNull { it.endPx } ?: 0f)
            val endMarkX = (drawnEnd + metrics.gapPx + metrics.markPx / 2).takeIf { track.mark?.isFinal == true }
            val markGapMs = (metrics.markPx + metrics.gapPx) / pxPerMs
            val cancelMs = cancelMarkMs(track.cancelMs, track.endMs, minGapMs = markGapMs)
            return TrackGeometry(spans, endMarkX, cancelMs?.let { it * pxPerMs })
        }
    }
}
