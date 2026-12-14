package playground.builders

import kotlin.system.measureTimeMillis
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import playground.log
import playground.section

/** Тема builders в консоли: ./gradlew :playground:run -Pmain=playground.builders.BuildersKt */
fun main(): Unit = runBlocking {
    launchAndJoin()
    sequentialVsParallel()
    startModes()
    withContextReturnsValue()
}

private suspend fun loadUser(): String {
    delay(1000)
    return "Алиса"
}

private suspend fun loadOrders(): List<String> {
    delay(1000)
    return listOf("#101", "#102")
}

suspend fun launchAndJoin() = coroutineScope {
    section("launch возвращает Job")
    val job = launch(CoroutineName("worker")) {
        log("работаю")
        delay(500)
        log("закончил")
    }
    log("launch вернулся сразу: $job")
    job.join()
    log("после join: $job")
}

suspend fun sequentialVsParallel() = coroutineScope {
    section("последовательно vs параллельно")
    val sequential = measureTimeMillis {
        val user = loadUser()
        val orders = loadOrders()
        log("$user, $orders")
    }
    log("последовательно: ${sequential}ms")

    val parallel = measureTimeMillis {
        val user = async { loadUser() }
        val orders = async { loadOrders() }
        log("${user.await()}, ${orders.await()}")
    }
    log("параллельно (async): ${parallel}ms")

    // Список задач → awaitAll
    val many = measureTimeMillis {
        val results = (1..5).map { id ->
            async {
                delay(1000)
                "item-$id"
            }
        }.awaitAll()
        log("awaitAll: $results")
    }
    log("5 задач через awaitAll: ${many}ms")
}

/**
 * Режимы CoroutineStart. runBlocking — однопоточный, поэтому порядок строк детерминирован.
 *  DEFAULT      — корутина ставится в очередь диспетчера;
 *  LAZY         — не стартует, пока не вызовут start/join/await;
 *  UNDISPATCHED — выполняется сразу в текущем потоке до первой приостановки;
 *  ATOMIC       — как DEFAULT, но не может быть отменена ДО старта (редко нужен).
 */
suspend fun startModes() = coroutineScope {
    section("CoroutineStart")
    launch { log("DEFAULT: я выполнилась, когда до меня дошла очередь") }
    launch(start = CoroutineStart.UNDISPATCHED) { log("UNDISPATCHED: я выполнилась сразу") }
    val lazy = launch(start = CoroutineStart.LAZY) { log("LAZY: меня запустили явно") }
    log("код после трёх launch")
    delay(100)
    log("запускаю LAZY")
    lazy.start()
}

suspend fun withContextReturnsValue() {
    section("withContext")
    log("до")
    val result = withContext(Dispatchers.Default) {
        log("считаю на фоне")
        (1..1_000_000L).sum()
    }
    log("после, результат = $result")
}
