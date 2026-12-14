package playground.work

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Тема work в консоли: ./gradlew :playground:run -Pmain=playground.work.WorkKt */
fun main(): Unit = runBlocking {
    // Логика воркера — обычная suspend-функция: её можно запускать и тестировать без WorkManager
    suspend fun upload(progress: (Int) -> Unit) {
        repeat(5) {
            delay(300)
            progress((it + 1) * 20)
        }
    }

    section("Выгрузка с прогрессом")
    upload { log("прогресс $it %") }

    section("Отмена: прогресс останавливается")
    val work = launch { upload { log("прогресс $it %") } }
    delay(700)
    log("cancel()")
    work.cancel()
    work.join()
    log("работа отменена")
}
