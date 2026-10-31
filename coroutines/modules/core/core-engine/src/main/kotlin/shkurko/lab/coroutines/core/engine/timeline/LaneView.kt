package shkurko.lab.coroutines.core.engine.timeline

import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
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
