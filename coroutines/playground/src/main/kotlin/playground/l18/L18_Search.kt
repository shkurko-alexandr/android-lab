package playground.l18

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Урок 18 в консоли: ./gradlew :playground:run -Pmain=playground.l18.L18_SearchKt */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
fun main(): Unit = runBlocking {
    val typing = flow {
        for (i in 1.."поток".length) {
            delay(100)
            emit("поток".take(i))
        }
    }

    section("Без debounce: запрос на каждую букву")
    typing.flatMapLatest { q ->
        flow {
            log("запрос «$q»")
            delay(300)
            emit("найдено по «$q»")
        }
    }.collect { log(it) }

    section("debounce + filter + distinct: один запрос")
    typing.debounce(300).filter { it.length >= 2 }.distinctUntilChanged().flatMapLatest { q ->
        flow {
            log("запрос «$q»")
            delay(300)
            emit("найдено по «$q»")
        }
    }.collect { log(it) }
}
