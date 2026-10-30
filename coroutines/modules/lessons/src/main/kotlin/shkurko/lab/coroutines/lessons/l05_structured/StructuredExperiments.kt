package shkurko.lab.coroutines.lessons.l05_structured

import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.lesson.ExperimentAction
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.lesson.Timeline
import shkurko.lab.coroutines.core.lesson.TimelineMode
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 5: опыты для экрана.

/**
 * В этом уроке нет отдельной «логики»: правила structured concurrency проверяются
 * «тестами-исследованиями» в StructuredConcurrencyTest.kt — открой их после экрана.
 */
object StructuredLesson : Lesson(
    number = 5,
    title = "Structured concurrency и Job",
    summary = "Корутины образуют дерево. Родитель ждёт детей, отмена идёт вниз, ошибка — вверх. " +
        "Благодаря этому корутины не \"теряются\" и не утекают.",
) {
    @OptIn(DelicateCoroutinesApi::class)
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "parent-waits",
                title = "Родитель ждёт детей",
                description = "Тело родителя заканчивается сразу, но сам родитель НЕ завершается, пока не закончатся " +
                    "все дети (пунктир \"ждёт детей\" — состояние Completing). Никаких join() не нужно.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val name = CoroutineName("parent")
                val parent = scope.launch(name) {
                    watch()
                    launch(CoroutineName("child 1 c")) {
                        watch()
                        pause(1000)
                    }
                    launch(CoroutineName("child 2 c")) {
                        watch()
                        pause(2000)
                    }
                    launch(CoroutineName("child 3 c")) {
                        watch()
                        pause(3000)
                    }
                    log("тело родителя закончилось")
                    bodyFinished()
                }
                parent.invokeOnCompletion {
                    logPlain("parent завершён: дети готовы")
                }
            },

            Scenario(
                id = "cancel-down",
                title = "Отмена идёт вниз",
                description = "Через 1 с отменяем родителя. Отмена автоматически распространяется на всех детей " +
                    "и внуков. Отменять каждого вручную не нужно.",
                timeline = Timeline(logEnds = true),
            ) {
                val name = CoroutineName("parent")
                val parent = scope.launch(name) {
                    watch()
                    launch(CoroutineName("child A")) {
                        watch()
                        launch(CoroutineName("grandchild")) {
                            watch()
                            pause(5000)
                        }
                        pause(5000)
                    }
                    launch(CoroutineName("child B")) {
                        watch()
                        pause(5000)
                    }
                    bodyFinished()
                }
                scope.launch(CoroutineName("canceller")) {
                    watch()
                    pause(1000)
                    log("parent.cancel()")
                    parent.cancel()
                }
            },

            Scenario(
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

            Scenario(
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

            Scenario(
                id = "job-states",
                title = "Состояния Job",
                description = "New → Active → Completing → Completed (или Cancelling → Cancelled). " +
                    "Смотри флаги isActive / isCompleted / isCancelled в логе на каждом этапе.",
            ) {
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

                    // только флаги, равные true
                    fun Job.flags() = listOfNotNull(
                        "isActive".takeIf { isActive },
                        "isCompleted".takeIf { isCompleted },
                        "isCancelled".takeIf { isCancelled },
                    ).joinToString().ifEmpty { "—" }
                    // ленивый, ещё не стартовал
                    log("New: ${job.flags()}")
                    job.start()
                    log("Active: ${job.flags()}")
                    pause(500)
                    // тело готово, ребёнок ещё работает
                    log("Completing: ${job.flags()}")
                    suspended("join") { job.join() }
                    log("Completed: ${job.flags()}")
                    job.cancel()
                    // после завершения cancel() не действует
                    log("после cancel(): ${job.flags()}")
                }
                // под вопросом: узкий случай
            },

            Scenario(
                id = "broken-tree",
                title = "Job() рвёт дерево",
                description = "С новым Job() в launch \"orphan\" больше не ребёнок (смотри — он не вложен). " +
                    "Родителя отменяют через 1 с, а сирота 10 с пишет «ещё работаю». «Отменить всё» отменяет " +
                    "детей scope экрана — и после него лог растёт. Так появляются утечки: не передавай " +
                    "Job()/SupervisorJob() в launch/async.",
                timeline = Timeline(TimelineMode.CHRONOLOGY),
                actions = listOf(
                    ExperimentAction("Запустить") {
                        val name = CoroutineName("parent")
                        val parent = scope.launch(name) {
                            watch()
                            launch(CoroutineName("normal child")) {
                                watch()
                                pause(4000)
                            }
                            launch(Job() + CoroutineName("orphan")) {
                                watch()
                                repeat(10) {
                                    pause(1000)
                                    log("ещё работаю")
                                }
                            }
                            bodyFinished()
                        }
                        scope.launch(CoroutineName("canceller")) {
                            watch()
                            pause(1000)
                            log("parent.cancel()")
                            parent.cancel()
                        }
                    },
                    ExperimentAction("Отменить всё", cancels = true) {
                        scope.coroutineContext.cancelChildren()
                    },
                ),
            ),

            Scenario(
                id = "global-scope",
                title = "GlobalScope — утечка",
                description =
                    "Корутина в GlobalScope ни к кому не привязана. «Отменить всё» или уход с экрана её не " +
                        "остановят — она проработает 8 с (вернись — увидишь записи в Logcat по тегу System.out). " +
                        "Поэтому GlobalScope помечен @DelicateCoroutinesApi.",
                timeline = Timeline(TimelineMode.CHRONOLOGY),
                actions = listOf(
                    ExperimentAction("Запустить") {
                        GlobalScope.launch(CoroutineName("global")) {
                            watch()
                            repeat(8) { second ->
                                log("всё ещё работаю: $second с")
                                println("still alive: $second")
                                pause(1000)
                            }
                        }
                    },
                    ExperimentAction("Отменить всё", cancels = true) {
                        scope.coroutineContext.cancelChildren()
                    },
                ),
            ),

            Scenario(
                id = "supervisor-job",
                title = "SupervisorJob",
                description =
                    "Тот же \"child B\" падает, но родитель — scope с SupervisorJob. Ошибка ребёнка НЕ отменяет " +
                        "соседей и родителя. Так устроены viewModelScope и lifecycleScope. Подробно — в уроке 7.",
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
                // под вопросом: похож на 7.4 «supervisorScope»
            },
        )
    }
}
