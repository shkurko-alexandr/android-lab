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
import shkurko.lab.coroutines.core.engine.trace.name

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
                description = "Корутина upload отправляет фото, и через секунду отправка падает: сеть пропала. " +
                    "Проверяем, где try поймает эту ошибку: вокруг launch или внутри корутины. Строка «try " +
                    "закончился» показывает, когда код вышел из try снаружи. В каком случае в логе будет " +
                    "«показываю ошибку»? Предскажи и запусти оба.",
                timeline = Timeline(logEnds = true),
                steps = listOf(
                    ExperimentStep("снаружи") {
                        try {
                            scope.launch(name("upload")) {
                                watch()
                                pause(1000, "api.upload")
                                throw IOException("сеть пропала")
                            }
                        } catch (e: IOException) {
                            logPlain("показываю ошибку")
                        }
                        logPlain("try закончился")
                    },
                    ExperimentStep("внутри") {
                        scope.launch(name("upload")) {
                            watch()
                            try {
                                pause(1000, "api.upload")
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
                description = "Редактор фото. Корутина экрана editor запросила список фильтров в дочерней корутине " +
                    "filters и полторы секунды читает фото. Через полсекунды сервер фильтров упадёт. " +
                    "Проверяем, спасёт ли try вокруг await: покажет ли editor встроенные фильтры. Что напишет" +
                    " лог? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(name("editor")) {
                    watch()
                    val filters = async(name("filters")) {
                        watch()
                        api.filters() // падает через 0.5s
                    }
                    pause(1500, "repo.photo")
                    val shown = try {
                        filters.await()
                    } catch (e: IOException) {
                        "встроенные"
                    }
                    log("показываю фильтры: $shown")
                }
            },

            Experiment(
                id = "root-async-await",
                title = "async ждёт await",
                description = "Тот же async, но корневой — прямо в scope. Он падает через 0.5s, " +
                    "но ошибку держит у себя до await: в обработчик ничего не уходит. \"caller\" " +
                    "в 1.5s вызывает await и ловит её в try.",
            ) {
                val user = scope.async(name("user")) {
                    watch()
                    pause(500)
                    throw IOException("сеть упала")
                }
                scope.launch(name("caller")) {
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
                description = "Редактор фото. Корутина экрана editor вызывает функцию open(): в ней корутина photo " +
                    "читает фото, а filters запрашивает фильтры. Через полсекунды сервер фильтров упадёт. " +
                    "Проверяем, поймает ли ошибку try вокруг open() и что станет с чтением фото. Что напишет " +
                    "лог о каждой корутине? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(name("editor")) {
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
                description = "Корутина экрана editor отправляет три фото в supervisorScope: upload-1, upload-2 и " +
                    "upload-3. Через полсекунды сервер отклонит второе фото, и upload-2 упадёт. У editor " +
                    "стоит обработчик ошибок, чтобы приложение не упало, — о нём дальше. Что станет с " +
                    "соседними отправками? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                val handler = exceptionHandler()
                scope.launch(handler + name("editor")) {
                    watch()
                    suspended("ждёт детей") {
                        supervisorScope {
                            launch(name("upload-1")) {
                                watch()
                                pause(1000, "api.upload")
                                log("отправлено")
                            }
                            launch(name("upload-2")) {
                                watch()
                                pause(500, "api.upload")
                                throw IOException("файл отклонён")
                            }
                            launch(name("upload-3")) {
                                watch()
                                pause(1000, "api.upload")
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
                scope.launch(SupervisorJob() + name("parent")) {
                    watch()
                    launch(name("A")) {
                        watch()
                        pause(500)
                        throw IOException("A упал")
                    }
                    launch(name("B")) {
                        watch()
                        pause(1500)
                    }
                    bodyFinished()
                }
            },

            Experiment(
                id = "handler-where",
                title = "Обрыв при отправке",
                description =
                    "Корутина экрана editor запустила отправку upload, и через секунду отправка упадёт: нет " +
                        "сети. Обработчик ошибок стоит у editor и у upload. Проверяем, какой из двух получит " +
                        "ошибку. Красная строка в логе — запись обработчика; строки «КРАШ» нет — приложение живо." +
                        " Какой сработает? Предскажи и запусти.",
                timeline = Timeline(logEnds = true),
            ) {
                val atRoot = exceptionHandler()
                val atChild = exceptionHandler()
                scope.launch(atRoot + name("editor")) {
                    watch()
                    launch(atChild + name("upload")) {
                        watch()
                        pause(1000, "api.upload")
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
    val photo = async(name("photo")) {
        watch()
        pause(1500, "repo.photo")
        "фото"
    }
    val filters = async(name("filters")) {
        watch()
        api.filters() // падает через 0.5s
    }
    "${photo.await()} и ${filters.await()}"
}

/** Обработчик ошибок: пишет ошибку в лог красным, как `Log.e`, с именем корутины, где её поймал. */
private fun Tracer.exceptionHandler() =
    CoroutineExceptionHandler { context, e ->
        val at = context[CoroutineName]?.name
        logError("обработчик $at: ${e.message}")
    }
