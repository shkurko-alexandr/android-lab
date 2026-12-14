package shkurko.lab.coroutines.core.engine.progress

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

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
        assertEquals(0, progress().startStep)
        assertEquals("Продолжить: шаг 2", progress(0, 2).startLabel)
        assertEquals(1, progress(0, 2).startStep)
        assertEquals("Повторить", progress(0, 1, 2).startLabel)
        assertEquals(0, progress(0, 1, 2).startStep)
    }

    @Test
    fun lessonCountsCardsAndExperimentsAsSteps() {
        val lesson = TopicProgress(
            topic = 1,
            ids = listOf("card:coroutine", "delay-not-blocking", "card:suspend-function"),
            progress = Progress(ran = setOf(ExperimentKey(1, "card:coroutine"))),
        )
        assertEquals(1, lesson.ranCount)
        assertEquals("Продолжить: шаг 2", lesson.startLabel)
        assertEquals(1, lesson.startStep)
        assertEquals("1 / 3 · 33 %", lesson.label)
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
    fun topicWithoutStepsIsNeverDone() {
        val empty = TopicProgress(2, ids = emptyList(), Progress())
        assertFalse(empty.allRan, "пустая тема с галочкой")
        assertEquals("0 / 0 · 0 %", empty.label)
        assertEquals(0, listOf(empty).percent())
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
