package shkurko.lab.coroutines.lessons.l05_structured

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

/**
 * В этом уроке нет отдельной «логики»: правила structured concurrency проверяются
 * «тестами-исследованиями» в StructuredConcurrencyTest.kt — открой их после экрана.
 */
object StructuredLesson : Lesson(
    number = 5,
    title = "Structured concurrency и Job",
    summary = "Корутины образуют дерево. Родитель ждёт детей, отмена идёт вниз, ошибка — вверх. " +
        "Благодаря этому корутины не \"теряются\" и не утекают.",
    sourcePath = "modules/lessons · l05_structured/",
) {
    @OptIn(DelicateCoroutinesApi::class)
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> {
        // Запоминаем «ребёнка», чтобы отменить его отдельной кнопкой.
        var victim: Job? = null

        return listOf(
            Scenario(
                title = "Родитель ждёт детей",
                description = "Тело родителя заканчивается сразу, но сам родитель НЕ завершается, пока не закончатся " +
                    "все дети (тонкая полоса \"ждёт детей\" — состояние Completing). Никаких join() не нужно.",
            ) {
                scope.launch(CoroutineName("parent")) {
                    tracer.watch()
                    launch(CoroutineName("child 1 c")) {
                        tracer.watch()
                        tracer.pause(1000)
                    }
                    launch(CoroutineName("child 2 c")) {
                        tracer.watch()
                        tracer.pause(2000)
                    }
                    launch(CoroutineName("child 3 c")) {
                        tracer.watch()
                        tracer.pause(3000)
                    }
                    tracer.log("тело родителя закончилось")
                    tracer.bodyFinished()
                }
            },

            Scenario(
                title = "Отмена идёт вниз",
                description = "Через 1 с отменяем родителя. Отмена автоматически распространяется на всех детей " +
                    "и внуков. Отменять каждого вручную не нужно.",
            ) {
                val parent = scope.launch(CoroutineName("parent")) {
                    tracer.watch()
                    launch(CoroutineName("child A")) {
                        tracer.watch()
                        launch(CoroutineName("grandchild")) {
                            tracer.watch()
                            tracer.pause(5000)
                        }
                        tracer.pause(5000)
                    }
                    launch(CoroutineName("child B")) {
                        tracer.watch()
                        tracer.pause(5000)
                    }
                    tracer.bodyFinished()
                }
                scope.launch(CoroutineName("canceller")) {
                    tracer.watch()
                    tracer.pause(1000)
                    tracer.log("parent.cancel()")
                    parent.cancel()
                }
            },

            Scenario(
                title = "Ошибка идёт вверх",
                description = "Через 1 с \"child B\" бросает исключение. Он сообщает родителю → родитель отменяет " +
                    "остальных детей → сам завершается с ошибкой → ошибка уходит в CoroutineExceptionHandler " +
                    "scope экрана (красная строка в логе). Принцип: \"один за всех\".",
            ) {
                scope.launch(CoroutineName("parent")) {
                    tracer.watch()
                    launch(CoroutineName("child A")) {
                        tracer.watch()
                        tracer.pause(3000)
                    }
                    launch(CoroutineName("child B")) {
                        tracer.watch()
                        tracer.pause(1000)
                        tracer.error("бросаю IllegalStateException")
                        error("сеть упала")
                    }
                    launch(CoroutineName("child C")) {
                        tracer.watch()
                        tracer.pause(3000)
                    }
                    tracer.bodyFinished()
                }
            },

            Scenario(
                title = "Отмена ребёнка не трогает родителя",
                description = "Отменяем только \"child B\". Отмена (в отличие от ошибки) НЕ идёт вверх: " +
                    "родитель и брат продолжают работу.",
            ) {
                scope.launch(CoroutineName("parent")) {
                    tracer.watch()
                    launch(CoroutineName("child A")) {
                        tracer.watch()
                        tracer.pause(2500)
                    }
                    victim = launch(CoroutineName("child B")) {
                        tracer.watch()
                        tracer.pause(2500)
                    }
                    tracer.pause(800)
                    tracer.log("childB.cancel()")
                    victim?.cancel()
                    tracer.bodyFinished()
                }
            },

            Scenario(
                title = "Состояния Job",
                description = "New → Active → Completing → Completed (или Cancelling → Cancelled). " +
                    "Смотри флаги isActive / isCompleted / isCancelled в логе на каждом этапе.",
            ) {
                scope.launch(CoroutineName("observer")) {
                    tracer.watch()
                    val job = launch(CoroutineName("lazy job"), start = CoroutineStart.LAZY) {
                        tracer.watch()
                        launch(CoroutineName("child")) {
                            tracer.watch()
                            tracer.pause(1000)
                        }
                        tracer.bodyFinished()
                    }
                    fun Job.flags() = "isActive=$isActive, isCompleted=$isCompleted, isCancelled=$isCancelled"
                    tracer.log("New (ленивый, не стартовал): ${job.flags()}")
                    job.start()
                    tracer.log("Active: ${job.flags()}")
                    tracer.pause(500)
                    tracer.log("Completing (тело готово, ребёнок работает): ${job.flags()}")
                    tracer.suspended("join") { job.join() }
                    tracer.log("Completed: ${job.flags()}")
                    job.cancel()
                    tracer.log("cancel() после завершения ничего не меняет: ${job.flags()}")
                }
            },

            Scenario(
                title = "launch(Job()) ломает дерево",
                description = "Передав в launch новый Job(), мы разрываем связь с родителем: \"orphan\" больше не " +
                    "ребёнок (смотри — он не вложен). Родителя отменяют через 1 с, а сирота работает дальше. " +
                    "Так появляются утечки. Не передавай Job()/SupervisorJob() в launch/async.",
            ) {
                val parent = scope.launch(CoroutineName("parent")) {
                    tracer.watch()
                    launch(CoroutineName("normal child")) {
                        tracer.watch()
                        tracer.pause(4000)
                    }
                    launch(Job() + CoroutineName("orphan")) {
                        tracer.watch()
                        tracer.pause(4000)
                    }
                    tracer.bodyFinished()
                }
                scope.launch(CoroutineName("canceller")) {
                    tracer.watch()
                    tracer.pause(1000)
                    tracer.log("parent.cancel()")
                    parent.cancel()
                }
            },

            Scenario(
                title = "GlobalScope — утечка",
                description =
                    "Корутина в GlobalScope ни к кому не привязана. Нажми \"Отменить всё\" или уйди с экрана — " +
                        "она продолжит работать 8 с (вернись — увидишь записи в Logcat по тегу System.out). " +
                        "Поэтому GlobalScope помечен @DelicateCoroutinesApi.",
            ) {
                GlobalScope.launch(CoroutineName("global")) {
                    tracer.watch()
                    repeat(8) { second ->
                        tracer.log("всё ещё работаю: $second с")
                        println("GlobalScope demo: still alive $second")
                        tracer.pause(1000)
                    }
                }
            },

            Scenario(
                title = "SupervisorJob: дети независимы",
                description =
                    "Тот же \"child B\" падает, но родитель — scope с SupervisorJob. Ошибка ребёнка НЕ отменяет " +
                        "соседей и родителя. Так устроены viewModelScope и lifecycleScope. Подробно — в уроке 7.",
            ) {
                val supervisor = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))
                supervisor.launch(CoroutineName("child A")) {
                    tracer.watch()
                    tracer.pause(2000)
                }
                supervisor.launch(CoroutineName("child B")) {
                    tracer.watch()
                    tracer.pause(800)
                    error("сеть упала")
                }
                supervisor.launch(CoroutineName("child C")) {
                    tracer.watch()
                    tracer.pause(2000)
                }
            },
        )
    }
}
