package playground.bridges

import kotlin.concurrent.thread
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Тема bridges в консоли: ./gradlew :playground:run -Pmain=playground.bridges.BridgesKt */
fun main(): Unit = runBlocking {
    section("callbackFlow: слушатель из чужого потока")
    val ticks = callbackFlow {
        log("register")
        val worker = thread(name = "sensor") {
            try {
                var i = 0
                while (true) {
                    Thread.sleep(100)
                    trySend(++i)
                }
            } catch (_: InterruptedException) {
            }
        }
        awaitClose {
            log("unregister")
            worker.interrupt()
        }
    }
    ticks.take(3).collect { log("получил $it") }

    section("channelFlow: две корутины в один поток")
    channelFlow {
        launch {
            delay(100)
            send("кэш")
        }
        launch {
            delay(300)
            send("сеть")
        }
    }.collect { log("показываю $it") }
}
