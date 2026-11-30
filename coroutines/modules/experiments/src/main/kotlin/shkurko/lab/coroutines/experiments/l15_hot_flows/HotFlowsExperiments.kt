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
import kotlinx.coroutines.flow.stateIn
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
                description = "Репозиторий отдаёт число непрочитанных flow `unreadCount()`: сервер `server` " +
                    "присылает 1, 1, 2, 3. ViewModel делает из него `StateFlow` через `stateIn`. В 1s экран " +
                    "`before` отменили поворотом («отписываем»), подписался новый `after`.\n" +
                    "Предскажи: что `after` покажет сразу и начнёт ли `server` заново?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val unread = unreadCount().stateIn(
                    scope,
                    SharingStarted.WhileSubscribed(5000),
                    0,
                )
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
                description = "Чат: `source` раз в 0.5s шлёт событие e1, e2, e3 в два `SharedFlow`: `events` " +
                    "без replay и `replayed` с `replay = 2`. Через 1.2s подписываются два экрана: " +
                    "`screen-1` на `events` и `screen-2` на `replayed`.\n" +
                    "Предскажи: что каждый экран получит сразу при подписке?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val events = MutableSharedFlow<String>()
                val replayed =
                    MutableSharedFlow<String>(replay = 2)
                scope.launch(name("source")) {
                    watch()
                    for (i in 1..3) {
                        pause(500)
                        events.emit("e$i")
                        replayed.emit("e$i")
                    }
                }
                val first = scope.launch(name("screen", 0)) {
                    watch()
                    pause(1200)
                    events.collect { log("получил $it") }
                }
                val second = scope.launch(name("screen", 1)) {
                    watch()
                    pause(1200)
                    replayed.collect { log("получил $it") }
                }
                listOf(first, second)
                    .cancelAfter(2500.milliseconds)
            },

            Experiment(
                id = "cold-vs-hot",
                title = "Сокет на двоих",
                description = "`socket()` — холодный flow сообщений, источник `socket` пишет «пришло N». Два " +
                    "экрана собирают его напрямую (`cold-1`, `cold-2`) или через `shareIn` с " +
                    "`WhileSubscribed(1000)` (`hot-1`, `hot-2`). В 1.5s экраны закрыли.\n" +
                    "Предскажи: сколько раз будет «пришло 1» и когда «пришло» кончится?",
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
                        subs.cancelAfter(1500.milliseconds)
                    },
                    ExperimentStep("shareIn") {
                        val hot = socket().shareIn(
                            scope,
                            SharingStarted.WhileSubscribed(1000),
                        )
                        val subs = List(2) { i ->
                            scope.launch(name("hot", i)) {
                                watch()
                                hot.collect { log("показываю $it") }
                            }
                        }
                        subs.cancelAfter(1500.milliseconds)
                    },
                ),
            ),
        )
    }
}

/** Число непрочитанных с сервера: 1, 1, 2, 3 раз в 0.4s. */
private fun Tracer.unreadCount(): Flow<Int> = flow {
    watch()
    for (n in listOf(1, 1, 2, 3)) {
        pause(400)
        log("пришло $n")
        emit(n)
    }
}.flowOn(name("server"))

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
