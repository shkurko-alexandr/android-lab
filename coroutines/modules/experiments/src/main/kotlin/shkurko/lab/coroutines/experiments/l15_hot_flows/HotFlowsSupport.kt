package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 15: подставки для опытов. Смотреть не обязательно.

/** Отписать [jobs] через [ms]: горячий collect сам не кончается. */
fun Tracer.cancelAfter(
    scope: CoroutineScope,
    ms: Long,
    vararg jobs: Job,
) = scope.launch {
    pause(ms)
    logPlain("отписываем")
    jobs.forEach { it.cancel() }
}

/** 4 корутины «C1…C4» на Default, каждая 10 раз ставит лайк. */
fun Tracer.likers(
    scope: CoroutineScope,
    like: () -> Unit,
): List<Job> = List(4) { i ->
    scope.launch(Dispatchers.Default + CoroutineName("C${i + 1}")) {
        watch()
        repeat(10) { like() }
    }
}

/** Когда все закончат — итог в лог. */
fun Tracer.report(
    scope: CoroutineScope,
    jobs: List<Job>,
    value: () -> Int,
) = scope.launch {
    jobs.joinAll()
    logPlain("ожидали 40, получили ${value()}")
}
