package shkurko.lab.coroutines.core.engine.timeline

/** Размеры экрана, от которых зависит геометрия дорожки, px: самый короткий отрезок, значок и зазор до него. */
data class TrackMetrics(val minBarPx: Float, val markPx: Float, val gapPx: Float)

/** Отрезок [bar] на экране: от [startPx] до [endPx]. */
data class Span(val bar: Bar, val startPx: Float, val endPx: Float)

/**
 * Где на дорожке что рисуется, px — одно место для полос и значков. Всё — по общей оси [TimelineAxis]: короткий
 * отрезок уже занял на ней свою ширину, поэтому следующий отрезок и значок итога стоят за ним, а дорожки потоков
 * и корутин — друг под другом. [endMarkX], [cancelMarkX] — центры значков.
 */
data class TrackGeometry(val spans: List<Span>, val endMarkX: Float?, val cancelMarkX: Float?) {
    companion object {
        fun of(track: TimelineRow.Track, axis: TimelineAxis, now: Long, metrics: TrackMetrics): TrackGeometry {
            val nowX = axis.x(now, TimelineAxis.AFTER)
            val spans = track.bars.map { bar ->
                val start = axis.x(bar.startMs, bar.seq)
                // идущий отрезок растёт до «сейчас»; только начался — уже видно черту
                val end = bar.endMs?.let { axis.x(it, bar.endSeq) } ?: maxOf(start + metrics.minBarPx, nowX)
                Span(bar, start, end)
            }
            // итог — после всех событий своей мс: итоги одного момента стоят в одну вертикаль
            val trackEnd = track.endMs?.let { axis.x(it, TimelineAxis.AFTER) } ?: nowX
            val drawnEnd = maxOf(trackEnd, spans.maxOfOrNull { it.endPx } ?: 0f)
            val endMarkX = (drawnEnd + metrics.gapPx + metrics.markPx / 2).takeIf { track.mark?.isFinal == true }
            val markGapMs = (metrics.markPx + metrics.gapPx) / axis.pxPerMs
            val cancelMs = cancelMarkMs(track.cancelMs, track.endMs, minGapMs = markGapMs)
            return TrackGeometry(spans, endMarkX, cancelMs?.let { axis.x(it, TimelineAxis.BEFORE) })
        }
    }
}
