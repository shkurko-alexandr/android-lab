package shkurko.lab.coroutines.experiments.l20_testing

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 20: подставки для опытов. Смотреть не обязательно.

/** Запустить [block] в [scope] с [context] и записать в лог, сколько он шёл на самом деле. */
fun Tracer.timed(
    scope: CoroutineScope,
    context: CoroutineContext,
    block: () -> Unit,
) = scope.launch(context) {
    val start = System.currentTimeMillis()
    block()
    logPlain("на самом деле: ${System.currentTimeMillis() - start} мс")
}
