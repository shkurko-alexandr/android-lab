package shkurko.lab.coroutines.lessons.ui

import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.GOAL_LABEL
import shkurko.lab.coroutines.core.engine.ui.LessonLabels
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.kit.shell.FeedbackSubject

/** Номер в отзыве — с буквой раздела, как в углах карточки: «Т.7.4». */
private fun withLetter(number: String) = "${LessonLabels.LETTER}.$number"

/** Отзывы урока — о шагах урока: урок и код шага; в заголовке — номер шага. */
internal fun cardSubject(lesson: Lesson, step: LessonStep.Card) = FeedbackSubject.lessonCard(
    step.card,
    lesson.id,
    step = lesson.stepId(step),
    number = withLetter(lesson.stepNumber(step)),
)

internal fun introSubject(lesson: Lesson) = FeedbackSubject.lessonIntro(
    lesson.id,
    number = withLetter("${lesson.number}"),
    text = listOf(lesson.title, lesson.question, "$GOAL_LABEL: ${lesson.goal}").joinToString("\n\n"),
)

internal fun experimentSubject(lesson: Lesson, experiment: Experiment, code: String): FeedbackSubject {
    val step = lesson.steps.first { it is LessonStep.Experiment && it.id == experiment.id }
    return FeedbackSubject.experiment(
        lesson.id,
        step = lesson.stepId(step),
        number = withLetter(lesson.stepNumber(step)),
        experimentTitle = experiment.title,
        description = experiment.description,
        code = code,
    )
}
