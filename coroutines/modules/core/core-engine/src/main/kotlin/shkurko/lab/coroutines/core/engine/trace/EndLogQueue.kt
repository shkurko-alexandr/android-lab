package shkurko.lab.coroutines.core.engine.trace

/**
 * Строки лога «чем кончилась корутина» в правильном порядке: сначала дети, потом родитель. Ребёнок сообщает родителю
 * о конце раньше, чем срабатывает наш обработчик ребёнка, — без очереди «parent ✕» шла бы в логе перед «child ✕».
 * Потокобезопасна: корутины кончаются на разных потоках.
 */
internal class EndLogQueue {
    /** [isCrash] — строка о краше приложения, а не отметка «чем кончилась корутина». */
    data class End(val laneId: Int, val name: String, val text: String, val isCrash: Boolean = false)

    private val pending = mutableListOf<End>()

    /**
     * Добавить строки [ends] и отдать в [emit] строки, которым больше некого ждать, — по порядку и под той же
     * блокировкой: иначе строки двух потоков легли бы в лог вперемешку. Без строк — только отдать ждавшие: дорожка
     * кончилась, а её строка уже в логе.
     */
    fun add(ends: List<End>, lanes: List<Lane>, emit: (End) -> Unit) = synchronized(pending) {
        pending += ends
        val byId = lanes.associateBy { it.id }
        fun Int.isBelow(ancestor: Int) = ancestor in generateSequence(byId[this]?.parentId) { byId[it]?.parentId }
        val active = lanes.filter { it.status == LaneStatus.ACTIVE }.map { it.id }
        while (true) {
            val ready = pending.firstOrNull { candidate ->
                active.none { it.isBelow(candidate.laneId) } &&
                    pending.none { it !== candidate && it.laneId.isBelow(candidate.laneId) }
            } ?: break
            pending -= ready
            emit(ready)
        }
    }

    fun clear() = synchronized(pending) { pending.clear() }
}
