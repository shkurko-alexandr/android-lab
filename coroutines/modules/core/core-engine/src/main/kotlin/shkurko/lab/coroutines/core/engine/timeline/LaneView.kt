package shkurko.lab.coroutines.core.engine.timeline

import kotlin.math.abs
import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.Segment
import shkurko.lab.coroutines.core.engine.trace.SegmentKind

/**
 * Значок состояния корутины — одно семейство: кружок, внутри ✓, ✕ или !. Итог залит, «отменяется» — контуром
 * (ещё не кончилась), «идёт» — точка. [symbol] — как значок пишут в описаниях и логе: там он подменяется рисунком.
 */
enum class LaneMark(val symbol: String, val label: String, val isFinal: Boolean) {
    RUNNING("●", "идёт", isFinal = false),
    COMPLETED("✓", "готово", isFinal = true),
    CANCELLING("⊘", "отменяется", isFinal = false),
    CANCELLED("✕", "отменена", isFinal = true),
    FAILED("💥", "ошибка", isFinal = true),
}

/** Как показать дорожку: значок, подпись под именем и тона — единственное место, где разбирается её состояние. */
internal data class LaneView(val mark: LaneMark, val detail: String, val titleTone: Tone, val detailTone: Tone)

internal fun laneView(lane: Lane): LaneView {
    val last = lane.segments.lastOrNull()
    return when {
        lane.status == LaneStatus.FAILED -> LaneView(
            LaneMark.FAILED,
            "ошибка: ${lane.cause ?: "?"}",
            Tone.FAILED,
            Tone.FAILED,
        )

        lane.status == LaneStatus.CANCELLED -> LaneView(LaneMark.CANCELLED, "отменена", Tone.MUTED, Tone.MUTED)

        lane.status == LaneStatus.COMPLETED -> LaneView(
            LaneMark.COMPLETED,
            last?.thread.orEmpty(),
            Tone.NORMAL,
            Tone.MUTED,
        )

        lane.isCancelling -> LaneView(LaneMark.CANCELLING, "отменяется", Tone.MUTED, Tone.MUTED)

        last?.kind == SegmentKind.SUSPENDED -> LaneView(LaneMark.RUNNING, "приостановлена", Tone.NORMAL, Tone.MUTED)

        last?.kind == SegmentKind.COMPLETING -> LaneView(LaneMark.RUNNING, "ждёт детей", Tone.NORMAL, Tone.MUTED)

        else -> LaneView(LaneMark.RUNNING, last?.thread.orEmpty(), Tone.NORMAL, Tone.MUTED)
    }
}

/**
 * Где на полосе метка ⊘ — момент `cancel()`: пока корутина отменяется и после, если она доработала заметно
 * позже сигнала (дольше [minGapMs]) — видно, что отмену получила, а остановилась только в конце. Отменилась
 * сразу — метки нет: её закрыл бы значок ✕ в конце.
 */
internal fun cancelMarkMs(cancelMs: Long?, endMs: Long?, minGapMs: Float): Long? {
    cancelMs ?: return null
    val end = endMs ?: return cancelMs
    return cancelMs.takeIf { end - cancelMs >= minGapMs }
}

/** Короче этого работа на потоке — мгновение: на экране ей нечем отличаться от засечки. */
private const val INSTANT_MS = 50L

/**
 * Отрезки дорожки, как их рисует таймлайн: засечка — только событие рядом с ожиданием (старт, пробуждение, конец).
 * Мгновенная работа рядом с работой или блокировкой на том же потоке сливается с ней — иначе засечки посреди
 * Thread.sleep читались как работа. Пробуждение в момент `cancel()`, после которого корутина ещё живёт, уступает
 * место ⊘. Одни и те же отрезки идут на дорожку корутины и на дорожки потоков — они не расходятся.
 */
internal fun eventSegments(lane: Lane): List<Segment> {
    val result = mutableListOf<Segment>()
    var carry: Segment? = null // мгновение, которое отдаём следующему отрезку
    lane.segments.forEachIndexed { i, segment ->
        val current = carry?.let { segment.copy(startMs = it.startMs, seq = it.seq) } ?: segment
        carry = null
        val previous = result.lastOrNull()
        val next = lane.segments.getOrNull(i + 1)
        when {
            !current.isInstant() -> result += current

            previous != null && previous.sharesThreadWorkWith(current) ->
                result[result.lastIndex] = previous.copy(endMs = current.endMs, endSeq = current.endSeq)

            next != null && current.sharesThreadWorkWith(next) -> carry = current

            next != null && lane.wakesAtCancelAndGoesOn(current) -> carry = current

            else -> result += current
        }
    }
    return result
}

private fun Segment.isInstant(): Boolean = kind == SegmentKind.RUNNING && endMs != null && endMs - startMs < INSTANT_MS

/** Оба отрезка занимают один поток: работа или блокировка, без ожидания между ними. */
private fun Segment.sharesThreadWorkWith(other: Segment): Boolean =
    thread == other.thread && kind.occupiesThread && other.kind.occupiesThread

private fun Lane.wakesAtCancelAndGoesOn(segment: Segment): Boolean {
    val cancel = cancelMs ?: return false
    val stillAlive = (endMs ?: Long.MAX_VALUE) - segment.startMs >= LEGEND_CANCEL_GAP_MS
    return abs(segment.startMs - cancel) < INSTANT_MS && stillAlive
}
