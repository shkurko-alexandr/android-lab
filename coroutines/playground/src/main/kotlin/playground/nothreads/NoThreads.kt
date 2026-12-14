package playground.nothreads

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/** Тема nothreads в консоли: ./gradlew :playground:run -Pmain=playground.nothreads.NoThreadsKt */
fun main(): Unit = runBlocking {
    section("sequence: блок встаёт на yield")
    val numbers = sequence {
        for (i in 1..5) {
            log("считаю $i")
            yield(i)
        }
    }
    numbers.take(2).forEach { log("взял $it") }

    section("iterator: генератор вручную")
    val letters = iterator {
        yield("a")
        yield("b")
    }
    while (letters.hasNext()) log("next = ${letters.next()}")

    section("DeepRecursiveFunction: глубина 100 000 без StackOverflowError")
    val countdown = DeepRecursiveFunction<Int, Int> { if (it == 0) 0 else callRecursive(it - 1) + 1 }
    log("глубина: ${countdown(100_000)}")

    section("Диалог как suspend")
    val answer = CompletableDeferred<Boolean>()
    launch {
        log("спрашиваю…")
        log(if (answer.await()) "удаляю" else "отмена")
    }
    delay(300)
    log("пользователь нажал «Да»")
    answer.complete(true)
}
