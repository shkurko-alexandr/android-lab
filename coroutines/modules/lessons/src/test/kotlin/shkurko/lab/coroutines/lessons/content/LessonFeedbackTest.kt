package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.ui.introSubject
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.theory.feedbackKeys

/** Сброс уроков забывает оценки стартового экрана и шагов по ключам — ключи те же, под которыми кнопка отзыва в ленте их сохраняет. */
class LessonFeedbackTest {

    @Test
    fun resetForgetsFeedbackUnderSameKeysAsFeedbackButton() {
        lessons.forEach { lesson ->
            val buttonKeys = lesson.steps.map { step ->
                when (step) {
                    is LessonStep.CardStep ->
                        FeedbackSubject.card(step.shown(coroutinesTheory), "part", "topic", title = "").key

                    is LessonStep.Experiment ->
                        FeedbackSubject.experiment(step.topic, step.id, "", "", "", "").key
                }
            }.toSet() + introSubject(lesson).key
            assertEquals(buttonKeys, lesson.feedbackKeys, "урок ${lesson.number}")
        }
    }

    @Test
    fun lessonIntroFeedbackGoesToLessonsPartUnderLessonCode() {
        val lesson = lessons.first()
        val subject = introSubject(lesson)
        assertEquals("lessons" to lesson.id, subject.part to subject.topic)
        assertEquals("Оцените урок ${lesson.number}", subject.title)
    }

    @Test
    fun lessonIntroKeysDoNotCollideWithTheoryCards() {
        val theoryIds = coroutinesTheory.topics.flatMap { it.feedbackKeys }.toSet() +
            lessons.flatMap { lesson -> lesson.cardSteps.map { it.cardId } }
        assertEquals(emptyList<String>(), lessons.map { introSubject(it).key }.filter { it in theoryIds })
    }
}
