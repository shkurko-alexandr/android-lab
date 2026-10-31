package shkurko.lab.coroutines.lessons.l10_channels

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 10: опыты для экрана. Что изучаем — в Channels.kt.

object ChannelsExperiments : ExperimentTopic(
    number = 10,
    title = "Channels и select",
    summary = "Канал — очередь между корутинами: один отправляет, другой забирает. Буфер решает, " +
        "кто кого ждёт. Конвейеры, fan-out и select по нескольким каналам.",
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        listOf(
            Experiment(
                id = "rendezvous",
                title = "Буфер канала",
                description = "Отправитель шлёт 5 значений, получатель медленный — 0,5 с на каждое. «Без " +
                    "буфера»: встреча (rendezvous) — send ждёт, пока получатель возьмёт значение, пунктир. " +
                    "«Буфер 3»: первые 3 значения уходят в буфер сразу. Буфер сглаживает рывки, но не " +
                    "ускоряет получателя.",
                timeline = Timeline(TimelineMode.COMPARE, startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("Без буфера") {
                        val channel = Channel<Int>()
                        sender(scope, channel)
                        receiver(scope, channel, count = 5)
                    },
                    ExperimentStep("Буфер 3") {
                        val channel = Channel<Int>(capacity = 3)
                        sender(scope, channel)
                        receiver(scope, channel, count = 5)
                    },
                ),
            ),

            Experiment(
                id = "conflated",
                title = "CONFLATED",
                description = "Канал хранит одно — последнее — значение. Отправитель шлёт 10 раз " +
                    "через 0,2 с и никогда не ждёт, получатель забирает раз в 0,7 с и видит только " +
                    "свежие: промежуточные теряются. Так передают состояние.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val channel = Channel<Int>(Channel.CONFLATED)
                scope.launch(CoroutineName("sender")) {
                    watch()
                    for (i in 1..10) {
                        pause(200)
                        channel.send(i)
                    }
                }
                scope.launch(CoroutineName("receiver")) {
                    watch()
                    do {
                        val x = suspended("receive") { channel.receive() }
                        log("получил $x")
                        pause(700)
                    } while (x < 10)
                }
            },

            Experiment(
                id = "unlimited",
                title = "UNLIMITED",
                description = "Буфер без предела: send не ждёт никогда, отправитель закончил сразу. " +
                    "Получатель разбирает очередь своим темпом. Если отправитель быстрее навсегда — " +
                    "очередь растёт, пока не кончится память.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val channel = Channel<Int>(Channel.UNLIMITED)
                sender(scope, channel)
                receiver(scope, channel, count = 5)
                // под вопросом: похож на 10.1 «Буфер канала»
            },

            Experiment(
                id = "pipeline",
                title = "Конвейер",
                description = "produce запускает корутину и отдаёт её канал. \"source\" выдаёт числа, " +
                    "\"square\" возводит в квадрат, \"printer\" печатает. Шаги работают одновременно: " +
                    "пока печатается одно, считается следующее.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val src = CoroutineName("source")
                val source = scope.produce(src) {
                    watch()
                    for (i in 1..5) {
                        pause(300)
                        suspended("send") { send(i) }
                    }
                }
                val sq = CoroutineName("square")
                val squared = scope.produce(sq) {
                    watch()
                    for (x in source) {
                        pause(300)
                        suspended("send") { send(x * x) }
                    }
                }
                scope.launch(CoroutineName("printer")) {
                    watch()
                    repeat(5) {
                        val y = suspended("receive") { squared.receive() }
                        log("получил $y")
                    }
                }
                // под вопросом: узкий случай
            },

            Experiment(
                id = "fan-out",
                title = "fan-out",
                description = "Один канал задач, три работника читают его через for. Каждую задачу " +
                    "берёт свободный работник — ровно один. 9 задач по 0,6 с готовы за ~1,8 с вместо 5,4.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val name = CoroutineName("tasks")
                val tasks = scope.produce(name) {
                    watch()
                    for (i in 1..9) suspended("send") { send(i) }
                }
                for (w in 1..3) {
                    val worker = CoroutineName("worker $w")
                    scope.launch(worker) {
                        watch()
                        for (task in tasks) {
                            log("задача $task")
                            pause(600)
                        }
                    }
                }
            },

            Experiment(
                id = "select",
                title = "select",
                description = "Два канала: \"fast\" шлёт раз в 0,3 с, \"slow\" — раз в 0,7 с. select ждёт " +
                    "оба сразу и берёт то, что пришло первым. В логе — откуда каждое значение.",
            ) {
                val fast = ticker(scope, "fast", 300)
                val slow = ticker(scope, "slow", 700)
                scope.launch(CoroutineName("collector")) {
                    watch()
                    repeat(6) {
                        val got = suspended("select") {
                            select {
                                fast.onReceive { "fast $it" }
                                slow.onReceive { "slow $it" }
                            }
                        }
                        log(got)
                    }
                    fast.cancel()
                    slow.cancel()
                }
            },
        )
    }

    /** Отправитель: 5 значений подряд, ожидание места в канале видно на дорожке. */
    private fun Tracer.sender(
        scope: CoroutineScope,
        channel: Channel<Int>,
    ) = scope.launch(CoroutineName("sender")) {
        watch()
        for (i in 1..5) {
            suspended("send") { channel.send(i) }
            log("отправил $i")
        }
    }

    /** Медленный получатель: 0,5 с на значение. */
    private fun Tracer.receiver(
        scope: CoroutineScope,
        channel: Channel<Int>,
        count: Int,
    ) = scope.launch(CoroutineName("receiver")) {
        watch()
        repeat(count) {
            val x = suspended("receive") { channel.receive() }
            log("получил $x")
            pause(500)
        }
    }

    /** Канал, который шлёт 1, 2, 3… раз в [ms]. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun Tracer.ticker(
        scope: CoroutineScope,
        name: String,
        ms: Long,
    ) = scope.produce(CoroutineName(name)) {
        watch()
        var i = 0
        while (true) {
            pause(ms)
            suspended("send") { send(++i) }
        }
    }
}
