package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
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
                                likes.update { count ->
                                    crunch(50)
                                    count + 1
                                }
                            }
                        }.logOnComplete { "${likes.value}/40" }
                    },
                ),
            ),

            Experiment(
                id = "late-subscriber",
                title = "Поздний подписчик",
                description = "Чат: `source` раз в 0.5s меняет `state` (s1, s2, s3) и шлёт событие (e1, e2, " +
                    "e3) в `events` без replay и в `replayed` с `replay = 2`. Через 1.2s подписываются три " +
                    "экрана: `state`, `shared` на `events` и `replay` на `replayed`.\n" +
                    "Предскажи: что каждый экран получит сразу при подписке?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val state = MutableStateFlow("s0")
                val events = MutableSharedFlow<String>()
                val replayed = MutableSharedFlow<String>(
                    replay = 2,
                )
                scope.launch(name("source")) {
                    watch()
                    for (i in 1..3) {
                        pause(500)
                        state.value = "s$i"
                        events.emit("e$i")
                        replayed.emit("e$i")
                    }
                }
                val a = scope.launch(name("state")) {
                    watch()
                    pause(1200)
                    state.collect { log("получил $it") }
                }
                val b = scope.launch(name("shared")) {
                    watch()
                    pause(1200)
                    events.collect { log("получил $it") }
                }
                val c = scope.launch(name("replay")) {
                    watch()
                    pause(1200)
                    replayed.collect { log("получил $it") }
                }
                listOf(a, b, c).cancelAfter(2500.milliseconds)
            },

            Experiment(
                id = "cold-vs-hot",
                title = "Сокет на двоих",
                description = "Мессенджер: `socket()` — холодный flow новых сообщений. Его источник `socket` " +
                    "пишет в лог «пришло N». Два экрана подписываются на него: сначала прямо (`cold-1`, " +
                    "`cold-2`), потом через `shareIn` (`hot-1`, `hot-2`).\n" +
                    "Предскажи: сколько раз в логе будет «пришло 1» с каждой кнопкой?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("холодный") {
                        val cold = socket()
                        val subs = List(2) { i ->
                            scope.launch(name("cold", i)) {
                                watch()
                                cold.collect { log("показываю $it") }
                            }
                        }
                        subs.cancelAfter(2.seconds)
                    },
                    ExperimentStep("shareIn") {
                        val hot = socket().shareIn(
                            scope,
                            SharingStarted.WhileSubscribed(),
                        )
                        val subs = List(2) { i ->
                            scope.launch(name("hot", i)) {
                                watch()
                                hot.collect { log("показываю $it") }
                            }
                        }
                        subs.cancelAfter(2.seconds)
                    },
                ),
            ),

            Experiment(
                id = "while-subscribed",
                title = "Экран ушёл",
                description = "Экран чата `A` собирает общий flow сокета с `WhileSubscribed(1000)`. В 1.5s " +
                    "`A` закрыли («отписываем»), в 3.5s открыли экран `B`. «пришло» в логе кончилось — " +
                    "сокет `socket` закрыт.\n" +
                    "Предскажи: сколько сообщений придёт после ухода `A` и с какого номера начнёт `B`?",
                timeline = Timeline(startWindow = 7.seconds),
            ) {
                val shared = socket().shareIn(
                    scope,
                    SharingStarted.WhileSubscribed(1000),
                )
                val a = scope.launch(name("A")) {
                    watch()
                    shared.collect { log("показываю $it") }
                }
                a.cancelAfter(1500.milliseconds)
                val b = scope.launch(name("B")) {
                    watch()
                    pause(3500)
                    shared.collect { log("показываю $it") }
                }
                b.cancelAfter(4500.milliseconds)
            },
        )
    }
}

/** Сокет мессенджера: новое сообщение раз в 0.4s, пока flow собирают. */
private fun Tracer.socket(): Flow<Int> = flow {
    watch()
    var i = 0
    while (true) {
        pause(400)
        log("пришло ${++i}")
        emit(i)
    }
}.flowOn(name("socket"))
