package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.ui.cardSubject
import shkurko.lab.coroutines.lessons.ui.introSubject
import shkurko.lab.kit.shell.FeedbackSubject

/** Отзыв в уроке — о шаге урока: урок и код шага. Сброс урока забывает их по тем же ключам, что у кнопок. */
class LessonFeedbackTest {

    @Test
    fun resetForgetsFeedbackUnderSameKeysAsFeedbackButton() {
        lessons.forEach { lesson ->
            val buttonKeys = lesson.steps.map { step ->
                when (step) {
                    is LessonStep.Card -> cardSubject(lesson, step).key

                    is LessonStep.Experiment ->
                        FeedbackSubject.experiment(lesson.id, lesson.stepId(step), "", "", "", "").key
                }
            }.toSet() + introSubject(lesson).key
            assertEquals(buttonKeys, lesson.feedbackKeys, "урок ${lesson.number}")
        }
    }

    @Test
    fun everyStepOfLessonHasOwnFeedbackKey() {
        lessons.forEach { lesson ->
            assertEquals(lesson.steps.size + 1, lesson.feedbackKeys.size, "урок ${lesson.number}: код шага дважды")
        }
    }
}
