package playground.combining

import kotlin.system.measureTimeMillis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Тема combining в консоли: ./gradlew :playground:run -Pmain=playground.combining.CombiningKt */
@OptIn(ExperimentalCoroutinesApi::class)
fun main(): Unit = runBlocking {
    val ids = flowOf(1, 2, 3)

    section("flatMapConcat")
    timed { ids.flatMapConcat { details(it) }.collect { log(it) } }
    section("flatMapMerge")
    timed { ids.flatMapMerge { details(it) }.collect { log(it) } }
    section("flatMapLatest")
    val fastIds = flow {
        for (id in 1..3) {
            emit(id)
            delay(50)
        }
    }
    timed { fastIds.flatMapLatest { details(it) }.collect { log(it) } }

    section("combine и zip")
    val numbers = flow {
        for (i in 1..3) {
            delay(100)
            emit(i)
        }
    }
    val letters = flow {
        for (c in "ab") {
            delay(250)
            emit(c)
        }
    }
    combine(numbers, letters) { n, c -> "$n$c" }.collect { log("combine $it") }
    numbers.zip(letters) { n, c -> "$n$c" }.collect { log("zip $it") }
}

private fun details(id: Int): Flow<String> = flow {
    delay(100)
    emit("$id: имя")
    delay(100)
    emit("$id: заказы")
}

private suspend fun timed(block: suspend () -> Unit) {
    log("заняло ${measureTimeMillis { block() }} мс")
}
