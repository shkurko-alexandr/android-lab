package shkurko.lab.coroutines.experiments.l01_suspend

import java.io.File
import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
 * «Старый» API для опытов. Функция с именем интерфейса, как `Job()`: в коде опыта видно,
 * что это тот самый [LegacyWeatherApi], к которому написан `loadAwait`.
 */
fun LegacyWeatherApi(delayMs: Long, tracer: Tracer? = null): LegacyWeatherApi = ThreadWeatherApi(delayMs, tracer)

/**
 * Реализация «старого» API: отвечает из отдельного потока через [delayMs]. [tracer] — показать этот поток
 * на таймлайне и писать в лог, где вызван колбэк.
 */
private class ThreadWeatherApi(private val delayMs: Long, private val tracer: Tracer?) : LegacyWeatherApi {
    private fun log(text: String) {
        tracer?.logPlain(text)
    }

    override fun load(city: String, onSuccess: (String) -> Unit, onError: (Throwable) -> Unit): Call {
        val worker = thread(name = "legacy-api") {
            try {
                if (tracer ==
                    null
                ) {
                    Thread.sleep(delayMs)
                } else {
                    tracer.threadBusy("ждёт сервер") { Thread.sleep(delayMs) }
                }
                log("колбэк вызван на потоке \"${Thread.currentThread().name}\"")
                if (city.isBlank()) onError(IllegalArgumentException("пустой город")) else onSuccess("$city: +18°")
            } catch (_: InterruptedException) {
                log("legacy-api: запрос прерван (call.cancel())")
            }
        }
        return Call { worker.interrupt() }
    }
}

/**
 * Замер для опыта «Потоки и корутины»: сколько потоков и физической памяти (RSS) прибавилось на пике, пока
 * работает [block], и сколько он шёл. Пик ловит опрос раз в 100 мс — блок о замере не знает, и в коде опыта
 * видна только суть. [block] идёт на своём потоке: потоки он ждёт блокирующим join, а корутины на нём не
 * плодят потоков пула (на IO пробуждение после delay добавляло их и путало счёт).
 */
suspend fun Tracer.measure(label: String, block: suspend () -> Unit) {
    // строка «▶ замер» отбита в логе от прошлого замера, как запуск шага
    logRun(label)
    val report = measureSpawn { withContext(measureThread) { block() } }
    log("+ ${plural(report.threads, "поток", "потока", "потоков")}")
    report.memoryMb?.let { log("+ $it МБ памяти") }
    log("${report.totalMs} мс")
}

/** Итог замера: прибавка потоков и памяти на пике (память — null, если система её не сообщает). */
data class SpawnReport(val threads: Int, val memoryMb: Long?, val totalMs: Long)

private suspend fun measureSpawn(block: suspend () -> Unit): SpawnReport = coroutineScope {
    // потоки замера заводятся при первой задаче — заводим до отсчёта, чтобы не попали в прибавку
    withContext(measureThread) {}
    withContext(samplerThread) {}
    val threadsBefore = liveThreadCount()
    val memoryBefore = residentMemoryMb()
    val startedAt = System.nanoTime()
    var threadsPeak = threadsBefore
    var memoryPeak = memoryBefore
    val sampler = launch(samplerThread) {
        while (isActive) {
            threadsPeak = maxOf(threadsPeak, liveThreadCount())
            memoryPeak = listOfNotNull(memoryPeak, residentMemoryMb()).maxOrNull()
            delay(SAMPLE_MS)
        }
    }
    block()
    sampler.cancelAndJoin()
    val memoryAtPeak = memoryPeak
    SpawnReport(
        threads = threadsPeak - threadsBefore,
        memoryMb = if (memoryBefore != null && memoryAtPeak != null) memoryAtPeak - memoryBefore else null,
        totalMs = (System.nanoTime() - startedAt) / 1_000_000,
    )
}

private const val SAMPLE_MS = 100L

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
