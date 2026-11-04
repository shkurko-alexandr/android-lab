package shkurko.lab.coroutines.experiments.l01_suspend

import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 1: опыты для экрана. Что изучаем — в Suspend.kt.

val suspendExperiments = ExperimentTopic(
    number = 1,
    title = "suspend и Continuation",
    summary = "Приостановка ≠ блокировка. Continuation — \"закладка\", с которой корутина продолжит работу. " +
        "Как превратить колбэк в suspend-функцию.",
) {
    with(tracer) {
        val doorbell = Doorbell()

        listOf(
            Experiment(
                id = "delay-not-blocking",
                title = "delay не блокирует",
                logThreads = true,
                description = "Три корутины на ОДНОМ фоновом потоке worker, " +
                    "каждая делает delay(1.seconds). " +
                    "Они \"спят\" одновременно, всё займёт ~1 с: " +
                    "пока корутина приостановлена, поток свободен и берёт следующую.",
                timeline = Timeline(lanes = TimelineLanes.BOTH),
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

            Experiment(
                id = "thread-sleep-blocks",
                title = "sleep держит поток",
                logThreads = true,
                description = "То же на том же worker, но вместо delay — Thread.sleep(1000): " +
                    "поток занят и не может взять следующую корутину. " +
                    "Они идут по очереди, всё займёт ~3 с. Штриховка = поток заблокирован. " +
                    "UI не мёрзнет — заблокирован worker, а не main.",
                timeline = Timeline(startWindow = 4.seconds, lanes = TimelineLanes.BOTH),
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

            Experiment(
                id = "sleep-freezes-main",
                title = "Thread.sleep на main",
                logThreads = true,
                description = "Thread.sleep(2000) прямо на main. Пульс над таймлайном стоит, " +
                    "кнопки не нажимаются — так выглядит зависший UI. " +
                    "Таймлайн появится, только когда main освободится: рисовать его тоже некому.",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("main-sleep")) {
                    watch()
                    log("вызываю Thread.sleep на main")
                    blockThread(2000)
                    log("main снова свободен")
                }
            },

            Experiment(
                id = "suspend-not-background",
                title = "suspend — не фон",
                logThreads = true,
                description = "suspend НЕ переносит код в фон. «На main»: suspend-функция считает 2 с прямо " +
                    "на main — пульс стоит, UI завис. «Через withContext»: та же работа в " +
                    "withContext(Default) — работа уходит на фоновый поток (сверху — его дорожка, main " +
                    "свободен) и возвращается на main.",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
                steps = listOf(
                    ExperimentStep("На main") {
                        scope.launch(CoroutineName("heavy")) {
                            watch()
                            log("вызываю heavyCalculation() на main…")
                            heavyCalculation()
                            log("готово")
                        }
                    },
                    ExperimentStep("Через withContext") {
                        scope.launch(CoroutineName("safe")) {
                            watch()
                            log("вызываю heavyCalculationSafe()")
                            heavyCalculationSafe()
                            log("снова на main, показываю результат")
                        }
                    },
                ),
            ),

            Experiment(
                id = "doorbell",
                title = "Звонок: Continuation",
                description =
                    "«Ждать звонка»: suspendCoroutine отдаёт блоку Continuation, блок кладёт его в поле и выходит — " +
                        "корутина приостановлена. «Позвонить»: resume, и корутина продолжается прямо внутри него. " +
                        "Пока она ждёт, пульс main бежит: ждущая корутина на main поток не занимает (так и " +
                        "во viewModelScope).",
                timeline = Timeline(TimelineMode.CHRONOLOGY, mainPulse = true),
                steps = listOf(
                    ExperimentStep("Ждать звонка") {
                        scope.launch(CoroutineName("guest-waiter")) {
                            watch()
                            log("жду гостя (suspendCoroutine)…")
                            val guest = suspended("suspendCoroutine") { doorbell.awaitGuest() }
                            log("пришёл: $guest")
                            pause(800, "встречаю гостя")
                            log("готово")
                        }
                    },
                    ExperimentStep("Позвонить") {
                        logPlain("ring(): до resume")
                        if (doorbell.ring("Курьер")) {
                            logPlain("ring(): после resume")
                        } else {
                            logPlain("ring(): никто не ждал")
                        }
                    },
                ),
            ),

            Experiment(
                id = "callback-to-suspend",
                title = "Колбэк → suspend",
                logThreads = true,
                description = "Старый API отвечает колбэком на своём потоке legacy-api; loadAwait() на " +
                    "suspendCancellableCoroutine делает из него обычный вызов. Сверху потоки: legacy-api занят " +
                    "ожиданием, main свободен; корутина приостановлена и продолжает на main.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                // поток api — на таймлайне, колбэк — в логе
                val api = LegacyWeatherApi(2000, tracer)
                scope.launch(CoroutineName("weather")) {
                    watch()
                    log("запрашиваю погоду")
                    val weather = suspended("loadAwait") { api.loadAwait("Томск") }
                    log("$weather — и я снова на main")
                }
            },

            Experiment(
                id = "cancel-suspend",
                title = "Отмена и suspend",
                description = "Запрос погоды идёт 3 с, через 1 с — cancel(). «suspendCoroutine»: отмену не " +
                    "слышит — дорожка ждёт в ⊘ до колбэка, код после него выполняется, запрос не прерван. " +
                    "«Cancellable»: suspendCancellableCoroutine — корутина отменена сразу, а " +
                    "invokeOnCancellation прерывает запрос.",
                timeline = Timeline(TimelineMode.COMPARE, startWindow = 4.seconds),
                steps = listOf(
                    ExperimentStep("suspendCoroutine") {
                        val api = LegacyWeatherApi(3000, tracer)
                        val job = scope.launch(CoroutineName("plain")) {
                            watch()
                            val weather = suspended("suspendCoroutine") {
                                api.loadPlain("Томск")
                            }
                            log("получил $weather, хоть и отменена")
                        }
                        scope.launch(CoroutineName("canceller")) {
                            watch()
                            pause(1000)
                            log("job.cancel()")
                            job.cancel()
                        }
                    },
                    ExperimentStep("Cancellable") {
                        val api = LegacyWeatherApi(3000, tracer)
                        val name = CoroutineName("cancellable")
                        val job = scope.launch(name) {
                            watch()
                            val weather = suspended("loadAwait") {
                                api.loadAwait("Томск")
                            }
                            log("получил $weather") // не выполнится
                        }
                        scope.launch(CoroutineName("canceller")) {
                            watch()
                            pause(1000)
                            log("job.cancel()")
                            job.cancel()
                        }
                    },
                ),
            ),

            Experiment(
                id = "callback-error",
                title = "Ошибка колбэка",
                logThreads = true,
                description = "Пустой город — API зовёт onError на своём потоке. Мост передаёт ошибку через " +
                    "resumeWithException: loadAwait бросает её, как обычная функция, и try ловит её на main. " +
                    "Колбэк ошибки превратился в catch.",
                timeline = Timeline(startWindow = 2.seconds, lanes = TimelineLanes.BOTH),
            ) {
                val api = LegacyWeatherApi(1000, tracer)
                scope.launch(CoroutineName("weather")) {
                    watch()
                    try {
                        val weather = suspended("loadAwait") { api.loadAwait("") }
                        log("$weather") // не выполнится
                    } catch (e: IllegalArgumentException) {
                        log("поймал: ${e.message}")
                    }
                }
            },

            Experiment(
                id = "threads-1000",
                title = "Потоки и корутины",
                description = "1000 задач, каждая ждёт 1 с: сначала потоками, потом корутинами. measure — замер: " +
                    "в логе, сколько прибавилось потоков и памяти. Спящий поток не занимает ядро, но стоит стека; " +
                    "корутина на delay — почти ничего. Время в debug на эмуляторе не показательно.",
                timeline = null,
            ) {
                scope.launch(CoroutineName("сравнение")) {
                    watch()
                    measure("1000 потоков") {
                        val threads = List(1000) {
                            thread { Thread.sleep(1000) }
                        }
                        threads.forEach { it.join() }
                    }
                    measure("1000 корутин") {
                        coroutineScope {
                            repeat(1000) {
                                launch { delay(1000) }
                            }
                        }
                    }
                }
            },
        )
    }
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
