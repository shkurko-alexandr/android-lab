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

        val columns = logColumns(listOf(line))

        assertEquals(" 1045 [main] root: ", logPrefix(line, columns, showThread = true))
        assertEquals(" 1045 root: ", logPrefix(line, columns, showThread = false))
    }

    @Test
    fun textStartsInOneColumnWhateverCoroutineAndThreadNamesAre() {
        val log = listOf(
            LogLine(1020, "main", "upload", "💥 упала", isError = false),
            LogLine(1036, "worker-1", "draft", "✕ отменена", isError = false),
            LogLine(1040, "main", null, "try закончился", isError = false),
        )
        val columns = logColumns(log)

        assertEquals(
            listOf(" 1020 upload: ", " 1036 draft:  ", " 1040         "),
            log.map { logPrefix(it, columns, showThread = false) },
        )
        assertEquals(
            listOf(" 1020 [main]     upload: ", " 1036 [worker-1] draft:  ", " 1040 [main]             "),
            log.map { logPrefix(it, columns, showThread = true) },
        )
    }

    @Test
    fun longNameDoesNotWidenColumnForEveryLine() {
        val log = listOf(
            LogLine(0, "main", "a", "старт", isError = false),
            LogLine(0, "main", "very-long-coroutine-name", "старт", isError = false),
        )
        val columns = logColumns(log)

        assertEquals("    0 a:          ", logPrefix(log[0], columns, showThread = false))
        assertEquals("    0 very-long-coroutine-name: ", logPrefix(log[1], columns, showThread = false))
    }

    @Test
    fun runLineIsNotPadded() {
        val run = LogLine(0, "main", null, "▶ снаружи", isError = false, isRun = true)
        val columns = logColumns(listOf(run, LogLine(5, "main", "upload", "старт", isError = false)))

        assertEquals("    0 ", logPrefix(run, columns, showThread = false))
    }
}
