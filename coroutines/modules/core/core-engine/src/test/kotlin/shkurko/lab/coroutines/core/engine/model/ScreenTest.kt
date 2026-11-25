package shkurko.lab.coroutines.core.engine.model

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScreenTest {

    private var newScreens = 0
    private val screen = Screen { newScreens++ }
    private val lifecycle: Lifecycle = LifecycleRegistry.createUnsafe(object : LifecycleOwner {
        override val lifecycle: Lifecycle get() = throw UnsupportedOperationException()
    })

    @Test
    fun rotationInTheMiddleOfExperimentIsReportedSoLogShowsWhenScreenWasRecreated() {
        screen.attach(CoroutineScope(Job()), lifecycle) // открыли тему
        // работа ждёт: пустой блок на Default мог кончиться до поворота, и тест падал под нагрузкой
        screen.onScreen(1.seconds) { awaitCancellation() }
        screen.detach()
        screen.attach(CoroutineScope(Job()), lifecycle) // повернули

        assertEquals(1, newScreens, "первый экран — не поворот")
    }

    @Test
    fun rotationAfterScreenWorkEndedDoesNotStartItAgain() = runTest {
        var starts = 0
        screen.attach(CoroutineScope(coroutineContext + Job()), lifecycle)
        screen.onScreen(1.seconds) { starts++ }
        testScheduler.advanceUntilIdle() // работа экрана закончилась сама
        screen.detach()
        screen.attach(CoroutineScope(coroutineContext + Job()), lifecycle) // повернули после конца опыта
        testScheduler.advanceUntilIdle()

        assertEquals(1, starts, "опыт кончился — на новом экране его работа не запускается")
        assertEquals(0, newScreens, "и в лог поворот не пишется: опыта уже нет")
    }

    @Test
    fun rotationInTheMiddleRestartsScreenWorkOnNewScreen() = runTest {
        var starts = 0
        val first = CoroutineScope(coroutineContext + Job())
        screen.attach(first, lifecycle)
        screen.onScreen(1.seconds) {
            starts++
            delay(500)
        }
        testScheduler.runCurrent()
        first.cancel() // поворот: scope экрана умер посреди работы
        screen.detach()
        screen.attach(CoroutineScope(coroutineContext + Job()), lifecycle)
        testScheduler.advanceUntilIdle()

        assertEquals(2, starts)
    }
}
