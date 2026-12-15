package shkurko.lab.coroutines.lessons.model

import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.shell.SearchEntry
import shkurko.lab.kit.shell.SearchSection

/**
 * Карточки уроков для поиска: находка открывает урок сразу на своём шаге. Понятие поднимает ту карточку, куда ведёт
 * справочник; составное («MutableStateFlow и update») — по каждой части.
 */
fun List<Lesson>.searchSection(): SearchSection {
    val terms = conceptIndex(this).filter { it.step != null }
        .groupBy({ Route.Lesson(it.lesson.number, it.step) }, { it.concept.title.split(" и ") })
        .mapValues { (_, titles) -> titles.flatten() }
    return SearchSection(
        "Уроки",
        flatMap { lesson ->
            lesson.steps.mapIndexedNotNull { index, step ->
                (step as? LessonStep.Card)?.let { cardStep ->
                    val route = Route.Lesson(lesson.number, index)
                    SearchEntry(
                        "${lesson.stepNumber(step)} ${lesson.title}",
                        cardStep.card,
                        route,
                        terms[route].orEmpty(),
                    )
                }
            }
        },
    )
}
