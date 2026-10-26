package shkurko.lab.coroutines.lessons.l14_flow_errors

import java.io.IOException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 14: опыты для экрана. Что изучаем — в FlowErrors.kt.

object FlowErrorsLesson : Lesson(
    number = 14,
    title = "Flow: ошибки и retry",
    summary = "catch ловит только то, что выше него. Ловить ошибки коллектора вокруг emit нельзя. " +
        "onCompletion видит любой конец потока. retry и retryWhen перезапускают источник.",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "catch-upstream",
                title = "catch выше ошибки",
                description = "Источник отдаёт 2 значения и падает. orDefault (catch) стоит ниже " +
                    "источника — ловит ошибку и отдаёт заглушку -1. Коллектор получает 1, 2, -1 " +
                    "и завершается нормально ✓.",
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    broken().orDefault(-1).collect {
                        log("получил $it")
                    }
                }
            },

            Scenario(
                id = "catch-downstream",
                title = "catch ниже — нет",
                description = "Теперь падает сам коллектор на значении 2. catch стоит выше коллектора " +
                    "и его ошибку не видит: коллектор падает 💥. catch ловит только то, что " +
                    "выше него по цепочке.",
            ) {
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

            Scenario(
                id = "transparency",
                title = "try вокруг emit",
                description = "Источник ловит исключения вокруг emit — а emit вызывает код коллектора. " +
                    "Коллектор падает, источник \"глотает\" его ошибку и пытается emit дальше. Flow " +
                    "запрещает это: IllegalStateException 💥.",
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

            Scenario(
                id = "on-completion",
                title = "onCompletion",
                description = "Три коллектора с onCompletion: у первого поток кончился сам (cause = null), " +
                    "у второго источник упал (cause — ошибка), третьего отменили через 0,5 с " +
                    "(CancellationException). Смотри лог.",
            ) {
                val done = numbers()
                    .onCompletion { log("конец: $it") }
                scope.launch(CoroutineName("normal")) {
                    watch()
                    done.collect { }
                }
                scope.launch(CoroutineName("error")) {
                    watch()
                    broken().onCompletion { log("конец: $it") }
                        .catch { }
                        .collect { }
                }
                val name = CoroutineName("cancelled")
                val job = scope.launch(name) {
                    watch()
                    done.collect { }
                }
                scope.launch {
                    delay(500)
                    job.cancel()
                }
            },

            Scenario(
                id = "retry",
                title = "retry",
                description = "Сервер падает на первых двух запросах. retry(3) перезапускает источник " +
                    "сразу после ошибки — с самого начала: в логе три \"запрос\", на третьем данные. " +
                    "Без паузы такой повтор долбит сервер.",
            ) {
                val server = flakyServer(failures = 2)
                scope.launch(CoroutineName("collector")) {
                    watch()
                    server.retry(3).collect { log(it) }
                }
            },

            Scenario(
                id = "retry-backoff",
                title = "retryWhen с паузой",
                description = "То же через retryWithBackoff (retryWhen): перед повтором пауза растёт — " +
                    "0,5 с, потом 1 с. Повторяем только IOException: ошибку в коде повторять " +
                    "бессмысленно.",
            ) {
                val server = flakyServer(failures = 2)
                scope.launch(CoroutineName("collector")) {
                    watch()
                    server
                        .retryWithBackoff(3, 500) {
                            suspended("пауза") { delay(it) }
                        }
                        .collect { log(it) }
                }
            },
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
