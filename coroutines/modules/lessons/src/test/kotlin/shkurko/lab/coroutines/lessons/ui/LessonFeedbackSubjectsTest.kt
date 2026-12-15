package shkurko.lab.coroutines.lessons.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.testutil.testCard
import shkurko.lab.coroutines.lessons.testutil.testExperiment
import shkurko.lab.coroutines.lessons.testutil.testLesson
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.shell.FeedbackSubject

class LessonFeedbackSubjectsTest {

    private val lesson = testLesson(7, testCard("a"), testExperiment(), testCard("b"))

    @Test
    fun cardFeedbackGoesUnderLessonIdWithStepNumberInTitle() {
        val card = cardSubject(lesson, lesson.cardSteps[1])

        assertEquals(FeedbackKind.Lessons to lesson.id, card.kind to card.topic)
        assertEquals("Оцените карточку Т.7.3", card.form.title)
    }

    @Test
    fun introFeedbackGoesUnderLessonIdWithLessonNumberInTitle() {
        val intro = introSubject(lesson)

        assertEquals(listOf(lesson.id, FeedbackSubject.LESSON_INTRO), listOf(intro.topic, intro.id))
        assertEquals("Оцените урок Т.7", intro.form.title)
    }
}
