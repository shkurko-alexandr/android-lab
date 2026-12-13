package shkurko.lab.coroutines.lessons.model

import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.shell.SearchEntry
import shkurko.lab.kit.shell.SearchSection

/** Карточки уроков для поиска: находка открывает урок сразу на своём шаге. */
fun List<Lesson>.searchSection() = SearchSection(
    "Уроки",
    flatMap { lesson ->
        lesson.steps.mapIndexedNotNull { index, step ->
            (step as? LessonStep.Card)?.let {
                SearchEntry("${lesson.stepNumber(step)} ${lesson.title}", it.card, Route.Lesson(lesson.number, index))
            }
        }
    },
)
