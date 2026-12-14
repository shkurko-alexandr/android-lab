package playground.coldflow

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Тема coldflow в консоли: ./gradlew :playground:run -Pmain=playground.coldflow.ColdFlowKt */
fun main(): Unit = runBlocking {
    val numbers = flow {
        log("блок flow запущен")
        for (i in 1..3) {
            delay(100)
            log("emit $i")
            emit(i)
        }
    }

    section("холодный: flow создан, но тихо")
    delay(200)

    section("collect запускает блок; второй collect — заново")
    numbers.collect { log("получил $it") }
    numbers.collect { log("ещё раз $it") }

    section("операторы пропускают значения по одному")
    numbers.map { it * 10 }.filter { it != 20 }.collect { log("collect $it") }

    section("first() останавливает источник")
    log("first = ${numbers.first()}")

    section("flowOn: источник на IO, коллектор на main")
    numbers.flowOn(Dispatchers.IO).collect { log("получил $it") }
}
