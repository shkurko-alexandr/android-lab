package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.theory.coroutinesTheory

/** Номера, по которым ищут урок и карточку: диапазон уроков модуля, номер карточки в углу страницы и в отзыве. */
class LessonNumbersTest {

    @Test
    fun moduleShowsRangeOfLessonNumbersBecauseLessonsAreNumberedThroughModules() {
        val module = lessonModules.first { it.number == 1 }
        val first = module.lessons.first().number
        val last = module.lessons.last().number
        assertEquals("3 урока: $first–$last", module.lessonsLabel)
    }

    @Test
    fun ownCardNumberIsStepOfLessonCountingExperimentsToo() {
        val lesson = lessons.first { it.number == 7 }
        // шаги урока 7: карточка, карточка, опыт, карточка, …
        assertEquals("7.1", lesson.cardNumber(lesson.cardSteps[0], coroutinesTheory))
        assertEquals("7.4", lesson.cardNumber(lesson.cardSteps[2], coroutinesTheory))
    }
}
