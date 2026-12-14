package shkurko.lab.coroutines.lessons.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.progress.ExperimentKey
import shkurko.lab.coroutines.core.engine.progress.INTRO_STEP
import shkurko.lab.coroutines.core.engine.progress.Progress
import shkurko.lab.coroutines.experiments.threads.threadsExperiments
import shkurko.lab.kit.theory.TheoryCard

/** «Продолжить» на главном: куда ведёт плашка уроков и когда её нет. */
class LessonPlaceTest {

    private val lessons = (1..3).map(::lesson)

    /** Шаги урока: 0 — карточка, 1 — опыт, 2 — карточка, 3 — «проверь себя». */
    private fun lesson(number: Int) = Lesson(
        number = number,
        id = "lesson-$number",
        title = "Урок $number",
        question = "",
        goal = "",
        introduces = emptyList(),
        steps = listOf(
            card("c0"),
            LessonStep.Experiment(topic = threadsExperiments, id = "main-freeze"),
            card("c2"),
            card("c3", question = "Что будет?"),
        ),
    )

    private fun card(id: String, question: String? = null) =
        LessonStep.Card(TheoryCard(id, id, subtitle = null, definition = "", question = question))

    private fun steps(lesson: Int, vararg steps: Int) =
        steps.map { ExperimentKey(lesson, lessons[lesson - 1].stepIds[it]) }

    private fun whole(lesson: Int) = steps(lesson, 0, 1, 2, 3)

    private fun intro(lesson: Int) = ExperimentKey(lesson, INTRO_STEP)

    private fun place(ran: List<ExperimentKey>, last: ExperimentKey?) =
        lessons.resumePlace(Progress(ran = ran.toSet(), last = last))?.let { it.lesson.number to it.step }

    @Test
    fun untouchedLessonsHaveNothingToResume() {
        assertNull(place(emptyList(), last = null))
    }

    @Test
    fun finishedLessonsHaveNothingToResume() {
        assertNull(place(whole(1) + whole(2) + whole(3), last = steps(3, 3).single()))
    }

    @Test
    fun cardWhereStoppedIsResumedThoughAlreadyMarked() {
        assertEquals(1 to 2, place(steps(1, 0, 1, 2), last = steps(1, 2).single()))
    }

    @Test
    fun skippedExperimentComesBeforeCardWhereStopped() {
        assertEquals(1 to 1, place(steps(1, 0, 2), last = steps(1, 2).single()))
    }

    @Test
    fun experimentWhereStoppedIsResumedUntilItRuns() {
        assertEquals(1 to 1, place(steps(1, 0), last = steps(1, 1).single()))
        assertEquals(1 to 2, place(steps(1, 0, 1), last = steps(1, 1).single()), "на готовый опыт возвращаться незачем")
    }

    @Test
    fun questionWithoutAnswerIsResumed() {
        assertEquals(1 to 3, place(steps(1, 0, 1, 2), last = steps(1, 3).single()))
    }

    @Test
    fun startScreenIsPlaceEvenAfterLessonWithSkippedExperiment() {
        assertEquals(2 to null, place(steps(1, 0, 2, 3), last = intro(2)))
        assertEquals(1 to null, place(steps(1, 0), last = intro(1)), "на старте начатого урока — он же")
    }

    @Test
    fun finishedLessonLeadsToNextUnfinished() {
        assertEquals(3 to null, place(whole(1) + whole(2), last = steps(1, 3).single()))
        assertEquals(3 to 1, place(whole(1) + whole(2) + steps(3, 0), last = steps(1, 3).single()))
    }

    @Test
    fun afterLastLessonSearchWrapsToSkippedOne() {
        assertEquals(1 to 1, place(whole(2) + whole(3) + steps(1, 0), last = steps(3, 3).single()))
    }

    @Test
    fun progressWithoutRememberedStepResumesFurthestStarted() {
        assertEquals(2 to 1, place(steps(1, 0) + steps(2, 0), last = null))
    }
}
