package shkurko.lab.coroutines.lessons.l01_suspend

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 1: опыты для экрана. Что изучаем — в Suspend.kt.

object SuspendLesson : Lesson(
    number = 1,
    title = "suspend и Continuation",
    summary = "Приостановка ≠ блокировка. Continuation — \"закладка\", с которой корутина продолжит работу. " +
        "Как превратить колбэк в suspend-функцию.",
    sourcePath = "modules/lessons · l01_suspend/",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        val doorbell = Doorbell()

        listOf(
            Scenario(
                title = "delay не блокирует",
                description = "Три корутины запускаются на ОДНОМ main-потоке, каждая делает delay(1500). " +
                    "Они \"спят\" одновременно, всё займёт ~1.5 с, а индикатор main в углу продолжает крутиться. " +
                    "Пока корутина приостановлена, поток свободен.",
            ) {
                repeat(3) { i ->
                    scope.launch(CoroutineName("C${i + 1}")) {
                        watch()
                        log("начала, сейчас вызову delay")
                        pause(1500)
                        log("проснулась")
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
                        watch()
                        log("начала, сейчас вызову Thread.sleep")
                        blockThread(1500)
                        log("закончила")
                    }
                }
            },

            Scenario(
                title = "suspend ≠ фоновый поток",
                description = "Слово suspend НЕ переносит код в фон. Эта suspend-функция считает 2 с прямо на main — " +
                    "интерфейс зависает. suspend лишь РАЗРЕШАЕТ функции приостанавливаться.",
            ) {
                scope.launch(CoroutineName("heavy")) {
                    watch()
                    log("вызываю heavyCalculation() на main…")
                    heavyCalculation(tracer)
                    log("готово")
                }
            },

            Scenario(
                title = "…исправляем через withContext",
                description = "Та же работа, но внутри withContext(Dispatchers.Default). Корутина переезжает " +
                    "на фоновый поток (смотри имя потока под названием дорожки), а потом возвращается на main. " +
                    "UI не зависает.",
            ) {
                scope.launch(CoroutineName("heavy")) {
                    watch()
                    log("вызываю heavyCalculationSafe()")
                    heavyCalculationSafe(tracer)
                    log("снова на main, показываю результат")
                }
            },

            Scenario(
                title = "Continuation: ждём звонка",
                description = "Корутина вызывает suspendCoroutine и отдаёт нам своё продолжение (Continuation). " +
                    "Она висит в приостановке сколько угодно, поток при этом свободен. " +
                    "Теперь выбери сценарий \"Позвонить (resume)\".",
            ) {
                scope.launch(CoroutineName("guest-waiter")) {
                    watch()
                    log("жду гостя (suspendCoroutine)…")
                    val guest = suspended("suspendCoroutine") { doorbell.awaitGuest() }
                    log("пришёл: $guest")
                    pause(800, "встречаю гостя")
                    log("готово")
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
                logPlain("ring(): до resume")
                val someoneWaited = doorbell.ring("Курьер")
                logPlain(if (someoneWaited) "ring(): после resume" else "ring(): никто не ждал")
            },

            Scenario(
                title = "Колбэк → suspend",
                description = "Старый API отвечает через 2 с в колбэке на своём потоке \"legacy-api\". " +
                    "Обёртка loadAwait() на suspendCancellableCoroutine превращает это в обычный вызов " +
                    "val weather = api.loadAwait(…). Корутина продолжает работу на main, а не на \"legacy-api\".",
            ) {
                val api = ThreadWeatherApi(delayMs = 2000, log = tracer::logPlain)
                scope.launch(CoroutineName("weather")) {
                    watch()
                    log("запрашиваю погоду")
                    val weather = suspended("loadAwait") { api.loadAwait("Томск") }
                    log("получил \"$weather\" — и я снова на main")
                }
            },

            Scenario(
                title = "Отмена во время ожидания колбэка",
                description = "Запрос на 3 с, но через 1 с корутину отменяют. Благодаря suspendCancellableCoroutine " +
                    "она завершается сразу, а invokeOnCancellation прерывает и сам запрос (лог \"запрос прерван\").",
            ) {
                val api = ThreadWeatherApi(delayMs = 3000, log = tracer::logPlain)
                val job = scope.launch(CoroutineName("weather")) {
                    watch()
                    log("запрашиваю погоду")
                    val weather = suspended("loadAwait") { api.loadAwait("Томск") }
                    log("получил $weather") // не выполнится
                }
                scope.launch(CoroutineName("canceller")) {
                    watch()
                    pause(1000)
                    log("job.cancel()")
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
                    watch()
                    log("создаю 1000 потоков…")
                    val report = suspended("withContext(IO): ждём потоки") {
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
                    watch()
                    log("запускаю 1000 корутин…")
                    val report = suspended("ждём корутины") {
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
                    watch()
                    log("запускаю 10 000 корутин…")
                    val report = suspended("ждём корутины") {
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
