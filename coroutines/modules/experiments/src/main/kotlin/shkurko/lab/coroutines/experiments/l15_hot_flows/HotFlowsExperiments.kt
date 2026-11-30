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
    summary = "Горячий flow работает сам по себе: collect не заканчивается, поздний подписчик видит только " +
        "текущее. StateFlow хранит состояние, SharedFlow раздаёт события, shareIn делит один источник.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "cold-vs-state",
                title = "Два экрана",
                description = "Список чатов собирают два экрана: `screen-1` и `screen-2`. Сервер `server` пишет " +
                    "«запрос», через 0.4s отдаёт «чаты». Сначала экраны собирают холодный `chats()`, потом " +
                    "`StateFlow` из `stateIn` — его экраны в 1s закрывают («отписываем»).\n" +
                    "Предскажи: сколько будет «запрос» и закончится ли `collect` сам?",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("холодный") {
                        val chats = chats()
                        repeat(2) { i ->
                            scope.launch(name("screen", i)) {
                                watch()
                                chats.collect { log("показываю $it") }
                                log("collect закончился")
                            }
                        }
                    },
                    ExperimentStep("stateIn") {
                        val chats = chats().stateIn(
                            scope,
                            SharingStarted.Eagerly,
                            "пусто",
                        )
                        val screens = List(2) { i ->
                            scope.launch(name("screen", i)) {
                                watch()
                                chats.collect { log("показываю $it") }
                                log("collect закончился")
                            }
                        }
                        screens.cancelAfter(1.seconds)
                    },
                ),
            ),

            Experiment(
                id = "state-flow",
                title = "Поворот экрана",
                description = "Функция репозитория `unreadCount()` — flow числа непрочитанных: сервер " +
                    "`server` присылает 1, 2, 3. ViewModel делает из него `StateFlow` через `stateIn`. В 1s " +
                    "экран `before` закрыли поворотом («отписываем»), подписался новый `after`.\n" +
                    "Предскажи: что `after` покажет сразу и начнёт ли `server` заново?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val unread = unreadCount().stateIn(
                    scope,
                    SharingStarted.Eagerly,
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
                id = "same-list",
                title = "Тот же список",
                description = "Сообщения чата лежат в `MutableStateFlow` `messages`, экран `chat` пишет «вижу N» " +
                    "— сколько их видно. Сервер `server` дважды шлёт сообщение. В одном шаге список " +
                    "меняют на месте, в другом кладут новый. Заметит ли `StateFlow` правку на месте?\n" +
                    "Предскажи: сколько сообщений увидит экран в каждом шаге?",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("на месте") {
                        val list = mutableListOf("привет")
                        val messages =
                            MutableStateFlow<List<String>>(list)
                        val chat = scope.launch(name("chat")) {
                            watch()
                            messages.collect { log("вижу ${it.size}") }
                        }
                        scope.launch(name("server")) {
                            watch()
                            for (text in listOf("как дела?", "ок")) {
                                pause(400)
                                list += text
                                messages.value = list
                            }
                        }
                        chat.cancelAfter(1200.milliseconds)
                    },
                    ExperimentStep("копия") {
                        val messages =
                            MutableStateFlow(listOf("привет"))
                        val chat = scope.launch(name("chat")) {
                            watch()
                            messages.collect { log("вижу ${it.size}") }
                        }
                        scope.launch(name("server")) {
                            watch()
                            for (text in listOf("как дела?", "ок")) {
                                pause(400)
                                messages.value = messages.value + text
                            }
                        }
                        chat.cancelAfter(1200.milliseconds)
                    },
                ),
            ),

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
                description = "Сокет `socket` присылает 8 сообщений и пишет «пришло N». Два экрана собирают его " +
                    "через `shareIn` (`hot-1`, `hot-2`) и в 1.5s закрываются («отписываем»). Сравниваем " +
                    "`Eagerly` и `WhileSubscribed(1000)`.\n" +
                    "Предскажи: когда «пришло» кончится в каждом шаге?",
                timeline = Timeline(startWindow = 4.seconds),
                steps = listOf(
                    ExperimentStep("Eagerly") {
                        val hot = socket().shareIn(
                            scope,
                            SharingStarted.Eagerly,
                        )
                        val screens = List(2) { i ->
                            scope.launch(name("hot", i)) {
                                watch()
                                hot.collect { log("показываю $it") }
                            }
                        }
                        screens.cancelAfter(1500.milliseconds)
                    },
                    ExperimentStep("WhileSubscribed") {
                        val hot = socket().shareIn(
                            scope,
                            SharingStarted.WhileSubscribed(1000),
                        )
                        val screens = List(2) { i ->
                            scope.launch(name("hot", i)) {
                                watch()
                                hot.collect { log("показываю $it") }
                            }
                        }
                        screens.cancelAfter(1500.milliseconds)
                    },
                ),
            ),
        )
    }
}

/** Список чатов с сервера: один запрос, ответ через 0.4s. */
private fun Tracer.chats(): Flow<String> = flow {
    watch()
    log("запрос")
    pause(400)
    emit("чаты")
}.flowOn(name("server"))

/** Число непрочитанных с сервера: 1, 2, 3 раз в 0.4s. */
private fun Tracer.unreadCount(): Flow<Int> = flow {
    watch()
    for (n in 1..3) {
        pause(400)
        log("пришло $n")
        emit(n)
    }
}.flowOn(name("server"))

/** Сокет мессенджера: 8 сообщений раз в 0.4s, пока flow собирают. */
private fun Tracer.socket(): Flow<Int> = flow {
    watch()
    for (i in 1..8) {
        pause(400)
        log("пришло $i")
        emit(i)
    }
}.flowOn(name("socket"))
