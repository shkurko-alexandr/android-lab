package shkurko.lab.coroutines.core.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.trace.SegmentKind

class TimelineViewTest {

    @Test
    fun everySecondIsLabeledWhileLabelsFit() {
        assertEquals(1L, scaleStepSeconds(seconds = 4, fits = 8))
    }

    @Test
    fun longScaleLabelsEverySecondOrFifthSecond() {
        assertEquals(2L, scaleStepSeconds(seconds = 10, fits = 6))
        assertEquals(5L, scaleStepSeconds(seconds = 20, fits = 6))
    }

    @Test
    fun suspendedSegmentTakesThreadColorWhenColoringByThread() {
        assertEquals(BarColor.THREAD, barColor(SegmentKind.SUSPENDED, colorByThread = true))
        assertEquals(BarColor.THREAD, barColor(SegmentKind.BLOCKED, colorByThread = true))
    }

    @Test
    fun statusColoringKeepsSuspendedGrayAndBlockedOrange() {
        assertEquals(BarColor.SUSPENDED, barColor(SegmentKind.SUSPENDED, colorByThread = false))
        assertEquals(BarColor.BLOCKED, barColor(SegmentKind.BLOCKED, colorByThread = false))
        assertEquals(BarColor.RUNNING, barColor(SegmentKind.RUNNING, colorByThread = false))
    }
}
