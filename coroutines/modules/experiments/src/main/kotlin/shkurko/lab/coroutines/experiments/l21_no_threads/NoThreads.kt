package shkurko.lab.coroutines.experiments.l21_no_threads

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay

// Урок 21: что изучаем. Эту логику проверяют тесты (src/test/.../l21_no_threads), опыты экрана — в NoThreadsExperiments.kt.

/**
 * Ленивая последовательность: блок идёт, только когда берут следующее значение, и встаёт на yield — та же
 * приостановка, что у корутин, но без потоков и диспетчеров. [log] показывает порядок «считаю → взял».
 */
fun squares(
    log: (String) -> Unit,
): Sequence<Int> =
    sequence {
        var i = 1
        while (true) {
            log("считаю ${i * i}")
            yield(i * i)
            i++
        }
    }

/** Узел цепочки: дерево-«палка», глубина — длина цепочки. */
class Node(val next: Node?)

/** Цепочка из [size] узлов. */
fun chain(size: Int): Node? =
    (1..size).fold(null as Node?) { next, _ ->
        Node(next)
    }

/** Плохо: каждый уровень — кадр стека потока; на глубине в десятки тысяч — StackOverflowError. */
fun depth(node: Node?): Int =
    if (node == null) {
        0
    } else {
        depth(node.next) + 1
    }

/** Хорошо: та же рекурсия, но продолжения лежат в куче, а не на стеке — глубину ограничивает только память. */
val deepDepth =
    DeepRecursiveFunction<Node?, Int> { node ->
        if (node == null) {
            0
        } else {
            callRecursive(node.next) + 1
        }
    }

/** Диалог как suspend-функция: код ждёт ответа пользователя, как обычного возврата, без колбэков. */
class ConfirmDialog {
    private var answer:
        CompletableDeferred<Boolean>? = null

    suspend fun ask(): Boolean =
        CompletableDeferred<Boolean>()
            .also { answer = it }
            .await()

    /** @return false, если никто не спрашивал */
    fun reply(yes: Boolean): Boolean =
        answer?.complete(yes) ?: false
}

/** Светофор — конечный автомат: состояние — просто строка кода, переходы — порядок строк. */
suspend fun trafficLight(cycles: Int, show: (String) -> Unit) {
    repeat(cycles) {
        show("красный")
        delay(600)
        show("зелёный")
        delay(600)
        show("жёлтый")
        delay(300)
    }
}
