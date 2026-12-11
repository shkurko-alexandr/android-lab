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
                description = "Проверим, остановит ли «Отмена» ожидание и счёт. " +
                    "send отправляет 6 фото и ждёт сервер, filter накладывает фильтр на 6 фото без suspend-вызовов. " +
                    "Человек user отменяет обе. ✕ в логе — корутину отменили, даже если она доработала.\n" +
                    "Предскажи: сколько фото обработает каждая после «Отмены»?",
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
                description =
                    "Проверим, остановит ли счёт `ensureActive()` в начале каждого шага цикла. Тот же фильтр " +
                        "filter на 6 фото, каждое считается 0.5s; человек user нажимает «Отмена» через 1.2s.\n" +
                        "Предскажи: сколько фото будет готово?",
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
                    scope.launch(single + name("C", i)) {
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
                description = "Сравним, что делают с отменой широкий `catch` и `catch` с rethrow. Корутина send " +
                    "отправляет фото, человек user нажимает «Отмена» посреди отправки. ✕ в логе — корутину отменили, " +
                    "даже если после отмены она ещё поработала.\n" +
                    "Предскажи: покажет ли send ошибку в каждом варианте?",
                timeline = Timeline(startWindow = 2.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("catch") {
                        val send = scope.launch(name("send")) {
                            watch()
                            try {
                                pause(3000, "api.upload")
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
                                pause(3000, "api.upload")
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
                description = "Проверим, сохранится ли черновик после отмены — без `NonCancellable` и с ним. " +
                    "send отправляет фото, user нажимает «Отмена» посреди отправки. В `finally` send сохраняет " +
                    "черновик в базу suspend-вызовом.\n" +
                    "Предскажи: появится ли в логе «черновик сохранён» в каждом варианте?",
                timeline = Timeline(startWindow = 2.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("finally") {
                        val send = scope.launch(name("send")) {
                            watch()
                            try {
                                pause(3000, "api.upload")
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
                                pause(3000, "api.upload")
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
                description = "Сравним, чем кончается срок у `withTimeout` и у `withTimeoutOrNull`. Корутина catalog " +
                    "показывает спиннер и загружает список фильтров: ждёт сервер не дольше 2s, а сервер не успеет.\n" +
                    "Предскажи: дойдёт ли catalog до «показываю фильтры» в каждом варианте?",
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
                description =
                    "Проверим, остановит ли таймаут счёт без suspend-вызовов. Корутина preview считает превью " +
                        "фильтра 3s, а ждать его готовы не дольше 2s — иначе экран покажет оригинал.\n" +
                        "Предскажи: что покажет экран и через сколько секунд?",
                timeline = Timeline(startWindow = 4.seconds, logEnds = true),
            ) {
                scope.launch(
                    Dispatchers.Default + name("preview"),
                ) {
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
