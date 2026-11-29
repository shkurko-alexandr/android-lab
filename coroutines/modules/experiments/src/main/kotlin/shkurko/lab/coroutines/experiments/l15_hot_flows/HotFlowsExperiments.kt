package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name
import shkurko.lab.coroutines.experiments.l06_cancellation.crunch

// Урок 15: опыты для экрана. Что изучаем — в HotFlows.kt.

val hotFlowsExperiments = ExperimentTopic(
    number = 15,
    title = "StateFlow и SharedFlow",
    summary = "Горячий поток живёт сам по себе: collect не заканчивается, поздний подписчик видит только " +
        "текущее. StateFlow хранит состояние, SharedFlow раздаёт события, shareIn делит один источник.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "state-flow",
                title = "Поворот экрана",
                description = "Мессенджер: ViewModel хранит число непрочитанных в `StateFlow` `unread`, сервер " +
                    "`server` его меняет. В 1s телефон повернули: экран `before` отменён («отписываем»), " +
                    "подписался новый экран `after`.\n" +
                    "Предскажи: что `after` покажет сразу и придёт ли второй «1» от сервера?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val unread = MutableStateFlow(0)
                scope.launch(name("server")) {
                    watch()
                    for (n in listOf(1, 1, 2, 3)) {
                        pause(400)
                        unread.value = n
                    }
                }
                val before = scope.launch(name("before")) {
                    watch()
                    unread.collect { log("показываю $it") }
                }
                before.cancelAfter(1.seconds)
                val after = scope.launch(name("after")) {
                    watch()
                    pause(1000)
                    unread.collect { log("показываю $it") }
                }
                after.cancelAfter(2500.milliseconds)
            },

            Experiment(
                id = "state-update",
                title = "Четыре лайка сразу",
                logThreads = true,
                description = "Сообщение в групповом чате лайкают сразу несколько человек. Корутины C-1…C-4 " +
                    "на `Dispatchers.Default` по 10 раз прибавляют лайк в `StateFlow` `likes`, между чтением " +
                    "и записью — 50ms вычислений. В конце лог: сколько из 40 дошло.\n" +
                    "Предскажи для `value` и `update`: сколько из 40 и что дольше?",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("value") {
                        val likes = MutableStateFlow(0)
                        scope.launchMany(4, Dispatchers.Default) {
                            repeat(10) {
                                val read = likes.value
                                crunch(50)
                                likes.value = read + 1
                            }
                        }.logOnComplete { "${likes.value}/40" }
                    },
                    ExperimentStep("update") {
                        val likes = MutableStateFlow(0)
                        scope.launchMany(4, Dispatchers.Default) {
                            repeat(10) {
                                likes.update {
                                    crunch(50)
                                    it + 1
                                }
                            }
                        }.logOnComplete { "${likes.value}/40" }
                    },
                ),
            ),

            Experiment(
                id = "late-subscriber",
                title = "Поздний подписчик",
                description = "Источник раз в 0.5s меняет состояние и шлёт событие. Подписчики приходят " +
                    "через 1.2s. StateFlow — сразу текущее \"s2\". SharedFlow без replay пропустил e1, e2 — " +
                    "получит только e3. SharedFlow(replay = 2) сразу отдаёт два последних: e1, e2, потом e3.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val state = MutableStateFlow("s0")
                val events = MutableSharedFlow<String>()
                val replayed = MutableSharedFlow<String>(
                    replay = 2,
                )
                scope.launch(CoroutineName("source")) {
                    watch()
                    for (i in 1..3) {
                        pause(500)
                        state.value = "s$i"
                        events.emit("e$i")
                        replayed.emit("e$i")
                    }
                }
                val a = scope.launch(CoroutineName("state")) {
                    watch()
                    pause(1200)
                    state.collect { log("получил $it") }
                }
                val b = scope.launch(CoroutineName("shared")) {
                    watch()
                    pause(1200)
                    events.collect { log("получил $it") }
                }
                val c = scope.launch(CoroutineName("replay")) {
                    watch()
                    pause(1200)
                    replayed.collect { log("получил $it") }
                }
                listOf(a, b, c).cancelAfter(2500.milliseconds)
            },

            Experiment(
                id = "cold-vs-hot",
                title = "Холодный и горячий",
                description = "\"Два на холодный\": каждый подписчик запускает источник заново — " +
                    "\"читаю\" в логе вдвое чаще. \"Два на shareIn\": один источник со своей " +
                    "дорожкой на обоих, значения общие.",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("Два на холодный") {
                        val cold = sensor()
                        val subs = List(2) { i ->
                            scope.launch(name("cold", i)) {
                                watch()
                                cold.collect { log("получил $it") }
                            }
                        }
                        subs.cancelAfter(2.seconds)
                    },
                    ExperimentStep("Два на shareIn") {
                        val hot = sensor().shareIn(
                            scope,
                            SharingStarted.WhileSubscribed(),
                        )
                        val subs = List(2) { i ->
                            scope.launch(name("hot", i)) {
                                watch()
                                hot.collect { log("получил $it") }
                            }
                        }
                        subs.cancelAfter(2.seconds)
                    },
                ),
            ),

            Experiment(
                id = "while-subscribed",
                title = "WhileSubscribed",
                description = "sharedWhileSubscribed(1000): источник стартует с подписчиком \"A\". " +
                    "A уходит в 1.5s — источник ещё секунду работает и засыпает ✕. " +
                    "Подписчик \"B\" в 3.5s будит его снова — новая дорожка источника.",
                timeline = Timeline(startWindow = 7.seconds),
            ) {
                val shared = sensor()
                    .sharedWhileSubscribed(scope, 1000)
                val a = scope.launch(CoroutineName("A")) {
                    watch()
                    shared.collect { log("получил $it") }
                }
                a.cancelAfter(1500.milliseconds)
                val b = scope.launch(CoroutineName("B")) {
                    watch()
                    pause(3500)
                    shared.collect { log("получил $it") }
                }
                b.cancelAfter(4500.milliseconds)
            },
        )
    }
}

/** Датчик: «читает» значение раз в 0.4s, бесконечно. */
private fun Tracer.sensor(): Flow<Int> = flow {
    watch()
    var i = 0
    while (true) {
        pause(400)
        log("читаю ${++i}")
        emit(i)
    }
}.flowOn(CoroutineName("sensor"))
