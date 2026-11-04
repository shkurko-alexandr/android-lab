package playground.l20

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/**
 * Урок 20 в консоли: ./gradlew :playground:run -Pmain=playground.l20.L20_TestingKt
 * runTest — в тестах (modules/experiments/src/test/.../l20_testing); здесь — для сравнения настоящее время.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun main(): Unit = runBlocking {
    section("Настоящее время: delay(1000) ждёт секунду")
    val start = System.currentTimeMillis()
    delay(1_000)
    log("прошло ${System.currentTimeMillis() - start} мс — в runTest было бы 0")

    section("Порядок launch в runBlocking — как StandardTestDispatcher")
    launch { log("в launch") }
    log("после launch")
}
