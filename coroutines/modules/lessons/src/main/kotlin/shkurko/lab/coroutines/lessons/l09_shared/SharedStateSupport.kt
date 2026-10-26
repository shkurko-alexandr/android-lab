package shkurko.lab.coroutines.lessons.l09_shared

import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher

// Урок 9: подставки для опытов. Смотреть не обязательно.

/**
 * Поток «counter» — единственный, где меняется счётчик в опыте «Один поток».
 * Один на всё приложение и не закрывается — поток-демон живёт, пока живёт процесс.
 */
val counterThread = Executors.newSingleThreadExecutor { Thread(it, "counter").apply { isDaemon = true } }
    .asCoroutineDispatcher()
