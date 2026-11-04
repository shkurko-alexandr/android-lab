package shkurko.lab.coroutines.experiments.l21_no_threads

import kotlinx.coroutines.async
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NoThreadsTest {

    @Test
    fun sequenceComputesOnlyWhatIsTaken() {
        val log = mutableListOf<String>()
        val taken = squares { log += it }.take(2).toList()

        assertEquals(listOf(1, 4), taken)
        assertEquals(listOf("считаю 1", "считаю 4"), log, "третье значение не считалось")
    }

    @Test
    fun plainRecursionOverflowsStackButDeepRecursiveFunctionDoesNot() {
        val tree = chain(100_000)
        var plain: Throwable? = null
        var deep = 0
        // поток с маленьким стеком — как у фонового потока на телефоне, результат не зависит от JVM
        val worker = Thread(null, {
            plain = runCatching { depth(tree) }.exceptionOrNull()
            deep = deepDepth(tree)
        }, "small-stack", 256 * 1024)
        worker.start()
        worker.join()

        assertTrue(plain is StackOverflowError, "обычная рекурсия: $plain")
        assertEquals(100_000, deep)
    }

    @Test
    fun dialogCodeWaitsForAnswerAndContinues() = runTest {
        val dialog = ConfirmDialog()
        assertFalse(dialog.reply(true), "никто не спрашивал")

        val answer = async { dialog.ask() }
        runCurrent()
        assertFalse(answer.isCompleted, "ждёт ответа")

        assertTrue(dialog.reply(true))
        assertTrue(answer.await())
    }

    @Test
    fun trafficLightGoesRedGreenYellowAndCycleTakesOneAndHalfSeconds() = runTest {
        val states = mutableListOf<String>()
        trafficLight(cycles = 2) { states += it }

        assertEquals(listOf("красный", "зелёный", "жёлтый", "красный", "зелёный", "жёлтый"), states)
        assertEquals(3_000, currentTime)
    }
}
