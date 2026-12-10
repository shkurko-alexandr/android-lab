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
     * запуск корутин занимает десятки мс, и с нуля по нажатию опыт на 2s растягивал шкалу до 3s.
     */
    private val origin = AtomicLong(NO_AXIS)
    private val ids = AtomicInteger()

    /** Номер следующего события: [Segment.seq]. */
    private val events = AtomicLong()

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
        endLog.clear()
        endedFirst.clear()
        uncaughtIn.clear()
        retired += _snapshot.value.lanes.filter { it.status == LaneStatus.ACTIVE }.map { it.job }
        _snapshot.update { TraceSnapshot(log = if (keepLog) it.log else emptyList()) }
    }

    /**
     * Начать ось сейчас, по нажатию, а не с первой корутины ([watch]): опыт без своих корутин (`runTest` прямо на
     * main) иначе писал бы 0 в каждой строке лога.
     */
    fun startAxis() {
        origin.compareAndSet(NO_AXIS, clock())
    }

    /** Новый запуск с нуля, но прошлые дорожки остаются — чтобы сравнить два запуска. */
    fun restartAxis(): Unit = origin.set(NO_AXIS)

    /** Следующие дорожки — запуск [label]: в сравнении над ними подпись, чей это запуск. */
    fun startRun(label: String): Unit = _snapshot.update { it.copy(runs = it.runs + label) }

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
            segments = listOf(Segment(SegmentKind.RUNNING, currentThreadName(), now(), seq = events.incrementAndGet())),
            run = _snapshot.value.runs.lastIndex.coerceAtLeast(0),
            parentId = parent?.id,
        )
        _snapshot.update { it.copy(lanes = it.lanes + lane) }

        // invokeOnCompletion вызывается, когда Job полностью завершён (в т.ч. все дети).
        job.invokeOnCompletion { cause -> finish(job, cause) }
        // Начало отмены — отдельным событием: корутина, которая отмену не слышит (suspendCoroutine), ещё долго
        // ACTIVE, и без записи в снапшот экран не узнал бы, что её отменяют. Публичного API для этого нет.
        @OptIn(InternalCoroutinesApi::class)
        job.invokeOnCompletion(onCancelling = true) { cause -> if (cause != null) cancelling(job, cause) }
    }

    // ---------------------------------------------------------------------------------------------
    // Лог
    // ---------------------------------------------------------------------------------------------

    /** Строка в лог от имени текущей корутины. */
    suspend fun log(text: String) {
        val context = currentCoroutineContext()
        if (isRetired(context.job)) return
        val lane = findLane(context.job)
        if (lane != null) {
            markThreadSwitch(lane.job)
            markWorkInsideWait(lane.job)
        }
        addLog(text, context[CoroutineName]?.name ?: lane?.name, isError = false)
    }

    /** Строка в лог об ошибке. */
    suspend fun error(text: String) {
        val context = currentCoroutineContext()
        if (isRetired(context.job)) return
        addLog(text, context[CoroutineName]?.name ?: findLane(context.job)?.name, isError = true)
    }

    /** Лог из обычного (не suspend) кода — например, из обработчика нажатия кнопки. */
    fun logPlain(text: String, isError: Boolean = false): Unit = addLog(text, null, isError)

    /** Запись об ошибке вне корутины — красная строка, как `Log.e` в приложении. */
    fun logError(text: String): Unit = logPlain(text, isError = true)

    /** «▶ шаг» — экран запустил шаг опыта; строки опыта идут под ней. */
    fun logRun(label: String): Unit = addLog("▶ $label", null, isError = false, isRun = true)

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
    suspend fun pause(ms: Long, note: String = "delay($ms)"): Unit = suspended(note) { delay(ms) }

    /**
     * Обернуть любую приостановку (await, join, receive…), чтобы она была видна на таймлайне.
     * `val user = tracer.suspended("await") { deferred.await() }`
     */
    suspend fun <T> suspended(note: String, block: suspend () -> T): T = segment(SegmentKind.SUSPENDED, note, block)

    /**
     * Обернуть блокирующий вызов, чтобы на таймлайне была штриховка: поток занят, но простаивает.
     * `tracer.blocking("runInterruptible") { sleepInterruptible(3000) }`
     */
    suspend fun <T> blocking(note: String, block: suspend () -> T): T = segment(SegmentKind.BLOCKED, note, block)

    /**
     * Thread.sleep — блокирует поток. Отмена на него НЕ действует.
     * На таймлайне — оранжевый: поток занят и ничего полезного не делает.
     */
    @Suppress("SleepInsteadOfDelay") // суть опыта: поток занят, а не корутина ждёт
    suspend fun blockThread(ms: Long, note: String = "Thread.sleep($ms)"): Unit = segment(SegmentKind.BLOCKED, note) {
        Thread.sleep(ms)
    }

    /** Отрезок [kind] на время [block]; после — снова «работает», возможно, уже на другом потоке. */
    private suspend fun <T> segment(kind: SegmentKind, note: String, block: suspend () -> T): T {
        val job = laneJob()
        // Корутина без своей дорожки (источник внутри combine, flatMapLatest, sample), а дорожка ждёт в collect:
        // её пауза — не жизнь дорожки. Иначе по концу паузы дорожка «заработает», хотя всё ещё ждёт.
        if (currentCoroutineContext().job !== job && isWaiting(job)) return block()
        mark(job, kind, note)
        try {
            return block()
        } finally {
            mark(job, SegmentKind.RUNNING)
        }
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
     * Обычный поток (не корутина) ждёт в [block] — на дорожке потоков штриховка с подписью [label].
     * `tracer.threadBusy("ждёт сервер") { Thread.sleep(2000) }` — так видно поток старого API рядом с корутинами.
     * В опыте без корутин ось времени начинает первая такая работа (иначе её начинает [watch]).
     */
    fun <T> threadBusy(label: String, block: () -> T): T = threadSegment(label, SegmentKind.BLOCKED, block)

    /** Обычный поток считает в [block] — сплошная полоса: поток занят работой, а не ожиданием. */
    fun <T> threadComputes(label: String, block: () -> T): T = threadSegment(label, SegmentKind.RUNNING, block)

    private fun <T> threadSegment(label: String, kind: SegmentKind, block: () -> T): T {
        origin.compareAndSet(NO_AXIS, clock())
        val work = ThreadWork(
            ids.incrementAndGet(),
            currentThreadName(),
            label,
            now(),
            seq = events.incrementAndGet(),
            kind = kind,
        )
        _snapshot.update { it.copy(threadWork = it.threadWork + work) }
        try {
            return block()
        } finally {
            val ended = work.copy(endMs = now(), endSeq = events.incrementAndGet())
            _snapshot.update { snapshot ->
                snapshot.copy(threadWork = snapshot.threadWork.map { if (it.id == work.id) ended else it })
            }
        }
    }

    /**
     * Тело корутины закончилось, но Job ещё ждёт детей (состояние Completing). Внутри `coroutineScope` ждёт
     * приостановленная внешняя корутина — там это обычная приостановка.
     */
    suspend fun bodyFinished() {
        val own = currentCoroutineContext().job
        val job = laneJob()
        val scope = own.takeIf { it !== job }
        mark(job, if (scope == null) SegmentKind.COMPLETING else SegmentKind.SUSPENDED, "ждёт детей", waitsIn = scope)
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

    /**
     * Строка лога изнутри `suspended { }` — корутина в этот момент работает: короткая отметка «работает» и снова
     * «ждёт». Иначе `collect` в `suspended("collect")` — один отрезок, будто все значения показаны разом.
     * «Ждёт детей» (`waitsIn`) не трогаем: там пишут дети, а не сама корутина.
     */
    private fun isWaiting(job: Job): Boolean {
        val last = _snapshot.value.lanes.firstOrNull { it.job === job }?.segments?.lastOrNull() ?: return false
        return last.endMs == null && last.kind == SegmentKind.SUSPENDED
    }

    private fun markWorkInsideWait(job: Job) {
        val lane = _snapshot.value.lanes.firstOrNull { it.job === job } ?: return
        val last = lane.segments.lastOrNull() ?: return
        if (last.endMs != null || last.kind != SegmentKind.SUSPENDED || last.waitsIn != null) return
        mark(job, SegmentKind.RUNNING)
        mark(job, SegmentKind.SUSPENDED, last.note)
    }

    private fun cancelling(job: Job, cause: Throwable) {
        val time = now()
        updateLane(job) { lane -> if (lane.cancelMs == null) lane.copy(cancelMs = time) else lane }
        if (logEnds && cause !is CancellationException) failedFirst(job)
    }

    /**
     * Корутина упала, и живых детей-дорожек у неё нет: её тело уже кончилось — строку «💥» пишем сразу. Библиотека
     * сообщает родителю об ошибке раньше, чем зовёт наш обработчик конца, и без этого «✕» братьев, отменённых из-за
     * неё, стояли бы в логе раньше её «💥».
     */
    private fun failedFirst(job: Job) {
        val lanes = _snapshot.value.lanes
        val lane = lanes.firstOrNull { it.job === job && it.status == LaneStatus.ACTIVE } ?: return
        val byId = lanes.associateBy { it.id }
        fun Lane.isBelowFailed() = generateSequence(parentId) { byId[it]?.parentId }.any { it == lane.id }
        if (lanes.any { it.status == LaneStatus.ACTIVE && it.isBelowFailed() }) return
        endedFirst += job
        endLog.add(listOf(EndLogQueue.End(lane.id, lane.name, FAILED)), lanes, ::addEnd)
    }

    /** Чья строка «💥» уже в логе — [failedFirst]. */
    private val endedFirst: MutableSet<Job> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    /** Кого обработчик экрана поймал непойманным ([uncaught]): строка об этом встанет за строкой конца дорожки. */
    private val uncaughtIn: MutableMap<Job, Throwable> = Collections.synchronizedMap(WeakHashMap())

    /**
     * Ошибку корутины [job] никто не поймал — её получил обработчик scope экрана. Обработчик зовут раньше, чем
     * корутина кончится, поэтому у корутины с дорожкой строка ждёт строки её конца; без дорожки — сразу.
     */
    fun uncaught(job: Job?, name: String, error: Throwable) {
        val lane = _snapshot.value.lanes.firstOrNull { it.job === job && it.status == LaneStatus.ACTIVE }
        if (job != null && lane != null && logEnds) {
            uncaughtIn[job] = error
        } else {
            addLog("$CRASH в \"$name\" (${fatal(error)})", null, isError = true)
        }
    }

    private fun mark(job: Job, kind: SegmentKind, note: String? = null, waitsIn: Job? = null) {
        val time = now()
        val seq = events.incrementAndGet()
        val thread = currentThreadName()
        val segment = Segment(kind, thread, time, note = note, waitsIn = waitsIn, seq = seq)
        updateLane(job) { lane ->
            if (lane.status !=
                LaneStatus.ACTIVE
            ) {
                lane
            } else {
                lane.copy(segments = lane.segments.closeLast(time, seq) + segment)
            }
        }
    }

    private fun finish(job: Job, cause: Throwable?) {
        val time = now()
        val seq = events.incrementAndGet()
        val error = cause?.takeUnless { it is CancellationException }?.let(::errorMessage)
        val (status, text) = when {
            cause == null -> LaneStatus.COMPLETED to "✓ завершена"
            error == null -> LaneStatus.CANCELLED to "✕ отменена"
            else -> LaneStatus.FAILED to FAILED
        }
        val lane = _snapshot.value.lanes.firstOrNull { it.job === job } ?: return
        updateLane(job) {
            it.copy(segments = it.segments.completed(time, seq), status = status, endMs = time, cause = error)
        }
        if (logEnds) {
            val ends = listOfNotNull(
                EndLogQueue.End(lane.id, lane.name, text).takeUnless { endedFirst.remove(job) },
                uncaughtIn.remove(job)?.let {
                    EndLogQueue.End(lane.id, lane.name, "$CRASH (${fatal(it)})", isCrash = true)
                },
            )
            endLog.add(ends, _snapshot.value.lanes, ::addEnd)
        }
    }

    private val endLog = EndLogQueue()

    private fun addEnd(end: EndLogQueue.End): Unit =
        addLine(LogLine(now(), currentThreadName(), end.name, end.text, isError = end.isCrash, isEvent = !end.isCrash))

    private fun addLog(text: String, lane: String?, isError: Boolean, isRun: Boolean = false): Unit =
        addLine(LogLine(now(), currentThreadName(), lane, text, isError, isRun))

    private fun addLine(line: LogLine): Unit = _snapshot.update { it.copy(log = (it.log + line).takeLast(MAX_LOG)) }

    /** Ошибка, как её пишет Logcat при падении приложения. */
    private fun fatal(error: Throwable) = "FATAL EXCEPTION: ${shortError(error)}"

    private inline fun updateLane(job: Job, crossinline transform: (Lane) -> Lane) {
        _snapshot.update { snapshot ->
            val lanes = snapshot.lanes.map { lane -> if (lane.job === job) transform(lane) else lane }
            snapshot.copy(lanes = lanes)
        }
    }

    /**
     * Отрезки законченной корутины. Ждала детей — Job завершил последний ребёнок на своём потоке (здесь мы на нём):
     * засечка конца на этом потоке, как у детей.
     */
    private fun List<Segment>.completed(time: Long, seq: Long): List<Segment> {
        val waited = lastOrNull()?.let { it.kind == SegmentKind.COMPLETING && it.endMs == null } == true
        val closed = closeLast(time, seq)
        if (!waited) return closed
        return closed +
            Segment(SegmentKind.RUNNING, currentThreadName(), time, time, seq = seq, endSeq = events.incrementAndGet())
    }

    private fun List<Segment>.closeLast(time: Long, seq: Long): List<Segment> {
        val last = lastOrNull() ?: return this
        return if (last.endMs == null) dropLast(1) + last.copy(endMs = time, endSeq = seq) else this
    }

    private companion object {
        const val MAX_LOG = 500
        const val FAILED = "💥 упала"
        const val CRASH = "КРАШ приложения"
        const val NO_AXIS = Long.MIN_VALUE
    }
}
