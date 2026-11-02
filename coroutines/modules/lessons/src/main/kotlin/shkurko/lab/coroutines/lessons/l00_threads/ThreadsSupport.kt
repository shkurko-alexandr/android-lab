package shkurko.lab.coroutines.lessons.l00_threads

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executor
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.lessons.l01_suspend.SpawnReport

// Урок 0: подставки для опытов. Смотреть не обязательно.

/** Куда [runOnUiThread] кладёт работу: очередь главного потока. В JVM-тестах подменяется — Looper там нет. */
var uiThread: Executor = Executor { Handler(Looper.getMainLooper()).post(it) }

/** Как `Activity.runOnUiThread`: выполнить [block] на главном потоке, в его очереди. */
fun runOnUiThread(block: () -> Unit) {
    uiThread.execute(block)
}

/** Потоки пула с именами «[prefix]-1», «[prefix]-2» — чтобы на таймлайне было видно, какой где. */
fun named(prefix: String): ThreadFactory {
    val number = AtomicInteger()
    return ThreadFactory { Thread(it, "$prefix-${number.incrementAndGet()}").apply { isDaemon = true } }
}

/** «Фильтр фото» — [ms] миллисекунд настоящей работы процессора. */
fun blur(ms: Long) {
    val end = System.nanoTime() + ms * 1_000_000
    var x = 0L
    while (System.nanoTime() < end) x++
    sink = x // чтобы JIT не выкинул «бесполезный» цикл
}

@Volatile
private var sink = 0L

/** Итог замера в лог — с любого потока, без корутин. */
fun Tracer.logReport(report: SpawnReport) {
    logPlain("потоков в процессе: ${report.threadsBefore} → ${report.threadsPeak}")
    if (report.memoryBeforeMb != null && report.memoryPeakMb != null) {
        logPlain("память: +${report.memoryPeakMb - report.memoryBeforeMb} МБ")
    }
    logPlain("запуск: ${report.startMs} мс, всего: ${report.totalMs} мс")
}
