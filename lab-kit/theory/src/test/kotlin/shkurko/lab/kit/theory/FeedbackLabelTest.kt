package shkurko.lab.kit.theory

import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FeedbackLabelTest {
    private val ru = Locale.forLanguageTag("ru")

    @Test
    fun `без отзыва — Оценить`() = assertEquals("Оценить", feedbackLabel(draft = null, sent = null, ru))

    @Test
    fun `целая оценка без запятой, дробная — с одной цифрой`() {
        assertEquals("Оценка 4", feedbackLabel(draft = null, sent = 4.0, ru))
        assertEquals("Оценка 4,3", feedbackLabel(draft = null, sent = 13.0 / 3, ru))
        assertEquals("Оценка 4.5", feedbackLabel(draft = null, sent = 4.5, Locale.US))
    }

    @Test
    fun `черновик важнее отправленного отзыва`() {
        assertEquals("Оценка 2", feedbackLabel(draft = 2.0, sent = 5.0, ru))
        assertEquals("Сохранено", feedbackLabel(draft = 0.0, sent = 5.0, ru))
    }

    @Test
    fun `отправлен только комментарий — Оценено`() =
        assertEquals("Оценено", feedbackLabel(draft = null, sent = 0.0, ru))
}
