package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.content.Concepts.coroutine
import shkurko.lab.coroutines.lessons.content.Concepts.delay
import shkurko.lab.coroutines.lessons.content.Concepts.dispatcher
import shkurko.lab.coroutines.lessons.content.Concepts.flow
import shkurko.lab.coroutines.lessons.content.Concepts.lifecycleScope
import shkurko.lab.coroutines.lessons.content.Concepts.runBlocking
import shkurko.lab.coroutines.lessons.model.Concept
import shkurko.lab.coroutines.lessons.model.api
import shkurko.lab.coroutines.lessons.model.stem

/**
 * Понятия уроков 38–47 — их ещё нет, они только в плане (docs/LESSONS_PLAN.md, «Модули 11–14»). В словаре — чтобы
 * готовый урок мог показать их «магией» (`magic`, `Form`), а тест — узнать их метки. Сделан урок — понятия переезжают в
 * [Concepts].
 */
object PlannedConcepts {
    private val registered = mutableListOf<Concept>()

    val all: List<Concept> get() = registered

    private fun concept(title: String, vararg needs: Concept, markers: List<Regex> = emptyList()) =
        Concept(title, needs.toList(), emptyList(), markers).also { registered += it }

    // 12–13. Android
    val repeatOnLifecycle =
        concept("repeatOnLifecycle", lifecycleScope, flow, markers = listOf(api("repeatOnLifecycle")))
    val workManager = concept("WorkManager", coroutine, markers = listOf(api("WorkManager"), api("CoroutineWorker")))

    // 14. Тестирование
    val runTest = concept(
        "runTest",
        runBlocking,
        delay,
        markers = listOf(api("runTest"), stem("виртуальное время"), stem("виртуальном времени")),
    )
    val testDispatchers = concept(
        "тестовые диспетчеры",
        runTest,
        dispatcher,
        markers = listOf(api("StandardTestDispatcher"), api("UnconfinedTestDispatcher"), api("setMain")),
    )
    val turbine = concept("Turbine", flow, runTest, markers = listOf(api("Turbine")))
}
