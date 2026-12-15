package shkurko.lab.coroutines.lessons.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.testutil.testCard
import shkurko.lab.coroutines.lessons.testutil.testExperiment
import shkurko.lab.coroutines.lessons.testutil.testLesson

/** Номера, по которым ищут урок и карточку: диапазон уроков модуля, номер карточки в углу страницы и в отзыве. */
class LessonNumbersTest {

    @Test
    fun moduleShowsRangeOfLessonNumbersBecauseLessonsAreNumberedThroughModules() {
        val module = LessonModule(1, "Модуль", "", lessons = (4..6).map { testLesson(it) })

        assertEquals("3 урока: 4–6", module.lessonsLabel)
    }

    @Test
    fun cardNumberIsStepOfLessonCountingExperimentsToo() {
        val lesson = testLesson(7, testCard("a"), testExperiment(), testCard("b"))

        val number = lesson.stepNumber(lesson.cardSteps[1])

        assertEquals("7.3", number, "опыт между карточками — тоже шаг")
    }
}
