package shkurko.lab.coroutines.core.engine.ui

import kotlin.time.Duration.Companion.milliseconds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.trace.LogLine

class LogConsoleTest {

    @Test
    fun lineAfterPauseIsSetApartButRunLineAndFirstLineAreNot() {
        val log = listOf(
            LogLine(0, "main", "a", "тик 1", isError = false),
            LogLine(950, "main", "a", "тик 2", isError = false),
            LogLine(1100, "main", "b", "тик 2", isError = false),
            LogLine(5000, "main", null, "▶ шаг", isError = false, isRun = true),
            LogLine(6000, "main", "a", "тик 1", isError = false),
        )

        assertEquals(listOf(false, true, false, false, false), logPauses(log, 900.milliseconds))
        assertEquals(List(log.size) { false }, logPauses(log, null))
    }

    @Test
    fun pauseExactlyAsLongAsGapIsNotSetApart() {
        val log = listOf(
            LogLine(0, "main", "a", "тик 1", isError = false),
            LogLine(900, "main", "a", "тик 2", isError = false),
        )

        assertEquals(listOf(false, false), logPauses(log, 900.milliseconds))
    }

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
    fun namesAreRightAlignedSoTextStartsInOneColumn() {
        val log = listOf(
            LogLine(1020, "main", "upload", "💥 упала", isError = false),
            LogLine(1036, "worker-1", "draft", "✕ отменена", isError = false),
            LogLine(1040, "main", null, "try закончился", isError = false),
        )
        val columns = logColumns(log)

        assertEquals(
            listOf(" 1020 upload: ", " 1036  draft: ", " 1040 "),
            log.map { logPrefix(it, columns, showThread = false) },
        )
        assertEquals(
            listOf(" 1020     [main] upload: ", " 1036 [worker-1]  draft: ", " 1040     [main] "),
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

        assertEquals("    0          a: ", logPrefix(log[0], columns, showThread = false))
        assertEquals("    0 very-long-coroutine-name: ", logPrefix(log[1], columns, showThread = false))
    }

    @Test
    fun nextStepDoesNotShiftLinesOfPreviousStep() {
        val first = listOf(
            LogLine(0, "main", null, "▶ по очереди", isError = false, isRun = true),
            LogLine(300, "main", "album", "сжал фото 1", isError = false),
        )
        val second = listOf(
            LogLine(0, "main", null, "▶ конвейер", isError = false, isRun = true),
            LogLine(300, "main", "compress", "сжал фото 1", isError = false),
        )

        val before = logRows(first, showThreads = false)
        val after = logRows(first + second, showThreads = false)

        assertEquals(before, after.take(first.size))
        assertEquals(LogRow("  300 compress: ", "сжал фото 1"), after.last())
    }

    @Test
    fun runLineIsNotPadded() {
        val run = LogLine(0, "main", null, "▶ снаружи", isError = false, isRun = true)
        val columns = logColumns(listOf(run, LogLine(5, "main", "upload", "старт", isError = false)))

        assertEquals("    0 ", logPrefix(run, columns, showThread = false))
    }
}
