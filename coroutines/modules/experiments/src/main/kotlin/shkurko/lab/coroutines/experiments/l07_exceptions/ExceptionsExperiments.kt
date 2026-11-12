package shkurko.lab.coroutines.experiments.l07_exceptions

import java.io.IOException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 7: опыты для экрана. Что изучаем — в Exceptions.kt.

val exceptionsExperiments = ExperimentTopic(
    number = 7,
    title = "Исключения и supervisor",
    summary = "Где ловить ошибки корутин: try вокруг launch не работает, async хранит ошибку до await, " +
        "supervisorScope держит соседей, CoroutineExceptionHandler — только у корня.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "try-around-launch",
                title = "Отправка без сети",
                description = "Корутина upload отправляет фото и через 1s падает: сеть пропала. В первом шаге try " +
                    "стоит вокруг launch, во втором — внутри корутины. Что напишет лог в каждом шаге? Предскажи и " +
                    "запусти оба.",
                timeline = Timeline(logEnds = true),
                steps = listOf(
                    ExperimentStep("try снаружи") {
                        try {
                            scope.launch(CoroutineName("upload")) {
                                watch()
                                pause(1000, "api.upload") // отправка
                                throw IOException("сеть пропала")
                            }
                        } catch (e: IOException) {
                            logPlain("показываю ошибку")
                        }
                        logPlain("try закончился")
                    },
                    ExperimentStep("try внутри") {
                        scope.launch(CoroutineName("upload")) {
                            watch()
                            try {
                                pause(1000, "api.upload") // отправка
                                throw IOException("сеть пропала")
                            } catch (e: IOException) {
                                log("показываю ошибку")
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "async-fails-parent",
                title = "Фильтры не пришли",
                description = "editor грузит список фильтров в async list и тем временем 1.5s читает фото. " +
                    "api.filters() через 0.5s падает: сервер фильтров не отвечает. Вокруг await стоит try со " +
                    "встроенными фильтрами. Что напишет лог? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("editor")) {
                    watch()
                    val list = async(CoroutineName("list")) {
                        watch()
                        api.filters() // падает через 0.5s
                    }
                    pause(1500, "repo.photo") // читает фото
                    val filters = try {
                        list.await()
                    } catch (e: IOException) {
                        "встроенные"
                    }
                    log("показываю фильтры: $filters")
                }
            },

            Experiment(
                id = "root-async-await",
                title = "async ждёт await",
                description = "Тот же async, но корневой — прямо в scope. Он падает через 0.5s, " +
                    "но ошибку держит у себя до await: в обработчик ничего не уходит. \"caller\" " +
                    "в 1.5s вызывает await и ловит её в try.",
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
                id = "coroutine-scope-rethrows",
                title = "Открыть редактор",
                description = "editor открывает редактор функцией open(): в рамке coroutineScope корутина photo 1.5s " +
                    "читает фото, а list грузит список фильтров — api.filters() через 0.5s падает. try стоит " +
                    "вокруг open(). Что напишет лог про каждую корутину? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("editor")) {
                    watch()
                    val opened = try {
                        suspended("open") { open() }
                    } catch (e: IOException) {
                        "не удалось открыть"
                    }
                    log("показываю: $opened")
                }
            },

            Experiment(
                id = "supervisor-scope",
                title = "Одно фото отклонили",
                description = "editor отправляет три фото в supervisorScope, каждое — своей корутиной. upload-2 " +
                    "через 0.5s падает: сервер отклонил файл. Остальные отправляются 1s. Что напишет лог про " +
                    "каждую корутину? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("editor")) {
                    watch()
                    suspended("ждёт детей") {
                        supervisorScope {
                            launch(CoroutineName("upload-1")) {
                                watch()
                                pause(1000, "api.upload") // отправка
                                log("отправлено")
                            }
                            launch(CoroutineName("upload-2")) {
                                watch()
                                pause(500, "api.upload") // отправка
                                throw IOException("файл отклонён")
                            }
                            launch(CoroutineName("upload-3")) {
                                watch()
                                pause(1000, "api.upload") // отправка
                                log("отправлено")
                            }
                        }
                    }
                    log("отправка закончилась")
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
                    bodyFinished()
                }
            },

            Experiment(
                id = "handler-where",
                title = "Обрыв при отправке",
                description = "Обработчики стоят у корневой корутины editor и у её ребёнка upload. upload через 1s " +
                    "падает: сеть пропала. Что напишет лог? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                val atRoot =
                    CoroutineExceptionHandler { _, e ->
                        logPlain("обработчик editor: ${e.message}")
                    }
                val atChild =
                    CoroutineExceptionHandler { _, e ->
                        logPlain("обработчик upload: ${e.message}")
                    }
                scope.launch(atRoot + CoroutineName("editor")) {
                    watch()
                    launch(atChild + CoroutineName("upload")) {
                        watch()
                        pause(1000, "api.upload") // отправка
                        throw IOException("сеть пропала")
                    }
                    bodyFinished()
                }
            },
        )
    }
}

/** Открыть редактор: фото и список фильтров вместе — всё или ничего. */
private suspend fun Tracer.open() = coroutineScope {
    val photo = async(CoroutineName("photo")) {
        watch()
        pause(1500, "repo.photo") // читает фото
        "фото"
    }
    val list = async(CoroutineName("list")) {
        watch()
        api.filters() // падает через 0.5s
    }
    "${photo.await()} и ${list.await()}"
}
