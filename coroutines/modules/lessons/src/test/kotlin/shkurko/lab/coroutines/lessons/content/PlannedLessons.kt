package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Concept

/**
 * Уроки 43–47 — ещё не сделаны, есть только составом в docs/LESSONS_PLAN.md («Модули 13–14»). Здесь — что каждый
 * вводит, чтобы граф проверял порядок разделов целиком. Понятия — в [PlannedConcepts].
 */
class PlannedLesson(val number: Int, val module: Int, val title: String, val introduces: List<Concept>)

/** План модулей 13–14: номер урока, модуль, название, что вводит. */
val plannedLessons: List<PlannedLesson> = with(PlannedConcepts) {
    listOf(
        PlannedLesson(43, 13, "WorkManager", listOf(workManager)),
        PlannedLesson(44, 13, "Корутины в Compose", emptyList()),
        PlannedLesson(45, 14, "runTest и виртуальное время", listOf(runTest)),
        PlannedLesson(46, 14, "Диспетчеры в тестах", listOf(testDispatchers)),
        PlannedLesson(47, 14, "Turbine", listOf(turbine)),
    )
}

/** Названия модулей плана — для графа курса. */
val plannedModuleTitles: Map<Int, String> = mapOf(
    13 to "Android: фон и Compose",
    14 to "Тестирование",
)
