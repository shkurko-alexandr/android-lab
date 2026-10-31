package shkurko.lab.coroutines.core.engine.timeline

import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.SegmentKind
import shkurko.lab.coroutines.core.engine.trace.ThreadWork

/**
 * Отрезок работы корутины [coroutine] на потоке — блок на дорожке потока; [endMs] null — ещё идёт.
 * [labeled] — над блоком имя: поток перешёл к другой корутине (отрезок одной корутины рвётся на строках лога).
 */
internal data class ThreadBlock(
    val coroutine: String,
    val kind: SegmentKind,
    val startMs: Long,
    val endMs: Long?,
    val labeled: Boolean = false,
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
        lane.segments.filter { it.kind != SegmentKind.SUSPENDED }
            .map { lane.name to it }
    }
    // поток без корутины (колбэк старого API) занят и простаивает — как блокировка
    val plain = threadWork.map { it.thread to ThreadBlock(it.label, SegmentKind.BLOCKED, it.startMs, it.endMs) }
    val all = work.map { (name, segment) ->
        segment.thread to ThreadBlock(name, segment.kind, segment.startMs, segment.endMs)
    } + plain
    return all.map { it.first }.distinct().sortedWith(threadRowOrder).map { thread ->
        val blocks = all.filter { it.first == thread }
            .map { it.second }
            .sortedBy { it.startMs }
        ThreadRow(
            thread,
            blocks.mapIndexed { i, block ->
                block.copy(
                    labeled =
                        blocks.getOrNull(i - 1)?.coroutine != block.coroutine,
                )
            },
        )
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
