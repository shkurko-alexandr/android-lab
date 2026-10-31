package shkurko.lab.coroutines.core.engine.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.trace.LogLine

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

    @Test
    fun prefixHasThreadOnlyWhereExperimentIsAboutThreads() {
        val line = LogLine(1045, "main", "root", "готово", isError = false)

        assertEquals(" 1045 [main] root: ", logPrefix(line, showThread = true))
        assertEquals(" 1045 root: ", logPrefix(line, showThread = false))
    }
}
