package shkurko.lab.coroutines.experiments.l17_lifecycle

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LifecycleTest {

    @Test
    fun pulseGivesMeasureNumberOncePerSecond() = runTest {
        assertEquals(listOf(1, 2, 3), pulse().take(3).toList())
        assertEquals(3_000, testScheduler.currentTime)
    }

    @Test
    fun channelEventGoesToOneScreenOnlyButStateFlowRepeatsToNewScreen() = runTest {
        val events = Events()
        events.send("ошибка")
        assertEquals("ошибка", events.flow.first(), "первый экран показал")
        assertNull(withTimeoutOrNull(1000) { events.flow.first() }, "новый экран после поворота — ничего")

        val state = MutableStateFlow("ошибка")
        assertEquals("ошибка", state.first())
        assertEquals("ошибка", state.first(), "StateFlow отдаёт последнее значение и новому экрану — Snackbar дважды")
    }

    @Test
    fun whileSubscribedWithTimeoutKeepsSourceAcrossQuickResubscribe() = runTest {
        fun starts(stopTimeout: Long): Int {
            var started = 0
            val source = flow {
                started++
                while (true) {
                    delay(500)
                    emit(started)
                }
            }
            val state = source.stateIn(backgroundScope, SharingStarted.WhileSubscribed(stopTimeout), 0)
            // экран собирает, поворот (100ms без подписчиков), новый экран собирает
            val first = backgroundScope.launch { state.collect {} }
            testScheduler.advanceTimeBy(1000)
            first.cancel()
            testScheduler.advanceTimeBy(100)
            backgroundScope.launch { state.collect {} }
            testScheduler.advanceTimeBy(1000)
            testScheduler.runCurrent()
            return started
        }

        assertEquals(1, starts(5000), "WhileSubscribed(5000): поворот незаметен")
        assertEquals(2, starts(0), "WhileSubscribed(0): источник перезапущен")
    }
}
