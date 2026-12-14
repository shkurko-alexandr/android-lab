package playground.shared

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import playground.log
import playground.section

/** Тема shared в консоли: ./gradlew :playground:run -Pmain=playground.shared.SharedKt */
fun main(): Unit = runBlocking {
    section("гонка и три починки: 4 корутины × 10 000 увеличений")
    var plain = 0
    count { plain++ }
    log("без защиты: $plain из 40000")

    val mutex = Mutex()
    var guarded = 0
    count { mutex.withLock { guarded++ } }
    log("Mutex: $guarded")

    val atomic = AtomicInteger()
    count { atomic.incrementAndGet() }
    log("atomic: ${atomic.get()}")

    val single = Dispatchers.Default.limitedParallelism(1)
    var confined = 0
    count { withContext(single) { confined++ } }
    log("один поток: $confined")
}

/** 4 корутины на Default, каждая 10 000 раз делает [increment]. */
private suspend fun count(increment: suspend () -> Unit) = coroutineScope {
    repeat(4) { launch(Dispatchers.Default) { repeat(10_000) { increment() } } }
}
