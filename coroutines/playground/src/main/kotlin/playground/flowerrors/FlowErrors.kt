package playground.flowerrors

import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Тема flowerrors в консоли: ./gradlew :playground:run -Pmain=playground.flowerrors.FlowErrorsKt */
fun main(): Unit = runBlocking {
    val broken = flow {
        emit(1)
        throw IOException("сеть")
    }

    section("catch ниже источника")
    broken.catch { emit(-1) }.collect { log("получил $it") }

    section("catch выше коллектора — не ловит")
    runCatching {
        flow { emit(1) }.catch { log("не напечатается") }.collect { throw IOException("в коллекторе") }
    }.onFailure { log("упало: ${it.message}") }

    section("onCompletion")
    flow { emit(1) }.onCompletion { log("конец, причина: $it") }.collect { }
    broken.onCompletion { log("конец, причина: $it") }.catch { }.collect { }

    section("retryWhen с паузой")
    var attempt = 0
    flow {
        attempt++
        log("запрос $attempt")
        if (attempt < 3) throw IOException("503")
        emit("данные")
    }
        .retryWhen { cause, n ->
            val retry = cause is IOException && n < 3
            if (retry) delay(100 * (n + 1))
            retry
        }
        .collect { log(it) }
}
