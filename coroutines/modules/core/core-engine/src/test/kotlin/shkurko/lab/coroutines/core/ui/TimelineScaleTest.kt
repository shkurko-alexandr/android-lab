package shkurko.lab.coroutines.core.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TimelineScaleTest {

    @Test
    fun everySecondIsLabeledWhileLabelsFit() {
        assertEquals(1L, scaleStepSeconds(seconds = 4, fits = 8))
    }

    @Test
    fun longScaleLabelsEverySecondOrFifthSecond() {
        assertEquals(2L, scaleStepSeconds(seconds = 10, fits = 6))
        assertEquals(5L, scaleStepSeconds(seconds = 20, fits = 6))
    }
}
