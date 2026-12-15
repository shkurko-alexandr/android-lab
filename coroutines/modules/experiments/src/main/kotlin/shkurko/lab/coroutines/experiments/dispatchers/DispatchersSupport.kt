package shkurko.lab.coroutines.experiments.dispatchers

import shkurko.lab.coroutines.core.engine.trace.Tracer

// Подставки для опытов (фейковые API). Смотреть не обязательно.

/** Фильтр размытия из сквозного примера: [ms] миллисекунд вычислений, поток занят. */
suspend fun Tracer.blur(ms: Long): Unit = cpuWork(ms)
