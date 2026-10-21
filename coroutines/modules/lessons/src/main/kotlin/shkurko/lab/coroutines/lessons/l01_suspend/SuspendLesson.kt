package shkurko.lab.coroutines.lessons.l01_suspend

import java.io.File
import kotlin.concurrent.thread
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// =================================================================================================
// ЛОГИКА (её же проверяют тесты: modules/lessons/src/test/.../l01_suspend/SuspendLessonTest.kt)
// =================================================================================================

/**
 * «Дверной звонок» — самый простой способ «потрогать» Continuation руками.
 *
 * awaitGuest() приостанавливает корутину и СОХРАНЯЕТ её продолжение (Continuation) в поле.
 * ring() вызывает continuation.resume(...) — и корутина продолжается с того же места.
 *
 * Важно: suspendCoroutine НЕ реагирует на отмену (см. сценарий 6). Используется только на main-потоке.
 */
class Doorbell {
    private var waiting: Continuation<String>? = null

    suspend fun awaitGuest(): String = suspendCoroutine { continuation ->
        waiting = continuation // корутина «уснула», а её продолжение лежит у нас в руках
    }

    /** @return false, если никто не ждёт */
    fun ring(guest: String): Boolean {
        val continuation = waiting ?: return false
        waiting = null
        continuation.resume(guest) // «разбудить» корутину и отдать ей значение
        return true
    }
}

/** Отменяемый запрос из «старого» API. */
fun interface Call {
    fun cancel()
}

/** Типичный «старый» API на колбэках — так устроены многие SDK. */
interface LegacyWeatherApi {
    fun load(city: String, onSuccess: (String) -> Unit, onError: (Throwable) -> Unit): Call
}

/**
 * Мост «колбэк → suspend». Это главный приём для интеграции с любым callback-API.
 *
 * suspendCancellableCoroutine (а не suspendCoroutine!):
 *  - корутина отменяется сразу, не дожидаясь колбэка;
 *  - через invokeOnCancellation можно отменить сам запрос.
 */
suspend fun LegacyWeatherApi.loadAwait(city: String): String = suspendCancellableCoroutine { continuation ->
    val call = load(
        city = city,
        onSuccess = { weather -> continuation.resume(weather) },
        onError = { error -> continuation.resumeWithException(error) },
    )
    continuation.invokeOnCancellation { call.cancel() }
}

/** Реализация «старого» API: отвечает из отдельного потока через [delayMs]. */
class ThreadWeatherApi(private val delayMs: Long, private val log: (String) -> Unit = {}) : LegacyWeatherApi {
    override fun load(city: String, onSuccess: (String) -> Unit, onError: (Throwable) -> Unit): Call {
        val worker = thread(name = "legacy-api") {
            try {
                Thread.sleep(delayMs)
                log("колбэк вызван на потоке \"${Thread.currentThread().name}\"")
                if (city.isBlank()) onError(IllegalArgumentException("пустой город")) else onSuccess("$city: +18°")
            } catch (_: InterruptedException) {
                log("legacy-api: запрос прерван (call.cancel())")
            }
        }
        return Call { worker.interrupt() }
    }
}

/**
 * Замер «N задач, каждая ждёт [waitMs]»: потоками или корутинами.
 * threads* — сколько потоков было в процессе до старта и сразу после него;
 * memory* — физическая память процесса в МБ (null, если система её не сообщает, например на macOS).
 */
data class SpawnReport(
    val count: Int,
    val startMs: Long,
    val totalMs: Long,
    val threadsBefore: Int,
    val threadsPeak: Int,
    val memoryBeforeMb: Long?,
    val memoryPeakMb: Long?,
)

/** Сколько потоков сейчас живёт в процессе (включая системные). */
fun liveThreadCount(): Int = Thread.getAllStackTraces().size

/**
 * Физическая память процесса — RSS (VmRSS из /proc/self/status, Linux и Android).
 * Виртуальную (VmSize) не берём: потоки резервируют в ней гигабайты адресов, но это не реальная память.
 */
fun residentMemoryMb(): Long? = runCatching {
    File("/proc/self/status").readLines()
        .first { it.startsWith("VmRSS:") }
        .filter(Char::isDigit).toLong() / 1024
}.getOrNull()

/**
 * [count] настоящих потоков, каждый спит [waitMs].
 * БЛОКИРУЮЩАЯ функция (join ждёт потоки) — вызывать только не на main, например в withContext(IO).
 */
fun spawnThreads(count: Int, waitMs: Long): SpawnReport = measureSpawn(
    count,
    start = { List(count) { thread { Thread.sleep(waitMs) } } },
    await = { it.forEach(Thread::join) },
)

/** [count] корутин, каждая делает delay([waitMs]). Работают на диспетчере вызывающего. */
suspend fun spawnCoroutines(count: Int, waitMs: Long): SpawnReport = coroutineScope {
    measureSpawn(count, start = { List(count) { launch { delay(waitMs) } } }, await = { it.joinAll() })
}

/** Общая часть замера: запустить задачи, снять показатели на пике, дождаться окончания. */
private inline fun <T> measureSpawn(count: Int, start: () -> T, await: (T) -> Unit): SpawnReport {
    val threadsBefore = liveThreadCount()
    val memoryBefore = residentMemoryMb()
    val startedAt = System.nanoTime()
    val tasks = start()
    val startMs = (System.nanoTime() - startedAt) / 1_000_000
    val threadsPeak = liveThreadCount()
    val memoryPeak = residentMemoryMb()
    await(tasks)
    val totalMs = (System.nanoTime() - startedAt) / 1_000_000
    return SpawnReport(count, startMs, totalMs, threadsBefore, threadsPeak, memoryBefore, memoryPeak)
}

// =================================================================================================
// СЦЕНАРИИ ДЛЯ ЭКРАНА
// =================================================================================================

object SuspendLesson : Lesson(
    number = 1,
    title = "suspend и Continuation",
    summary = "Приостановка ≠ блокировка. Continuation — \"закладка\", с которой корутина продолжит работу. " +
        "Как превратить колбэк в suspend-функцию.",
    sourcePath = "modules/lessons · l01_suspend/",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> {
        val doorbell = Doorbell()

        return listOf(
            Scenario(
                title = "delay не блокирует",
                description = "Три корутины запускаются на ОДНОМ main-потоке, каждая делает delay(1500). " +
                    "Они \"спят\" одновременно, всё займёт ~1.5 с, а индикатор main в углу продолжает крутиться. " +
                    "Пока корутина приостановлена, поток свободен.",
            ) {
                repeat(3) { i ->
                    scope.launch(CoroutineName("C${i + 1}")) {
                        tracer.watch()
                        tracer.log("начала, сейчас вызову delay")
                        tracer.pause(1500)
                        tracer.log("проснулась")
                    }
                }
            },

            Scenario(
                title = "Thread.sleep блокирует",
                description = "То же самое, но вместо delay — Thread.sleep(1500). " +
                    "Поток main занят: корутины идут строго по очереди (~4.5 с), индикатор замер, UI не отвечает. " +
                    "Оранжевый цвет = поток заблокирован.",
            ) {
                repeat(3) { i ->
                    scope.launch(CoroutineName("C${i + 1}")) {
                        tracer.watch()
                        tracer.log("начала, сейчас вызову Thread.sleep")
                        tracer.blockThread(1500)
                        tracer.log("закончила")
                    }
                }
            },

            Scenario(
                title = "suspend ≠ фоновый поток",
                description = "Слово suspend НЕ переносит код в фон. Эта suspend-функция считает 2 с прямо на main — " +
                    "интерфейс зависает. suspend лишь РАЗРЕШАЕТ функции приостанавливаться.",
            ) {
                scope.launch(CoroutineName("heavy")) {
                    tracer.watch()
                    tracer.log("вызываю heavyCalculation() на main…")
                    heavyCalculation(tracer)
                    tracer.log("готово")
                }
            },

            Scenario(
                title = "…исправляем через withContext",
                description = "Та же работа, но внутри withContext(Dispatchers.Default). Корутина переезжает " +
                    "на фоновый поток (смотри имя потока под названием дорожки), а потом возвращается на main. " +
                    "UI не зависает.",
            ) {
                scope.launch(CoroutineName("heavy")) {
                    tracer.watch()
                    tracer.log("вызываю heavyCalculationSafe()")
                    heavyCalculationSafe(tracer)
                    tracer.log("снова на main, показываю результат")
                }
            },

            Scenario(
                title = "Continuation: ждём звонка",
                description = "Корутина вызывает suspendCoroutine и отдаёт нам своё продолжение (Continuation). " +
                    "Она висит в приостановке сколько угодно, поток при этом свободен. " +
                    "Теперь выбери сценарий \"Позвонить (resume)\".",
            ) {
                scope.launch(CoroutineName("guest-waiter")) {
                    tracer.watch()
                    tracer.log("жду гостя (suspendCoroutine)…")
                    val guest = tracer.suspended("suspendCoroutine") { doorbell.awaitGuest() }
                    tracer.log("пришёл: $guest")
                    tracer.pause(800, "встречаю гостя")
                    tracer.log("готово")
                }
            },

            Scenario(
                title = "Позвонить (resume)",
                clearTrace = false,
                description =
                    "Вызываем continuation.resume(\"Курьер\"). Смотри порядок в логе: корутина продолжается " +
                        "ПРЯМО ВНУТРИ вызова resume (мы уже на main, а Main.immediate не откладывает выполнение), " +
                        "и только на ближайшей приостановке управление возвращается к нам.\n" +
                        "Попробуй ещё: запусти \"ждём звонка\", нажми \"Отменить всё\" — корутина застрянет в ⊘ " +
                        "(suspendCoroutine не умеет отменяться!). Потом позвони — она очнётся и тут же отменится.",
            ) {
                tracer.logPlain("ring(): до resume")
                val someoneWaited = doorbell.ring("Курьер")
                tracer.logPlain(if (someoneWaited) "ring(): после resume" else "ring(): никто не ждал")
            },

            Scenario(
                title = "Колбэк → suspend",
                description = "Старый API отвечает через 2 с в колбэке на своём потоке \"legacy-api\". " +
                    "Обёртка loadAwait() на suspendCancellableCoroutine превращает это в обычный вызов " +
                    "val weather = api.loadAwait(…). Корутина продолжает работу на main, а не на \"legacy-api\".",
            ) {
                val api = ThreadWeatherApi(delayMs = 2000, log = tracer::logPlain)
                scope.launch(CoroutineName("weather")) {
                    tracer.watch()
                    tracer.log("запрашиваю погоду")
                    val weather = tracer.suspended("loadAwait") { api.loadAwait("Томск") }
                    tracer.log("получил \"$weather\" — и я снова на main")
                }
            },

            Scenario(
                title = "Отмена во время ожидания колбэка",
                description = "Запрос на 3 с, но через 1 с корутину отменяют. Благодаря suspendCancellableCoroutine " +
                    "она завершается сразу, а invokeOnCancellation прерывает и сам запрос (лог \"запрос прерван\").",
            ) {
                val api = ThreadWeatherApi(delayMs = 3000, log = tracer::logPlain)
                val job = scope.launch(CoroutineName("weather")) {
                    tracer.watch()
                    tracer.log("запрашиваю погоду")
                    val weather = tracer.suspended("loadAwait") { api.loadAwait("Томск") }
                    tracer.log("получил $weather") // не выполнится
                }
                scope.launch(CoroutineName("canceller")) {
                    tracer.watch()
                    tracer.pause(1000)
                    tracer.log("job.cancel()")
                    job.cancel()
                }
            },

            Scenario(
                title = "1000 потоков",
                description =
                    "Создаём 1000 настоящих потоков, каждый спит 1 с (на Dispatchers.IO, чтобы не морозить экран). " +
                        "Смотри в логе:\n" +
                        "• потоки: сколько их стало в процессе;\n" +
                        "• память: реально занятая (RSS) — у каждого потока свой стек и служебные структуры;\n" +
                        "• запуск: сколько ушло только на создание.\n" +
                        "Потом сравни с \"1000 корутин\".",
            ) {
                scope.launch(CoroutineName("1000 потоков")) {
                    tracer.watch()
                    tracer.log("создаю 1000 потоков…")
                    val report = tracer.suspended("withContext(IO): ждём потоки") {
                        withContext(Dispatchers.IO) { spawnThreads(count = 1000, waitMs = 1000) }
                    }
                    logReport(tracer, report)
                }
            },

            Scenario(
                title = "1000 корутин",
                description =
                    "То же самое корутинами: 1000 корутин, каждая делает delay(1000), на Dispatchers.Default. " +
                        "Сравни с \"1000 потоков\": число потоков и память почти не растут — " +
                        "все корутины обслуживает небольшой пул.\n" +
                        "Время запуска в debug-сборке на эмуляторе не показательно: код почти не оптимизирован. " +
                        "Главное здесь — потоки и память.",
            ) {
                scope.launch(CoroutineName("1000 корутин")) {
                    tracer.watch()
                    tracer.log("запускаю 1000 корутин…")
                    val report = tracer.suspended("ждём корутины") {
                        withContext(Dispatchers.Default) { spawnCoroutines(count = 1000, waitMs = 1000) }
                    }
                    logReport(tracer, report)
                }
            },

            Scenario(
                title = "10 000 корутин",
                description = "Корутин в 10 раз больше, чем было потоков, — а потоков в процессе столько же. " +
                    "10 000 потоков — это сотни мегабайт памяти, и телефон может их просто не создать.\n" +
                    "В playground L01 (обычная JVM) 100 000 корутин с delay(1000) укладываются примерно в 1.3 с.",
            ) {
                scope.launch(CoroutineName("10 000 корутин")) {
                    tracer.watch()
                    tracer.log("запускаю 10 000 корутин…")
                    val report = tracer.suspended("ждём корутины") {
                        withContext(Dispatchers.Default) { spawnCoroutines(count = 10_000, waitMs = 1000) }
                    }
                    logReport(tracer, report)
                }
            },
        )
    }

    private suspend fun logReport(tracer: Tracer, report: SpawnReport) {
        tracer.log("потоки: ${report.threadsBefore} → ${report.threadsPeak}")
        if (report.memoryBeforeMb != null && report.memoryPeakMb != null) {
            tracer.log("память: +${report.memoryPeakMb - report.memoryBeforeMb} МБ")
        }
        tracer.log("запуск: ${report.startMs} мс, всего: ${report.totalMs} мс")
    }

    /** Помечена suspend, но НИГДЕ не приостанавливается — просто нагружает текущий поток. */
    private suspend fun heavyCalculation(tracer: Tracer) {
        tracer.cpuWork(2000)
    }

    /** Правильный вариант: функция сама решает, где ей работать (main-safe функция). */
    private suspend fun heavyCalculationSafe(tracer: Tracer) = withContext(Dispatchers.Default) {
        tracer.log("считаю на фоне")
        tracer.cpuWork(2000)
    }
}
