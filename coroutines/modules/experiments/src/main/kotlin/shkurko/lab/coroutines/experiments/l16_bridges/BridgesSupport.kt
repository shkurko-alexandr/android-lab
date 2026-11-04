package shkurko.lab.coroutines.experiments.l16_bridges

import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

// Урок 16: подставки для опытов. Смотреть не обязательно.

/** «GPS»: пока есть слушатели, раз в [periodMs] шлёт точку из своего потока «gps». */
class GpsSource(
    private val periodMs: Long = 400,
    private val log: (String) -> Unit = {},
) : LocationSource {
    private val listeners = CopyOnWriteArrayList<(String) -> Unit>()

    @Volatile
    private var worker: Thread? = null

    override fun register(listener: (String) -> Unit) {
        listeners += listener
        log("gps: register, слушателей ${listeners.size}")
        if (worker == null) worker = start()
    }

    override fun unregister(listener: (String) -> Unit) {
        listeners -= listener
        log("gps: unregister, слушателей ${listeners.size}")
        if (listeners.isEmpty()) {
            worker?.interrupt()
            worker = null
        }
    }

    private fun start() = thread(name = "gps", isDaemon = true) {
        var point = 0
        try {
            while (true) {
                Thread.sleep(periodMs)
                point++
                listeners.forEach { it("точка $point") }
            }
        } catch (_: InterruptedException) {
            log("gps: остановлен")
        }
    }
}
