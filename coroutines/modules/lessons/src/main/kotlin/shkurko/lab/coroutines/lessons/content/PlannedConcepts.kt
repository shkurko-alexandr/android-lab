package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.content.Concepts.callback
import shkurko.lab.coroutines.lessons.content.Concepts.coroutine
import shkurko.lab.coroutines.lessons.content.Concepts.coroutineContext
import shkurko.lab.coroutines.lessons.content.Concepts.delay
import shkurko.lab.coroutines.lessons.content.Concepts.dispatcher
import shkurko.lab.coroutines.lessons.content.Concepts.errorPropagation
import shkurko.lab.coroutines.lessons.content.Concepts.lifecycleScope
import shkurko.lab.coroutines.lessons.content.Concepts.limitedParallelism
import shkurko.lab.coroutines.lessons.content.Concepts.race
import shkurko.lab.coroutines.lessons.content.Concepts.runBlocking
import shkurko.lab.coroutines.lessons.content.Concepts.scope
import shkurko.lab.coroutines.lessons.content.Concepts.suspendFunction
import shkurko.lab.coroutines.lessons.model.Concept
import shkurko.lab.coroutines.lessons.model.api
import shkurko.lab.coroutines.lessons.model.stem

/**
 * Понятия уроков 25–43 — их ещё нет, они только в плане (docs/LESSONS_PLAN.md, «Модули 8–11»). В словаре — чтобы
 * готовый урок мог показать их «магией» (`magic`, `Form`), а тест — узнать их метки. Сделан урок — понятия переезжают в
 * [Concepts].
 */
object PlannedConcepts {
    private val registered = mutableListOf<Concept>()

    val all: List<Concept> get() = registered

    private fun concept(title: String, vararg needs: Concept, markers: List<Regex> = emptyList()) =
        Concept(title, needs.toList(), emptyList(), markers).also { registered += it }

    // 8. Общие данные
    val sharedState = concept("общее изменяемое состояние", race, markers = listOf(stem("общее состояние")))
    val mutex = concept("Mutex", sharedState, suspendFunction, markers = listOf(api("Mutex"), api("withLock")))
    val atomic = concept("atomic", sharedState, markers = listOf(Regex("""\bAtomic\w+""")))
    val confinement = concept("один поток", sharedState, limitedParallelism, markers = listOf(stem("неизменяем")))

    // 9. Flow
    val flow = concept(
        "Flow",
        suspendFunction,
        coroutine,
        markers = listOf(api("Flow"), api("flow"), api("collect"), api("emit")),
    )
    val flowOperators = concept("операторы Flow", flow, markers = listOf(api("onEach")))
    val flowOn = concept("flowOn", flow, dispatcher, coroutineContext, markers = listOf(api("flowOn")))
    val backpressure = concept(
        "медленный коллектор",
        flow,
        markers = listOf(api("buffer"), api("conflate"), api("collectLatest")),
    )
    val debounce = concept("debounce", flowOperators, delay, markers = listOf(api("debounce"), api("sample")))
    val combining = concept(
        "комбинирование Flow",
        flowOperators,
        markers = listOf(api("combine"), api("zip"), api("flatMapLatest")),
    )
    val flowErrors = concept("ошибки Flow", flow, errorPropagation, markers = listOf(api("retry"), api("retryWhen")))
    val stateFlow = concept("StateFlow", flow, markers = listOf(api("StateFlow"), api("MutableStateFlow")))
    val sharedFlow = concept(
        "SharedFlow",
        stateFlow,
        scope,
        markers = listOf(api("SharedFlow"), api("stateIn"), api("shareIn")),
    )
    val callbackFlow = concept("callbackFlow", flow, callback, markers = listOf(api("callbackFlow"), api("awaitClose")))

    // 10. Android
    val repeatOnLifecycle =
        concept("repeatOnLifecycle", lifecycleScope, flow, markers = listOf(api("repeatOnLifecycle")))
    val workManager = concept("WorkManager", coroutine, markers = listOf(api("WorkManager"), api("CoroutineWorker")))

    // 11. Тестирование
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
