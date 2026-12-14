package playground.lifecycle

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import playground.log
import playground.section

/** Тема lifecycle в консоли: ./gradlew :playground:run -Pmain=playground.lifecycle.LifecycleKt */
fun main(): Unit = runBlocking {
    section("StateFlow: новый экран снова получает Snackbar")
    val snackbar = MutableStateFlow("ошибка загрузки")
    log("экран 1: ${snackbar.first()}")
    log("экран 2 после поворота: ${snackbar.first()}")

    section("Channel: событие — один раз")
    val events = Channel<String>(Channel.BUFFERED)
    events.send("ошибка загрузки")
    log("экран 1: ${events.receiveAsFlow().first()}")
    log("экран 2 после поворота: ${withTimeoutOrNull(300) { events.receiveAsFlow().first() } ?: "ничего"}")

    section("WhileSubscribed(5000): поворот не перезапускает источник")
    var starts = 0
    val source = flow {
        starts++
        while (true) {
            delay(200)
            emit(starts)
        }
    }
    val state = source.stateIn(this, SharingStarted.WhileSubscribed(5000), 0)
    val screen1 = launch { state.collect {} }
    delay(500)
    screen1.cancel()
    delay(100)
    val screen2 = launch { state.collect {} }
    delay(500)
    log("источник запускался $starts раз")
    screen2.cancel()
    coroutineContext[kotlinx.coroutines.Job]?.children?.forEach { it.cancel() }
}
