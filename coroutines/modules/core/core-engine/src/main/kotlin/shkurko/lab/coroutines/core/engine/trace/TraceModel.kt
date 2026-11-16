package shkurko.lab.coroutines.core.engine.trace

import kotlinx.coroutines.Job

/** Чем занята корутина на отрезке времени. */
enum class SegmentKind {
    /** Выполняет код и занимает поток. */
    RUNNING,

    /** Приостановлена (delay, await, join…). Поток свободен и делает другую работу. */
    SUSPENDED,

    /** Заблокировала поток (Thread.sleep, блокирующий I/O). Поток занят, но простаивает. */
    BLOCKED,

    /** Тело кончилось, Job ждёт детей (Completing). Корутина ничего не выполняет, поток свободен. */
    COMPLETING,
}

data class Segment(
    val kind: SegmentKind,
    val thread: String,
    val startMs: Long,
    val endMs: Long? = null,
    val note: String? = null,
    /**
     * «Ждёт детей» внутри `coroutineScope`: его Job. Закончился — корутина снова работает, хотя поток не сменился
     * и сигнала об этом нет; null — отрезок закрывает следующая отметка.
     */
    val waitsIn: Job? = null,
    /**
     * Номер события Tracer, открывшего отрезок, и закрывшего его: порядок событий одной миллисекунды. По нему ось
     * ставит засечки одного момента лесенкой одинаково на дорожках потоков и корутин.
     */
    val seq: Long = 0,
    val endSeq: Long = 0,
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
    /** Когда корутину начали отменять; null — не отменяли. */
    val cancelMs: Long? = null,
    /** id дорожки родителя — запомнен при [Tracer.watch]: у завершённого Job связь с родителем уже порвана. */
    val parentId: Int? = null,
) {
    /** Отмена запрошена, но корутина ещё не завершилась (состояние Cancelling). */
    val isCancelling: Boolean get() = status == LaneStatus.ACTIVE && cancelMs != null
}

/**
 * [isRun] — строка «▶ шаг» от экрана: в логе она отбита от строк опыта. [isEvent] — отметка движка «чем кончилась
 * корутина» (✓ ✕ 💥): приложение такой строки не написало бы, поэтому в логе она приглушена. [isError] — запись об
 * ошибке, красная: её написал бы код приложения (`Log.e`) или система при краше.
 */
data class LogLine(
    val timeMs: Long,
    val thread: String,
    val coroutine: String?,
    val text: String,
    val isError: Boolean,
    val isRun: Boolean = false,
    val isEvent: Boolean = false,
)

/**
 * Поток, занятый не корутиной (колбэк старого API на своём потоке): блок [label] на дорожке потока [thread].
 * [endMs] null — ещё занят. [kind] — как занят: ждёт ([SegmentKind.BLOCKED], штриховка) или считает
 * ([SegmentKind.RUNNING], сплошная полоса).
 */
data class ThreadWork(
    val id: Int,
    val thread: String,
    val label: String,
    val startMs: Long,
    val endMs: Long? = null,
    val seq: Long = 0,
    val endSeq: Long = 0,
    val kind: SegmentKind = SegmentKind.BLOCKED,
)

/** [runs] — подписи запусков на таймлайне по порядку: в сравнении их два, и дорожки подписаны по запускам. */
data class TraceSnapshot(
    val lanes: List<Lane> = emptyList(),
    val log: List<LogLine> = emptyList(),
    val runs: List<String> = emptyList(),
    val threadWork: List<ThreadWork> = emptyList(),
)
