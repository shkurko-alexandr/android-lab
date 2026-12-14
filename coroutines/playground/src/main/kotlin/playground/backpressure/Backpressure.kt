package playground.backpressure

import kotlin.system.measureTimeMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Тема backpressure в консоли: ./gradlew :playground:run -Pmain=playground.backpressure.BackpressureKt */
fun main(): Unit = runBlocking {
    val fast = flow {
        for (i in 1..5) {
            delay(100)
            emit(i)
        }
    }

    strategy("без буфера", fast) { it.collect { slow(it) } }
    strategy("buffer", fast) { it.buffer().collect { slow(it) } }
    strategy("conflate", fast) { it.conflate().collect { slow(it) } }
    strategy("collectLatest", fast) { it.collectLatest { slow(it) } }
}

private suspend fun slow(value: Int) {
    delay(300)
    log("показал $value")
}

private suspend fun strategy(name: String, source: Flow<Int>, collect: suspend (Flow<Int>) -> Unit) {
    section(name)
    val took = measureTimeMillis { collect(source) }
    log("заняло ${took}ms")
}
