package shkurko.lab.coroutines.core.engine.timeline

/**
 * Ось таймлайна — одна на все дорожки: момент (мс и номер события Tracer) → x, px. Время не растягивается: сетка
 * ровная, отрезок стоит по своему времени. Засечка (отрезок короче [tickPx] при этом масштабе) рисуется ровно
 * в одну ширину, а засечки одного момента — лесенкой в порядке событий: следующая начинается за предыдущей.
 * Это сдвигает только соседей по времени: после «кучки» всё снова на своём месте. Положение — функция момента,
 * поэтому поток и корутина из одного события стоят друг под другом. Раскладка своя у каждого запуска сравнения.
 */
class TimelineAxis private constructor(
    val windowMs: Long,
    val pxPerMs: Float,
    val tickPx: Float,
    private val minBarPx: Float,
    private val ticksByRun: Map<Int, List<Tick>>,
) {
    /** x сетки — настоящее время, без сдвигов. */
    fun gridX(ms: Long): Float = ms * pxPerMs

    /**
     * x момента: настоящее время, но не раньше конца засечек, начавшихся до него. [seq] — номер события;
     * [BEFORE] — раньше всех событий этой мс, [AFTER] — после всех.
     */
    fun x(ms: Long, seq: Long, run: Int = 0): Float {
        val ticks = ticksByRun[run] ?: return gridX(ms)
        val before = ticks.binarySearch { it.moment.compareTo(Moment(ms, seq)) }.let { if (it >= 0) it else -it - 1 }
        return maxOf(gridX(ms), ticks.getOrNull(before - 1)?.endPx ?: 0f)
    }

    /** Отрезок короче засечки — рисуется засечкой. */
    fun isTick(bar: Bar): Boolean = bar.endMs?.let { (it - bar.startMs) * pxPerMs < minBarPx } == true

    /** Момент на оси: мс и номер события в ней. */
    internal data class Moment(val ms: Long, val seq: Long) : Comparable<Moment> {
        override fun compareTo(other: Moment): Int = compareValuesBy(this, other, { it.ms }, { it.seq })
    }

    /** Засечка на оси: её момент и где кончается нарисованная черта. */
    private data class Tick(val moment: Moment, val endPx: Float)

    companion object {
        const val BEFORE = Long.MIN_VALUE
        const val AFTER = Long.MAX_VALUE

        /** Самая длинная лесенка — доля ширины: опыт на тысячу корутин сжимает засечки, а не уезжает за край. */
        private const val MAX_LADDER_SHARE = 0.15f

        fun of(tracks: List<TimelineRow.Track>, widthPx: Float, windowMs: Long, minBarPx: Float): TimelineAxis {
            val pxPerMs = widthPx / windowMs
            val probe = TimelineAxis(windowMs, pxPerMs, minBarPx, minBarPx, emptyMap())
            // отрезок потока и отрезок корутины из одного события — один момент, засечка у него одна
            val moments = tracks.asSequence().flatMap { it.bars }.filter(probe::isTick)
                .groupBy({ it.run }, { Moment(it.startMs, it.seq) })
                .mapValues { (_, starts) -> starts.distinct().sorted() }
            val longest = moments.values.maxOfOrNull { ladderLength(it, pxPerMs, minBarPx) } ?: 0
            val tickPx = if (longest == 0) minBarPx else minOf(minBarPx, widthPx * MAX_LADDER_SHARE / longest)
            val ticks = moments.mapValues { (_, starts) -> place(starts, pxPerMs, tickPx) }
            return TimelineAxis(windowMs, pxPerMs, tickPx, minBarPx, ticks)
        }

        /** Засечки по порядку: каждая — со своего времени, но не раньше конца предыдущей. */
        private fun place(starts: List<Moment>, pxPerMs: Float, tickPx: Float): List<Tick> {
            var end = Float.NEGATIVE_INFINITY
            return starts.map { moment ->
                end = maxOf(moment.ms * pxPerMs, end) + tickPx
                Tick(moment, end)
            }
        }

        /** Сколько засечек подряд упираются друг в друга — длина самой длинной лесенки. */
        private fun ladderLength(starts: List<Moment>, pxPerMs: Float, tickPx: Float): Int {
            var end = Float.NEGATIVE_INFINITY
            var run = 0
            var longest = 0
            starts.forEach { moment ->
                val x = moment.ms * pxPerMs
                run = if (x < end) run + 1 else 1
                end = maxOf(x, end) + tickPx
                longest = maxOf(longest, run)
            }
            return longest
        }
    }
}
