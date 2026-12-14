package playground.hotflows

import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Тема hotflows в консоли: ./gradlew :playground:run -Pmain=playground.hotflows.HotFlowsKt */
fun main(): Unit = runBlocking {
    section("StateFlow: повторы и промежуточные пропадают")
    val state = MutableStateFlow(0)
    val screen = launch { state.collect { log("экран: $it") } }
    delay(50)
    for (v in listOf(1, 1, 2)) {
        state.value = v
        delay(50)
    }
    state.value = 3
    state.value = 4 // без паузы: экран увидит только 4
    delay(50)
    screen.cancel()

    section("SharedFlow(replay = 1): поздний подписчик получит только последнее")
    val events = MutableSharedFlow<String>(replay = 1)
    events.emit("первое")
    events.emit("второе")
    val late = launch { events.collect { log("поздний получил: $it") } }
    delay(50)
    late.cancel()

    section("shareIn: один источник на двух подписчиков")
    val sensor = flow {
        log("датчик запущен")
        var i = 0
        while (true) {
            delay(100)
            emit(++i)
        }
    }.shareIn(this, SharingStarted.WhileSubscribed())
    val a = launch { sensor.collect { log("A: $it") } }
    val b = launch { sensor.collect { log("B: $it") } }
    delay(350)
    a.cancel()
    b.cancel()
    // корутина shareIn живёт в этом scope и ждёт новых подписчиков — без отмены runBlocking не закончится
    coroutineContext.cancelChildren()
}
