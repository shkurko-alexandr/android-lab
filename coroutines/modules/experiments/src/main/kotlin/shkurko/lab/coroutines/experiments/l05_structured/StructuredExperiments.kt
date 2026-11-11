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
import shkurko.lab.coroutines.core.engine.trace.title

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
                description = "Тело родителя заканчивается сразу, но сам родитель НЕ завершается, пока не закончатся " +
                    "все дети (точки \"ждёт детей\" — состояние Completing). Никаких join() не нужно.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val name = title("parent")
                val parent = scope.launch(name) {
                    watch()
                    launch(title("child 1")) {
                        watch()
                        pause(1000)
                        log("готов")
                    }
                    launch(title("child 2")) {
                        watch()
                        pause(2000)
                        log("готов")
                    }
                    launch(title("child 3")) {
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
                description = "screenScope — scope экрана, в нём три загрузки по 3 с. Через секунду " +
                    "\"user\" закрывает экран: screenScope.cancel(). Что станет с загрузками — " +
                    "доработают или остановятся? Предскажи и запусти.",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                val screenScope = newScreenScope(scope)
                repeat(3) { i ->
                    screenScope.launch(title("load ${i + 1}")) {
                        watch()
                        pause(3000)
                        log("готово")
                    }
                }
                scope.launch(title("user")) {
                    watch()
                    pause(1000)
                    log("закрыл экран")
                    screenScope.cancel()
                }
            },

            Experiment(
                id = "cancel-down",
                title = "Отмена идёт вниз",
                description = "Корутина \"feed\": ребёнок \"images\" с внуком \"preview\" и ребёнок \"posts\". " +
                    "Шаг «Отменить родителя» отменяет \"feed\", шаг «Отменить ребёнка» — только \"images\". " +
                    "Кто остановится в каждом шаге? Предскажи и запусти.",
                timeline = Timeline(startWindow = 4.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("Отменить родителя") {
                        val feed = scope.launch(CoroutineName("feed")) {
                            watch()
                            launch(CoroutineName("images")) {
                                watch()
                                launch(CoroutineName("preview")) {
                                    watch()
                                    pause(3000)
                                }
                                pause(3000)
                            }
                            launch(CoroutineName("posts")) {
                                watch()
                                pause(3000)
                            }
                            bodyFinished()
                        }
                        scope.launch(CoroutineName("canceller")) {
                            watch()
                            pause(1000)
                            log("feed.cancel()")
                            feed.cancel()
                        }
                    },
                    ExperimentStep("Отменить ребёнка") {
                        scope.launch(CoroutineName("feed")) {
                            watch()
                            val images = launch(
                                CoroutineName("images"),
                            ) {
                                watch()
                                launch(CoroutineName("preview")) {
                                    watch()
                                    pause(3000)
                                }
                                pause(3000)
                            }
                            launch(CoroutineName("posts")) {
                                watch()
                                pause(3000)
                            }
                            pause(1000)
                            log("images.cancel()")
                            images.cancel()
                            bodyFinished()
                        }
                    },
                ),
            ),

            Experiment(
                id = "error-up",
                title = "Ошибка идёт вверх",
                description = "Через 1 с \"child B\" бросает исключение. Он сообщает родителю → родитель отменяет " +
                    "остальных детей → сам завершается с ошибкой → ошибка уходит в CoroutineExceptionHandler " +
                    "scope экрана (красная строка в логе). Принцип: \"один за всех\".",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("parent")) {
                    watch()
                    launch(CoroutineName("child A")) {
                        watch()
                        pause(3000)
                    }
                    launch(CoroutineName("child B")) {
                        watch()
                        pause(1000)
                        log("бросаю IOException")
                        throw IOException("сеть упала")
                    }
                    launch(CoroutineName("child C")) {
                        watch()
                        pause(3000)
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
                title = "Job() рвёт дерево",
                description = "Корутина \"feed\" запускает \"posts\" обычным launch, а \"stats\" — через " +
                    "launch(Job()). Через 1 с \"feed\" отменяют. Кто из двоих остановится, а кто будет писать " +
                    "«ещё работаю»? Предскажи и запусти.",
                timeline = Timeline(startWindow = 5.seconds, logEnds = true),
            ) {
                val feed = scope.launch(CoroutineName("feed")) {
                    watch()
                    launch(CoroutineName("posts")) {
                        watch()
                        pause(4000)
                    }
                    launch(Job() + CoroutineName("stats")) {
                        watch()
                        repeat(3) {
                            pause(1000)
                            log("ещё работаю")
                        }
                    }
                    bodyFinished()
                }
                scope.launch(CoroutineName("canceller")) {
                    watch()
                    pause(1500)
                    log("feed.cancel()")
                    feed.cancel()
                }
            },

            Experiment(
                id = "global-scope",
                title = "GlobalScope — утечка",
                description =
                    "Обе корутины работают 5 с: \"local\" — в scope экрана, \"global\" — в GlobalScope, ни " +
                        "к кому не привязана. «Отменить всё», пока идут: local ✕, а global работает дальше — " +
                        "и уход с экрана её не остановит (Logcat, тег System.out). Поэтому GlobalScope " +
                        "помечен @DelicateCoroutinesApi.",
                timeline = Timeline(TimelineMode.CHRONOLOGY, startWindow = 6.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("Запустить") {
                        scope.launch(CoroutineName("local")) {
                            watch()
                            repeat(5) { second ->
                                log("работаю: $second с")
                                pause(1000)
                            }
                        }
                        GlobalScope.launch(CoroutineName("global")) {
                            watch()
                            repeat(5) { second ->
                                log("всё ещё работаю: $second с")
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
