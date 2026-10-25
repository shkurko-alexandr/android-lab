package shkurko.lab.coroutines.lessons.l01_suspend

import java.io.File
import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.trace.Tracer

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
fun LegacyWeatherApi(delayMs: Long, log: (String) -> Unit = {}): LegacyWeatherApi = ThreadWeatherApi(delayMs, log)

/** Реализация «старого» API: отвечает из отдельного потока через [delayMs]. */
private class ThreadWeatherApi(private val delayMs: Long, private val log: (String) -> Unit = {}) : LegacyWeatherApi {
    override fun load(city: String, onSuccess: (String) -> Unit, onError: (Throwable) -> Unit): Call {
        val worker = thread(name = "legacy-api") {
            try {
                Thread.sleep(delayMs)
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
        .filter(Char::isDigit).toLong() / 1024
}.getOrNull()

/**
 * [count] настоящих потоков, каждый спит [waitMs].
 * БЛОКИРУЮЩАЯ функция (join ждёт потоки) — вызывать только не на main, например в withContext(IO).
 */
fun spawnThreads(count: Int, waitMs: Long): SpawnReport = measureSpawn(
    count,
    start = { List(count) { thread { Thread.sleep(waitMs) } } },
    await = { it.forEach(Thread::join) },
)

/** [count] корутин, каждая делает delay([waitMs]). Работают на диспетчере вызывающего. */
suspend fun spawnCoroutines(count: Int, waitMs: Long): SpawnReport = coroutineScope {
    measureSpawn(count, start = { List(count) { launch { delay(waitMs) } } }, await = { it.joinAll() })
}

/** Общая часть замера: запустить задачи, снять показатели на пике, дождаться окончания. */
private inline fun <T> measureSpawn(count: Int, start: () -> T, await: (T) -> Unit): SpawnReport {
    val threadsBefore = liveThreadCount()
    val memoryBefore = residentMemoryMb()
    val startedAt = System.nanoTime()
    val tasks = start()
    val startMs = (System.nanoTime() - startedAt) / 1_000_000
    val threadsPeak = liveThreadCount()
    val memoryPeak = residentMemoryMb()
    await(tasks)
    val totalMs = (System.nanoTime() - startedAt) / 1_000_000
    return SpawnReport(count, startMs, totalMs, threadsBefore, threadsPeak, memoryBefore, memoryPeak)
}

/** Итог замера в лог. */
suspend fun Tracer.logReport(report: SpawnReport) {
    log("потоки: ${report.threadsBefore} → ${report.threadsPeak}")
    if (report.memoryBeforeMb != null && report.memoryPeakMb != null) {
        log("память: +${report.memoryPeakMb - report.memoryBeforeMb} МБ")
    }
    log("запуск: ${report.startMs} мс, всего: ${report.totalMs} мс")
}
