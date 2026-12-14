package playground.context

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import playground.log
import playground.section

/** Тема context в консоли: ./gradlew :playground:run -Pmain=playground.context.ContextKt */
fun main(): Unit = runBlocking {
    whatIsInside()
    plusAndKeys()
    inheritance()
}

/** Свой элемент контекста: класс + ключ в companion object. */
class TraceId(val id: String) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<TraceId>

    override fun toString() = "TraceId($id)"
}

suspend fun whatIsInside() {
    section("что внутри контекста")
    val context = currentCoroutineContext()
    context.fold(Unit) { _, element -> log("• ${element.key} → $element") }
}

fun plusAndKeys() {
    section("контекст как Map")
    val handler = CoroutineExceptionHandler { _, e -> println(e) }
    val context: CoroutineContext = Dispatchers.IO + CoroutineName("a") + handler + CoroutineName("b")

    log("context = $context")
    log("context[CoroutineName] = ${context[CoroutineName]}") // b — правый перезаписал левый
    // диспетчер; ключ CoroutineDispatcher устарел в 1.11
    log("context[ContinuationInterceptor] = ${context[ContinuationInterceptor]}")
    log("context[Job] = ${context[Job]}") // null — Job появится при запуске
    log("minusKey(CoroutineName) = ${context.minusKey(CoroutineName)}")
}

suspend fun inheritance() = coroutineScope {
    section("наследование")
    launch(CoroutineName("parent") + TraceId("t-1")) {
        val parentJob = currentCoroutineContext().job
        launch {
            val ctx = currentCoroutineContext()
            log("child: name=${ctx[CoroutineName]?.name}, traceId=${ctx[TraceId]}")
            log("child: мой Job — ребёнок родительского? ${ctx.job in parentJob.children.toList()}")
        }
        launch(CoroutineName("child-2") + Dispatchers.Default) {
            log("child-2: имя и диспетчер свои, traceId=${currentCoroutineContext()[TraceId]}")
        }
        withContext(CoroutineName("temp")) {
            log("withContext: name=${currentCoroutineContext()[CoroutineName]?.name}")
        }
        log("после withContext: name=${currentCoroutineContext()[CoroutineName]?.name}")
    }
}
