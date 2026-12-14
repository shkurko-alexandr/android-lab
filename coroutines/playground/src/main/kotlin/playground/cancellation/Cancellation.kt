package playground.cancellation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import playground.log
import playground.section

/** Тема cancellation в консоли: ./gradlew :playground:run -Pmain=playground.cancellation.CancellationKt */
fun main(): Unit = runBlocking {
    cpuLoop()
    swallowedCancel()
    cleanupInFinally()
    timeout()
}

/** Цикл на 500ms: без проверок дорабатывает до конца, с ensureActive останавливается сразу. */
private fun busy(ms: Long, check: () -> Unit = {}) {
    val end = System.currentTimeMillis() + ms
    while (System.currentTimeMillis() < end) check()
}

suspend fun cpuLoop() = coroutineScope {
    section("CPU-цикл и отмена")
    val deaf = launch(Dispatchers.Default) {
        busy(500)
        log("глухой цикл досчитал до конца")
    }
    delay(100)
    log("cancel глухого")
    deaf.cancelAndJoin()
    log("глухой завершился только сейчас")

    val polite = launch(Dispatchers.Default) {
        busy(500) { coroutineContext.ensureActive() }
        log("не выполнится")
    }
    delay(100)
    log("cancel вежливого")
    polite.cancelAndJoin()
    log("вежливый остановился сразу")
}

suspend fun swallowedCancel() = coroutineScope {
    section("runCatching глотает отмену")
    val job = launch {
        runCatching { delay(1000) }.onFailure { log("поймал ${it::class.simpleName}") }
        log("работаю дальше, isActive=$isActive")
    }
    delay(100)
    job.cancelAndJoin()
}

suspend fun cleanupInFinally() = coroutineScope {
    section("уборка в finally")
    val plain = launch {
        try {
            delay(1000)
        } finally {
            delay(100) // сразу бросит CancellationException
            log("plain: сохранено")
        }
    }
    val safe = launch {
        try {
            delay(1000)
        } finally {
            withContext(NonCancellable) {
                delay(100)
                log("safe: сохранено")
            }
        }
    }
    delay(100)
    plain.cancelAndJoin()
    safe.cancelAndJoin()
}

suspend fun timeout() {
    section("withTimeoutOrNull")
    val result = withTimeoutOrNull(300) {
        delay(1000)
        "данные"
    }
    log("результат: $result")
}
