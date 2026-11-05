package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Concept

/**
 * Урок из плана — ещё не сделан, есть только составом в docs/LESSONS_PLAN.md. Здесь — что он вводит, чтобы граф
 * проверял порядок разделов целиком. Понятия — в [PlannedConcepts].
 */
class PlannedLesson(val number: Int, val module: Int, val title: String, val introduces: List<Concept>)

/** План: номер урока, модуль, название, что вводит. Сейчас пусто — все уроки курса готовы. */
val plannedLessons: List<PlannedLesson> = emptyList()

/** Названия модулей плана — для графа курса. */
val plannedModuleTitles: Map<Int, String> = emptyMap()
