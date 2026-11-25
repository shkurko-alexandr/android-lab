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
                title = "StateFlow",
                description = "Экран подписан на CounterModel.count. Клики ставят 1, 1, 2, 2, 3, а потом 4 и 5 " +
                    "подряд. Экран видит 0, 1, 2, 3, 5: повторы StateFlow пропускает, промежуточное 4 " +
                    "затёрто. Сам collect не кончается — экран отписываем.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val model = CounterModel()
                val name = CoroutineName("screen")
                val screen = scope.launch(name) {
                    watch()
                    model.count.collect { log("показываю $it") }
                }
                scope.launch(CoroutineName("clicks")) {
                    watch()
                    for (v in listOf(1, 1, 2, 2, 3)) {
                        pause(300)
                        model.set(v)
                    }
                    model.set(4)
                    model.set(5)
                }
                screen.cancelAfter(2500.milliseconds)
            },

            Experiment(
                id = "state-update",
                title = "update и гонка",
                logThreads = true,
                description = "4 корутины на Default по 10 раз прибавляют лайк в StateFlow, между чтением и " +
                    "записью — 50ms работы. «value = value + 1»: соседи пишут поверх — меньше 40. " +
                    "«update»: запись проходит, только если значение не поменяли, — ровно 40.",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("value = value + 1") {
                        val likes = LikesState()
                        scope.launchMany(4, Dispatchers.Default) {
                            repeat(10) {
                                likes.addUnsafe { crunch(50) }
                            }
                        }.logOnComplete { "${likes.count.value}/40" }
                    },
                    ExperimentStep("update") {
                        val likes = LikesState()
                        scope.launchMany(4, Dispatchers.Default) {
                            repeat(10) { likes.add { crunch(50) } }
                        }.logOnComplete { "${likes.count.value}/40" }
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
