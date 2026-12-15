package shkurko.lab.coroutines.experiments.testutil

import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.Runnable

/**
 * Главный поток опыта в JVM — как main на телефоне: одна очередь, поток зовётся «main». [immediate] не встаёт
 * в очередь, если код уже на main, — как `Dispatchers.Main.immediate`.
 */
class MainThread : MainCoroutineDispatcher(), AutoCloseable {
    private val queue = Executors.newSingleThreadScheduledExecutor { Thread(it, NAME).apply { isDaemon = true } }

    override val immediate: MainCoroutineDispatcher = object : MainCoroutineDispatcher() {
        override val immediate: MainCoroutineDispatcher get() = this

        // любой поток «main»: у каждого опыта свой, а Dispatchers.Main — общий
        override fun isDispatchNeeded(context: CoroutineContext) = Thread.currentThread().name != NAME

        override fun dispatch(context: CoroutineContext, block: Runnable) = this@MainThread.dispatch(context, block)
    }

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        try {
            queue.execute(block)
        } catch (_: RejectedExecutionException) {
            // прогон закончен, поток закрыт: корутину, проснувшуюся после него, продолжать некому
        }
    }

    /** Нажатие кнопки через [delayMs] — в ту же очередь, как касание экрана. */
    fun post(delayMs: Long, block: () -> Unit) {
        queue.schedule(block, delayMs, TimeUnit.MILLISECONDS)
    }

    override fun close() {
        queue.shutdownNow()
    }

    private companion object {
        const val NAME = "main"
    }
}
