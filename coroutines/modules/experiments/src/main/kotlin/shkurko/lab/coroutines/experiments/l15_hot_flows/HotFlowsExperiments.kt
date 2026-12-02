package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharingStarted.Companion.WhileSubscribed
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
                title = "Холодный и горячий",
                description = "Два экрана показывают список чатов: `screen-1` подписывается сразу, " +
                    "`screen-2` — через 0.8s, когда список уже пришёл. Каждый поход к серверу `server` — " +
                    "строка «запрос» в логе.\n" +
                    "Предскажи: сколько будет запросов в каждом шаге и что `screen-2` покажет сразу?",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("холодный flow") {
                        val chats = chats()
                        scope.launch(name("screen-1")) {
                            watch()
                            chats.collect { log("показываю $it") }
                        }
                        scope.launch(name("screen-2")) {
                            watch()
                            pause(800)
                            chats.collect { log("показываю $it") }
                        }
                    },
                    ExperimentStep("горячий stateIn") {
                        val chats = chats().stateIn(
                            scope = scope,
                            started = SharingStarted.Eagerly,
                            initialValue = "пусто",
                        )
                        scope.launch(name("screen-1")) {
                            watch()
                            chats.collect { log("показываю $it") }
                        }.cancelAfter(1500.milliseconds)
                        scope.launch(name("screen-2")) {
                            watch()
                            pause(800)
                            chats.collect { log("показываю $it") }
                        }.cancelAfter(1500.milliseconds)
                    },
                ),
            ),

            Experiment(
                id = "code-after-collect",
                title = "Код после collect",
                description = "Два экрана собирают список чатов и после `collect` пишут в лог «готово». " +
                    "`cold` собирает холодный flow, `hot` — `StateFlow` из `stateIn`. Через 1.5s экран `hot` " +
                    "закрывают.\n" +
                    "Предскажи: у кого в логе появится «готово»?",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                val cold = chats()
                val hot = chats().stateIn(
                    scope = scope,
                    started = SharingStarted.Eagerly,
                    initialValue = "пусто",
                )
                scope.launch(name("cold")) {
                    watch()
                    cold.collect { log("показываю $it") }
                    log("готово")
                }
                scope.launch(name("hot")) {
                    watch()
                    hot.collect { log("показываю $it") }
                    log("готово")
                }.cancelAfter(1500.milliseconds)
            },

            Experiment(
                id = "same-list",
                title = "Тот же список",
                description = "Сообщения чата лежат в `MutableStateFlow` `messagesState`, экран `chat` пишет " +
                    "«вижу N» — сколько сообщений видно. Сервер `server` дважды присылает новое сообщение: " +
                    "в одном шаге его добавляют в тот же список, в другом кладут новый.\n" +
                    "Предскажи: сколько сообщений увидит экран в каждом шаге?",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("тот же список") {
                        val messages = mutableListOf("привет")
                        val messagesState = MutableStateFlow(messages)
                        scope.launch(name("chat")) {
                            watch()
                            messagesState.collect {
                                log("вижу ${it.size}")
                            }
                        }.cancelAfter(1200.milliseconds)

                        scope.launch(name("server")) {
                            watch()
                            for (text in listOf("как дела?", "ок")) {
                                pause(400)
                                messages += text
                                messagesState.value = messages
                            }
                        }
                    },
                    ExperimentStep("новый список") {
                        val messagesState =
                            MutableStateFlow(listOf("привет"))
                        scope.launch(name("chat")) {
                            watch()
                            messagesState.collect {
                                log("вижу ${it.size}")
                            }
                        }.cancelAfter(1200.milliseconds)

                        scope.launch(name("server")) {
                            watch()
                            for (text in listOf("как дела?", "ок")) {
                                pause(400)
                                val oldMessages = messagesState.value
                                messagesState.value = oldMessages + text
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "state-update",
                title = "Потерянный фильтр",
                description = "Экран чатов: в `MutableStateFlow` `state` лежат номер страницы и фильтр. Корутина " +
                    "`load` подгружает следующую страницу, сервер отвечает 0.6s. Пока он отвечает, человек " +
                    "`user` меняет фильтр «все» на «новые». В конце `load` пишет, какой фильтр остался.\n" +
                    "Предскажи: какой фильтр будет в каждом шаге?",
                timeline = Timeline(startWindow = 1.seconds),
                steps = listOf(
                    ExperimentStep("старая копия") {
                        val state = MutableStateFlow(ChatsState())
                        scope.launch(name("load")) {
                            watch()
                            val old = state.value
                            pause(600) // ждём сервер
                            state.value = old.copy(page = 2)
                            log("фильтр «${state.value.filter}»")
                        }

                        scope.launch(name("user")) {
                            watch()
                            pause(300)
                            log("«${state.value.filter}» → «новые»")
                            state.update { it.copy(filter = "новые") }
                        }
                    },
                    ExperimentStep("update") {
                        val state = MutableStateFlow(ChatsState())
                        scope.launch(name("load")) {
                            watch()
                            pause(600) // ждём сервер
                            state.update { it.copy(page = 2) }
                            log("фильтр «${state.value.filter}»")
                        }

                        scope.launch(name("user")) {
                            watch()
                            pause(300)
                            log("«${state.value.filter}» → «новые»")
                            state.update { it.copy(filter = "новые") }
                        }
                    },
                ),
            ),

            Experiment(
                id = "late-subscriber",
                title = "Поздний подписчик",
                description = "Сервер `source` раз в 0.5s шлёт сообщение 1, 2, 3 в два `SharedFlow`: " +
                    "`noReplay` без replay и `replay2` с `replay = 2`. Через 1.2s на каждый подписывается " +
                    "свой экран, дорожки названы по replay.\n" +
                    "Предскажи: что каждый экран получит сразу при подписке?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val noReplay = MutableSharedFlow<String>()
                val replay2 =
                    MutableSharedFlow<String>(replay = 2)
                scope.launch(name("source")) {
                    watch()
                    for (i in 1..3) {
                        pause(500)
                        noReplay.emit("сообщение $i")
                        replay2.emit("сообщение $i")
                    }
                }
                scope.launch(name("replay=0")) {
                    watch()
                    pause(1200)
                    noReplay.collect { log("получил $it") }
                }.cancelAfter(2500.milliseconds)
                scope.launch(name("replay=2")) {
                    watch()
                    pause(1200)
                    replay2.collect { log("получил $it") }
                }.cancelAfter(2500.milliseconds)
            },

            Experiment(
                id = "cold-vs-hot",
                title = "Сокет на двоих",
                description = "Сокет `socket` присылает 8 сообщений, каждое — строка «пришло N». Два экрана " +
                    "собирают его через `shareIn` (`hot-1`, `hot-2`) и в 1.5s закрываются. Шаги: `Eagerly` " +
                    "и `WhileSubscribed(1000)` — остановить через 1s после ухода всех.\n" +
                    "Предскажи: когда «пришло» кончится в каждом шаге?",
                timeline = Timeline(startWindow = 4.seconds),
                steps = listOf(
                    ExperimentStep("Eagerly") {
                        val hot = socket().shareIn(
                            scope = scope,
                            started = SharingStarted.Eagerly,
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
                            scope = scope,
                            started = WhileSubscribed(1000),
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

/** Состояние экрана чатов: сколько страниц загружено и какой фильтр. */
private data class ChatsState(
    val page: Int = 1,
    val filter: String = "все",
)

/** Сокет мессенджера: 8 сообщений раз в 0.4s, пока flow собирают. */
private fun Tracer.socket(): Flow<Int> = flow {
    watch()
    for (i in 1..8) {
        pause(400)
        log("пришло $i")
        emit(i)
    }
}.flowOn(name("socket"))
