package shkurko.lab.coroutines.core.engine.trace

import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.yield

/**
 * Tracer — «осциллограф» для корутин. Он ничего не меняет в логике уроков,
 * только записывает, что происходит, чтобы экран мог это нарисовать.
 *
 * Как использовать в коде урока:
 * ```
 * scope.launch(CoroutineName("A")) {
 *     tracer.watch()            // 1. «следи за этой корутиной» — появится дорожка на таймлайне
 *     tracer.log("старт")       // 2. строка в логе (+ видно, на каком потоке мы сейчас)
 *     tracer.pause(1000)        // 3. это просто delay(1000), но дорожка покрасится как «приостановлена»
 * }
 * ```
 * Изучать внутренности этого файла НЕ обязательно. Но если интересно — тут используются
 * StateFlow (урок 15), invokeOnCompletion (урок 5) и Job.parent.
 */
class Tracer(private val clock: () -> Long = System::currentTimeMillis) {

    private val _snapshot = MutableStateFlow(TraceSnapshot())

    /** Всё, что знает трейсер. Экран подписывается на этот StateFlow и перерисовывается. */
    val snapshot: StateFlow<TraceSnapshot> = _snapshot.asStateFlow()

    /**
     * Начало оси по [clock]; [NO_AXIS] — ось ещё не началась. Её начинает первая корутина ([watch]), а не нажатие:
     * запуск корутин занимает десятки мс, и с нуля по нажатию опыт на 2 с растягивал шкалу до 3 с.
     */
    private val origin = AtomicLong(NO_AXIS)
    private val ids = AtomicInteger()

    /** Миллисекунды от начала оси; до первой корутины — 0. */
    fun now(): Long = origin.get().let { if (it == NO_AXIS) 0 else clock() - it }

    /**
     * Корутины прошлых запусков, пережившие [reset] (повторное нажатие, сирота GlobalScope): в новый таймлайн
     * и лог они не пишут. Слабые ссылки — закончившиеся Job не держим.
     */
    private val retired: MutableSet<Job> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    /** Очистить таймлайн и, если не [keepLog], лог; ось начнёт следующая корутина. */
    fun reset(keepLog: Boolean = false) {
        origin.set(NO_AXIS)
        synchronized(pendingEnds) { pendingEnds.clear() }
        retired += _snapshot.value.lanes.filter { it.status == LaneStatus.ACTIVE }.map { it.job }
        _snapshot.update { TraceSnapshot(log = if (keepLog) it.log else emptyList()) }
    }

    /** Новый запуск с нуля, но прошлые дорожки остаются — чтобы сравнить два запуска. */
    fun restartAxis() = origin.set(NO_AXIS)

    /** Следующие дорожки — запуск [label]: в сравнении над ними подпись, чей это запуск. */
    fun startRun(label: String) = _snapshot.update { it.copy(runs = it.runs + label) }

    // ---------------------------------------------------------------------------------------------
    // Регистрация корутин
    // ---------------------------------------------------------------------------------------------

    /**
     * Начать следить за текущей корутиной. Имя берётся из [CoroutineName].
     * Родитель ищется по цепочке Job.parent — поэтому на таймлайне видна иерархия.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun watch() {
        val context = currentCoroutineContext()
        val job = context.job
        if (_snapshot.value.lanes.any { it.job === job } || isRetired(job)) return // уже следим или прошлый запуск
        origin.compareAndSet(NO_AXIS, clock())

        val parent = findLane(job.parent)
        val lane = Lane(
            id = ids.incrementAndGet(),
            name = context[CoroutineName]?.name ?: "coroutine",
            depth = parent?.let { it.depth + 1 } ?: 0,
            job = job,
            segments = listOf(Segment(SegmentKind.RUNNING, currentThreadName(), now())),
            run = _snapshot.value.runs.lastIndex.coerceAtLeast(0),
            parentId = parent?.id,
        )
        _snapshot.update { it.copy(lanes = it.lanes + lane) }

        // invokeOnCompletion вызывается, когда Job полностью завершён (в т.ч. все дети).
        job.invokeOnCompletion { cause -> finish(job, cause) }
        // Начало отмены — отдельным событием: корутина, которая отмену не слышит (suspendCoroutine), ещё долго
        // ACTIVE, и без записи в снапшот экран не узнал бы, что её отменяют. Публичного API для этого нет.
        @OptIn(InternalCoroutinesApi::class)
        job.invokeOnCompletion(onCancelling = true) { cause -> if (cause != null) cancelling(job) }
    }

    // ---------------------------------------------------------------------------------------------
    // Лог
    // ---------------------------------------------------------------------------------------------

    /** Строка в лог от имени текущей корутины. */
    suspend fun log(text: String) {
        val context = currentCoroutineContext()
        if (isRetired(context.job)) return
        val lane = findLane(context.job)
        if (lane != null) markThreadSwitch(lane.job)
        addLog(text, context[CoroutineName]?.name ?: lane?.name, isError = false)
    }

    /** Строка в лог об ошибке. */
    suspend fun error(text: String) {
        val context = currentCoroutineContext()
        if (isRetired(context.job)) return
        addLog(text, context[CoroutineName]?.name ?: findLane(context.job)?.name, isError = true)
    }

    /** Лог из обычного (не suspend) кода — например, из обработчика нажатия кнопки. */
    fun logPlain(text: String, isError: Boolean = false) = addLog(text, null, isError)

    /** «▶ шаг» — экран запустил шаг опыта; строки опыта идут под ней. */
    fun logRun(label: String) = addLog("▶ $label", null, isError = false, isRun = true)

    /**
     * Писать ли в лог, чем кончилась каждая корутина. Включает опыт ([shkurko.lab.coroutines.core.engine.model.Timeline.logEnds]),
     * где важны порядок и время: отменили родителя — потом детей, упал ребёнок — потом соседи.
     */
    @Volatile
    var logEnds: Boolean = false

    // ---------------------------------------------------------------------------------------------
    // «Работа» для демонстраций
    // ---------------------------------------------------------------------------------------------

    /** То же, что `delay(ms)`, но на таймлайне видно состояние «приостановлена» (поток свободен). */
    suspend fun pause(ms: Long, note: String = "delay($ms)") = suspended(note) { delay(ms) }

    /**
     * Обернуть любую приостановку (await, join, receive…), чтобы она была видна на таймлайне.
     * `val user = tracer.suspended("await") { deferred.await() }`
     */
    suspend fun <T> suspended(note: String, block: suspend () -> T): T {
        val job = laneJob()
        mark(job, SegmentKind.SUSPENDED, note)
        try {
            return block()
        } finally {
            mark(job, SegmentKind.RUNNING) // продолжили — возможно, уже на другом потоке
        }
    }

    /**
     * Обернуть блокирующий вызов, чтобы на таймлайне была штриховка: поток занят, но простаивает.
     * `tracer.blocking("runInterruptible") { sleepInterruptible(3000) }`
     */
    suspend fun <T> blocking(note: String, block: suspend () -> T): T {
        val job = laneJob()
        mark(job, SegmentKind.BLOCKED, note)
        try {
            return block()
        } finally {
            mark(job, SegmentKind.RUNNING)
        }
    }

    /**
     * Thread.sleep — блокирует поток. Отмена на него НЕ действует.
     * На таймлайне — оранжевый: поток занят и ничего полезного не делает.
     */
    suspend fun blockThread(ms: Long, note: String = "Thread.sleep($ms)") {
        val job = laneJob()
        mark(job, SegmentKind.BLOCKED, note)
        @Suppress("SleepInsteadOfDelay") // суть опыта: поток занят, а не корутина ждёт
        Thread.sleep(ms)
        mark(job, SegmentKind.RUNNING)
    }

    /**
     * Имитация вычислений (CPU): крутит цикл [ms] миллисекунд.
     * cooperative = true — внутри цикла проверяем отмену (ensureActive) и уступаем поток (yield).
     */
    suspend fun cpuWork(ms: Long, cooperative: Boolean = false) {
        val job = laneJob()
        markThreadSwitch(job)
        val end = System.nanoTime() + ms * 1_000_000
        var x = 0L
        while (System.nanoTime() < end) {
            x += System.nanoTime() % 7
            if (cooperative) {
                currentCoroutineContext().ensureActive()
                yield()
            }
        }
        sink = x // чтобы JIT не выкинул «бесполезный» цикл
    }

    @Volatile
    private var sink = 0L

    /**
     * Обычный поток (не корутина) занят [block] — на дорожке потоков штриховка с подписью [label].
     * `tracer.threadBusy("ждёт сервер") { Thread.sleep(2000) }` — так видно поток старого API рядом с корутинами.
     */
    fun <T> threadBusy(label: String, block: () -> T): T {
        val work = ThreadWork(ids.incrementAndGet(), currentThreadName(), label, now())
        _snapshot.update { it.copy(threadWork = it.threadWork + work) }
        try {
            return block()
        } finally {
            val end = now()
            _snapshot.update { snapshot ->
                snapshot.copy(
                    threadWork = snapshot.threadWork.map {
                        if (it.id ==
                            work.id
                        ) {
                            it.copy(endMs = end)
                        } else {
                            it
                        }
                    },
                )
            }
        }
    }

    /** Тело корутины закончилось, но Job ещё ждёт детей (состояние Completing). */
    suspend fun bodyFinished() {
        val own = currentCoroutineContext().job
        val job = laneJob()
        mark(job, SegmentKind.SUSPENDED, "ждёт детей", waitsIn = own.takeIf { it !== job })
    }

    // ---------------------------------------------------------------------------------------------
    // Внутренности
    // ---------------------------------------------------------------------------------------------

    /**
     * Job дорожки, к которой относится текущий код. withTimeout и withContext запускают свой Job внутри —
     * ищем дорожку по родителям; withContext(NonCancellable) рвёт связь с родителем — тогда по имени корутины.
     */
    private suspend fun laneJob(): Job {
        val context = currentCoroutineContext()
        val byName = context[CoroutineName]?.name?.let { name ->
            _snapshot.value.lanes.lastOrNull { it.name == name && it.status == LaneStatus.ACTIVE }
        }
        return (findLane(context.job) ?: byName)?.job ?: context.job
    }

    /** Ищем ближайшую «наблюдаемую» корутину, поднимаясь по родителям. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun findLane(job: Job?): Lane? {
        val lanes = _snapshot.value.lanes
        var current = job
        while (current != null) {
            lanes.firstOrNull { it.job === current }?.let { return it }
            current = current.parent
        }
        return null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun isRetired(job: Job?): Boolean = generateSequence(job) { it.parent }.any { it in retired }

    /** Корутина снова что-то делает: сменила поток или вышла из `coroutineScope`, где ждала детей. */
    private fun markThreadSwitch(job: Job) {
        val lane = _snapshot.value.lanes.firstOrNull { it.job === job } ?: return
        val last = lane.segments.lastOrNull() ?: return
        when {
            last.endMs != null -> Unit
            last.waitsIn?.isCompleted == true -> mark(job, SegmentKind.RUNNING)
            last.thread != currentThreadName() -> mark(job, last.kind, last.note, last.waitsIn)
        }
    }

    private fun cancelling(job: Job) {
        val time = now()
        _snapshot.update { snapshot ->
            snapshot.copy(
                lanes = snapshot.lanes.map { lane ->
                    if (lane.job === job && lane.cancelMs == null) lane.copy(cancelMs = time) else lane
                },
            )
        }
    }

    private fun mark(job: Job, kind: SegmentKind, note: String? = null, waitsIn: Job? = null) {
        val time = now()
        val thread = currentThreadName()
        _snapshot.update { snapshot ->
            snapshot.copy(
                lanes = snapshot.lanes.map { lane ->
                    if (lane.job !== job || lane.status != LaneStatus.ACTIVE) {
                        lane
                    } else {
                        lane.copy(
                            segments =
                                lane.segments.closeLast(time) +
                                    Segment(kind, thread, time, note = note, waitsIn = waitsIn),
                        )
                    }
                },
            )
        }
    }

    private fun finish(job: Job, cause: Throwable?) {
        val time = now()
        val status = when (cause) {
            null -> LaneStatus.COMPLETED
            is CancellationException -> LaneStatus.CANCELLED
            else -> LaneStatus.FAILED
        }
        val lane = _snapshot.value.lanes.firstOrNull { it.job === job } ?: return
        _snapshot.update { snapshot ->
            snapshot.copy(
                lanes = snapshot.lanes.map { lane ->
                    if (lane.job !== job) {
                        lane
                    } else {
                        lane.copy(
                            segments = lane.segments.closeLast(time),
                            status = status,
                            endMs = time,
                            cause = cause?.takeIf { status == LaneStatus.FAILED }?.let(::errorMessage),
                        )
                    }
                },
            )
        }
        if (logEnds) {
            val text = when (status) {
                LaneStatus.COMPLETED -> "✓ завершена"
                LaneStatus.CANCELLED -> "✕ отменена"
                else -> "💥 ошибка: ${cause?.let(::errorMessage)}"
            }
            synchronized(pendingEnds) {
                pendingEnds += PendingEnd(lane.id, lane.name, text, status == LaneStatus.FAILED)
                flushEnds()
            }
        }
    }

    private class PendingEnd(val laneId: Int, val name: String, val text: String, val isError: Boolean)

    /**
     * Строки «чем кончилась», которые ждут строк детей. Ребёнок сообщает родителю о конце раньше, чем срабатывает
     * наш обработчик ребёнка, — без очереди «parent ✕» шла бы в логе перед «child ✕».
     */
    private val pendingEnds = mutableListOf<PendingEnd>()

    private fun flushEnds() {
        val lanes = _snapshot.value.lanes.associateBy { it.id }
        fun Int.isBelow(ancestor: Int) = generateSequence(lanes[this]?.parentId) { lanes[it]?.parentId }.any {
            it ==
                ancestor
        }
        val active = lanes.values.filter { it.status == LaneStatus.ACTIVE }.map { it.id }
        while (true) {
            val ready = pendingEnds.firstOrNull { end ->
                active.none { it.isBelow(end.laneId) } &&
                    pendingEnds.none { it !== end && it.laneId.isBelow(end.laneId) }
            } ?: return
            pendingEnds -= ready
            addLog(ready.text, ready.name, ready.isError)
        }
    }

    private fun addLog(text: String, lane: String?, isError: Boolean, isRun: Boolean = false) {
        val line = LogLine(now(), currentThreadName(), lane, text, isError, isRun)
        _snapshot.update { it.copy(log = (it.log + line).takeLast(MAX_LOG)) }
    }

    private fun List<Segment>.closeLast(time: Long): List<Segment> {
        val last = lastOrNull() ?: return this
        return if (last.endMs == null) dropLast(1) + last.copy(endMs = time) else this
    }

    private companion object {
        const val MAX_LOG = 500
        const val NO_AXIS = Long.MIN_VALUE
    }
}

/**
 * Короткое имя потока. В debug-режиме корутин к имени потока дописывается " @имя#id" — убираем.
 * Dispatchers.Default и Dispatchers.IO используют ОДИН общий пул потоков "DefaultDispatcher-worker-N".
 */
fun currentThreadName(): String = Thread.currentThread().name
    .substringBefore(" @")
    .replace("DefaultDispatcher-worker-", "worker-")
    .replace("kotlinx.coroutines.DefaultExecutor", "DefaultExecutor")
