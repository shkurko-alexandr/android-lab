package shkurko.lab.coroutines.core.trace

import kotlinx.coroutines.Job

/** Чем занята корутина на отрезке времени. */
enum class SegmentKind {
    /** Выполняет код и занимает поток. */
    RUNNING,

    /** Приостановлена (delay, await, join…). Поток свободен и делает другую работу. */
    SUSPENDED,

    /** Заблокировала поток (Thread.sleep, блокирующий I/O). Поток занят, но простаивает. */
    BLOCKED,
}

data class Segment(
    val kind: SegmentKind,
    val thread: String,
    val startMs: Long,
    val endMs: Long? = null,
    val note: String? = null,
)

enum class LaneStatus { ACTIVE, COMPLETED, CANCELLED, FAILED }

/** Одна дорожка таймлайна = одна корутина. */
data class Lane(
    val id: Int,
    val name: String,
    val depth: Int,
    val job: Job,
    val segments: List<Segment>,
    val status: LaneStatus = LaneStatus.ACTIVE,
    val endMs: Long? = null,
    /** Сообщение ошибки упавшей корутины ([LaneStatus.FAILED]); у остальных — null. */
    val cause: String? = null,
    /** Номер запуска опыта, в котором корутина появилась ([TraceSnapshot.runs]). */
    val run: Int = 0,
) {
    /** Отмена запрошена, но корутина ещё не завершилась (состояние Cancelling). */
    val isCancelling: Boolean get() = status == LaneStatus.ACTIVE && job.isCancelled
}

data class LogLine(
    val timeMs: Long,
    val thread: String,
    val coroutine: String?,
    val text: String,
    val isError: Boolean,
)

/** [runs] — подписи запусков на таймлайне по порядку: в сравнении их два, и дорожки подписаны по запускам. */
data class TraceSnapshot(
    val lanes: List<Lane> = emptyList(),
    val log: List<LogLine> = emptyList(),
    val runs: List<String> = emptyList(),
)
