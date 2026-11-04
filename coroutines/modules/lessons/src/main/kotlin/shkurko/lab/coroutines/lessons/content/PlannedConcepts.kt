package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.content.Concepts.async
import shkurko.lab.coroutines.lessons.content.Concepts.callback
import shkurko.lab.coroutines.lessons.content.Concepts.cancel
import shkurko.lab.coroutines.lessons.content.Concepts.childCoroutine
import shkurko.lab.coroutines.lessons.content.Concepts.coroutine
import shkurko.lab.coroutines.lessons.content.Concepts.coroutineContext
import shkurko.lab.coroutines.lessons.content.Concepts.coroutineScope
import shkurko.lab.coroutines.lessons.content.Concepts.delay
import shkurko.lab.coroutines.lessons.content.Concepts.dispatcher
import shkurko.lab.coroutines.lessons.content.Concepts.dispatchersMain
import shkurko.lab.coroutines.lessons.content.Concepts.job
import shkurko.lab.coroutines.lessons.content.Concepts.lifecycleScope
import shkurko.lab.coroutines.lessons.content.Concepts.limitedParallelism
import shkurko.lab.coroutines.lessons.content.Concepts.race
import shkurko.lab.coroutines.lessons.content.Concepts.runBlocking
import shkurko.lab.coroutines.lessons.content.Concepts.scope
import shkurko.lab.coroutines.lessons.content.Concepts.suspendFunction
import shkurko.lab.coroutines.lessons.content.Concepts.withContext
import shkurko.lab.coroutines.lessons.model.Concept
import shkurko.lab.coroutines.lessons.model.api
import shkurko.lab.coroutines.lessons.model.stem

/**
 * Понятия уроков 14–43 — их ещё нет, они только в плане (docs/LESSONS_PLAN.md, «Модули 5–11»). В словаре — чтобы
 * готовый урок мог показать их «магией» (`magic`, `Form`), а тест — узнать их метки. Сделан урок — понятия переезжают в
 * [Concepts].
 */
object PlannedConcepts {
    private val registered = mutableListOf<Concept>()

    val all: List<Concept> get() = registered

    private fun concept(title: String, vararg needs: Concept, markers: List<Regex> = emptyList()) =
        Concept(title, needs.toList(), emptyList(), markers).also { registered += it }

    // 5. Отмена
    val cooperativeCancellation = concept("кооперативная отмена", cancel, job, markers = listOf(stem("кооператив")))
    val ensureActive = concept("ensureActive", cooperativeCancellation, markers = listOf(api("ensureActive")))
    val cancellationException =
        concept("CancellationException", cooperativeCancellation, markers = listOf(api("CancellationException")))
    val finallyCleanup = concept("чистка в finally", cancellationException, markers = listOf(api("finally")))
    val nonCancellable = concept(
        "NonCancellable",
        finallyCleanup,
        coroutineContext,
        withContext,
        markers = listOf(api("NonCancellable")),
    )
    val timeout = concept(
        "withTimeout",
        cancellationException,
        markers = listOf(api("withTimeout"), api("withTimeoutOrNull")),
    )
    val coroutineTree = concept(
        "дерево корутин",
        childCoroutine,
        cancel,
        coroutineScope,
        markers = listOf(stem("structured concurrency"), stem("структурн")),
    )

    // 6. Ошибки
    val errorPropagation = concept("ошибка идёт вверх", coroutineTree, markers = listOf(stem("ошибка идёт вверх")))
    val asyncErrors = concept("ошибка в await", async, errorPropagation)
    val supervisorJob = concept(
        "SupervisorJob",
        job,
        coroutineContext,
        errorPropagation,
        markers = listOf(api("SupervisorJob"), api("supervisorScope")),
    )
    val exceptionHandler = concept(
        "CoroutineExceptionHandler",
        coroutineContext,
        errorPropagation,
        markers = listOf(api("CoroutineExceptionHandler"), stem("обработчик ошибок")),
    )

    // 7. Под капотом
    val continuation = concept(
        "Continuation",
        suspendFunction,
        markers = listOf(api("Continuation"), api("resume"), stem("точк приостановки")),
    )
    val suspendCancellable = concept(
        "suspendCancellableCoroutine",
        continuation,
        callback,
        cancel,
        markers = listOf(api("suspendCancellableCoroutine"), api("suspendCoroutine")),
    )
    val interceptor = concept(
        "ContinuationInterceptor",
        continuation,
        coroutineContext,
        dispatcher,
        markers = listOf(api("ContinuationInterceptor")),
    )
    val immediate = concept(
        "Main.immediate",
        dispatchersMain,
        interceptor,
        markers = listOf(api("immediate"), api("UNDISPATCHED"), api("CoroutineStart")),
    )
    val threadLocal = concept(
        "ThreadLocal",
        coroutineContext,
        withContext,
        markers = listOf(api("ThreadLocal"), api("asContextElement")),
    )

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
