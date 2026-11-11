package shkurko.lab.coroutines.experiments.l06_cancellation

import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher

// Урок 6: подставки для опытов. Смотреть не обязательно.

/**
 * Пул из одного потока «single»: на нём видно, как две CPU-корутины делят поток через yield.
 * Один на всё приложение и не закрывается — поток-демон живёт, пока живёт процесс.
 */
val single = Executors.newSingleThreadExecutor { Thread(it, "single").apply { isDaemon = true } }
    .asCoroutineDispatcher()
