package shkurko.lab.coroutines.core.engine.progress

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.TopicPage

class TopicProgressTest {

    private val ids = listOf("a", "b", "c")

    private fun progress(vararg ran: Int, steps: Map<Int, Set<Int>> = emptyMap()) = TopicProgress(
        topic = 2,
        ids = ids,
        progress = Progress(
            ran = ran.map { ExperimentKey(2, ids[it]) }.toSet(),
            steps = steps.mapKeys { (index, _) -> ExperimentKey(2, ids[index]) },
        ),
    )

    @Test
    fun startButtonIsStartThenContinueFromFirstNotRunThenRepeat() {
        assertEquals("Начать", progress().startLabel)
        assertEquals(TopicPage.Experiment(0), progress().startPage)
        assertEquals("Продолжить: опыт 2", progress(0, 2).startLabel)
        assertEquals(TopicPage.Experiment(1), progress(0, 2).startPage)
        assertEquals("Повторить", progress(0, 1, 2).startLabel)
        assertEquals(TopicPage.Experiment(0), progress(0, 1, 2).startPage)
    }

    @Test
    fun runsOfAnotherTopicDoNotCount() {
        val other = TopicProgress(2, ids, Progress(ran = setOf(ExperimentKey(3, "a"))))
        assertEquals(0, other.ranCount)
        assertEquals("Начать", other.startLabel)
    }

    @Test
    fun labelShowsRanAndPercentAndWidestKeepsPlaceFor100() {
        assertEquals("0 / 3 · 0 %", progress().label)
        assertEquals("2 / 3 · 66 %", progress(0, 2).label)
        assertEquals("3 / 3 · 100 %", progress().widestLabel)
    }

    @Test
    fun allRanOnlyWhenEveryExperimentRan() {
        assertFalse(progress(0, 2).allRan)
        assertTrue(progress(0, 1, 2).allRan)
    }

    @Test
    fun experimentWithSomeStepsDoneIsStartedButNotRan() {
        val started = progress(steps = mapOf(0 to setOf(0)))
        assertTrue(started.isStarted(0))
        assertFalse(started.isRan(0))
        assertEquals("Начать", started.startLabel, "недоделанный опыт — ещё не пройден")
        assertTrue(started.anyStarted, "сбрасывать есть что")
        assertEquals(0, started.ranCount)
        assertFalse(progress(0, steps = mapOf(0 to setOf(0))).isStarted(0), "пройденный — уже не «начат»")
    }

    @Test
    fun coursePercentCountsExperimentsNotTopics() {
        val small = TopicProgress(1, listOf("x"), Progress(ran = setOf(ExperimentKey(1, "x"))))
        assertEquals(25, listOf(small, progress()).percent(), "1 из 4 опытов, а не 1 из 2 тем")
    }
}
