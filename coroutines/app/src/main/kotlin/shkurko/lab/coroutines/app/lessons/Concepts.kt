package shkurko.lab.coroutines.app.lessons

/**
 * Понятие курса — узел графа: [needs] — без каких понятий его не объяснить, [markers] — как узнать его в тексте
 * карточки, описании и коде опыта. По меткам `LessonPlanTest` проверяет, что урок опирается только на изученное.
 * Понятие без меток проверяется только по графу.
 */
class Concept(val title: String, val needs: List<Concept>, val markers: List<Regex>) {
    override fun toString(): String = title
}

/** Метка API: идентификатор целиком (`Job`, но не `SupervisorJob`). */
fun api(name: String): Regex = Regex("""(?<![\p{L}\p{N}_])${Regex.escape(name)}(?![\p{L}\p{N}_])""")

/** Метка термина: основа слова в начале слова, без учёта регистра («контекст» → «контекста», «Контекст»). */
fun stem(start: String): Regex = Regex("""(?<![\p{L}\p{N}_])${Regex.escape(start)}""", RegexOption.IGNORE_CASE)

/**
 * Понятия готовых уроков, в порядке введения: понятие ссылается только на объявленные выше — граф без циклов
 * получается сам. Понятия уроков из плана (ещё не сделанных) — в [PlannedConcepts].
 */
object Concepts {
    private val registered = mutableListOf<Concept>()

    /** Все понятия словаря — по ним тест ищет метки. */
    val all: List<Concept> get() = registered

    private fun concept(title: String, vararg needs: Concept, markers: List<Regex> = emptyList()) =
        Concept(title, needs.toList(), markers).also { registered += it }

    // Модуль 0. Зачем асинхронность
    val mainThread = concept("главный поток", markers = listOf(stem("главный поток"), stem("главном поток")))
    val frame = concept("кадр", mainThread, markers = listOf(stem("кадр")))
    val jank = concept("jank", frame, markers = listOf(stem("jank")))
    val anr = concept("ANR", mainThread, markers = listOf(api("ANR")))
    val thread =
        concept("поток", mainThread, markers = listOf(Regex("""\bThread\s*[.(]"""), Regex("""\bthread\s*[({]""")))
    val blockingCall = concept("блокирующий вызов", thread, markers = listOf(stem("блокирующ"), api("sleep")))
    val ioBound = concept("I/O-bound", blockingCall, markers = listOf(stem("I/O-bound")))
    val cpuBound = concept("CPU-bound", thread, markers = listOf(stem("CPU-bound")))
    val threadPool = concept("пул потоков", thread, cpuBound, markers = listOf(stem("пул поток"), stem("пула поток")))
    val backgroundThread = concept("фоновый поток", thread, mainThread, markers = listOf(stem("фонов")))
    val runOnUiThread = concept("runOnUiThread", backgroundThread, markers = listOf(api("runOnUiThread")))
    val callback = concept("колбэк", backgroundThread, markers = listOf(stem("колбэк"), stem("callback")))

    // Модуль 1. Первая корутина
    val coroutine = concept("корутина", thread, blockingCall, callback, markers = listOf(stem("корутин")))
    val scope = concept("scope", coroutine, markers = listOf(api("scope"), api("CoroutineScope")))
    val launch = concept("launch", coroutine, scope, markers = listOf(api("launch")))
    val suspendFunction = concept("suspend-функция", coroutine, markers = listOf(api("suspend")))
    val delay = concept("delay", suspendFunction, blockingCall, markers = listOf(api("delay")))
    val runBlocking = concept("runBlocking", launch, blockingCall, mainThread, markers = listOf(api("runBlocking")))
    val race = concept("гонка", coroutine, delay, thread, markers = listOf(stem("гонк"), stem("race")))

    // Модуль 2. Запуск и ожидание
    val job = concept("Job", launch, markers = listOf(api("Job"), api("isActive"), api("isCompleted")))
    val join = concept("join", job, markers = listOf(api("join")))
    val cancel = concept("cancel", job, markers = listOf(api("cancel")))
    val childCoroutine = concept("дочерняя корутина", job, scope, markers = listOf(stem("дочерн"), stem("родител")))
    val async = concept("async", launch, job, markers = listOf(api("async")))
    val deferred = concept("Deferred", async, markers = listOf(api("Deferred")))
    val await = concept("await", deferred, markers = listOf(api("await"), api("awaitAll")))
    val viewModelScope = concept("viewModelScope", scope, cancel, markers = listOf(api("viewModelScope")))
    val lifecycleScope = concept("lifecycleScope", scope, cancel, markers = listOf(api("lifecycleScope")))
    val coroutineScope =
        concept("coroutineScope", scope, childCoroutine, suspendFunction, markers = listOf(api("coroutineScope")))

    // Модуль 3. Потоки и диспетчеры
    val dispatcher =
        concept("диспетчер", coroutine, threadPool, markers = listOf(stem("диспетчер"), api("Dispatchers")))
    val withContext = concept("withContext", dispatcher, suspendFunction, markers = listOf(api("withContext")))
    val dispatchersDefault = concept("Dispatchers.Default", dispatcher, cpuBound, markers = listOf(api("Default")))
    val dispatchersIo = concept("Dispatchers.IO", dispatcher, ioBound, markers = listOf(api("IO")))
    val mainSafe = concept("main-safe", withContext, mainThread, markers = listOf(stem("main-safe")))
    val dispatchersMain = concept("Dispatchers.Main", dispatcher, mainThread, markers = listOf(api("Dispatchers.Main")))
    val limitedParallelism = concept(
        "limitedParallelism",
        dispatcher,
        dispatchersIo,
        blockingCall,
        markers = listOf(api("limitedParallelism")),
    )
    val semaphore = concept("Semaphore", suspendFunction, launch, markers = listOf(api("Semaphore")))

    // Модуль 4. Контекст корутины
    val coroutineContext = concept(
        "CoroutineContext",
        job,
        dispatcher,
        markers = listOf(stem("контекст"), api("CoroutineContext"), api("coroutineContext")),
    )
    val coroutineName = concept("CoroutineName", coroutineContext, markers = listOf(api("CoroutineName")))
    val contextInheritance = concept(
        "наследование контекста",
        coroutineContext,
        childCoroutine,
        markers = listOf(stem("наслед"), stem("унаслед")),
    )
}
