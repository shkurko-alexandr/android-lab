package shkurko.lab.coroutines.lessons.l16_bridges

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 16: опыты для экрана. Что изучаем — в Bridges.kt.

object BridgesExperiments : ExperimentTopic(
    number = 16,
    title = "callbackFlow и channelFlow",
    summary = "Мосты к старому коду: callbackFlow превращает слушателя в Flow и снимает его в awaitClose. " +
        "channelFlow — поток, в который шлют несколько корутин.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        listOf(
            Experiment(
                id = "callback-flow",
                title = "callbackFlow",
                logThreads = true,
                description = "\"GPS\" шлёт точки из своего потока через слушателя; locations() (callbackFlow) " +
                    "регистрирует его при collect. Поток кончается — awaitClose снимает слушателя: " +
                    "\"unregister\" в логе. «take(4)»: 4 точки и конец. «Уйти с экрана»: через 1,5 с " +
                    "экран отменяют — GPS останавливается, батарею не тратим.",
                steps = listOf(
                    ExperimentStep("take(4)") {
                        // gps сам пишет в лог: register, unregister
                        val gps = GpsSource { logPlain(it) }
                        scope.launch(CoroutineName("map")) {
                            watch()
                            suspended("collect") {
                                gps.locations().take(4).collect {
                                    log("показываю $it")
                                }
                            }
                            log("collect закончился")
                        }
                    },
                    ExperimentStep("Уйти с экрана") {
                        val gps = GpsSource { logPlain(it) }
                        val name = CoroutineName("screen")
                        val screen = scope.launch(name) {
                            watch()
                            suspended("collect") {
                                gps.locations().collect {
                                    log("показываю $it")
                                }
                            }
                        }
                        scope.launch(CoroutineName("navigation")) {
                            watch()
                            pause(1500)
                            log("ушли с экрана: cancel()")
                            screen.cancel()
                        }
                    },
                ),
            ),

            Experiment(
                id = "no-await-close",
                title = "Без awaitClose",
                description = "callbackFlow без awaitClose: блок кончается сразу, а слушатель остался бы " +
                    "висеть навсегда. Поэтому callbackFlow падает с IllegalStateException 💥 — " +
                    "awaitClose обязателен.",
                timeline = null,
            ) {
                // gps сам пишет в лог: register, unregister
                val gps = GpsSource { logPlain(it) }
                val leaky = callbackFlow {
                    gps.register { trySend(it) }
                }
                scope.launch(CoroutineName("map")) {
                    watch()
                    leaky.collect { log("показываю $it") }
                }
            },

            Experiment(
                id = "channel-flow",
                title = "channelFlow",
                description = "cacheThenNetwork (channelFlow) запускает две корутины: кэш (0,3 с) и сеть " +
                    "(1,2 с), обе шлют в один поток. Экран сначала показывает кэш, потом свежие " +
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

    /** Загрузка «[name]» за [ms] — своя дорожка. */
    private suspend fun Tracer.load(
        name: String,
        ms: Long,
    ): String = withContext(CoroutineName(name)) {
        watch()
        pause(ms)
        "данные из $name"
    }
}
