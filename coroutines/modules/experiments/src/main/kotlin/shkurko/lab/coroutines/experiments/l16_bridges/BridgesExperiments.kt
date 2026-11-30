package shkurko.lab.coroutines.experiments.l16_bridges

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 16: опыты для экрана. Что изучаем — в Bridges.kt.

val bridgesExperiments = ExperimentTopic(
    number = 16,
    title = "callbackFlow и channelFlow",
    summary = "Мосты к старому коду: callbackFlow превращает слушателя в Flow и снимает его в awaitClose. " +
        "channelFlow — поток, в который шлют несколько корутин.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "callback-flow",
                title = "Геопозиция в чате",
                logThreads = true,
                description = "Человек делится в чате геопозицией. `gps` — SDK: зовёт слушателя со своего " +
                    "потока `[gps]` и пишет в лог register, unregister и «остановлен». Экран `map` " +
                    "собирает `locations()`: в одном шаге берёт 4 точки, в другом его закрывает `navigation`.\n" +
                    "Предскажи: когда появится unregister и что станет с GPS?",
                steps = listOf(
                    ExperimentStep("take(4)") {
                        // gps сам пишет в лог: register, unregister
                        val gps = GpsSource { logPlain(it) }
                        scope.launch(name("map")) {
                            watch()
                            suspended("collect") {
                                gps.locations().take(4).collect {
                                    log("показываю $it")
                                }
                            }
                            log("collect закончился")
                        }
                    },
                    ExperimentStep("уйти") {
                        val gps = GpsSource { logPlain(it) }
                        val map = scope.launch(name("map")) {
                            watch()
                            suspended("collect") {
                                gps.locations().collect {
                                    log("показываю $it")
                                }
                            }
                        }
                        scope.launch(name("navigation")) {
                            watch()
                            pause(1500)
                            log("ушли с экрана: cancel()")
                            map.cancel()
                        }
                    },
                ),
            ),

            Experiment(
                id = "no-await-close",
                title = "Без awaitClose",
                description = "Тот же `gps`, но в `callbackFlow` забыли `awaitClose`. Экран `map` начинает " +
                    "собирать flow.\n" +
                    "Предскажи: что будет сразу после register?",
                timeline = null,
            ) {
                // gps сам пишет в лог: register, unregister
                val gps = GpsSource { logPlain(it) }
                val leaky = callbackFlow {
                    gps.register { trySend(it) }
                }
                scope.launch(name("map")) {
                    watch()
                    leaky.collect { log("показываю $it") }
                }
            },

            Experiment(
                id = "channel-flow",
                title = "channelFlow",
                description = "cacheThenNetwork (channelFlow) запускает две корутины: кэш (0.3s) и сеть " +
                    "(1.2s), обе шлют в один поток. Экран сначала показывает кэш, потом свежие " +
                    "данные. В обычном flow { } emit из launch запрещён.",
            ) {
                scope.launch(CoroutineName("screen")) {
                    watch()
                    suspended("collect") {
                        cacheThenNetwork(
                            cache = { load("cache", 300) },
                            network = { load("network", 1200) },
                        ).collect { log("показываю: $it") }
                    }
                }
            },
        )
    }
}

/** Загрузка «[name]» за [ms] — своя дорожка. */
private suspend fun Tracer.load(
    name: String,
    ms: Long,
): String = withContext(CoroutineName(name)) {
    watch()
    pause(ms)
    "данные из $name"
}
