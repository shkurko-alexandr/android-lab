package shkurko.lab.coroutines.lessons.l15_hot_flows

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.lesson.ExperimentAction
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 15: опыты для экрана. Что изучаем — в HotFlows.kt.

object HotFlowsLesson : Lesson(
    number = 15,
    title = "StateFlow и SharedFlow",
    summary = "Горячий поток живёт сам по себе: collect не заканчивается, поздний подписчик видит только " +
        "текущее. StateFlow хранит состояние, SharedFlow раздаёт события, shareIn делит один источник.",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "state-flow",
                title = "StateFlow",
                description = "Экран подписан на CounterModel.count. Клики ставят 1, 1, 2, 2, 3, а потом 4 и 5 " +
                    "подряд. Экран видит 0, 1, 2, 3, 5: повторы StateFlow пропускает, промежуточное 4 " +
                    "затёрто. Сам collect не кончается — экран отписываем.",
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
                cancelAfter(scope, 2500, screen)
            },

            Scenario(
                id = "late-subscriber",
                title = "Поздний подписчик",
                description = "Источник раз в 0,5 с меняет состояние и шлёт событие. Подписчики приходят " +
                    "через 1,2 с. На StateFlow — сразу получает текущее \"s2\". На SharedFlow без replay " +
                    "— пропустил e1, e2, получит только e3.",
            ) {
                val state = MutableStateFlow("s0")
                val events = MutableSharedFlow<String>()
                scope.launch(CoroutineName("source")) {
                    watch()
                    for (i in 1..3) {
                        pause(500)
                        state.value = "s$i"
                        events.emit("e$i")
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
                cancelAfter(scope, 2500, a, b)
            },

            Scenario(
                id = "cold-vs-hot",
                title = "Холодный и горячий",
                description = "\"Два на холодный\": каждый подписчик запускает источник заново — " +
                    "\"читаю\" в логе вдвое чаще. \"Два на shareIn\": один источник со своей " +
                    "дорожкой на обоих, значения общие.",
                actions = listOf(
                    ExperimentAction("Два на холодный") {
                        val cold = sensor()
                        val subs = List(2) { i ->
                            val n = CoroutineName("cold ${i + 1}")
                            scope.launch(n) {
                                watch()
                                cold.collect { log("получил $it") }
                            }
                        }
                        cancelAfter(scope, 2000, *subs.toTypedArray())
                    },
                    ExperimentAction("Два на shareIn") {
                        val hot = sensor().shareIn(
                            scope,
                            SharingStarted.WhileSubscribed(),
                        )
                        val subs = List(2) { i ->
                            val n = CoroutineName("hot ${i + 1}")
                            scope.launch(n) {
                                watch()
                                hot.collect { log("получил $it") }
                            }
                        }
                        cancelAfter(scope, 2000, *subs.toTypedArray())
                    },
                ),
            ),

            Scenario(
                id = "replay",
                title = "replay = 2",
                description = "MutableSharedFlow(replay = 2) получает 1…5, пока подписчиков нет. Поздний " +
                    "подписчик сразу получает два последних — 4 и 5, остальное потеряно. replay — " +
                    "сколько событий помнить для новых.",
            ) {
                val events = MutableSharedFlow<Int>(replay = 2)
                scope.launch(CoroutineName("source")) {
                    watch()
                    for (i in 1..5) {
                        pause(200)
                        events.emit(i)
                        log("отправил $i")
                    }
                }
                val late = scope.launch(CoroutineName("late")) {
                    watch()
                    pause(1500)
                    events.collect { log("получил $it") }
                }
                cancelAfter(scope, 2500, late)
            },

            Scenario(
                id = "while-subscribed",
                title = "WhileSubscribed",
                description = "sharedWhileSubscribed(1000): источник стартует с подписчиком \"A\". " +
                    "A уходит в 1,5 с — источник ещё секунду работает и засыпает ✕. " +
                    "Подписчик \"B\" в 3,5 с будит его снова — новая дорожка источника.",
            ) {
                val shared = sensor()
                    .sharedWhileSubscribed(scope, 1000)
                val a = scope.launch(CoroutineName("A")) {
                    watch()
                    shared.collect { log("получил $it") }
                }
                cancelAfter(scope, 1500, a)
                val b = scope.launch(CoroutineName("B")) {
                    watch()
                    pause(3500)
                    shared.collect { log("получил $it") }
                }
                cancelAfter(scope, 4500, b)
            },
        )
    }

    /** Датчик: «читает» значение раз в 0,4 с, бесконечно. */
    private fun Tracer.sensor(): Flow<Int> = flow {
        watch()
        var i = 0
        while (true) {
            pause(400)
            log("читаю ${++i}")
            emit(i)
        }
    }.flowOn(CoroutineName("sensor"))

    /** Отписать [jobs] через [ms]: горячий collect сам не кончается. */
    private fun Tracer.cancelAfter(
        scope: CoroutineScope,
        ms: Long,
        vararg jobs: Job,
    ) = scope.launch {
        pause(ms)
        logPlain("отписываем")
        jobs.forEach { it.cancel() }
    }
}
