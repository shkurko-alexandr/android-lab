package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NetworkWatcherTest {

    @Test
    fun onlineFiresOnceWhenNetworkBecomesValidated() {
        var calls = 0
        val watcher = NetworkWatcher { calls++ }

        watcher.changed(false)
        watcher.changed(true)
        watcher.changed(true) // сменился уровень сигнала — сеть та же
        assertEquals(1, calls)
    }

    @Test
    fun onlineFiresAgainAfterNetworkWasLost() {
        var calls = 0
        val watcher = NetworkWatcher { calls++ }

        watcher.changed(true)
        watcher.changed(false)
        watcher.changed(true)
        assertEquals(2, calls)
    }
}
