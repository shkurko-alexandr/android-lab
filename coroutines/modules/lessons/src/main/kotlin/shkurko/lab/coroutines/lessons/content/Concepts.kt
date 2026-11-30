package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Concept
import shkurko.lab.coroutines.lessons.model.api
import shkurko.lab.coroutines.lessons.model.stem

/**
 * Понятия готовых уроков. Понятие ссылается только на объявленные выше — граф без циклов получается сам; поэтому
 * диспетчеры объявлены до контекста, хотя урок о контексте раньше. Понятия уроков из плана — в [PlannedConcepts].
 */
object Concepts {
    private val registered = mutableListOf<Concept>()

    /** Все понятия словаря — по ним тест ищет метки. */
    val all: List<Concept> get() = registered

    private fun concept(
        title: String,
        vararg needs: Concept,
        later: List<Concept> = emptyList(),
        markers: List<Regex> = emptyList(),
        companionOf: Concept? = null,
    ) = Concept(title, needs.toList(), later, markers, companionOf).also { registered += it }

    // Модуль 0. Зачем асинхронность
    val mainThread = concept("главный поток", markers = listOf(stem("главный поток"), stem("главном поток")))
    val frame = concept("кадр", mainThread, companionOf = mainThread, markers = listOf(stem("кадр")))
    val jank = concept("jank", frame, markers = listOf(stem("jank")))
    val anr = concept("ANR", mainThread, markers = listOf(api("ANR")))
    val blockingCall = concept("блокирующий вызов", mainThread, markers = listOf(stem("блокирующ"), api("sleep")))
    val thread = concept(
        "поток",
        mainThread,
        companionOf = blockingCall,
        markers = listOf(Regex("""\bThread\s*[.(]"""), Regex("""\bthread\s*[({]""")),
    )
    val ioBound = concept("I/O-bound", blockingCall, markers = listOf(stem("I/O-bound")))
    val cpuBound = concept("CPU-bound", thread, companionOf = ioBound, markers = listOf(stem("CPU-bound")))
    val threadPool = concept("пул потоков", thread, cpuBound, markers = listOf(stem("пул поток"), stem("пула поток")))
    val backgroundThread = concept("фоновый поток", thread, mainThread, markers = listOf(stem("фонов")))
    val runOnUiThread = concept("runOnUiThread", backgroundThread, markers = listOf(api("runOnUiThread")))
    val callback = concept("колбэк", backgroundThread, markers = listOf(stem("колбэк"), stem("callback")))

    // Модуль 1. Первая корутина
    val coroutine = concept("корутина", thread, blockingCall, callback, markers = listOf(stem("корутин")))
    val scope = concept("scope", coroutine, markers = listOf(api("scope"), api("CoroutineScope")))
    val launch = concept("launch", coroutine, scope, markers = listOf(api("launch")))
    val suspendFunction = concept("suspend-функция", coroutine, markers = listOf(api("suspend")))
    val delay = concept(
        "delay",
        suspendFunction,
        blockingCall,
        companionOf = suspendFunction,
        markers = listOf(api("delay")),
    )
    val runBlocking = concept("runBlocking", launch, blockingCall, mainThread, markers = listOf(api("runBlocking")))

    // Модуль 2. Запуск и ожидание
    val job = concept("Job", launch, markers = listOf(api("Job"), api("isActive"), api("isCompleted")))
    val join = concept("join", job, companionOf = job, markers = listOf(api("join")))
    val cancel = concept("cancel", job, companionOf = job, markers = listOf(api("cancel")))
    val childCoroutine = concept("дочерняя корутина", job, scope, markers = listOf(stem("дочерн"), stem("родител")))
    val async = concept("async", launch, job, markers = listOf(api("async")))
    val deferred = concept("Deferred", async, companionOf = async, markers = listOf(api("Deferred")))
    val await = concept("await", deferred, companionOf = async, markers = listOf(api("await"), api("awaitAll")))
    val viewModelScope = concept("viewModelScope", scope, cancel, markers = listOf(api("viewModelScope")))
    val lifecycleScope = concept("lifecycleScope", scope, cancel, markers = listOf(api("lifecycleScope")))
    val coroutineScope =
        concept("coroutineScope", scope, childCoroutine, suspendFunction, markers = listOf(api("coroutineScope")))

    // Диспетчеры — до контекста: контекст ссылается на них вперёд ([Concept.later])
    val dispatcher =
        concept("диспетчер", coroutine, threadPool, markers = listOf(stem("диспетчер"), api("Dispatchers")))
    val dispatchersDefault =
        concept("Dispatchers.Default", dispatcher, cpuBound, companionOf = dispatcher, markers = listOf(api("Default")))
    val dispatchersIo =
        concept("Dispatchers.IO", dispatcher, ioBound, companionOf = dispatcher, markers = listOf(api("IO")))
    val dispatchersMain = concept(
        "Dispatchers.Main",
        dispatcher,
        mainThread,
        companionOf = dispatcher,
        markers = listOf(api("Dispatchers.Main")),
    )

    // Модуль 3. Контекст корутины
    val coroutineContext = concept(
        "CoroutineContext",
        job,
        later = listOf(dispatcher),
        markers = listOf(stem("контекст"), api("CoroutineContext"), api("coroutineContext")),
    )
    val coroutineName = concept(
        "CoroutineName",
        coroutineContext,
        companionOf = coroutineContext,
        markers = listOf(api("CoroutineName")),
    )
    val contextInheritance = concept(
        "наследование контекста",
        coroutineContext,
        childCoroutine,
        markers = listOf(stem("наслед"), stem("унаслед")),
    )

    // Модуль 4. Потоки и диспетчеры
    val withContext =
        concept("withContext", coroutineContext, dispatcher, suspendFunction, markers = listOf(api("withContext")))
    val mainSafe = concept("main-safe", withContext, mainThread, markers = listOf(stem("main-safe")))
    val limitedParallelism = concept(
        "limitedParallelism",
        dispatcher,
        dispatchersIo,
        blockingCall,
        markers = listOf(api("limitedParallelism")),
    )
    val semaphore = concept("Semaphore", suspendFunction, launch, markers = listOf(api("Semaphore")))

    // Модуль 5. Отмена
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

    // Модуль 6. Ошибки
    val errorPropagation = concept("ошибка идёт вверх", coroutineTree, markers = listOf(stem("ошибка идёт вверх")))
    val asyncErrors = concept("ошибка в async", async, errorPropagation)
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

    // Модуль 7. Под капотом
    val continuation = concept(
        "Continuation",
        suspendFunction,
        markers = listOf(api("Continuation"), api("resume"), stem("точк приостановки")),
    )
    val suspendCoroutine = concept(
        "suspendCoroutine",
        continuation,
        companionOf = continuation,
        markers = listOf(api("suspendCoroutine")),
    )
    val suspendCancellable = concept(
        "suspendCancellableCoroutine",
        suspendCoroutine,
        callback,
        cancel,
        markers = listOf(api("suspendCancellableCoroutine"), api("invokeOnCancellation")),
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

    // Модуль 8. Общие данные
    val sharedState =
        concept("общее изменяемое состояние", coroutine, thread, markers = listOf(stem("общее состояние")))
    val race = concept("гонка", sharedState, companionOf = sharedState, markers = listOf(stem("гонк"), stem("race")))
    val mutex = concept("Mutex", sharedState, suspendFunction, markers = listOf(api("Mutex"), api("withLock")))
    val atomic = concept("atomic", sharedState, markers = listOf(Regex("""\bAtomic\w+""")))
    val confinement = concept("один поток", sharedState, limitedParallelism, markers = listOf(stem("confinement")))
    val immutableData = concept("неизменяемые данные", sharedState, markers = listOf(stem("неизменяем")))

    // Модуль 9. Flow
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
    val stateFlow = concept(
        "StateFlow",
        flow,
        scope,
        markers = listOf(api("StateFlow"), api("stateIn")),
    )
    val mutableStateFlow = concept(
        "MutableStateFlow и update",
        stateFlow,
        race,
        markers = listOf(api("MutableStateFlow"), api("asStateFlow")),
    )
    val sharedFlow = concept(
        "SharedFlow",
        stateFlow,
        scope,
        markers = listOf(api("SharedFlow"), api("shareIn")),
    )
    val callbackFlow = concept("callbackFlow", flow, callback, markers = listOf(api("callbackFlow"), api("awaitClose")))

    // Модуль 11. Каналы
    val channel = concept(
        "Channel",
        launch,
        suspendFunction,
        markers = listOf(api("Channel"), api("receive"), api("receiveAsFlow")),
    )
    val produce = concept("produce", channel, scope, markers = listOf(api("produce")))
    val fanOut = concept("fan-out", channel, markers = listOf(stem("fan-out")))
    val select = concept("select", channel, markers = listOf(api("select"), api("onReceive")))
    val channelFlow = concept("channelFlow", flow, channel, launch, markers = listOf(api("channelFlow")))

    // Модуль 12. Android
    val repeatOnLifecycle =
        concept("repeatOnLifecycle", lifecycleScope, flow, markers = listOf(api("repeatOnLifecycle")))

    // Модуль 13. Android: фон и Compose
    val workManager = concept("WorkManager", coroutine, markers = listOf(api("WorkManager"), api("CoroutineWorker")))
    val launchedEffect = concept("LaunchedEffect", launch, scope, markers = listOf(api("LaunchedEffect")))
    val rememberCoroutineScope = concept(
        "rememberCoroutineScope",
        launchedEffect,
        markers = listOf(api("rememberCoroutineScope")),
    )

    // Модуль 14. Тестирование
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
