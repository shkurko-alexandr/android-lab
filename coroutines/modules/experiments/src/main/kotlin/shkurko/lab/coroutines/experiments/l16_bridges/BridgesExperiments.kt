package shkurko.lab.coroutines.experiments.l16_bridges

import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 16: опыты для экрана. Что изучаем — в Bridges.kt.

val bridgesExperiments = ExperimentTopic(
    number = 16,
    title = "callbackFlow и channelFlow",
    summary = "Мосты к старому коду: callbackFlow превращает слушателя в Flow и снимает его в awaitClose. " +
        "channelFlow — flow, в который шлют несколько корутин.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "callback-flow",
                title = "Когда unregister",
                description = "Экран карты `map` собирает точки из `locations()` — это `callbackFlow` со " +
                    "слушателем GPS. `gps` пишет в лог register, unregister и «остановлен», когда слушателей " +
                    "не осталось. Сбор кончается так: экран берёт 4 точки или его закрывает `navigation`.\n" +
                    "Предскажи: в каком случае появится unregister?",
                steps = listOf(
                    ExperimentStep("взял 4 точки") {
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
                    ExperimentStep("экран закрыли") {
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
                title = "Кэш, потом сервер",
                description = "Экран чатов `screen` собирает flow `feed`. Внутри `channelFlow` две корутины: " +
                    "`cache` отдаёт список из кэша через 0.3s, `server` — свежий с сервера через 1.2s.\n" +
                    "Предскажи: что и в каком порядке покажет экран и когда закончится `collect`?",
            ) {
                val feed = channelFlow {
                    launch(name("cache")) {
                        watch()
                        pause(300)
                        send("чаты из кэша")
                    }
                    launch(name("server")) {
                        watch()
                        pause(1200)
                        send("чаты с сервера")
                    }
                }
                scope.launch(name("screen")) {
                    watch()
                    suspended("collect") {
                        feed.collect { log("показываю $it") }
                    }
                    log("collect закончился")
                }
            },
        )
    }
}
