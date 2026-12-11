package shkurko.lab.coroutines.experiments.l12_backpressure

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 12: опыты для экрана. Что изучаем — в Backpressure.kt.

@OptIn(FlowPreview::class)
val backpressureExperiments = ExperimentTopic(
    number = 12,
    title = "Flow: backpressure",
    summary = "Быстрый источник и медленный коллектор: без буфера источник ждёт. buffer, conflate, " +
        "collectLatest, debounce и sample — пять способов развести их по-разному.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "slow-collector",
                title = "Медленный экран",
                description = "Проверим, кто задаёт темп flow без буфера: источник или коллектор. На фитнес-часах " +
                    "датчик `pulse` меряет пульс раз в 0.2s, а корутина экрана `ui` перерисовывает цифру за " +
                    "0.5s.\n" +
                    "Предскажи: за сколько пройдут все 6 замеров — за 1.2s, за 3s или дольше?",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                scope.launch(name("ui")) {
                    watch()
                    pulse().collect { draw(it) }
                    log("готово")
                }
            },

            Experiment(
                id = "only-fresh",
                title = "Только свежее",
                description = "Сравним, какие замеры доходят до экрана с `conflate` и `collectLatest`. Тот же " +
                    "«Медленный экран»: пока `ui` перерисовывает цифру, датчик успевает сделать два замера. " +
                    "Датчик — в своей корутине `sensor`, `flowOn` только даёт ей имя.\n" +
                    "Предскажи для каждой кнопки: какие замеры часы покажут до конца?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("conflate") {
                        scope.launch(name("ui")) {
                            watch()
                            suspended("collect") {
                                pulse()
                                    .flowOn(name("sensor"))
                                    .conflate()
                                    .collect { draw(it) }
                            }
                            log("готово")
                        }
                    },
                    ExperimentStep("collectLatest") {
                        scope.launch(name("ui")) {
                            watch()
                            suspended("collectLatest") {
                                pulse()
                                    .flowOn(name("sensor"))
                                    .collectLatest { draw(it) }
                            }
                            log("готово")
                        }
                    },
                ),
            ),

            Experiment(
                id = "debounce",
                title = "Поиск по мере ввода",
                description = "Проверим, сколько запросов к серверу оставит `debounce` от набора текста. В поиске " +
                    "мессенджера человек набирает \"kot\", замирает, допечатывает \"kotlin\" и снова " +
                    "замирает. Корутина `search` собирает текст через `debounce`.\n" +
                    "Предскажи: на какие тексты `search` напишет «ищу»?",
                timeline = null,
            ) {
                scope.launch(name("search")) {
                    watch()
                    typing()
                        .debounce(300)
                        .collect { log("ищу \"$it\"") }
                }
            },

            Experiment(
                id = "sample",
                title = "Прогресс отправки",
                description = "Проверим, какие значения пропустит `sample` и отдаст ли он последнее. " +
                    "Мессенджер отправляет видео: загрузка `upload` сообщает прогресс по 25 % раз в 0.2s, а " +
                    "корутина экрана `progress` берёт свежее значение через `sample`.\n" +
                    "Предскажи: какие проценты `progress` покажет и будет ли среди них 100 %?",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                scope.launch(name("progress")) {
                    watch()
                    suspended("collect") {
                        upload()
                            .sample(500)
                            .collect { log("показываю $it %") }
                    }
                }
            },
        )
    }
}

/** Датчик пульса: 6 замеров раз в 0.2s. */
private fun Tracer.pulse(): Flow<Int> = flow {
    watch()
    for (i in 1..6) {
        pause(200)
        log("emit $i")
        emit(i)
    }
}

/** Медленная перерисовка цифры на часах — 0.5s. */
private suspend fun Tracer.draw(value: Int) {
    log("рисую $value")
    pause(500)
    log("нарисовал $value")
}

/** Набор «kotlin»: человек замирает после «kot» и в конце — debounce отдаёт по паузе, а не по концу flow. */
private fun Tracer.typing(): Flow<String> = flow {
    val word = "kotlin"
    for (n in 1..word.length) {
        emit(word.take(n))
        pause(100)
        if (n == 3) pause(500)
    }
    pause(500)
}

/** Прогресс отправки по 25 % раз в 0.2s: 100 % придёт на 0.8s и кончит flow до отметки sample на 1.0s. */
private fun Tracer.upload(): Flow<Int> = flow {
    watch()
    var percent = 0
    do {
        pause(200)
        percent += 25
        emit(percent)
    } while (percent < 100)
}.flowOn(name("upload"))
