package shkurko.lab.kit.feedback

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class FeedbackStoreTest {

    @TempDir
    lateinit var dir: File

    private fun feedback(comment: String = "") = Feedback(
        timestamp = "2026-10-19T12:00:00Z",
        appVersion = "0.11.0",
        user = "Аня",
        installId = "abc",
        device = "Xiaomi 23049PCD8G",
        android = "15 (SDK 35)",
        part = "Основы",
        topic = "Корутины",
        cardId = "Job",
        parts = PartRatings(mapOf(RatedPart.Text to 4, RatedPart.Analogy to 5)),
        comment = comment,
        cardText = "Job — задача\n\nРучка корутины, \"важно\", с запятой",
    )

    @Test
    fun csvSurvivesCommasQuotesAndNewlines() {
        val tricky = feedback(comment = "Непонятно, что \"Job\" значит;\nпример бы")
        assertEquals(listOf(tricky), FeedbackCsv.parse(FeedbackCsv.document(listOf(tricky))))
    }

    @Test
    fun csvHeaderIsColumnNamesOfTheSheet() {
        // буквально: по этим именам таблица и read_feedback.py находят колонки
        assertEquals(
            "timestamp,appVersion,user,installId,device,android,kind,part,topic,cardId,number," +
                "textRating,analogyRating,codeRating,traceRating,comment,cardText",
            FeedbackCsv.header(),
        )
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
            markSent(listOf(a))
        }
        val restarted = FeedbackStore(dir).apply { load() }
        assertEquals(listOf(a, b), restarted.history.value)
        assertEquals(listOf(b), restarted.outbox.value)
    }

    @Test
    fun writingReplacesFileInsteadOfTruncatingIt() {
        val store = FeedbackStore(dir).apply { add(feedback(comment = "a")) }
        val outbox = File(dir, "feedback_outbox.csv")
        val before = outbox.readText()

        // файл открыт до записи: подмена не трогает старое содержимое, а запись поверх его бы стёрла —
        // то же потерял бы телефон, если процесс убьют посреди записи
        val seenByOpenReader = outbox.reader().use { reader ->
            store.add(feedback(comment = "b"))
            reader.readText()
        }

        assertEquals(before, seenByOpenReader, "старый файл цел, пока новый не записан целиком")
        assertEquals(listOf("a", "b"), FeedbackStore(dir).apply { load() }.outbox.value.map { it.comment })
    }

    @Test
    fun forgettingKeysDropsTheirHistoryButKeepsQueue() {
        val card = feedback(comment = "карточка").copy(cardId = "c1")
        val other = feedback(comment = "другая карточка").copy(cardId = "c2")
        val five = feedback(comment = "урок 5").copy(kind = FeedbackKind.Lessons, topic = "five", cardId = "race")
        val fifteen = feedback(
            comment = "урок 15",
        ).copy(kind = FeedbackKind.Lessons, topic = "fifteen", cardId = "race")
        FeedbackStore(dir).apply {
            listOf(card, other, five, fifteen).forEach(::add)
            forget(setOf(card.key, five.key))
        }

        val restarted = FeedbackStore(dir).apply { load() }
        assertEquals(listOf(other, fifteen), restarted.history.value, "шаг с тем же кодом в другом уроке остаётся")
        assertEquals(listOf(card, other, five, fifteen), restarted.outbox.value, "неотправленное всё равно уйдёт")
    }
}
