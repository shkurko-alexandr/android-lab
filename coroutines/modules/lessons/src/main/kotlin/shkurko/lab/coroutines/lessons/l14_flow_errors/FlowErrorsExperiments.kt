package shkurko.lab.coroutines.lessons.l14_flow_errors

import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 14: опыты для экрана. Что изучаем — в FlowErrors.kt.

object FlowErrorsExperiments : ExperimentTopic(
    number = 14,
    title = "Flow: ошибки и retry",
    summary = "catch ловит только то, что выше него. Ловить ошибки коллектора вокруг emit нельзя. " +
        "onCompletion видит любой конец потока. retry и retryWhen перезапускают источник.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        listOf(
            Experiment(
                id = "catch-upstream",
                title = "Где стоит catch",
                description = "catch ловит только то, что выше него по цепочке. «Ошибка источника»: источник " +
                    "отдаёт 1, 2 и падает, orDefault (catch) ниже — отдаёт заглушку -1, коллектор завершается ✓. " +
                    "«Ошибка коллектора»: падает сам коллектор на 2 — catch выше его не видит 💥.",
                timeline = null,
                steps = listOf(
                    ExperimentStep("Ошибка источника") {
                        scope.launch(CoroutineName("source")) {
                            watch()
                            broken().orDefault(-1).collect {
                                log("получил $it")
                            }
                        }
                    },
                    ExperimentStep("Ошибка коллектора") {
                        scope.launch(CoroutineName("collector")) {
                            watch()
                            val safe = numbers()
                                .catch { log("catch: не напечатается") }
                            safe.collect {
                                log("получил $it")
                                if (it == 2) throw IOException("показ")
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "transparency",
                title = "try вокруг emit",
                description = "Источник ловит исключения вокруг emit — а emit вызывает код коллектора. " +
                    "Коллектор падает, источник \"глотает\" его ошибку и пытается emit дальше. Flow " +
                    "запрещает это: IllegalStateException 💥.",
                timeline = null,
            ) {
                val sneaky = flow {
                    for (i in 1..3) {
                        try {
                            emit(i)
                        } catch (e: IOException) {
                            log("поймал ошибку коллектора")
                        }
                    }
                }
                scope.launch(CoroutineName("collector")) {
                    watch()
                    sneaky.collect {
                        if (it == 2) throw IOException("показ")
                    }
                }
            },

            Experiment(
                id = "on-completion",
                title = "onCompletion",
                description = "Три коллектора с onCompletion — в логе причина конца: у \"normal\" поток " +
                    "кончился сам (null), у \"error\" источник упал (сеть упала), \"cancelled\" отменили " +
                    "через 0,5 с (was cancelled).",
                timeline = null,
            ) {
                val done = numbers().onCompletion {
                    log("конец: ${it?.message}")
                }
                scope.launch(CoroutineName("normal")) {
                    watch()
                    done.collect { }
                }
                scope.launch(CoroutineName("error")) {
                    watch()
                    broken()
                        .onCompletion {
                            log("конец: ${it?.message}")
                        }
                        .catch { }
                        .collect { }
                }
                val name = CoroutineName("cancelled")
                val job = scope.launch(name) {
                    watch()
                    done.collect { }
                }
                scope.launch(CoroutineName("canceller")) {
                    delay(500)
                    job.cancel()
                }
            },

            Experiment(
                id = "retry",
                title = "retry и retryWhen",
                description = "Сервер падает на первых двух запросах; повтор запускает источник с начала — " +
                    "в логе три \"запрос\", на третьем данные. «Сразу»: retry(3) — без паузы такой повтор " +
                    "долбит сервер. «С паузой»: retryWithBackoff (retryWhen) ждёт 0,5 с, потом 1 с и " +
                    "повторяет только IOException.",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("Сразу") {
                        val server = flakyServer(failures = 2)
                        scope.launch(CoroutineName("retry")) {
                            watch()
                            server.retry(3).collect { log(it) }
                        }
                    },
                    ExperimentStep("С паузой") {
                        val server = flakyServer(failures = 2)
                        scope.launch(CoroutineName("backoff")) {
                            watch()
                            server
                                .retryWithBackoff(3, 500) {
                                    suspended("пауза") { delay(it) }
                                }
                                .collect { log(it) }
                        }
                    },
                ),
            ),
        )
    }

    /** 1, 2, 3 раз в 0,4 с. */
    private fun Tracer.numbers(): Flow<Int> = flow {
        for (i in 1..3) {
            pause(400)
            emit(i)
        }
    }

    /** 1, 2 и сбой сети. */
    private fun Tracer.broken(): Flow<Int> = flow {
        for (i in 1..2) {
            pause(400)
            emit(i)
        }
        pause(400)
        throw IOException("сеть упала")
    }

    /** Сервер, который отвечает ошибкой на первые [failures] запросов. */
    private fun Tracer.flakyServer(failures: Int): Flow<String> {
        var attempt = 0
        return flow {
            attempt++
            log("запрос $attempt")
            pause(300)
            if (attempt <= failures) {
                throw IOException("503")
            }
            emit("данные с попытки $attempt")
        }
    }
}
