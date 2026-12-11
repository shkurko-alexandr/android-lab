package shkurko.lab.coroutines.experiments.l16_bridges

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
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
                description = "Проверим, когда `callbackFlow` снимает слушателя GPS. Экран карты " +
                    "`map` собирает точки из `locations()`. `gps` пишет в " +
                    "лог register, unregister и «остановлен», когда слушателей не осталось. Экран берёт 4 " +
                    "точки, или его закрывает `navigation`.\n" +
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
                description = "Проверим, что будет с `callbackFlow` без `awaitClose`. Тот же `gps`, экран `map` " +
                    "начинает собирать flow.\n" +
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
                title = "Пока список открыт",
                description = "Проверим, сколько живёт работа внутри `channelFlow`. Repository отдаёт экрану " +
                    "`screen` список чатов из базы `db`, а `refresh` тем временем обновляет базу с сервера. " +
                    "Сервер отвечает за 1.2s, экран закрывают позже или раньше.\n" +
                    "Предскажи: что покажет экран и чем кончится `refresh` в каждом случае?",
                timeline = Timeline(startWindow = 3.seconds, logEnds = true),
                steps = listOf(
                    ExperimentStep("закрыли позже") {
                        val db = MutableStateFlow("3 чата из базы")
                        val chats = channelFlow {
                            launch(name("refresh")) {
                                watch()
                                pause(1200) // сервер
                                db.value = "5 чатов с сервера"
                            }
                            db.collect { send(it) }
                        }
                        scope.launch(name("screen")) {
                            watch()
                            suspended("collect") {
                                chats.collect { log("показываю $it") }
                            }
                        }.cancelAfter(2000.milliseconds)
                    },
                    ExperimentStep("закрыли раньше") {
                        val db = MutableStateFlow("3 чата из базы")
                        val chats = channelFlow {
                            launch(name("refresh")) {
                                watch()
                                pause(1200) // сервер
                                db.value = "5 чатов с сервера"
                            }
                            db.collect { send(it) }
                        }
                        scope.launch(name("screen")) {
                            watch()
                            suspended("collect") {
                                chats.collect { log("показываю $it") }
                            }
                        }.cancelAfter(600.milliseconds)
                    },
                ),
            ),
        )
    }
}
