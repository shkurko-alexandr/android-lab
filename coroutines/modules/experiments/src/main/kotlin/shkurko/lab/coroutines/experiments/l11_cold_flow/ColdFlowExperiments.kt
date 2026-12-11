package shkurko.lab.coroutines.experiments.l11_cold_flow

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 11: опыты для экрана. Что изучаем — в ColdFlow.kt.

val coldFlowExperiments = ExperimentTopic(
    number = 11,
    title = "Flow: холодный",
    summary = "Flow — описание значений во времени: пока нет collect, ничего не происходит. emit и collect " +
        "идут в одной корутине, шаг за шагом. Контекст источника меняет только flowOn.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "cold-start",
                title = "Секунда до collect",
                description = "Проверим, что запускает блок `flow { }`: описание flow или `collect`. Flow `numbers` " +
                    "описан сразу, а корутина `collector` вызывает у него `collect` через секунду.\n" +
                    "Предскажи: «блок flow запущен» появится сразу или через 1s? И на чьей дорожке?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val numbers = flow {
                    log("блок flow запущен")
                    for (i in 1..3) {
                        pause(400)
                        emit(i)
                    }
                }
                scope.launch(name("collector")) {
                    watch()
                    log("жду 1s до collect")
                    pause(1000)
                    numbers.collect { log("получил $it") }
                    log("collect закончился")
                }
            },

            Experiment(
                id = "two-collects",
                title = "Два экрана",
                description = "Проверим, делят ли два коллектора один flow. `экран A` и `экран B` собирают flow " +
                    "`rates`, который раз в секунду запрашивает курс у сервера; у сервера три курса — " +
                    "`serverRates`. `экран B` открыли позже.\n" +
                    "Предскажи: сколько запросов уйдёт на сервер и с какого курса начнёт `экран B`?",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                val serverRates = listOf(92.41, 92.38, 92.45)
                var requests = 0
                val rates = flow {
                    for (rate in serverRates) {
                        requests++
                        log("запрос к серверу №$requests")
                        emit(rate)
                        pause(1000)
                    }
                }
                scope.launch(name("экран A")) {
                    watch()
                    rates.collect { log("USD $it") }
                }
                scope.launch(name("экран B")) {
                    watch()
                    pause(1200, "экран открыли позже")
                    rates.collect { log("USD $it") }
                }
            },

            Experiment(
                id = "operator-chain",
                title = "По одному",
                description = "Проверим, идут ли значения по цепочке операторов по одному. Корутина `collector` " +
                    "собирает flow из четырёх чисел через `map` и `filter`; строки «emit», «map» и «collect» " +
                    "в логе показывают, где сейчас значение.\n" +
                    "Предскажи: какая строка будет после «emit 1»? И дойдёт ли до `collect` число 2?",
                timeline = null,
            ) {
                scope.launch(name("collector")) {
                    watch()
                    flow {
                        for (i in 1..4) {
                            log("emit $i")
                            emit(i)
                            pause(300)
                        }
                    }
                        .map { value ->
                            log("map $value")
                            value * 10
                        }
                        .filter { it != 20 }
                        .collect { log("collect $it") }
                }
            },

            Experiment(
                id = "terminal",
                title = "Нужно одно значение",
                description = "Проверим, что станет с источником, когда `first()` взял значение. Flow `numbers` " +
                    "готов отдать пять чисел, а корутина `collector` берёт первое. `finally` " +
                    "пишет «источник остановлен», когда блок завершился — сам или отменой.\n" +
                    "Предскажи: сколько раз появится «emit» и когда — «источник остановлен»?",
            ) {
                val numbers = flow {
                    try {
                        for (i in 1..5) {
                            pause(400)
                            log("emit $i")
                            emit(i)
                        }
                    } finally {
                        log("источник остановлен")
                    }
                }
                scope.launch(name("collector")) {
                    watch()
                    // first() останавливает flow исключением
                    // из emit — поэтому сработает finally
                    log("first() = ${numbers.first()}")
                }
            },

            Experiment(
                id = "emit-wrong-context",
                title = "emit из withContext",
                description = "Проверим, пропустит ли Flow `emit` из чужого контекста. Это ошибка из ситуации урока: " +
                    "flow `broken` отдаёт значение изнутри `withContext(Dispatchers.IO)`, а корутина " +
                    "`collector` его собирает.\n" +
                    "Предскажи: напечатает ли `collector` строку лога или приложение упадёт?",
                timeline = null,
            ) {
                val broken = flow {
                    withContext(Dispatchers.IO) {
                        emit(1)
                    }
                }
                scope.launch(name("collector")) {
                    watch()
                    broken.collect { log("получил $it") }
                }
            },

            Experiment(
                id = "flow-on",
                title = "Чтение в фоне",
                logThreads = true,
                description = "Проверим, где после `flowOn` работают источник и коллектор. Источник `source` читает " +
                    "файл, корутина экрана `collector` показывает строки; `flowOn` увёл источник на IO, " +
                    "`worker-1` — thread из пула IO.\n" +
                    "Предскажи: где пойдут «читаю» и «показываю» — на main или на `worker-1`? И ждёт ли " +
                    "чтение показа?",
            ) {
                val source = flow {
                    watch()
                    for (i in 1..3) {
                        log("читаю строку $i")
                        pause(500)
                        emit(i)
                    }
                }
                scope.launch(name("collector")) {
                    watch()
                    suspended("collect") {
                        source
                            .flowOn(Dispatchers.IO + name("source"))
                            .collect { log("показываю строку $it") }
                    }
                }
            },
        )
    }
}
