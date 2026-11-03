package shkurko.lab.coroutines.app.lessons

/**
 * Понятие курса — узел графа. [needs] — без чего его не объяснить: введено раньше. [later] — второстепенное, на
 * что понятие может сослаться вперёд, пояснив на месте «зачем» (контекст → диспетчер: «уведёт на фоновый поток,
 * подробнее — в модуле 4»). [markers] — как узнать понятие в тексте карточки, описании и коде опыта.
 * Правила — docs/LESSONS.md, проверяет `LessonConceptsTest`.
 */
class Concept(val title: String, val needs: List<Concept>, val later: List<Concept>, val markers: List<Regex>) {
    override fun toString(): String = title
}

/**
 * Форма — как понятие встречается до своего урока, «магия»: урок, где форма впервые появляется, поясняет на месте,
 * зачем она, а механику оставляет на потом; дальше форма знакома. [pattern] — где форма в тексте: каждое вхождение
 * понятия должно лежать внутри неё; `null` — понятие знакомо по имени, в любом виде. Одна форма может прикрыть
 * несколько понятий одним пояснением (мост из колбэка — Continuation и suspendCancellableCoroutine).
 */
class Form(val title: String, val concepts: List<Concept>, val pattern: Regex? = null) {
    override fun toString(): String = title
}

/** Понятие знакомо по имени: можно встречать в любом виде, механика — в его уроке. */
fun Concept.byName(): Form = Form(title, listOf(this))

/** Метка API: идентификатор целиком (`Job`, но не `SupervisorJob`). */
fun api(name: String): Regex = Regex("""(?<![\p{L}\p{N}_])${Regex.escape(name)}(?![\p{L}\p{N}_])""")

/** Метка термина: основа слова в начале слова, без учёта регистра («контекст» → «контекста», «Контекст»). */
fun stem(start: String): Regex = Regex("""(?<![\p{L}\p{N}_])${Regex.escape(start)}""", RegexOption.IGNORE_CASE)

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
    ) = Concept(title, needs.toList(), later, markers).also { registered += it }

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

    // Диспетчеры — до контекста: контекст ссылается на них вперёд ([Concept.later])
    val dispatcher =
        concept("диспетчер", coroutine, threadPool, markers = listOf(stem("диспетчер"), api("Dispatchers")))
    val dispatchersDefault = concept("Dispatchers.Default", dispatcher, cpuBound, markers = listOf(api("Default")))
    val dispatchersIo = concept("Dispatchers.IO", dispatcher, ioBound, markers = listOf(api("IO")))
    val dispatchersMain = concept("Dispatchers.Main", dispatcher, mainThread, markers = listOf(api("Dispatchers.Main")))

    // Модуль 3. Контекст корутины
    val coroutineContext = concept(
        "CoroutineContext",
        job,
        later = listOf(dispatcher),
        markers = listOf(stem("контекст"), api("CoroutineContext"), api("coroutineContext")),
    )
    val coroutineName = concept("CoroutineName", coroutineContext, markers = listOf(api("CoroutineName")))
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
}
