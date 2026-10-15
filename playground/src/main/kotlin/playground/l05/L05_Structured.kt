package playground.l05

import playground.log
import playground.section

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException

/** Урок 5 в консоли: ./gradlew :playground:run -Pmain=playground.l05.L05_StructuredKt */
fun main(): Unit = runBlocking {
    printTree()
    cancellationGoesDown()
    errorGoesUp()
}

/** Рекурсивно печатаем дерево Job'ов. В debug-режиме toString() показывает имя и состояние. */
private fun Job.dump(indent: String = "") {
    println("$indent$this")
    children.forEach { it.dump("$indent   ") }
}

suspend fun printTree() = coroutineScope {
    section("дерево корутин")
    val root = launch(CoroutineName("root")) {
        launch(CoroutineName("a")) {
            launch(CoroutineName("a1")) { delay(100) }
            launch(CoroutineName("a2")) { delay(100) }
        }
        launch(CoroutineName("b")) { delay(100) }
    }
    delay(10)
    root.dump()
}

suspend fun cancellationGoesDown() = coroutineScope {
    section("отмена идёт вниз")
    val parent = launch(CoroutineName("parent")) {
        repeat(3) { i ->
            launch(CoroutineName("child-$i")) {
                try {
                    delay(10_000)
                } finally {
                    log("меня отменили")
                }
            }
        }
    }
    delay(100)
    parent.cancel()
    parent.join()
    log("parent: isCancelled=${parent.isCancelled}")
}

suspend fun errorGoesUp() {
    section("ошибка идёт вверх")
    try {
        coroutineScope {
            launch(CoroutineName("slow")) {
                try {
                    delay(10_000)
                } finally {
                    log("меня отменили из-за ошибки брата")
                }
            }
            launch(CoroutineName("failing")) {
                delay(100)
                log("бросаю IOException")
                throw IOException("сеть упала")
            }
        }
    } catch (e: IOException) {
        log("coroutineScope перебросил: $e")
    }
}
