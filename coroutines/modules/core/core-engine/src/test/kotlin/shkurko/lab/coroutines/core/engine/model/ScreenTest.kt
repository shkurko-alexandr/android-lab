package shkurko.lab.coroutines.core.engine.model

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
        screen.onScreen(1.seconds) { }
        screen.detach()
        screen.attach(CoroutineScope(Job()), lifecycle) // повернули

        assertEquals(1, newScreens, "первый экран — не поворот")
    }
}
