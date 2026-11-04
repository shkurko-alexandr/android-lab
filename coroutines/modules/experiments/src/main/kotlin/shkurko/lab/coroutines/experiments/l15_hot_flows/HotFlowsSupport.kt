package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
