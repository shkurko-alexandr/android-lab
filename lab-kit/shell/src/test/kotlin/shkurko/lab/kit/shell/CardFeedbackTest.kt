package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.feedback.PartRatings
import shkurko.lab.kit.feedback.RatedPart
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.introCardId

class CardFeedbackTest {
    private val card = TheoryCard(id = "job", title = "Job", subtitle = "Задача", definition = "суть", analogy = "как")
    private val topic = TheoryTopic(id = "cancellation", title = "Отмена", subtitle = "", cards = listOf(card))
    private val theory =
        Theory(listOf(TheoryPart(id = "basics", title = "Основы", subtitle = "", topics = listOf(topic))), letter = "П")
    private val author = FeedbackAuthor("Аня", "a1b2c3d4", "Xiaomi", "15")

    private val draft = FeedbackDraft(PartRatings(mapOf(RatedPart.Text to 4)), " ок ")

    private fun feedback(card: TheoryCard) =
        theory.feedbackSubject(card).feedback(draft, author, appVersion = "0.16.7", timestamp = "2026-10-24T10:00:00Z")

    @Test
    fun partAndTopicAreIdsNotTitlesSoRenamingKeepsHistory() {
        val row = feedback(card)
        assertEquals(FeedbackKind.Theory, row.kind)
        assertEquals(listOf("basics", "cancellation", "job"), listOf(row.part, row.topic, row.cardId))
        assertEquals("job", row.key)
        assertEquals("П.1.1", row.number)
    }

    @Test
    fun feedbackHasAuthorVersionRatingsTrimmedCommentAndTextSnapshot() {
        val row = feedback(card)
        assertEquals("Аня", row.user)
        assertEquals("0.16.7", row.appVersion)
        assertEquals(4, row.parts[RatedPart.Text])
        assertEquals("ок", row.comment)
        assertTrue(row.cardText.startsWith("Job — Задача"), row.cardText)
    }

    @Test
    fun sheetTitleHasCardNumberAndAsksOnlyForPartsTheCardHas() {
        val subject = theory.feedbackSubject(card)
        assertEquals("Оцените карточку П.1.1", subject.form.title)
        assertEquals(setOf(RatedPart.Text, RatedPart.Analogy), subject.form.parts)
    }

    @Test
    fun feedbackOnTopicIntroHasIntroIdAndTopicTitle() {
        val (_, intro) = checkNotNull(theory.findCard(topic.introCardId))
        val subject = theory.feedbackSubject(intro)
        assertEquals("intro:cancellation", subject.id)
        assertEquals("Оцените тему П.1", subject.form.title)
    }
}
