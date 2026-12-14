package shkurko.lab.coroutines.core.engine.trace

import java.util.Collections
import java.util.WeakHashMap
import kotlinx.coroutines.Job

/**
 * Строки лога «чем кончилась корутина» в порядке «причина — следствие»: упавший ребёнок, отменённые из-за него братья,
 * родитель, краш. Библиотека зовёт обработчики конца в другом порядке, поэтому строка ждёт своей очереди здесь;
 * готовую получает [write]. Потокобезопасен: корутины кончаются на разных потоках.
 */
internal class EndLog(private val write: (End) -> Unit) {
    /** [isCrash] — строка о краше приложения, а не отметка «чем кончилась корутина». */
    data class End(val laneId: Int, val name: String, val text: String, val isCrash: Boolean = false)

    private val pending = mutableListOf<End>()

    /** Чья строка «💥» уже записана — [failing]. */
    private val endedFirst: MutableSet<Job> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    /** Чью ошибку никто не поймал — [uncaught]: строка об этом встанет за строкой конца дорожки. */
    private val uncaughtIn: MutableMap<Job, Throwable> = Collections.synchronizedMap(WeakHashMap())

    /**
     * Корутина [job] падает, и живых детей-дорожек у неё нет: её тело уже кончилось — строку «💥» пишем сразу.
     * Библиотека сообщает родителю об ошибке раньше, чем зовёт наш обработчик конца, и без этого «✕» братьев,
     * отменённых из-за неё, стояли бы в логе раньше её «💥».
     */
    fun failing(job: Job, lanes: List<Lane>) {
        val lane = lanes.firstOrNull { it.job === job && it.status == LaneStatus.ACTIVE } ?: return
        if (LaneFamily(lanes).hasActiveBelow(lane.id)) return
        endedFirst += job
        add(listOf(End(lane.id, lane.name, endText(LaneStatus.FAILED))), lanes)
    }

    /** Ошибку корутины [job] получил обработчик scope экрана. Его зовут раньше, чем она кончится, — строка ждёт конца. */
    fun uncaught(job: Job, error: Throwable) {
        uncaughtIn[job] = error
    }

    /** Корутина дорожки [lane] кончилась с итогом [status]; [lanes] — дорожки уже с этим итогом. */
    fun finished(lane: Lane, status: LaneStatus, lanes: List<Lane>) {
        val ends = listOfNotNull(
            End(lane.id, lane.name, endText(status)).takeUnless { endedFirst.remove(lane.job) },
            uncaughtIn.remove(lane.job)?.let { End(lane.id, lane.name, crashText(it), isCrash = true) },
        )
        add(ends, lanes)
    }

    fun clear() {
        synchronized(pending) { pending.clear() }
        endedFirst.clear()
        uncaughtIn.clear()
    }

    /**
     * Добавить строки [ends] и записать те, которым больше некого ждать, — сначала дети, потом родитель — под той же
     * блокировкой: иначе строки двух потоков легли бы в лог вперемешку. Без строк — только записать ждавшие: дорожка
     * кончилась, а её строка уже в логе.
     */
    private fun add(ends: List<End>, lanes: List<Lane>) = synchronized(pending) {
        pending += ends
        val family = LaneFamily(lanes)
        while (true) {
            val ready = pending.firstOrNull { candidate ->
                !family.hasActiveBelow(candidate.laneId) &&
                    pending.none { it !== candidate && family.isBelow(it.laneId, candidate.laneId) }
            } ?: break
            pending -= ready
            write(ready)
        }
    }

    private fun endText(status: LaneStatus): String = when (status) {
        LaneStatus.COMPLETED -> "✓ завершена"
        LaneStatus.CANCELLED -> "✕ отменена"
        LaneStatus.FAILED -> "💥 упала"
        LaneStatus.ACTIVE -> error("корутина ещё идёт")
    }
}

/** Родство дорожек по [Lane.parentId]. */
private class LaneFamily(lanes: List<Lane>) {
    private val byId = lanes.associateBy { it.id }
    private val active = lanes.filter { it.status == LaneStatus.ACTIVE }.map { it.id }

    fun isBelow(id: Int, ancestor: Int): Boolean =
        ancestor in generateSequence(byId[id]?.parentId) { byId[it]?.parentId }

    fun hasActiveBelow(id: Int): Boolean = active.any { isBelow(it, id) }
}

/** «КРАШ приложения (…)» — ошибка, как её пишет Logcat при падении приложения; [where] — в какой корутине. */
internal fun crashText(error: Throwable, where: String = ""): String =
    "КРАШ приложения$where (FATAL EXCEPTION: ${shortError(error)})"
