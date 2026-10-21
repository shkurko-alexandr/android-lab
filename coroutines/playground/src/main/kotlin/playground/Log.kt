package playground

private val startedAt = System.currentTimeMillis()

/**
 * Печать с временем от старта и именем потока.
 * Благодаря -Dkotlinx.coroutines.debug (см. build.gradle.kts) имя потока содержит имя корутины:
 * "main @worker#2" = поток main, корутина «worker» с id 2.
 */
fun log(message: Any?) {
    val time = System.currentTimeMillis() - startedAt
    println("%5d [%s] %s".format(time, Thread.currentThread().name, message))
}

fun section(title: String) {
    println()
    println("══════ $title ══════")
}
