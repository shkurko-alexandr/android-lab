package shkurko.lab.coroutines.experiments.l11_cold_flow

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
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
                title = "Холодный старт",
                description = "flow { } создан сразу, но блок не выполняется: в логе тишина 1 с. " +
                    "Только collect запускает его. emit и collect — на одной дорожке: это одна " +
                    "корутина, emit просто вызывает код коллектора.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val numbers = flow {
                    log("блок flow запущен")
                    for (i in 1..3) {
                        pause(400)
                        emit(i)
                    }
                }
                scope.launch(CoroutineName("collector")) {
                    watch()
                    log("flow создан, жду 1 с")
                    pause(1000)
                    numbers.collect { log("получил $it") }
                    log("collect закончился")
                }
            },

            Experiment(
                id = "two-collects",
                title = "Два экрана",
                description = "Два экрана собирают один rates — курс доллара раз в секунду. Каждый collect " +
                    "запускает блок заново: номер запроса растёт вдвое быстрее. Экран B открыли позже, но и " +
                    "он начинает с первого ответа, 92,41, — у него свой запуск, а не подключение к чужому.",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                val answers = listOf("92,41", "92,38", "92,45")
                var requests = 0
                val rates = flow {
                    for (rate in answers) {
                        requests++
                        log("запрос к серверу №$requests")
                        emit(rate)
                        pause(1000)
                    }
                }
                scope.launch(CoroutineName("экран A")) {
                    watch()
                    rates.collect { log("USD $it") }
                }
                scope.launch(CoroutineName("экран B")) {
                    watch()
                    pause(1200, "экран открыли позже")
                    rates.collect { log("USD $it") }
                }
            },

            Experiment(
                id = "operator-chain",
                title = "Цепочка операторов",
                description = "map и filter не собирают список, а пропускают значения по одному: " +
                    "1 проходит map → filter → collect, только потом источник делает 2. " +
                    "Смотри порядок строк в логе.",
                timeline = null,
            ) {
                scope.launch(CoroutineName("collector")) {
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
                title = "first() — стоп",
                description = "Источник обещает 5 значений, но first() берёт первое и отменяет " +
                    "поток: блок flow останавливается, finally пишет \"источник остановлен\". " +
                    "Терминальный оператор и запускает, и останавливает.",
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
                scope.launch(CoroutineName("collector")) {
                    watch()
                    log("first() = ${numbers.first()}")
                }
                // под вопросом: узкий случай
            },

            Experiment(
                id = "emit-wrong-context",
                title = "emit из withContext",
                description = "emit внутри withContext(IO) — нарушение правила: flow должен отдавать " +
                    "значения в контексте коллектора. Коллектор падает с IllegalStateException " +
                    "\"Flow invariant is violated\" 💥.",
                timeline = null,
            ) {
                val broken = flow {
                    withContext(Dispatchers.IO) {
                        emit(1)
                    }
                }
                scope.launch(CoroutineName("collector")) {
                    watch()
                    broken.collect { log("не напечатается") }
                }
            },

            Experiment(
                id = "flow-on",
                title = "flowOn",
                logThreads = true,
                description = "flowOn(IO) переносит на IO всё, что выше него: у источника своя " +
                    "дорожка другого цвета. Коллектор остаётся на main. Между ними — канал: " +
                    "источник может идти на шаг впереди.",
            ) {
                val source = flow {
                    watch()
                    for (i in 1..3) {
                        log("читаю $i")
                        pause(500)
                        emit(i)
                    }
                }
                val io = Dispatchers.IO
                val name = CoroutineName("source")
                scope.launch(CoroutineName("collector")) {
                    watch()
                    suspended("collect") {
                        source.flowOn(io + name).collect {
                            log("показываю $it")
                        }
                    }
                }
            },
        )
    }
}
