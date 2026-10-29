package shkurko.lab.kit.feedback

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class FeedbackStoreTest {

    @TempDir
    lateinit var dir: File

    private fun feedback(comment: String = "", text: Int? = 4) = Feedback(
        timestamp = "2026-10-19T12:00:00Z",
        appVersion = "0.11.0",
        user = "Аня",
        installId = "abc",
        device = "Xiaomi 23049PCD8G",
        android = "15 (SDK 35)",
        part = "Основы",
        topic = "Корутины",
        cardId = "Job",
        parts = PartRatings(text = text, analogy = 5),
        comment = comment,
        cardText = "Job — задача\n\nРучка корутины, \"важно\", с запятой",
    )

    @Test
    fun csvSurvivesCommasQuotesAndNewlines() {
        val tricky = feedback(comment = "Непонятно, что \"Job\" значит;\nпример бы")
        assertEquals(listOf(tricky), FeedbackCsv.parse(FeedbackCsv.document(listOf(tricky))))
    }

    @Test
    fun csvHeaderIsColumnNames() {
        assertEquals(Feedback.COLUMNS.joinToString(","), FeedbackCsv.header())
    }

    @Test
    fun creatingStoreDoesNotReadFilesSoItIsCheapOnMain() {
        FeedbackStore(dir).add(feedback(comment = "a"))

        val store = FeedbackStore(dir)
        assertEquals(emptyList<Feedback>(), store.history.value, "конструктор не читает файлы")
        store.load()
        assertEquals(1, store.history.value.size)
    }

    @Test
    fun writingBeforeLoadKeepsOldHistory() {
        FeedbackStore(dir).add(feedback(comment = "a"))

        FeedbackStore(dir).add(feedback(comment = "b"))

        assertEquals(listOf("a", "b"), FeedbackStore(dir).apply { load() }.history.value.map { it.comment })
    }

    @Test
    fun queueAndHistorySurviveRestart() {
        val a = feedback(comment = "a")
        val b = feedback(comment = "b")
        FeedbackStore(dir).apply {
            add(a)
            add(b)
            markSent(a)
        }
        val restarted = FeedbackStore(dir).apply { load() }
        assertEquals(listOf(a, b), restarted.history.value)
        assertEquals(listOf(b), restarted.outbox.value)
    }

    @Test
    fun forgettingTopicDropsItsHistoryButKeepsQueue() {
        val theory = feedback(comment = "теория")
        val five = feedback(comment = "опыт 5").copy(kind = FeedbackKind.Experiments, topic = "5")
        val six = feedback(comment = "опыт 6").copy(kind = FeedbackKind.Experiments, topic = "6")
        FeedbackStore(dir).apply {
            listOf(theory, five, six).forEach(::add)
            forget(FeedbackKind.Experiments, topic = "5")
        }

        val restarted = FeedbackStore(dir).apply { load() }
        assertEquals(listOf(theory, six), restarted.history.value)
        assertEquals(listOf(theory, five, six), restarted.outbox.value, "неотправленное всё равно уйдёт")
    }

    @Test
    fun forgettingKindDropsAllItsTopics() {
        val theory = feedback(comment = "теория")
        val five = feedback(comment = "опыт 5").copy(kind = FeedbackKind.Experiments, topic = "5")
        val store = FeedbackStore(dir).apply {
            add(theory)
            add(five)
            forget(FeedbackKind.Experiments, topic = null)
        }
        assertEquals(listOf(theory), store.history.value)
    }
}
