package playground.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/**
 * Тема testing в консоли: ./gradlew :playground:run -Pmain=playground.testing.TestingKt
 * runTest — в тестах (modules/experiments/src/test/.../testing); здесь — для сравнения настоящее время.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun main(): Unit = runBlocking {
    section("Настоящее время: delay(1000) ждёт секунду")
    val start = System.currentTimeMillis()
    delay(1_000)
    log("прошло ${System.currentTimeMillis() - start}ms — в runTest было бы 0")

    section("Порядок launch в runBlocking — как StandardTestDispatcher")
    launch { log("в launch") }
    log("после launch")
}
