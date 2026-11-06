package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import shkurko.lab.kit.feedback.SendStatus

class FeedbackQueueLabelTest {

    @Test
    fun emptyQueueHidesLineEvenAfterFailure() {
        assertNull(feedbackQueueLabel(0, SendStatus.Failed))
    }

    @Test
    fun labelShowsCountAndActionForEachStatus() {
        assertEquals("Не отправлено отзывов: 3 · Отправить", feedbackQueueLabel(3, SendStatus.Idle))
        assertEquals("Отправляю отзывы: 3…", feedbackQueueLabel(3, SendStatus.Sending))
        assertEquals("Нет связи с таблицей, ждут отзывов: 3 · Повторить", feedbackQueueLabel(3, SendStatus.Failed))
    }
}
