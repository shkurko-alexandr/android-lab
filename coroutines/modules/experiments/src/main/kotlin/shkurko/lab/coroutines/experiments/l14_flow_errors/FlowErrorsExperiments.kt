package shkurko.lab.coroutines.experiments.l14_flow_errors

import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 14: опыты для экрана. Что изучаем — в FlowErrors.kt.

val flowErrorsExperiments = ExperimentTopic(
    number = 14,
    title = "Flow: ошибки и retry",
    summary = "catch ловит только то, что выше него. Ловить ошибки коллектора вокруг emit нельзя. " +
        "onCompletion видит любой конец flow. retry и retryWhen перезапускают источник.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "catch-upstream",
                title = "Где стоит catch",
                description = "Сравним, какую ошибку ловит `catch`: выше него по цепочке или ниже. Мессенджер грузит " +
                    "чаты из flow `chats`, корутина экрана `screen` их показывает, между ними — `catch` с " +
                    "заглушкой. «до catch» роняет загрузку, «после catch» — показ чата.\n" +
                    "Предскажи: что будет после «чат 2» с каждой кнопкой?",
                timeline = null,
                steps = listOf(
                    ExperimentStep("до catch") {
                        scope.launch(name("screen")) {
                            watch()
                            chats()
                                .catch { emit("нет сети") }
                                .collect { log("показываю: $it") }
                        }
                    },
                    ExperimentStep("после catch") {
                        scope.launch(name("screen")) {
                            watch()
                            chats()
                                .catch { emit("нет сети") }
                                .collect { chat ->
                                    log("показываю: $chat")
                                    check(chat != "чат 2")
                                }
                        }
                    },
                ),
            ),

            Experiment(
                id = "transparency",
                title = "try вокруг emit",
                description = "Источник ловит исключения вокруг emit — а emit вызывает код коллектора. " +
                    "Коллектор падает, источник \"глотает\" его ошибку и пытается emit дальше. Flow запрещает " +
                    "это: IllegalStateException 💥.",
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
                description = "Три коллектора с onCompletion — в логе причина конца: у \"normal\" flow " +
                    "кончился сам (null), у \"error\" источник упал (сеть упала), \"cancelled\" отменили через " +
                    "0.5s (was cancelled).",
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
                title = "Повтор запроса",
                description = "Сравним повтор запроса сразу (`retry`) и с растущей паузой (`retryWhen`). Сервер " +
                    "мессенджера перегружен и на первые два запроса отвечает ошибкой; корутина экрана `screen` " +
                    "грузит чаты и пишет в лог каждую ошибку.\n" +
                    "Предскажи: сколько раз появится «запрос» и насколько дольше ждать с паузой?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("сразу") {
                        scope.launch(name("screen")) {
                            watch()
                            server()
                                .retry(3) { e ->
                                    log("ошибка: ${e.message}")
                                    true
                                }
                                .collect { log(it) }
                        }
                    },
                    ExperimentStep("с паузой") {
                        scope.launch(name("screen")) {
                            watch()
                            server()
                                .retryWhen { e, n ->
                                    log("ошибка: ${e.message}")
                                    val wait = 500L * (n + 1)
                                    if (n < 3) pause(wait)
                                    n < 3
                                }
                                .collect { log(it) }
                        }
                    },
                ),
            ),
        )
    }
}

/** Список чатов: «чат 1», «чат 2» раз в 0.4s, потом пропадает сеть. */
private fun Tracer.chats(): Flow<String> = flow {
    emit("чат 1")
    pause(400)
    emit("чат 2")
    pause(400)
    throw IOException("нет сети")
}

/** 1, 2, 3 раз в 0.4s. */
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

/**
 * Перегруженный сервер: запросы 1 и 2 падают с 503 (сервер занят), на 3-й приходят чаты.
 * Счётчик снаружи flow: retry запускает блок flow с начала.
 */
private fun Tracer.server(): Flow<String> {
    var request = 0
    return flow {
        request++
        log("запрос $request")
        pause(300)
        if (request <= 2) throw IOException("503")
        emit("чаты")
    }
}
