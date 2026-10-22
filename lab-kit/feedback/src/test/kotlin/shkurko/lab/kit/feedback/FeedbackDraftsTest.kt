package shkurko.lab.kit.feedback

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FeedbackDraftsTest {

    private val drafts = FeedbackDrafts()

    private fun sent(cardId: String, text: Int?, comment: String) = Feedback(
        timestamp = "2026-10-22T10:00:00Z",
        appVersion = "0.2.0",
        user = "Аня",
        installId = "abc",
        device = "Pixel",
        android = "16",
        part = "basics",
        topic = "about",
        cardId = cardId,
        parts = PartRatings(text = text),
        comment = comment,
        cardText = "",
    )

    @Test
    fun `новая карточка — пустая шторка`() {
        assertEquals(FeedbackDraft(), drafts.initialFor("c1", emptyList()))
    }

    @Test
    fun `после отправки — прошлые оценки последнего отзыва, но без комментария`() {
        val history = listOf(sent("c1", text = 2, comment = "старый"), sent("c1", text = 4, comment = "новый"))
        assertEquals(FeedbackDraft(PartRatings(text = 4)), drafts.initialFor("c1", history))
    }

    @Test
    fun `закрыли с изменениями — черновик сохранён и открывается снова`() {
        val initial = drafts.initialFor("c1", emptyList())
        val typed = FeedbackDraft(PartRatings(text = 3), "непонятно")
        drafts.close("c1", initial, typed)
        assertEquals(typed, drafts.initialFor("c1", emptyList()))
        assertEquals(setOf("c1"), drafts.drafts.value.keys)
    }

    @Test
    fun `открыли и закрыли без изменений — черновика нет, прошлые оценки не уйдут ещё раз`() {
        val history = listOf(sent("c1", text = 4, comment = ""))
        val initial = drafts.initialFor("c1", history)
        drafts.close("c1", initial, initial)
        assertNull(drafts.take("c1"))
    }

    @Test
    fun `всё стёрли — черновик удалён`() {
        drafts.close("c1", FeedbackDraft(), FeedbackDraft(comment = "текст"))
        drafts.close("c1", FeedbackDraft(comment = "текст"), FeedbackDraft(comment = "  "))
        assertNull(drafts.take("c1"))
    }

    @Test
    fun `уход с карточки забирает только её черновик и один раз`() {
        drafts.close("c1", FeedbackDraft(), FeedbackDraft(comment = "раз"))
        drafts.close("c2", FeedbackDraft(), FeedbackDraft(comment = "два"))
        assertEquals("раз", drafts.take("c1")?.comment)
        assertNull(drafts.take("c1"))
        assertEquals(setOf("c2"), drafts.drafts.value.keys)
    }

    @Test
    fun `уход в фон забирает все черновики`() {
        drafts.close("c1", FeedbackDraft(), FeedbackDraft(comment = "раз"))
        drafts.close("c2", FeedbackDraft(), FeedbackDraft(comment = "два"))
        assertEquals(setOf("c1", "c2"), drafts.takeAll().keys)
        assertEquals(emptyMap<String, FeedbackDraft>(), drafts.drafts.value)
    }
}
