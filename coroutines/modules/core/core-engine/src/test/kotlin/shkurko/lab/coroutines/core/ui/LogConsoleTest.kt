package shkurko.lab.coroutines.core.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LogConsoleTest {

    @Test
    fun numberStaysWithItsUnitSoMillisecondsDoNotWrapToNextLine() {
        assertEquals(
            "запуск: 12 мс, всего: 1045 мс, +3 МБ, 5 с",
            logText("запуск: 12 мс, всего: 1045 мс, +3 МБ, 5 с"),
        )
    }

    @Test
    fun wordStartingLikeUnitKeepsOrdinarySpace() {
        assertEquals("2 слова", logText("2 слова"))
    }
}
