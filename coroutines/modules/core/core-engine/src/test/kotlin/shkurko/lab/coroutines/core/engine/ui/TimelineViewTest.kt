package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Рисование таймлайна: шкала, высота полосы, значки в тексте. Модель вида — `TimelineModelTest`. */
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
    fun threadAndCoroutineBarsHaveSameCanvasHeight() {
        // полоса потока рисовалась в половине своего холста — тоньше, чем у корутины
        assertEquals(24.dp, barCanvasHeight(42.dp))
        assertEquals(14.dp, barCanvasHeight(18.dp))
    }

    @Test
    fun markSymbolsInTextBecomeTheSameIconsAsOnTimeline() {
        // описание говорит «✕» и «💥» — на экране те же рисунки, что у дорожек, а не другой шрифтовой знак
        val text = withLaneMarks("остальные ✕, loader 💥, B ⊘")

        assertEquals("остальные ✕, loader 💥, B ⊘", text.text, "без рисунка — сам символ")
        assertEquals(
            listOf("mark:CANCELLED", "mark:FAILED", "mark:CANCELLING"),
            text.getStringAnnotations(0, text.length).map { it.item },
        )
    }
}
