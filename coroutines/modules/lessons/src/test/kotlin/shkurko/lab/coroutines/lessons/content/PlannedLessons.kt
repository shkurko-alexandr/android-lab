package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Concept

/**
 * Уроки 38–43 — ещё не сделаны, есть только составом в docs/LESSONS_PLAN.md («Модули 10–11»). Здесь — что каждый
 * вводит, чтобы граф проверял порядок разделов целиком. Понятия — в [PlannedConcepts].
 */
class PlannedLesson(val number: Int, val module: Int, val title: String, val introduces: List<Concept>)

/** План модулей 10–11: номер урока, модуль, название, что вводит. */
val plannedLessons: List<PlannedLesson> = with(PlannedConcepts) {
    listOf(
        PlannedLesson(38, 10, "Жизненный цикл", listOf(repeatOnLifecycle)),
        PlannedLesson(39, 10, "Мини-фича «поиск»", emptyList()),
        PlannedLesson(40, 10, "WorkManager", listOf(workManager)),
        PlannedLesson(41, 11, "runTest и виртуальное время", listOf(runTest)),
        PlannedLesson(42, 11, "Диспетчеры в тестах", listOf(testDispatchers)),
        PlannedLesson(43, 11, "Turbine", listOf(turbine)),
    )
}

/** Названия модулей плана — для графа курса. */
val plannedModuleTitles: Map<Int, String> = mapOf(
    10 to "Android",
    11 to "Тестирование",
)
