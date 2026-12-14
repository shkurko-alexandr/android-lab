package playground.suspension

import kotlin.coroutines.Continuation
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.intrinsics.startCoroutineUninterceptedOrReturn
import kotlin.coroutines.intrinsics.suspendCoroutineUninterceptedOrReturn
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.startCoroutine
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import playground.log
import playground.section

/**
 * Тема suspension в консоли. Запуск: зелёная стрелка у main() или
 *   ./gradlew :playground:run -Pmain=playground.suspension.ContinuationKt
 */
fun main() {
    suspendVsBlock()
    stateMachineByHand()
    lowLevelStart()
    coroutinesAreCheap()
}

// -------------------------------------------------------------------------------------------------
// 1. Приостановка vs блокировка на ОДНОМ потоке
// -------------------------------------------------------------------------------------------------

fun suspendVsBlock() = runBlocking {
    // runBlocking — однопоточный «event loop» на текущем потоке
    section("1. delay vs Thread.sleep на одном потоке")

    val withDelay = measureTimeMillis {
        coroutineScope { repeat(3) { launch { delay(1000) } } }
    }
    log("3 × delay(1000)        → ${withDelay}ms (поток свободен, пока корутины спят)")

    val withSleep = measureTimeMillis {
        coroutineScope { repeat(3) { launch { Thread.sleep(1000) } } }
    }
    log("3 × Thread.sleep(1000) → ${withSleep}ms (поток занят, корутины по очереди)")
}

// -------------------------------------------------------------------------------------------------
// 2. Что делает компилятор с suspend-функцией (CPS + машина состояний)
// -------------------------------------------------------------------------------------------------

suspend fun fetchA(): Int {
    delay(300)
    return 1
}

suspend fun fetchB(a: Int): Int {
    delay(300)
    return a + 10
}

/** Так мы пишем. */
suspend fun sumAB(): Int {
    val a = fetchA() // точка приостановки №1
    val b = fetchB(a) // точка приостановки №2
    return a + b
}

/**
 * Примерно это генерирует компилятор для sumAB() (упрощённо, только для понимания!).
 *
 * 1. Функция получает скрытый параметр — Continuation вызывающего (completion).  ← CPS
 * 2. Тело режется на куски по точкам приостановки, номер куска хранится в label.  ← state machine
 * 3. Локальные переменные, нужные после приостановки (a), становятся полями.
 * 4. Если вызванная функция вернула COROUTINE_SUSPENDED — мы тоже возвращаем его и «отдаём» поток.
 *    Когда она закончит, она вызовет this.resumeWith(результат) — и мы продолжим с нужного label.
 */
class SumABStateMachine(private val completion: Continuation<Int>) : Continuation<Any?> {
    override val context: CoroutineContext get() = completion.context

    private var label = 0
    private var a = 0

    /** Сюда нас «будят», когда fetchA/fetchB закончили. */
    override fun resumeWith(result: Result<Any?>) {
        val outcome = try {
            run(result.getOrThrow())
        } catch (e: Throwable) {
            completion.resumeWithException(e)
            return
        }
        if (outcome !== COROUTINE_SUSPENDED) completion.resume(outcome as Int)
    }

    fun run(input: Any?): Any? {
        var value = input
        while (true) {
            when (label) {
                0 -> {
                    log("  [label=0] вызываю fetchA()")
                    label = 1
                    value = ::fetchA.startCoroutineUninterceptedOrReturn(this)
                    if (value === COROUTINE_SUSPENDED) {
                        log("  [label=0] fetchA приостановилась → возвращаю COROUTINE_SUSPENDED, поток свободен")
                        return COROUTINE_SUSPENDED
                    }
                }

                1 -> {
                    a = value as Int
                    log("  [label=1] разбудили с a=$a, вызываю fetchB(a)")
                    label = 2
                    value = (suspend { fetchB(a) }).startCoroutineUninterceptedOrReturn(this)
                    if (value === COROUTINE_SUSPENDED) return COROUTINE_SUSPENDED
                }

                2 -> {
                    val b = value as Int
                    log("  [label=2] разбудили с b=$b, возвращаю a + b")
                    return a + b
                }

                else -> error("невозможный label")
            }
        }
    }
}

/** Мост: вызвать «ручную» машину состояний из обычного suspend-кода. */
suspend fun sumABByHand(): Int = suspendCoroutineUninterceptedOrReturn { continuation ->
    SumABStateMachine(continuation).run(null)
}

fun stateMachineByHand() = runBlocking {
    section("2. Машина состояний руками")
    log("sumAB() как пишем мы:           ${sumAB()}")
    log("sumABByHand() как делает компилятор:")
    log("результат: ${sumABByHand()}")
}

// -------------------------------------------------------------------------------------------------
// 3. Корутина без kotlinx.coroutines: только stdlib
// -------------------------------------------------------------------------------------------------

/**
 * Корутины встроены в язык (kotlin.coroutines), а kotlinx.coroutines — это библиотека поверх:
 * launch, async, Dispatchers, Job, Flow…
 * Здесь запускаем suspend-лямбду «голыми руками»: completion — это Continuation, которая получит результат.
 */
fun lowLevelStart() {
    section("3. startCoroutine из stdlib")
    val block: suspend () -> String = {
        log("  внутри suspend-лямбды")
        "результат"
    }
    block.startCoroutine(
        Continuation(EmptyCoroutineContext) { result ->
            log("  completion получил: $result")
        },
    )
}

// -------------------------------------------------------------------------------------------------
// 4. Корутины дешёвые
// -------------------------------------------------------------------------------------------------

fun coroutinesAreCheap() = runBlocking {
    section("4. 100 000 корутин")
    val time = measureTimeMillis {
        coroutineScope { repeat(100_000) { launch { delay(1000) } } }
    }
    log("100 000 корутин с delay(1000) на одном потоке → ${time}ms")
    log("(100 000 потоков с Thread.sleep скорее всего уронили бы JVM: OutOfMemoryError)")
}
