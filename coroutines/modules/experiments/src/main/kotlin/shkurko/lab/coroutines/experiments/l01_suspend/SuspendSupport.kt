package shkurko.lab.coroutines.experiments.l01_suspend

import java.io.File
import java.io.FileNotFoundException
import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.kit.designsystem.text.plural

// Урок 1: подставки для опытов (фейковые API, замеры). Смотреть не обязательно.

/**
 * Пул из одного потока «worker»: на нём delay и Thread.sleep сравниваются без фриза экрана.
 * Один на всё приложение и не закрывается — поток-демон живёт, пока живёт процесс.
 */
val worker = Executors.newSingleThreadExecutor { Thread(it, "worker").apply { isDaemon = true } }
    .asCoroutineDispatcher()

/**
 * Старый SDK облака для опытов: `cloud` в коде опыта и в функциях, которые он вызывает. Фото [CLOUD_PHOTO] отдаёт
 * через [CLOUD_LOAD_MS], другого фото в облаке нет — через [CLOUD_ERROR_MS] зовёт колбэк ошибки.
 */
val Tracer.cloud: Cloud get() = ThreadCloud(this)

/** Фото, которое есть в облаке. */
const val CLOUD_PHOTO = "IMG_01.jpg"

/** Сколько облако отдаёт фото. */
const val CLOUD_LOAD_MS = 3_000L

/** Через сколько облако отвечает «фото не найдено». */
const val CLOUD_ERROR_MS = 1_000L

/**
 * Реализация SDK: отвечает с отдельного потока «cloud-sdk» — он виден на таймлайне, а строки о колбэке и прерванном
 * запросе идут в лог.
 */
private class ThreadCloud(private val tracer: Tracer) : Cloud {
    override fun load(id: String, onDone: (String) -> Unit, onError: (Throwable) -> Unit): Call {
        val found = id == CLOUD_PHOTO
        val worker = thread(name = "cloud-sdk") {
            try {
                tracer.threadBusy("ждёт сервер") { Thread.sleep(if (found) CLOUD_LOAD_MS else CLOUD_ERROR_MS) }
                if (found) {
                    tracer.logPlain("SDK: $id скачано — зову колбэк")
                    onDone(id)
                } else {
                    tracer.logPlain("SDK: $id не найдено — зову колбэк ошибки")
                    onError(FileNotFoundException("$id не найдено"))
                }
            } catch (_: InterruptedException) {
                tracer.logPlain("SDK: загрузка $id прервана")
            }
        }
        return Call { worker.interrupt() }
    }
}

/**
 * Замер для опыта «Потоки и корутины»: сколько потоков и физической памяти (RSS) прибавилось на пике, пока
 * работает то, что запустил [block]. Пик ловит опрос раз в 100ms — блок о замере не знает, и в коде опыта
 * видна только суть: замер сам ждёт и корутины блока, и его потоки. [block] идёт на своём потоке: корутины
 * на нём не плодят потоков пула (на IO пробуждение после delay добавляло их и путало счёт).
 */
suspend fun Tracer.measureThreads(label: String, block: suspend CoroutineScope.() -> Unit) {
    // строка «▶ замер» отбита в логе от прошлого замера, как запуск шага
    logRun(label)
    val report = measureSpawn(block)
    log("+ ${plural(report.threads, "поток", "потока", "потоков")}")
    report.memoryMb?.let { log("+ $it МБ памяти") }
}

/** Итог замера: прибавка потоков и памяти на пике (память — null, если система её не сообщает). */
data class SpawnReport(val threads: Int, val memoryMb: Long?)

private suspend fun measureSpawn(block: suspend CoroutineScope.() -> Unit): SpawnReport = coroutineScope {
    // потоки замера и поток таймера delay заводятся при первой задаче — заводим до отсчёта, чтобы не попали
    // в прибавку
    withContext(measureThread) { delay(1) }
    withContext(samplerThread) { delay(1) }
    val threadsBefore = liveThreadCount()
    val memoryBefore = residentMemoryMb()
    var threadsPeak = threadsBefore
    var memoryPeak = memoryBefore
    val sampler = launch(samplerThread) {
        while (isActive) {
            threadsPeak = maxOf(threadsPeak, liveThreadCount())
            memoryPeak = listOfNotNull(memoryPeak, residentMemoryMb()).maxOrNull()
            delay(SAMPLE_MS)
        }
    }
    withContext(measureThread) {
        coroutineScope(block)
        // потоки, заведённые блоком, никто не ждёт: ждём сами, пока их число не вернётся к исходному
        withTimeoutOrNull(THREADS_WAIT_MS) {
            while (liveThreadCount() > threadsBefore) delay(SAMPLE_MS)
        }
    }
    sampler.cancelAndJoin()
    val memoryAtPeak = memoryPeak
    SpawnReport(
        threads = threadsPeak - threadsBefore,
        memoryMb = if (memoryBefore != null && memoryAtPeak != null) memoryAtPeak - memoryBefore else null,
    )
}

private const val SAMPLE_MS = 100L

private const val THREADS_WAIT_MS = 10_000L

private val measureThread = singleThread("measure")

private val samplerThread = singleThread("measure-sampler")

private fun singleThread(name: String) =
    Executors.newSingleThreadExecutor { Thread(it, name).apply { isDaemon = true } }.asCoroutineDispatcher()

/** Сколько потоков сейчас живёт в процессе (включая системные). */
fun liveThreadCount(): Int = Thread.getAllStackTraces().size

/**
 * Физическая память процесса — RSS (VmRSS из /proc/self/status, Linux и Android).
 * Виртуальную (VmSize) не берём: потоки резервируют в ней гигабайты адресов, но это не реальная память.
 */
fun residentMemoryMb(): Long? = runCatching {
    File("/proc/self/status").readLines()
        .first { it.startsWith("VmRSS:") }
        .filter(Char::isDigit)
        .toLong() / 1024
}.getOrNull()
