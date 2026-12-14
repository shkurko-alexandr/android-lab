package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** «Прочитано целиком» и процент — одни правила для темы, раздела и всей теории. */
class ReadCountsTest {

    private val partA = testTheory.parts[0]
    private val a1 = testTheory.topics[0]
    private val a2 = testTheory.topics[1]

    @Test
    fun partIsDoneOnlyWhenAllItsTopicsAreRead() {
        assertFalse(partA.isDone(a1.allIds))
        assertTrue(partA.isDone(a1.allIds + a2.allIds))
    }

    @Test
    fun emptyTopicAndPartAreNotDoneAndHaveZeroPercent() {
        val topic = testTopic("empty", 0)
        val part = TheoryPart(id = "e", title = "E", subtitle = "e", topics = listOf(topic))
        assertFalse(topic.isDone(emptySet()), "пустая тема не показывается пройденной")
        assertFalse(part.isDone(emptySet()), "пустой раздел не показывается пройденным")
        assertEquals(0, TheoryTopicReader(topic).percent(emptySet()))
        assertEquals(0, Theory(listOf(part)).percent(emptySet()))
    }

    @Test
    fun percentIsRoundedDownSo100MeansEverythingIsRead() {
        assertEquals(99, percentOf(read = 199, total = 200))
        assertEquals(100, percentOf(read = 200, total = 200))
    }
}
