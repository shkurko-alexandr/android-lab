package shkurko.lab.coroutines.lessons.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.progress.ExperimentKey
import shkurko.lab.coroutines.core.engine.progress.Progress
import shkurko.lab.kit.theory.TheoryCard

/** «Продолжить» на главном: куда ведёт плашка уроков и когда её нет. */
class LessonPlaceTest {

    private val lessons = (1..3).map(::lesson)
    private val everyStep = lessons.flatMap { lesson -> (0..2).map { key(lesson.number, it) } }

    /** Урок из трёх карточек. */
    private fun lesson(number: Int) = Lesson(
        number = number,
        id = "lesson-$number",
        title = "Урок $number",
        question = "",
        goal = "",
        introduces = emptyList(),
        steps = (0..2).map { LessonStep.Card(TheoryCard("c$it", "c$it", subtitle = null, definition = "")) },
    )

    private fun key(lesson: Int, step: Int) = ExperimentKey(lesson, "card:c$step")

    private fun place(ran: List<ExperimentKey>, last: ExperimentKey?) =
        lessons.resumePlace(Progress(ran = ran.toSet(), last = last))?.let { it.lesson.number to it.step }

    @Test
    fun untouchedLessonsHaveNothingToResume() {
        assertNull(place(emptyList(), last = null))
    }

    @Test
    fun finishedLessonsHaveNothingToResume() {
        assertNull(place(everyStep, last = key(3, 2)))
    }

    @Test
    fun resumesStepOpenedLastNotNextOne() {
        assertEquals(1 to 1, place(listOf(key(1, 0), key(1, 1), key(2, 0)), last = key(1, 1)))
    }

    @Test
    fun finishedLessonLeadsToStartOfNextUnfinished() {
        val finished = everyStep.filter { it.topic != 3 }
        assertEquals(3 to null, place(finished, last = key(1, 2)))
    }

    @Test
    fun afterLastLessonSearchWrapsToSkippedOne() {
        assertEquals(1 to 1, place(everyStep.filter { it.topic != 1 } + key(1, 0), last = key(3, 2)))
    }

    @Test
    fun progressWithoutRememberedStepResumesFurthestStarted() {
        assertEquals(2 to 1, place(listOf(key(1, 0), key(2, 0)), last = null))
    }
}
