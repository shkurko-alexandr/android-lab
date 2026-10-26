package playground.l08

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import playground.log
import playground.section

/** Урок 8 в консоли: ./gradlew :playground:run -Pmain=playground.l08.L08_ParallelKt */
fun main(): Unit = runBlocking {
    fanOut()
    limited()
    firstAnswer()
}

private suspend fun download(n: Int): String {
    log("качаю $n")
    delay(300)
    return "f$n"
}

suspend fun fanOut() = coroutineScope {
    section("fan-out / fan-in")
    val files = (1..5).map { async { download(it) } }.awaitAll()
    log("всё за ~300 мс: $files")
}

suspend fun limited() = coroutineScope {
    section("не больше 2 одновременно")
    val permits = Semaphore(2)
    (1..5).map { async { permits.withPermit { download(it) } } }.awaitAll()
    log("пары по 300 мс — ~900 мс")
}

suspend fun firstAnswer() = coroutineScope {
    section("первый ответ")
    val mirrors = listOf(500L, 200L, 400L).mapIndexed { i, ms ->
        async {
            delay(ms)
            "зеркало $i"
        }
    }
    val winner = select { mirrors.forEach { d -> d.onAwait { it } } }
    mirrors.forEach { it.cancel() }
    log("быстрее всех: $winner")
}
