package shkurko.lab.coroutines.experiments.l06_cancellation

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.name
import shkurko.lab.coroutines.experiments.l04_dispatchers.blur

// Урок 6: опыты для экрана. Что изучаем — в Cancellation.kt.

val cancellationExperiments = ExperimentTopic(
    number = 6,
    title = "Отмена: все нюансы",
    summary = "cancel() не останавливает корутину, а просит её остановиться. Корутина замечает просьбу " +
        "только в точках приостановки или при проверке isActive. Как не сломать это catch'ем и finally.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "cpu-loop-ignores-cancel",
                title = "Отправка и фильтр",
                description = "Редактор фото. Корутина send отправляет 6 фото на сервер, корутина filter " +
                    "накладывает на 6 фото фильтр: считает без suspend-вызовов. Через 1.2s человек (user) " +
                    "нажимает «Отмена». Проверяем, какая корутина остановится сразу. Сколько фото обработает " +
                    "каждая после «Отмены»? Предскажи и запусти.",
                timeline = Timeline(startWindow = 4.seconds, logEnds = true),
            ) {
                val send = scope.launch(
                    Dispatchers.Default + name("send"),
                ) {
                    watch()
                    repeat(6) { i ->
                        pause(500) // ждёт сервер
                        log("фото ${i + 1} отправлено")
                    }
                }
                val filter = scope.launch(
                    Dispatchers.Default +
                        name("filter"),
                ) {
                    watch()
                    repeat(6) { i ->
                        blur(500) // считает 0.5s
                        log("фото ${i + 1} готово")
                    }
                }
                scope.launch(name("user")) {
                    watch()
                    pause(1200)
                    log("нажал «Отмена»")
                    send.cancel()
                    filter.cancel()
                }
            },

            Experiment(
                id = "loop-checks-cancel",
                title = "Фильтр с проверкой",
                description = "Тот же фильтр на 6 фото, но в начале каждого шага цикла стоит ensureActive(). " +
                    "Человек (user) снова нажимает «Отмена» через 1.2s. Проверяем, остановит ли проверка счёт. " +
                    "Сколько фото будет готово? Предскажи и запусти.",
                timeline = Timeline(startWindow = 2.seconds, logEnds = true),
            ) {
                val filter = scope.launch(
                    Dispatchers.Default +
                        name("filter"),
                ) {
                    watch()
                    repeat(6) { i ->
                        ensureActive()
                        blur(500)
                        log("фото ${i + 1} готово")
                    }
                }
                scope.launch(name("user")) {
                    watch()
                    pause(1200)
                    log("нажал «Отмена»")
                    filter.cancel()
                }
            },

            Experiment(
                id = "yield-shares-thread",
                title = "yield делит поток",
                logThreads = true,
                description = "Две CPU-корутины на ОДНОМ потоке single. Каждая считает кусками по 300ms и " +
                    "между ними вызывает yield(): уступает поток соседке. Полосы чередуются. Без yield " +
                    "вторая ждала бы, пока первая досчитает всё. yield ещё и проверяет отмену.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                repeat(2) { i ->
                    val name = CoroutineName("C${i + 1}")
                    scope.launch(single + name) {
                        watch()
                        repeat(4) { part ->
                            crunch(300)
                            log("кусок ${part + 1}, уступаю")
                            suspended("yield") { yield() }
                        }
                    }
                }
            },

            Experiment(
                id = "blocking-cancel",
                title = "Блокировка и отмена",
                description = "Две корутины на IO спят 3s, через 1s их отменяют. Thread.sleep отмену " +
                    "не слышит — дорожка в ⊘ до конца сна. runInterruptible прерывает поток, " +
                    "и корутина останавливается сразу.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val io = Dispatchers.IO
                val sleep = CoroutineName("sleep")
                val a = scope.launch(io + sleep) {
                    watch()
                    blockThread(3000)
                }
                val name = CoroutineName("interrupt")
                val b = scope.launch(io + name) {
                    watch()
                    blocking("runInterruptible") { sleepInterruptible(3000) }
                }
                scope.launch(name("user")) {
                    watch()
                    pause(1000)
                    log("cancel()")
                    a.cancel()
                    b.cancel()
                }
            },

            Experiment(
                id = "catch-swallows-cancel",
                title = "Отмена отправки",
                description = "Корутина send отправляет фото, а человек (user) через секунду нажимает «Отмена». " +
                    "Проверяем, что сделает send после отмены: с широким catch и с rethrow исключения " +
                    "отмены. Отменённая корутина получает в логе ✕, даже если после отмены ещё поработала. " +
                    "Когда send покажет ошибку? Предскажи и запусти.",
                timeline = Timeline(startWindow = 2.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("catch") {
                        val send = scope.launch(name("send")) {
                            watch()
                            try {
                                pause(3000, "api.upload") // отправка
                            } catch (e: Exception) {
                                log("показываю ошибку")
                            }
                        }
                        scope.launch(name("user")) {
                            watch()
                            pause(1000)
                            log("нажал «Отмена»")
                            send.cancel()
                        }
                    },
                    ExperimentStep("rethrow") {
                        val send = scope.launch(name("send")) {
                            watch()
                            try {
                                pause(3000, "api.upload") // отправка
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                log("показываю ошибку")
                            }
                        }
                        scope.launch(name("user")) {
                            watch()
                            pause(1000)
                            log("нажал «Отмена»")
                            send.cancel()
                        }
                    },
                ),
            ),

            Experiment(
                id = "finally-non-cancellable",
                title = "Черновик при отмене",
                description = "Корутина send отправляет фото, а человек (user) через секунду нажимает «Отмена». " +
                    "В finally send сохраняет черновик в базу — это полсекунды ожидания. Проверяем, сохранится " +
                    "ли черновик после отмены без NonCancellable и с ним. Когда в логе будет «черновик " +
                    "сохранён»? Предскажи и запусти оба.",
                timeline = Timeline(startWindow = 2.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("finally") {
                        val send = scope.launch(name("send")) {
                            watch()
                            try {
                                pause(3000, "api.upload") // отправка
                            } finally {
                                log("сохраняю черновик")
                                pause(500, "drafts.save") // в базу
                                log("черновик сохранён")
                            }
                        }
                        scope.launch(name("user")) {
                            watch()
                            pause(1000) // нажал «Отмена»
                            send.cancel()
                        }
                    },
                    ExperimentStep("NonCancellable") {
                        val send = scope.launch(name("send")) {
                            watch()
                            try {
                                pause(3000, "api.upload") // отправка
                            } finally {
                                withContext(NonCancellable) {
                                    log("сохраняю черновик")
                                    pause(500, "drafts.save") // в базу
                                    log("черновик сохранён")
                                }
                            }
                        }
                        scope.launch(name("user")) {
                            watch()
                            pause(1000) // нажал «Отмена»
                            send.cancel()
                        }
                    },
                ),
            ),

            Experiment(
                id = "with-timeout",
                title = "Спиннер и лимит 2s",
                description = "Редактор фото загружает список фильтров. Корутина catalog показывает спиннер и ждёт " +
                    "сервер не дольше 2s, а сервер ответит через 5s. Проверяем, что будет после срока: с " +
                    "withTimeout и с withTimeoutOrNull. Когда catalog дойдёт до «показываю фильтры»? Предскажи " +
                    "и запусти.",
                timeline = Timeline(startWindow = 3.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("withTimeout") {
                        scope.launch(name("catalog")) {
                            watch()
                            log("показываю спиннер")
                            val filters = withTimeout(2.seconds) {
                                pause(5000, "api.filters") // сервер молчит
                                "с сервера"
                            }
                            log("показываю фильтры: $filters")
                        }
                    },
                    ExperimentStep("OrNull") {
                        scope.launch(name("catalog")) {
                            watch()
                            log("показываю спиннер")
                            val filters = withTimeoutOrNull(2.seconds) {
                                pause(5000, "api.filters") // сервер молчит
                                "с сервера"
                            } ?: "встроенные"
                            log("показываю фильтры: $filters")
                        }
                    },
                ),
            ),

            Experiment(
                id = "timeout-deaf-loop",
                title = "Превью под таймаутом",
                description = "Экран показывает превью фильтра. Корутина preview считает превью 3s, без " +
                    "suspend-вызовов. Ждать готовы не дольше 2s, иначе покажем оригинал. Проверяем, остановит ли " +
                    "таймаут счёт. Что покажет экран и через сколько секунд? Предскажи и запусти.",
                timeline = Timeline(startWindow = 4.seconds, logEnds = true),
            ) {
                val preview = Dispatchers.Default +
                    name("preview")
                scope.launch(preview) {
                    watch()
                    val shown = withTimeoutOrNull(2.seconds) {
                        blur(3000)
                        "превью"
                    } ?: "оригинал"
                    log("показываю $shown")
                }
            },

            Experiment(
                id = "cancel-children",
                title = "cancelChildren",
                description = "Через 1s у родителя вызывают cancelChildren(): дети отменены, а сам родитель " +
                    "жив — запускает нового ребёнка. cancel() убил бы и родителя, и запускать " +
                    "в нём было бы уже нельзя.",
                timeline = Timeline(startWindow = 3.seconds, logEnds = true),
            ) {
                val name = CoroutineName("parent")
                val parent = scope.launch(name) {
                    watch()
                    listOf("A", "B").forEach { n ->
                        launch(name("child $n")) {
                            watch()
                            pause(3000)
                        }
                    }
                    pause(1500)
                    log("жив: isActive=$isActive")
                    launch(name("new child")) {
                        watch()
                        pause(1000)
                    }
                    bodyFinished()
                }
                scope.launch(name("canceller")) {
                    watch()
                    pause(1000)
                    log("parent.cancelChildren()")
                    parent.cancelChildren()
                }
                // под вопросом: узкий случай
            },
        )
    }
}
