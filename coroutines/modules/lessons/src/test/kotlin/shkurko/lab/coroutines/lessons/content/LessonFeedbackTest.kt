package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.shell.FeedbackSubject

/** Сброс уроков забывает оценки шагов по ключам — ключи те же, под которыми кнопка отзыва в ленте их сохраняет. */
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
            }.toSet()
            assertEquals(buttonKeys, lesson.feedbackKeys, "урок ${lesson.number}")
        }
    }
}
