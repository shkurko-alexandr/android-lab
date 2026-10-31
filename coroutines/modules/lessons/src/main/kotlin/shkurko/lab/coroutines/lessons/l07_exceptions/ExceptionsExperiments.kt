package shkurko.lab.coroutines.lessons.l07_exceptions

import java.io.IOException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 7: опыты для экрана. Что изучаем — в Exceptions.kt.

object ExceptionsExperiments : ExperimentTopic(
    number = 7,
    title = "Исключения и supervisor",
    summary = "Где ловить ошибки корутин: try вокруг launch не работает, async хранит ошибку до await, " +
        "supervisorScope держит соседей, CoroutineExceptionHandler — только у корня.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        listOf(
            Experiment(
                id = "try-around-launch",
                title = "try и launch",
                description = "«Снаружи»: try/catch вокруг launch ничего не ловит — launch сразу возвращается, " +
                    "а ошибка случится позже, уже в корутине, и уйдёт в обработчик экрана (красная строка). " +
                    "«Внутри»: ловим там, где ошибка случается, — корутина обработала её и завершилась ✓.",
                steps = listOf(
                    ExperimentStep("Снаружи") {
                        try {
                            scope.launch(CoroutineName("outside")) {
                                watch()
                                pause(1000)
                                throw IOException("сеть упала")
                            }
                        } catch (e: IOException) {
                            logPlain("поймали — не напечатается")
                        }
                        logPlain("try закончился сразу")
                    },
                    ExperimentStep("Внутри") {
                        scope.launch(CoroutineName("inside")) {
                            watch()
                            try {
                                pause(1000)
                                throw IOException("сеть упала")
                            } catch (e: IOException) {
                                log("поймали: ${e.message}")
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "async-fails-parent",
                title = "async рушит родителя",
                description = "async — ребёнок \"parent\". Он падает через 0,5 с, и родитель падает " +
                    "СРАЗУ, не дожидаясь await: ошибка ребёнка идёт вверх по дереву. try вокруг " +
                    "await не поможет — до него родитель не доживёт.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("parent")) {
                    watch()
                    val user = async(CoroutineName("user")) {
                        watch()
                        pause(500)
                        throw IOException("сеть упала")
                    }
                    pause(1500)
                    try {
                        user.await()
                    } catch (e: IOException) {
                        log("не напечатается")
                    }
                }
            },

            Experiment(
                id = "root-async-await",
                title = "async ждёт await",
                description = "Тот же async, но корневой — прямо в scope. Он падает через 0,5 с, " +
                    "но ошибку держит у себя до await: в обработчик ничего не уходит. \"caller\" " +
                    "в 1,5 с вызывает await и ловит её в try.",
            ) {
                val user = scope.async(CoroutineName("user")) {
                    watch()
                    pause(500)
                    throw IOException("сеть упала")
                }
                scope.launch(CoroutineName("caller")) {
                    watch()
                    pause(1500)
                    try {
                        user.await()
                    } catch (e: IOException) {
                        log("поймали: ${e.message}")
                    }
                }
            },

            Experiment(
                id = "supervisor-scope",
                title = "supervisorScope",
                description = "Дети \"A\" и \"B\" — в supervisorScope. \"A\" падает через 0,5 с, " +
                    "но \"B\" и родитель работают дальше: ошибка остаётся у ребёнка. Её получает " +
                    "обработчик экрана. Без supervisorScope упали бы все.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("parent")) {
                    watch()
                    suspended("ждёт детей") {
                        supervisorScope {
                            launch(CoroutineName("A")) {
                                watch()
                                pause(500)
                                throw IOException("A упал")
                            }
                            launch(CoroutineName("B")) {
                                watch()
                                pause(1500)
                            }
                        }
                    }
                    log("supervisorScope закончился")
                }
            },

            Experiment(
                id = "supervisor-job-trap",
                title = "Ловушка Supervisor",
                description = "launch(SupervisorJob()) не защищает детей: SupervisorJob становится " +
                    "родителем самой корутины, а её дети — обычные. \"A\" падает — \"B\" отменён, " +
                    "\"parent\" упал. Да ещё и выпал из дерева: дорожка не вложена в scope.",
                timeline = Timeline(logEnds = true),
            ) {
                val name = CoroutineName("parent")
                scope.launch(SupervisorJob() + name) {
                    watch()
                    launch(CoroutineName("A")) {
                        watch()
                        pause(500)
                        throw IOException("A упал")
                    }
                    launch(CoroutineName("B")) {
                        watch()
                        pause(1500)
                    }
                }
            },

            Experiment(
                id = "handler-where",
                title = "Где нужен handler",
                description =
                    "«У корня»: handler у launch верхнего уровня ловит его ошибку. «У ребёнка»: handler и у " +
                        "parent, и у child, но срабатывает только у parent — ошибка ребёнка идёт вверх до корня, и " +
                        "ловят её там. Поймать на месте — try/catch внутри ребёнка.",
                timeline = Timeline(logEnds = true),
                steps = listOf(
                    ExperimentStep("У корня") {
                        val handler = errorReporter {
                            logPlain("handler корня: ${it.message}")
                        }
                        scope.launch(handler + CoroutineName("root")) {
                            watch()
                            pause(500)
                            throw IOException("упал корень")
                        }
                    },
                    ExperimentStep("У ребёнка") {
                        val parentHandler = errorReporter {
                            logPlain("handler parent: ${it.message}")
                        }
                        val childHandler = errorReporter {
                            logPlain("handler child: ${it.message}")
                        }
                        val parent = parentHandler +
                            CoroutineName("parent")
                        scope.launch(parent) {
                            watch()
                            val child = childHandler +
                                CoroutineName("child")
                            launch(child) {
                                watch()
                                pause(1000)
                                throw IOException("упал ребёнок")
                            }
                            bodyFinished()
                        }
                    },
                ),
            ),
        )
    }
}
