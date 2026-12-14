package playground.channels

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.selects.select
import playground.log
import playground.section

/** Тема channels в консоли: ./gradlew :playground:run -Pmain=playground.channels.ChannelsKt */
fun main(): Unit = runBlocking {
    rendezvous()
    pipeline()
    selectFirst()
}

suspend fun rendezvous() = coroutineScope {
    section("канал без буфера: send ждёт получателя")
    val channel = Channel<Int>()
    launch {
        repeat(3) {
            log("send $it…")
            channel.send(it)
            log("…отдал $it")
        }
    }
    repeat(3) {
        delay(200)
        log("receive ${channel.receive()}")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
suspend fun pipeline() = coroutineScope {
    section("конвейер numbers → squares")
    val numbers = produce { for (i in 1..4) send(i) }
    val squares = produce { for (x in numbers) send(x * x) }
    for (y in squares) log("получил $y")
}

@OptIn(ExperimentalCoroutinesApi::class)
suspend fun selectFirst() = coroutineScope {
    section("select: кто первый")
    val fast = produce {
        repeat(3) {
            delay(100)
            send("fast $it")
        }
    }
    val slow = produce {
        repeat(2) {
            delay(250)
            send("slow $it")
        }
    }
    repeat(4) {
        val got = select {
            fast.onReceive { it }
            slow.onReceive { it }
        }
        log(got)
    }
    // недочитанные источники ждут в send — отменяем, иначе coroutineScope не закончится
    fast.cancel()
    slow.cancel()
}
