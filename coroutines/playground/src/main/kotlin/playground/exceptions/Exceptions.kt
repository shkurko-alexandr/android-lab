package playground.exceptions

import java.io.IOException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.supervisorScope
import playground.log
import playground.section

/** Тема exceptions в консоли: ./gradlew :playground:run -Pmain=playground.exceptions.ExceptionsKt */
fun main(): Unit = runBlocking {
    tryAroundLaunch()
    rootAsync()
    supervisor()
    handlerOnChild()
}

private val handler = CoroutineExceptionHandler { context, e ->
    log("handler в \"${context[CoroutineName]?.name}\": ${e.message}")
}

/** Свой scope с SupervisorJob и обработчиком — как у экрана опытов. */
private fun newScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default + handler)

suspend fun tryAroundLaunch() {
    section("try вокруг launch")
    val scope = newScope()
    try {
        scope.launch(CoroutineName("load")) { throw IOException("сеть упала") }
    } catch (e: IOException) {
        log("поймали — не напечатается")
    }
    delay(100)
}

suspend fun rootAsync() {
    section("корневой async хранит ошибку до await")
    val user = newScope().async(CoroutineName("user")) { throw IOException("сеть упала") }
    delay(100)
    log("прошло 100ms, обработчик молчит")
    try {
        user.await()
    } catch (e: IOException) {
        log("await бросил: ${e.message}")
    }
}

suspend fun supervisor() = supervisorScope {
    section("supervisorScope")
    launch(handler + CoroutineName("A")) { throw IOException("A упал") }
    launch(CoroutineName("B")) {
        delay(100)
        log("B жив")
    }
}

suspend fun handlerOnChild() {
    section("handler у дочерней корутины")
    val scope = newScope()
    val child = CoroutineExceptionHandler { _, _ -> log("не напечатается") }
    scope.launch(CoroutineName("parent")) {
        launch(child + CoroutineName("child")) { throw IOException("упал ребёнок") }
    }.join()
}
