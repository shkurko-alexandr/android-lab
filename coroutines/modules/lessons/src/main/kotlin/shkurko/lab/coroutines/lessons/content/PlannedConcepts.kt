package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Concept

/**
 * Понятия уроков из плана — тех, что ещё не сделаны (docs/LESSONS_PLAN.md). В словаре — чтобы готовый урок мог
 * показать их «магией» (`magic`, `Form`), а тест — узнать их метки. Сделан урок — понятия переезжают в [Concepts].
 * Сейчас пусто: все уроки курса готовы; новый урок начинать с понятий здесь (docs/product/content/LESSONS.md).
 */
object PlannedConcepts {
    val all: List<Concept> = emptyList()
}
