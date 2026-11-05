package shkurko.lab.coroutines.experiments.l09_shared

import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 9: подставки для опытов. Смотреть не обязательно.

/**
 * Поток «counter» — единственный, где меняется счётчик в опыте «Один поток».
 * Один на всё приложение и не закрывается — поток-демон живёт, пока живёт процесс.
 */
val counterThread = Executors.newSingleThreadExecutor { Thread(it, "counter").apply { isDaemon = true } }
    .asCoroutineDispatcher()

/** Когда все закончат — итог в лог. */
fun Tracer.report(
    scope: CoroutineScope,
    jobs: List<Job>,
    value: () -> Int,
) = scope.launch {
    jobs.joinAll()
    logPlain("ожидали 40, получили ${value()}")
}

/** Писатель ленты на своём потоке: три поста по одному раз в 150 мс, пока читатель обходит ленту. */
fun Tracer.writer(
    scope: CoroutineScope,
    add: (String) -> Unit,
) = scope.launch(Dispatchers.Default + CoroutineName("writer")) {
    watch()
    repeat(3) { i ->
        pause(150)
        add("новый $i")
        log("добавил пост")
    }
}
