package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.PartRatings
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.introCard

class CardFeedbackTest {
    private val card = TheoryCard(id = "job", title = "Job", subtitle = "Задача", definition = "суть", analogy = "как")
    private val topic = TheoryTopic(id = "cancellation", title = "Отмена", subtitle = "", cards = listOf(card))
    private val theory =
        Theory(listOf(TheoryPart(id = "basics", title = "Основы", subtitle = "", topics = listOf(topic))))
    private val author = FeedbackAuthor("Аня", "a1b2c3d4", "Xiaomi", "15")

    private fun feedback(cardId: String, draft: FeedbackDraft = FeedbackDraft(PartRatings(text = 4), " ок ")) =
        theory.feedbackFor(cardId, draft, author, appVersion = "0.16.7", timestamp = "2026-10-24T10:00:00Z")

    @Test
    fun `раздел и тема — кодами, а не названиями - переименование не рвёт историю`() {
        val row = feedback("job")!!
        assertEquals(listOf("basics", "cancellation", "job"), listOf(row.part, row.topic, row.cardId))
    }

    @Test
    fun `в отзыве — автор, версия, оценки, комментарий без краевых пробелов и снимок текста`() {
        val row = feedback("job")!!
        assertEquals("Аня", row.user)
        assertEquals("0.16.7", row.appVersion)
        assertEquals(4, row.parts.text)
        assertEquals("ок", row.comment)
        assertTrue(row.cardText.startsWith("Job — Задача"), row.cardText)
    }

    @Test
    fun `отзыв на стартовый экран темы — с кодом intro`() {
        assertEquals(theory.introCard(topic).id, feedback("intro:cancellation")!!.cardId)
    }

    @Test
    fun `карточку удалили из теории — отзыва нет, а не падение`() {
        assertNull(feedback("gone"))
    }
}
