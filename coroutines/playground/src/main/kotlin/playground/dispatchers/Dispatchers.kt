package playground.dispatchers

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import playground.log
import playground.section

/** Тема dispatchers в консоли: ./gradlew :playground:run -Pmain=playground.dispatchers.DispatchersKt */
fun main(): Unit = runBlocking {
    countThreads()
    unconfined()
    customDispatcher()
}

/** Сколько разных потоков реально использовалось для 100 блокирующих задач. */
private suspend fun threadsUsed(dispatcher: kotlinx.coroutines.CoroutineDispatcher): Int {
    val threads = ConcurrentHashMap.newKeySet<String>()
    coroutineScope {
        repeat(100) {
            launch(dispatcher) {
                threads += Thread.currentThread().name.substringBefore(" @")
                Thread.sleep(50)
            }
        }
    }
    return threads.size
}

suspend fun countThreads() {
    section("сколько потоков у диспетчеров")
    log("ядер: ${Runtime.getRuntime().availableProcessors()}")
    log("Default: ${threadsUsed(Dispatchers.Default)} потоков")
    log("IO: ${threadsUsed(Dispatchers.IO)} потоков (лимит по умолчанию 64)")
    log("IO.limitedParallelism(3): ${threadsUsed(Dispatchers.IO.limitedParallelism(3))} потока")
}

suspend fun unconfined() = coroutineScope {
    section("Unconfined")
    launch(Dispatchers.Unconfined) {
        log("старт — на потоке вызывающего")
        delay(100)
        log("после delay — на потоке, который разбудил (DefaultExecutor)")
    }
}

/**
 * Свой диспетчер из Executor. Нужен редко: например, для библиотеки, которая требует
 * работы строго в одном потоке. ВАЖНО: такой диспетчер нужно закрыть (close), иначе потоки
 * не дадут программе завершиться.
 */
suspend fun customDispatcher() {
    section("свой диспетчер")
    Executors.newSingleThreadExecutor { r -> Thread(r, "my-single-thread") }
        .asCoroutineDispatcher()
        .use { single ->
            withContext(single) { log("я на своём потоке") }
        }
}
