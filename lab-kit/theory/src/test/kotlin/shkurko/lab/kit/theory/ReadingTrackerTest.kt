package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Листание темы меняет прогресс: что прочитано, где остановился, какая тема последняя. */
class ReadingTrackerTest {

    private val topic = testTopic("t", 5)
    private val progress = ReadProgress(MemoryStore())

    private fun open(vararg pages: Int) {
        val tracker = ReadingTracker(TheoryTopicReader(topic), progress, startPage = pages.first())
        pages.forEach(tracker::opened)
    }

    @Test
    fun startScreenRemembersTopicButNotCard() {
        open(0)
        assertEquals("t", progress.lastTopicId.value)
        assertNull(progress.lastCard(topic))
        assertEquals(emptySet<String>(), progress.readIds.value)
    }

    @Test
    fun cardOpenedFromSearchIsReadAndBecomesPlace() {
        open(3)
        assertEquals(topic.ids(3), progress.readIds.value)
        assertEquals("t-3", progress.lastCard(topic))
    }

    @Test
    fun cardsSkippedByFastNextAreRead() {
        open(0, 1, 4)
        assertEquals(topic.ids(1, 2, 3, 4), progress.readIds.value)
    }

    @Test
    fun jumpFromStartScreenReadsOnlyOpenedCard() {
        open(0, 4)
        assertEquals(topic.ids(4), progress.readIds.value)
    }

    @Test
    fun pagingBackToStartKeepsFarthestPlace() {
        open(0, 1, 2, 3, 2, 1, 0)
        assertEquals("t-3", progress.lastCard(topic))
    }

    @Test
    fun returnToStartScreenBreaksRowOfReadCards() {
        open(1, 0, 4)
        assertEquals(topic.ids(1, 4), progress.readIds.value)
    }
}
