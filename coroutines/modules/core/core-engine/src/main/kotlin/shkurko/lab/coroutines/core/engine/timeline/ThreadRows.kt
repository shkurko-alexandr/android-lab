package shkurko.lab.coroutines.core.engine.timeline

import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.SegmentKind
import shkurko.lab.coroutines.core.engine.trace.ThreadWork

/**
 * Отрезок работы корутины [coroutine] на потоке — блок на дорожке потока; [endMs] null — ещё идёт.
 * [labeled] — над блоком имя: поток перешёл к другой корутине (отрезок одной корутины рвётся на строках лога);
 * [plain] — поток занят не корутиной (`threadWork`): подписан всегда — дорожки корутины для него нет.
 */
internal data class ThreadBlock(
    val coroutine: String,
    val kind: SegmentKind,
    val startMs: Long,
    val endMs: Long?,
    val labeled: Boolean = false,
    val seq: Long = 0,
    val endSeq: Long = 0,
    val run: Int = 0,
    val plain: Boolean = false,
)

/** Дорожка потока: кто и когда его занимал. */
internal data class ThreadRow(val thread: String, val blocks: List<ThreadBlock>)

/**
 * Дорожки потоков из дорожек корутин и занятости обычных потоков ([threadWork]): работа и блокировка — блоки на своём потоке, приостановка — нигде
 * (корутина в памяти, поток свободен; её пунктир — на дорожке корутины). Порядок — main, потом по номеру:
 * пул отдаёт потоки вразнобой, и «worker-3, worker-1» читается хуже. Цвета — по появлению ([threadOrder]),
 * чтобы не перекрашивались, когда посреди опыта появляется новый поток.
 */
internal fun threadRows(lanes: List<Lane>, threadWork: List<ThreadWork> = emptyList()): List<ThreadRow> {
    val work = lanes.flatMap { lane ->
        lane.segments.filter { it.kind.occupiesThread }
            .map { lane to it }
    }
    // поток без корутины (колбэк старого API) занят и простаивает — как блокировка
    val plain = threadWork.map { w ->
        w.thread to
            ThreadBlock(w.label, SegmentKind.BLOCKED, w.startMs, w.endMs, seq = w.seq, endSeq = w.endSeq, plain = true)
    }
    val all = work.map { (lane, segment) ->
        segment.thread to
            ThreadBlock(
                lane.name,
                segment.kind,
                segment.startMs,
                segment.endMs,
                seq = segment.seq,
                endSeq = segment.endSeq,
                run = lane.run,
            )
    } + plain
    return all.groupBy({ it.first }, { it.second }).toSortedMap(threadRowOrder).map { (thread, unsorted) ->
        val blocks = unsorted.sortedWith(compareBy({ it.startMs }, { it.seq }))
        // подпись — у первого блока корутины подряд: соседние блоки одной корутины не повторяют имя
        val labeled = blocks.zip(listOf(null) + blocks) { block, previous ->
            block.copy(labeled = previous?.coroutine != block.coroutine)
        }
        ThreadRow(thread, labeled)
    }
}

internal val threadRowOrder = compareBy<String>({ it != "main" }, { it.trimEnd { c -> c.isDigit() } }, {
    it.takeLastWhile { c -> c.isDigit() }.toIntOrNull() ?: 0
})

/** Подпись под именем потока: кто на нём сейчас, иначе — «свободен». */
internal fun threadDetail(row: ThreadRow): String {
    val current = row.blocks.lastOrNull { it.endMs == null } ?: return "свободен"
    return if (current.kind == SegmentKind.BLOCKED) "${current.coroutine} · заблокирован" else current.coroutine
}

/** Занимает ли отрезок поток: работа и блокировка — да; ожидание (приостановка, Completing) — корутина в памяти. */
internal val SegmentKind.occupiesThread: Boolean
    get() = this == SegmentKind.RUNNING || this == SegmentKind.BLOCKED

/** Бывает ли такой вид на дорожках потоков: ожидание там не рисуется. */
internal val BarStyle.onThreadRows: Boolean get() = this == BarStyle.SOLID || this == BarStyle.HATCHED
