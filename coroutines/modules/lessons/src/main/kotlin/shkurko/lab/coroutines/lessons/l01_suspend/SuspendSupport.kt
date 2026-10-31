package shkurko.lab.coroutines.lessons.l01_suspend

import java.io.File
import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlinx.coroutines.asCoroutineDispatcher
import shkurko.lab.coroutines.core.engine.trace.Tracer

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
 * Замер «N задач, каждая ждёт [waitMs]»: потоками или корутинами.
 * threads* — сколько потоков было в процессе до старта и сразу после него;
 * memory* — физическая память процесса в МБ (null, если система её не сообщает, например на macOS).
 */
data class SpawnReport(
    val count: Int,
    val startMs: Long,
    val totalMs: Long,
    val threadsBefore: Int,
    val threadsPeak: Int,
    val memoryBeforeMb: Long?,
    val memoryPeakMb: Long?,
)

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

/**
 * Замер запуска задач: создан — запомнил потоки и память до старта,
 * [peak] — сразу после запуска, [report] — итог, когда задачи закончились.
 */
class SpawnMeter(private val count: Int) {
    private val threadsBefore = liveThreadCount()
    private val memoryBefore = residentMemoryMb()
    private val startedAt = System.nanoTime()
    private var startMs = 0L
    private var threadsPeak = threadsBefore
    private var memoryPeak = memoryBefore

    fun peak() {
        startMs = elapsedMs()
        threadsPeak = liveThreadCount()
        memoryPeak = residentMemoryMb()
    }

    fun report(): SpawnReport =
        SpawnReport(count, startMs, elapsedMs(), threadsBefore, threadsPeak, memoryBefore, memoryPeak)

    private fun elapsedMs() = (System.nanoTime() - startedAt) / 1_000_000
}

/** Итог замера в лог. */
suspend fun Tracer.logReport(report: SpawnReport) {
    log("потоков в процессе: ${report.threadsBefore} → ${report.threadsPeak}")
    if (report.memoryBeforeMb != null && report.memoryPeakMb != null) {
        log("память: +${report.memoryPeakMb - report.memoryBeforeMb} МБ")
    }
    log("запуск: ${report.startMs} мс, всего: ${report.totalMs} мс")
}
