package shkurko.lab.coroutines.lessons.l01_suspend

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.ExperimentAction
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 1: опыты для экрана. Что изучаем — в Suspend.kt.

object SuspendLesson : Lesson(
    number = 1,
    title = "suspend и Continuation",
    summary = "Приостановка ≠ блокировка. Continuation — \"закладка\", с которой корутина продолжит работу. " +
        "Как превратить колбэк в suspend-функцию.",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        val doorbell = Doorbell()

        listOf(
            Scenario(
                id = "delay-not-blocking",
                title = "delay не блокирует",
                description = "Три корутины на ОДНОМ фоновом потоке worker, " +
                    "каждая делает delay(1.seconds). " +
                    "Они \"спят\" одновременно, всё займёт ~1 с: " +
                    "пока корутина приостановлена, поток свободен и берёт следующую.",
            ) {
                repeat(3) { i ->
                    val name = CoroutineName("C${i + 1}")
                    scope.launch(worker + name) {
                        watch()
                        log("начала, сейчас вызову delay")
                        pause(1000)
                        log("проснулась")
                    }
                }
            },

            Scenario(
                id = "thread-sleep-blocks",
                title = "sleep держит поток",
                description = "То же на том же worker, но вместо delay — Thread.sleep(1000): " +
                    "поток занят и не может взять следующую корутину. " +
                    "Они идут по очереди, всё займёт ~3 с. Штриховка = поток заблокирован. " +
                    "UI не мёрзнет — заблокирован worker, а не main.",
            ) {
                repeat(3) { i ->
                    val name = CoroutineName("C${i + 1}")
                    scope.launch(worker + name) {
                        watch()
                        log("начала, вызываю Thread.sleep")
                        blockThread(1000)
                        log("закончила")
                    }
                }
            },

            Scenario(
                id = "sleep-freezes-main",
                title = "Thread.sleep на main",
                description = "Thread.sleep(2000) прямо на main. Пульс над таймлайном стоит, " +
                    "кнопки не нажимаются — так выглядит зависший UI. " +
                    "Таймлайн появится, только когда main освободится: рисовать его тоже некому.",
            ) {
                scope.launch(CoroutineName("main-sleep")) {
                    watch()
                    log("вызываю Thread.sleep на main")
                    blockThread(2000)
                    log("main снова свободен")
                }
            },

            Scenario(
                id = "suspend-not-background",
                title = "suspend — не фон",
                description = "Слово suspend НЕ переносит код в фон. Эта suspend-функция считает 2 с прямо на main — " +
                    "интерфейс зависает. suspend лишь РАЗРЕШАЕТ функции приостанавливаться.",
            ) {
                scope.launch(CoroutineName("heavy")) {
                    watch()
                    log("вызываю heavyCalculation() на main…")
                    heavyCalculation()
                    log("готово")
                }
            },

            Scenario(
                id = "with-context-fix",
                title = "Фикс: withContext",
                description = "Та же работа, но внутри withContext(Dispatchers.Default). Корутина переезжает " +
                    "на фоновый поток (смотри имя потока под названием дорожки), а потом возвращается на main. " +
                    "UI не зависает.",
            ) {
                scope.launch(CoroutineName("heavy")) {
                    watch()
                    log("вызываю heavyCalculationSafe()")
                    heavyCalculationSafe()
                    log("снова на main, показываю результат")
                }
            },

            Scenario(
                id = "doorbell",
                title = "Звонок: Continuation",
                description =
                    "«Ждать звонка»: suspendCoroutine отдаёт блоку продолжение (Continuation), блок кладёт " +
                        "его в поле и выходит — корутина приостановлена, поток свободен. «Позвонить»: resume, " +
                        "и корутина продолжается прямо внутри него.\n" +
                        "«Отменить всё» во время ожидания не поможет: suspendCoroutine не отменяется.",
                actions = listOf(
                    ExperimentAction("Ждать звонка") {
                        scope.launch(CoroutineName("guest-waiter")) {
                            watch()
                            log("жду гостя (suspendCoroutine)…")
                            val guest = suspended("suspendCoroutine") { doorbell.awaitGuest() }
                            log("пришёл: $guest")
                            pause(800, "встречаю гостя")
                            log("готово")
                        }
                    },
                    ExperimentAction("Позвонить") {
                        logPlain("ring(): до resume")
                        if (doorbell.ring("Курьер")) {
                            logPlain("ring(): после resume")
                        } else {
                            logPlain("ring(): никто не ждал")
                        }
                    },
                ),
            ),

            Scenario(
                id = "callback-to-suspend",
                title = "Колбэк → suspend",
                description = "Старый API отвечает через 2 с в колбэке на своём потоке \"legacy-api\". " +
                    "Обёртка loadAwait() на suspendCancellableCoroutine превращает колбэк в обычный вызов. " +
                    "В логе: ответ пришёл на legacy-api, а resume вернул корутину на main — " +
                    "смотри поток у строк.",
            ) {
                val api = LegacyWeatherApi(2000) { logPlain(it) }
                scope.launch(CoroutineName("weather")) {
                    watch()
                    log("запрашиваю погоду")
                    val weather = suspended("loadAwait") { api.loadAwait("Томск") }
                    log("$weather — и я снова на main")
                }
            },

            Scenario(
                id = "callback-cancel",
                title = "Отмена колбэка",
                description = "Запрос на 3 с, но через 1 с корутину отменяют. Благодаря suspendCancellableCoroutine " +
                    "она завершается сразу, а invokeOnCancellation прерывает и сам запрос (лог \"запрос прерван\").",
            ) {
                val api = LegacyWeatherApi(3000) { logPlain(it) }
                val job = scope.launch(CoroutineName("query")) {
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
                id = "threads-1000",
                title = "1000 потоков",
                description =
                    "1000 настоящих потоков, каждый спит 1 с. Спящий поток не занимает ядро — ядра делят " +
                        "время между потоками. Цена потока — память под стек и время создания: в логе " +
                        "сколько стало потоков, памяти и сколько ушло на запуск. Ждём на IO, чтобы не " +
                        "морозить экран. Потом сравни с \"1000 корутин\".",
            ) {
                scope.launch(CoroutineName("1000 потоков")) {
                    watch()
                    log("создаю 1000 потоков…")
                    val res = suspended("withContext(IO): ждём потоки") {
                        withContext(Dispatchers.IO) {
                            spawnThreads(1000, waitMs = 1000)
                        }
                    }
                    logReport(res)
                }
            },

            Scenario(
                id = "coroutines-1000",
                title = "1000 корутин",
                description =
                    "То же корутинами: 1000 штук с delay(1.seconds) на Default. " +
                        "Потоков и памяти почти не прибавилось — " +
                        "все корутины обслуживает небольшой пул.\n" +
                        "Время запуска в debug-сборке на эмуляторе не показательно — смотри на потоки и память.",
            ) {
                scope.launch(CoroutineName("1000 корутин")) {
                    watch()
                    log("запускаю 1000 корутин…")
                    val res = suspended("ждём корутины") {
                        withContext(Dispatchers.Default) {
                            spawnCoroutines(1000, waitMs = 1000)
                        }
                    }
                    logReport(res)
                }
            },

            Scenario(
                id = "coroutines-10000",
                title = "10 000 корутин",
                description = "Корутин в 10 раз больше, чем было потоков, — а потоков в процессе столько же. " +
                    "10 000 потоков — это сотни мегабайт памяти, и телефон может их просто не создать.\n" +
                    "В playground L01 (обычная JVM) 100 000 корутин с delay(1.seconds) укладываются примерно в 1.3 с.",
            ) {
                scope.launch(CoroutineName("10 000 корутин")) {
                    watch()
                    log("запускаю 10 000 корутин…")
                    val res = suspended("ждём корутины") {
                        withContext(Dispatchers.Default) {
                            spawnCoroutines(10_000, waitMs = 1000)
                        }
                    }
                    logReport(res)
                }
            },
        )
    }

    /** Помечена suspend, но НИГДЕ не приостанавливается — просто нагружает текущий поток. */
    private suspend fun Tracer.heavyCalculation() {
        cpuWork(2000)
    }

    /** Правильный вариант: функция сама решает, где ей работать (main-safe функция). */
    private suspend fun Tracer.heavyCalculationSafe() =
        withContext(Dispatchers.Default) {
            log("считаю на фоне")
            cpuWork(2000)
        }
}
