package shkurko.lab.coroutines.core.engine.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.trace.LogLine

class LogConsoleTest {

    @Test
    fun numberStaysWithItsUnitSoMegabytesDoNotWrapToNextLine() {
        assertEquals(
            "запуск: 12ms, всего: 1045ms, +3 МБ, 5s",
            logText("запуск: 12ms, всего: 1045ms, +3 МБ, 5s"),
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
