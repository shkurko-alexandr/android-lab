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
    title = "Flow: холодные потоки",
    summary = "Flow — описание потока значений: пока нет collect, ничего не происходит. emit и collect " +
        "идут в одной корутине, шаг за шагом. Контекст источника меняет только flowOn.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "cold-start",
                title = "Секунда до collect",
                description = "Корутина `collector` создала поток `numbers`, а собирает его только через " +
                    "секунду. Строка «блок flow запущен» — первая строка кода внутри " +
                    "`flow { }`. Проверяем, запускает ли поток само создание. Предскажи: «блок flow запущен» " +
                    "появится сразу или через 1s? И на чьей дорожке?",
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
                    log("flow создан, жду 1s")
                    pause(1000)
                    numbers.collect { log("получил $it") }
                    log("collect закончился")
                }
            },

            Experiment(
                id = "two-collects",
                title = "Два экрана",
                description = "Два экрана, `экран A` и `экран B`, собирают один поток `rates`. Он раз в " +
                    "секунду спрашивает курс у сервера, а сервер опыта знает три курса. `экран B` открыли на " +
                    "1.2s позже. Проверяем, делят ли экраны один поток. Предскажи: сколько запросов уйдёт на " +
                    "сервер и с какого курса начнёт `экран B`?",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                val quotes = listOf("92,41", "92,38", "92,45")
                var requests = 0
                val rates = flow {
                    for (rate in quotes) {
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
                description = "Корутина `collector` собирает поток из четырёх чисел через `map` и `filter`. Строки " +
                    "«emit», «map» и «collect» в логе показывают, где сейчас значение. Проверяем, идут ли " +
                    "значения по одному. Предскажи: какая строка будет после «emit 1»? И дойдёт ли до " +
                    "`collect` число 2?",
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
                description = "Поток `numbers` готов отдать пять чисел, а `collector` берёт только первое через " +
                    "`first()`. `finally` в потоке пишет «источник остановлен», когда блок завершился — сам или " +
                    "отменой. Проверяем, что станет с источником. Предскажи: сколько раз появится «emit» и " +
                    "когда — «источник остановлен»?",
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
                    log("first() = ${numbers.first()}")
                }
            },

            Experiment(
                id = "emit-wrong-context",
                title = "emit из withContext",
                description = "Повторим ошибку из ситуации урока: поток `broken` отдаёт значение изнутри " +
                    "`withContext(Dispatchers.IO)`, а корутина `collector` его собирает. Проверяем, " +
                    "пропустит ли Flow такой emit. Предскажи: напечатает ли `collector` строку лога или " +
                    "приложение упадёт?",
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
                description = "Источник `source` читает строки файла, корутина экрана `collector` их показывает. " +
                    "`flowOn` увёл источник на IO, а `name(\"source\")` даёт ему имя в логе. `worker-1` в логе — " +
                    "поток (thread) общего пула Default и IO. Предскажи: на каких потоках будут «читаю» и «показываю»?",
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
