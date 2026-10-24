package shkurko.lab.coroutines.core.lesson

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PracticeReaderTest {

    private val reader = PracticeReader(lesson = 2, count = 3)
    private fun ran(vararg indexes: Int) = indexes.map { ExperimentProgress.key(2, it) }.toSet()

    @Test
    fun startButtonIsStartThenContinueFromFirstNotRunThenRepeat() {
        assertEquals("Начать", reader.startLabel(ran()))
        assertEquals(1, reader.startPage(ran()))
        assertEquals("Продолжить: опыт 2", reader.startLabel(ran(0, 2)))
        assertEquals(2, reader.startPage(ran(0, 2)))
        assertEquals("Повторить", reader.startLabel(ran(0, 1, 2)))
        assertEquals(1, reader.startPage(ran(0, 1, 2)))
    }

    @Test
    fun runsOfAnotherLessonDoNotCount() {
        val other = setOf(ExperimentProgress.key(3, 0))
        assertEquals(0, reader.ranCount(other))
        assertEquals("Начать", reader.startLabel(other))
    }

    @Test
    fun cardLinkOpensExperimentAndUnknownIndexOpensIntro() {
        assertEquals(0, reader.initialPage(null))
        assertEquals(2, reader.initialPage(1))
        assertEquals(0, reader.initialPage(7))
    }

    @Test
    fun traceOfAnotherExperimentIsHiddenUnlessExperimentContinuesIt() {
        assertTrue(reader.showsTrace(page = 2, lastRun = 2, continues = false))
        assertFalse(reader.showsTrace(page = 3, lastRun = 2, continues = false))
        assertTrue(reader.showsTrace(page = 3, lastRun = 2, continues = true))
        assertFalse(reader.showsTrace(page = 0, lastRun = 0, continues = false))
    }

    @Test
    fun progressMarksRunAndResetsOnlyItsLesson() {
        var saved = emptySet<String>()
        val progress = ExperimentProgress(load = { setOf("3/0") }, save = { saved = it })
        progress.markRan(2, 1)
        assertEquals(setOf("3/0", "2/1"), saved)
        progress.reset(2)
        assertEquals(setOf("3/0"), progress.ran.value)
    }
}
