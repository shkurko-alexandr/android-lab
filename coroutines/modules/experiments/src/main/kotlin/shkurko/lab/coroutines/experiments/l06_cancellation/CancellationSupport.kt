package shkurko.lab.coroutines.experiments.l06_cancellation

import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 6: подставки для опытов. Смотреть не обязательно.

/**
 * Пул из одного потока «single»: на нём видно, как две CPU-корутины делят поток через yield.
 * Один на всё приложение и не закрывается — поток-демон живёт, пока живёт процесс.
 */
val single = Executors.newSingleThreadExecutor { Thread(it, "single").apply { isDaemon = true } }
    .asCoroutineDispatcher()

/** Отменить [jobs] через [ms] — отдельной корутиной, чтобы отмена была видна на таймлайне. */
fun Tracer.cancelAfter(
    scope: CoroutineScope,
    ms: Long,
    vararg jobs: Job,
) = scope.launch(CoroutineName("canceller")) {
    watch()
    pause(ms)
    log("cancel()")
    jobs.forEach { it.cancel() }
}
