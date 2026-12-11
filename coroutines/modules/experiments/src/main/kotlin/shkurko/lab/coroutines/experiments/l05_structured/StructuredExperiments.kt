package shkurko.lab.coroutines.experiments.l05_structured

import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 5: опыты для экрана.

/**
 * В этом уроке нет отдельной «логики»: правила structured concurrency проверяются
 * «тестами-исследованиями» в StructuredConcurrencyTest.kt — открой их после экрана.
 */
@OptIn(DelicateCoroutinesApi::class)
val structuredExperiments = ExperimentTopic(
    number = 5,
    title = "Structured concurrency и Job",
    summary = "Корутины образуют дерево. Родитель ждёт детей, отмена идёт вниз, ошибка — вверх. " +
        "Благодаря этому корутины не \"теряются\" и не утекают.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "parent-waits",
                title = "Родитель ждёт детей",
                description = "Проверим, когда завершается родитель, если его тело кончилось раньше детей. " +
                    "Корутина parent запускает child 1…3 разной длины и сразу доходит до конца тела; " +
                    "`join()` нигде нет. Точки на дорожке — тело корутины закончилось, но сама корутина ещё нет.\n" +
                    "Предскажи: когда в логе появится \"parent завершён\"?",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val parent = scope.launch(name("parent")) {
                    watch()
                    launch(name("child 1")) {
                        watch()
                        pause(1000)
                        log("готов")
                    }
                    launch(name("child 2")) {
                        watch()
                        pause(2000)
                        log("готов")
                    }
                    launch(name("child 3")) {
                        watch()
                        pause(3000)
                        log("готов")
                    }
                    log("тело родителя закончилось")
                    bodyFinished()
                }
                parent.invokeOnCompletion {
                    logPlain("parent завершён")
                }
            },

            Experiment(
                id = "close-screen",
                title = "Закрыть экран",
                description = "Проверим, что станет с корутинами, когда отменяют их scope. `screenScope` — scope " +
                    "экрана, в нём три загрузки load-1…load-3. Посреди загрузок корутина user закрывает экран: " +
                    "`screenScope.cancel()`.\n" +
                    "Предскажи: загрузки доработают или остановятся?",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                repeat(3) { i ->
                    screenScope.launch(name("load", i)) {
                        watch()
                        pause(3000)
                        log("готово")
                    }
                }
                scope.launch(name("user")) {
                    watch()
                    pause(1000)
                    log("закрыл экран")
                    screenScope.cancel()
                }
            },

            Experiment(
                id = "cancel-down",
                title = "Две отмены в дереве",
                description =
                    "Сравним, кого задевает отмена ребёнка и отмена родителя. Корутина экрана editor запускает " +
                        "отправку upload и фильтр filter. В варианте «ребёнок» editor отменяет только upload, " +
                        "в варианте «родитель» человек user закрывает экран — отменяет editor.\n" +
                        "Предскажи: кто остановится в каждом варианте?",
                timeline = Timeline(startWindow = 5.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("ребёнок") {
                        scope.launch(name("editor")) {
                            watch()
                            val upload = launch(name("upload")) {
                                watch()
                                pause(3000)
                            }
                            launch(name("filter")) {
                                watch()
                                pause(3000)
                            }
                            pause(1000)
                            log("отменяю upload")
                            upload.cancel()
                            bodyFinished()
                        }
                    },
                    ExperimentStep("родитель") {
                        val editor = scope.launch(name("editor")) {
                            watch()
                            launch(name("upload")) {
                                watch()
                                pause(3000)
                            }
                            launch(name("filter")) {
                                watch()
                                pause(3000)
                            }
                            bodyFinished()
                        }
                        scope.launch(name("user")) {
                            watch()
                            pause(1000)
                            log("закрыл экран")
                            editor.cancel()
                        }
                    },
                ),
            ),

            Experiment(
                id = "error-up",
                title = "Отправка и черновик",
                description =
                    "Редактор фото. Корутина экрана editor запустила отправку upload и сохранение черновика " +
                        "draft. Через секунду отправка упадёт: нет сети. Проверяем, кого заденет ошибка. В логе 💥" +
                        " — корутина упала, красная строка «КРАШ» — упало приложение. Что будет с каждой из трёх?" +
                        " Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(name("editor")) {
                    watch()
                    launch(name("upload")) {
                        watch()
                        pause(1000, "api.upload")
                        throw IOException("сеть пропала")
                    }
                    launch(name("draft")) {
                        watch()
                        pause(2000, "drafts.save") // в базу
                        log("черновик сохранён")
                    }
                    bodyFinished()
                }
            },

            Experiment(
                id = "supervisor-job",
                title = "SupervisorJob",
                description =
                    "Как в «Ошибка идёт вверх»: \"child B\" падает, но родитель — scope с SupervisorJob. " +
                        "Ошибка ребёнка НЕ отменяет соседей и родителя. Так устроены viewModelScope и " +
                        "lifecycleScope. Подробно — в уроке 7.",
                timeline = Timeline(startWindow = 3.seconds, logEnds = true),
            ) {
                val parentJob = scope.coroutineContext[Job]
                val supervisor = CoroutineScope(
                    scope.coroutineContext +
                        SupervisorJob(parentJob),
                )
                supervisor.launch(CoroutineName("child A")) {
                    watch()
                    pause(2000)
                }
                supervisor.launch(CoroutineName("child B")) {
                    watch()
                    pause(800)
                    throw IOException("сеть упала")
                }
                supervisor.launch(CoroutineName("child C")) {
                    watch()
                    pause(2000)
                }
            },
            Experiment(
                id = "child-cancel",
                title = "Отмена ребёнка",
                description = "Отменяем только \"child B\". Отмена (в отличие от ошибки) НЕ идёт вверх: " +
                    "родитель и брат продолжают работу.",
                timeline = Timeline(startWindow = 3.seconds, logEnds = true),
            ) {
                scope.launch(CoroutineName("parent")) {
                    watch()
                    launch(CoroutineName("child A")) {
                        watch()
                        pause(2500)
                    }
                    val b = launch(CoroutineName("child B")) {
                        watch()
                        pause(2500)
                    }
                    pause(800)
                    log("b.cancel()")
                    b.cancel()
                    bodyFinished()
                }
            },

            Experiment(
                id = "job-states",
                title = "Состояния Job",
                description = "New → Active → Completing → Completed, при отмене — Cancelling → Cancelled. " +
                    "В логе на каждом этапе все три флага. «Завершение»: тело кончилось, а ребёнок ещё " +
                    "работает — Completing. «Отмена»: cancel(), а finally ещё убирает — Cancelling: " +
                    "isActive уже false, isCompleted ещё false.",
                steps = listOf(
                    ExperimentStep("Завершение") {
                        scope.launch(CoroutineName("observer")) {
                            watch()
                            val job = launch(
                                CoroutineName("lazy job"),
                                start = CoroutineStart.LAZY,
                            ) {
                                watch()
                                launch(CoroutineName("child")) {
                                    watch()
                                    pause(1000)
                                }
                                bodyFinished()
                            }
                            // ленивый, ещё не стартовал
                            log("New: ${job.flags()}")
                            job.start()
                            log("Active: ${job.flags()}")
                            pause(500)
                            // тело готово, ребёнок ещё работает
                            log("Completing: ${job.flags()}")
                            suspended("join") { job.join() }
                            log("Completed: ${job.flags()}")
                        }
                    },
                    ExperimentStep("Отмена") {
                        scope.launch(CoroutineName("observer")) {
                            watch()
                            val job = launch(CoroutineName("job")) {
                                watch()
                                try {
                                    pause(5000)
                                } finally {
                                    withContext(NonCancellable) {
                                        pause(800, "уборка")
                                    }
                                }
                            }
                            pause(300)
                            log("Active: ${job.flags()}")
                            job.cancel()
                            // finally ещё убирает
                            log("Cancelling: ${job.flags()}")
                            suspended("join") { job.join() }
                            log("Cancelled: ${job.flags()}")
                        }
                    },
                ),
            ),

            Experiment(
                id = "broken-tree",
                title = "Закрыли редактор",
                description =
                    "Проверим, до кого дойдёт отмена экрана. Корутина экрана editor запускает отправку фото " +
                        "upload, а статистику stats — в `GlobalScope`. Человек user закрывает экран, пока обе " +
                        "работают.\n" +
                        "Предскажи: кто остановится, а кто доработает?",
                timeline = Timeline(startWindow = 2.seconds, logEnds = true),
            ) {
                val editor = scope.launch(name("editor")) {
                    watch()
                    launch(name("upload")) {
                        watch()
                        pause(4000)
                    }
                    GlobalScope.launch(name("stats")) {
                        watch()
                        repeat(3) { i ->
                            pause(1000)
                            log("статистика ${i + 1} ушла")
                        }
                    }
                    bodyFinished()
                }
                scope.launch(name("user")) {
                    watch()
                    pause(1500)
                    log("закрыл экран")
                    editor.cancel()
                }
            },

            Experiment(
                id = "global-scope",
                title = "GlobalScope — утечка",
                description =
                    "Обе корутины работают 5s: \"local\" — в scope экрана, \"global\" — в GlobalScope, ни " +
                        "к кому не привязана. «Отменить всё», пока идут: local ✕, а global работает дальше — " +
                        "и уход с экрана её не остановит (Logcat, тег System.out). Поэтому GlobalScope " +
                        "помечен @DelicateCoroutinesApi.",
                timeline = Timeline(TimelineMode.CHRONOLOGY, startWindow = 6.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("Запустить") {
                        scope.launch(CoroutineName("local")) {
                            watch()
                            repeat(5) { second ->
                                log("работаю: ${second}s")
                                pause(1000)
                            }
                        }
                        GlobalScope.launch(CoroutineName("global")) {
                            watch()
                            repeat(5) { second ->
                                log("всё ещё работаю: ${second}s")
                                println("still alive: $second")
                                pause(1000)
                            }
                        }
                    },
                    ExperimentStep("Отменить всё", cancels = true) {
                        scope.coroutineContext.cancelChildren()
                    },
                ),
            ),
        )
    }
}

/** Все три флага Job: в логе видно, какой из них на каком этапе меняется. */
private fun Job.flags() =
    "isActive=$isActive, " +
        "isCompleted=$isCompleted, " +
        "isCancelled=$isCancelled"
