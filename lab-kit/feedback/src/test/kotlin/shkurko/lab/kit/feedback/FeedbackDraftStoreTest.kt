package shkurko.lab.kit.feedback

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FeedbackDraftStoreTest {

    private val drafts = FeedbackDraftStore()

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
    fun newCardOpensEmptySheet() {
        assertEquals(FeedbackDraft(), drafts.initialFor("c1", emptyList()))
    }

    @Test
    fun afterSendingSheetHasLastRatingsWithoutComment() {
        val history = listOf(sent("c1", text = 2, comment = "старый"), sent("c1", text = 4, comment = "новый"))
        assertEquals(FeedbackDraft(PartRatings(text = 4)), drafts.initialFor("c1", history))
    }

    @Test
    fun closingWithChangesSavesDraftAndReopensIt() {
        val initial = drafts.initialFor("c1", emptyList())
        val typed = FeedbackDraft(PartRatings(text = 3), "непонятно")
        drafts.close("c1", initial, typed)
        assertEquals(typed, drafts.initialFor("c1", emptyList()))
        assertEquals(setOf("c1"), drafts.drafts.value.keys)
    }

    @Test
    fun closingWithoutChangesLeavesNoDraftSoOldRatingsAreNotResent() {
        val history = listOf(sent("c1", text = 4, comment = ""))
        val initial = drafts.initialFor("c1", history)
        drafts.close("c1", initial, initial)
        assertNull(drafts.take("c1"))
    }

    @Test
    fun clearingEverythingRemovesDraft() {
        drafts.close("c1", FeedbackDraft(), FeedbackDraft(comment = "текст"))
        drafts.close("c1", FeedbackDraft(comment = "текст"), FeedbackDraft(comment = "  "))
        assertNull(drafts.take("c1"))
    }

    @Test
    fun leavingCardTakesOnlyItsDraftOnce() {
        drafts.close("c1", FeedbackDraft(), FeedbackDraft(comment = "раз"))
        drafts.close("c2", FeedbackDraft(), FeedbackDraft(comment = "два"))
        assertEquals("раз", drafts.take("c1")?.comment)
        assertNull(drafts.take("c1"))
        assertEquals(setOf("c2"), drafts.drafts.value.keys)
    }

    @Test
    fun goingToBackgroundTakesAllDrafts() {
        drafts.close("c1", FeedbackDraft(), FeedbackDraft(comment = "раз"))
        drafts.close("c2", FeedbackDraft(), FeedbackDraft(comment = "два"))
        assertEquals(setOf("c1", "c2"), drafts.takeAll().keys)
        assertEquals(emptyMap<String, FeedbackDraft>(), drafts.drafts.value)
    }

    @Test
    fun forgettingTopicDropsOnlyItsDrafts() {
        val draft = FeedbackDraft(PartRatings(text = 3), "черновик")
        val five = Feedback.key(FeedbackKind.Experiments, "5", "race")
        val fifteen = Feedback.key(FeedbackKind.Experiments, "15", "race")
        listOf("c1", five, fifteen).forEach { drafts.close(it, FeedbackDraft(), draft) }

        drafts.forget(FeedbackKind.Experiments, topic = "5")
        assertEquals(setOf("c1", fifteen), drafts.drafts.value.keys)

        drafts.forget(FeedbackKind.Experiments, topic = null)
        assertEquals(setOf("c1"), drafts.drafts.value.keys)
    }
}
