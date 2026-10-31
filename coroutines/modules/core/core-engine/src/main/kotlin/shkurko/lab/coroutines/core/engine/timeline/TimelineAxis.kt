package shkurko.lab.coroutines.core.engine.timeline

/**
 * Ось таймлайна — одна на все дорожки: момент (мс и номер события Tracer) → x, px. Поэтому один момент стоит
 * в одном месте и на потоках, и на корутинах. Короткий отрезок (уже [minBarPx][of] при простом масштабе) занимает
 * на оси свои [slotPx]: всё, что позже, сдвигается на всех дорожках сразу, и засечки одного момента встают лесенкой
 * в порядке событий.
 */
class TimelineAxis private constructor(
    val windowMs: Long,
    val pxPerMs: Float,
    val slotPx: Float,
    private val shortEnds: List<Moment>,
) {
    /** x момента: [seq] — номер события; [BEFORE] — раньше всех событий этой мс, [AFTER] — после всех. */
    fun x(ms: Long, seq: Long): Float = ms * pxPerMs + slotPx * shortEndsUpTo(Moment(ms, seq))

    /** Сколько коротких отрезков кончились не позже [moment] — столько слотов перед ним. */
    private fun shortEndsUpTo(moment: Moment): Int {
        val i = shortEnds.binarySearch(moment)
        return if (i >= 0) i + 1 else -i - 1
    }

    /** Момент на оси: мс и номер события в ней. */
    internal data class Moment(val ms: Long, val seq: Long) : Comparable<Moment> {
        override fun compareTo(other: Moment): Int = compareValuesBy(this, other, { it.ms }, { it.seq })
    }

    companion object {
        const val BEFORE = Long.MIN_VALUE
        const val AFTER = Long.MAX_VALUE

        /** Засечек бывает сотни (опыты на тысячу корутин): все вместе — не больше этой доли ширины. */
        private const val MAX_SLOTS_SHARE = 0.25f

        fun of(tracks: List<TimelineRow.Track>, widthPx: Float, windowMs: Long, minBarPx: Float): TimelineAxis {
            val plainPxPerMs = widthPx / windowMs
            // отрезок потока и отрезок корутины из одного события Tracer — один момент, слот у него один
            val shortEnds = tracks.asSequence()
                .flatMap { it.bars }
                .mapNotNull { bar ->
                    val end = bar.endMs ?: return@mapNotNull null
                    Moment(end, bar.endSeq).takeIf { (end - bar.startMs) * plainPxPerMs < minBarPx }
                }
                .distinct()
                .sorted()
                .toList()
            val slotPx = if (shortEnds.isEmpty()) 0f else minOf(minBarPx, widthPx * MAX_SLOTS_SHARE / shortEnds.size)
            return TimelineAxis(windowMs, (widthPx - slotPx * shortEnds.size) / windowMs, slotPx, shortEnds)
        }
    }
}
