package shkurko.lab.coroutines.experiments.l10_channels

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 10: опыты для экрана. Что изучаем — в Channels.kt.

@OptIn(ExperimentalCoroutinesApi::class)
val channelsExperiments = ExperimentTopic(
    number = 10,
    title = "Channels и select",
    summary = "Канал — очередь между корутинами: один отправляет, другой забирает. Буфер решает, " +
        "кто кого ждёт. События экрана, конвейер, fan-out и select.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "no-screen",
                title = "Пока экрана нет",
                description = "Мессенджер, экран чата поворачивают. Старый экран уже закрыт, а новый `screen` " +
                    "заберёт событие из канала только через 1.5s. Тем временем ViewModel чата `vm` кладёт в " +
                    "канал событие «не отправлено» и пишет в лог, когда `send` вернулся.\n" +
                    "Предскажи: когда `vm` пройдёт `send` без буфера и с `BUFFERED`?",
                timeline = Timeline(startWindow = 2.seconds),
                steps = listOf(
                    ExperimentStep("без буфера") {
                        val events = Channel<String>()
                        scope.launch(name("vm")) {
                            watch()
                            pause(300)
                            suspended("send") { events.send("не отправлено") }
                            log("send вернулся")
                        }
                        scope.launch(name("screen")) {
                            watch()
                            pause(1500)
                            log("Snackbar: ${events.receive()}")
                        }
                    },
                    ExperimentStep("BUFFERED") {
                        val events = Channel<String>(Channel.BUFFERED)
                        scope.launch(name("vm")) {
                            watch()
                            pause(300)
                            suspended("send") { events.send("не отправлено") }
                            log("send вернулся")
                        }
                        scope.launch(name("screen")) {
                            watch()
                            pause(1500)
                            log("Snackbar: ${events.receive()}")
                        }
                    },
                ),
            ),

            Experiment(
                id = "after-rotation",
                title = "После поворота",
                description = "Через 0.3s сообщение не уходит, и ViewModel чата `vm` просит экран показать " +
                    "Snackbar «не отправлено». В 1s экран поворачивают: `screen-1` закрывается, а в 1.2s " +
                    "подписывается новый `screen-2`, его закроют в 2s.\n" +
                    "Предскажи: покажет ли `screen-2` Snackbar ещё раз?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("StateFlow") {
                        val snackbar = MutableStateFlow<String?>(null)
                        scope.launch(name("vm")) {
                            watch()
                            pause(300)
                            snackbar.value = "не отправлено"
                        }
                        scope.launch(name("screen-1")) {
                            watch()
                            snackbar.filterNotNull()
                                .collect { log("Snackbar: $it") }
                        }.cancelAfter(1000.milliseconds)
                        scope.launch(name("screen-2")) {
                            watch()
                            pause(1200)
                            snackbar.filterNotNull()
                                .collect { log("Snackbar: $it") }
                        }.cancelAfter(2000.milliseconds)
                    },
                    ExperimentStep("Channel") {
                        val events = Channel<String>(Channel.BUFFERED)
                        val snackbar = events.receiveAsFlow()
                        scope.launch(name("vm")) {
                            watch()
                            pause(300)
                            events.send("не отправлено")
                        }
                        scope.launch(name("screen-1")) {
                            watch()
                            snackbar.collect { log("Snackbar: $it") }
                        }.cancelAfter(1000.milliseconds)
                        scope.launch(name("screen-2")) {
                            watch()
                            pause(1200)
                            snackbar.collect { log("Snackbar: $it") }
                        }.cancelAfter(2000.milliseconds)
                    },
                ),
            ),

            Experiment(
                id = "conflated",
                title = "CONFLATED",
                description = "Канал хранит одно — последнее — значение. Отправитель шлёт 10 раз " +
                    "через 0.2s и никогда не ждёт, получатель забирает раз в 0.7s и видит только " +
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
                // под вопросом: похож на урок 37.3
            },

            Experiment(
                id = "pipeline",
                title = "Сжать и загрузить",
                description = "Мессенджер отправляет в чат альбом из 4 фото. Каждое фото сжимается 0.3s и " +
                    "грузится 0.3s. «по очереди»: всё делает одна корутина `album`. «конвейер»: `compress` " +
                    "сжимает и кладёт фото в канал, `upload` забирает и грузит.\n" +
                    "Предскажи: когда в каждом шаге появится «альбом ушёл»?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("по очереди") {
                        scope.launch(name("album")) {
                            watch()
                            for (photo in 1..4) {
                                pause(300) // сжатие
                                log("сжал фото $photo")
                                pause(300) // загрузка
                                log("загрузил фото $photo")
                            }
                            log("альбом ушёл")
                        }
                    },
                    ExperimentStep("конвейер") {
                        val compressed =
                            scope.produce(name("compress")) {
                                watch()
                                for (photo in 1..4) {
                                    pause(300) // сжатие
                                    log("сжал фото $photo")
                                    suspended("send") { send(photo) }
                                }
                            }
                        scope.launch(name("upload")) {
                            watch()
                            for (photo in compressed) {
                                pause(300) // загрузка
                                log("загрузил фото $photo")
                            }
                            log("альбом ушёл")
                        }
                    },
                ),
            ),

            Experiment(
                id = "fan-out",
                title = "Три загрузки",
                description = "Альбом из 9 фото уже сжат: канал `compressed` отдаёт их по одному. Три " +
                    "загрузчика `upload-1`, `upload-2`, `upload-3` читают его через `for`, каждое фото " +
                    "грузится 0.6s.\n" +
                    "Предскажи: сколько фото грузится одновременно и сколько достанется каждому загрузчику?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                val compressed = scope.produce {
                    for (photo in 1..9) send(photo)
                }
                repeat(3) { i ->
                    scope.launch(name("upload", i)) {
                        watch()
                        for (photo in compressed) {
                            log("гружу фото $photo")
                            pause(600)
                        }
                    }
                }
            },

            Experiment(
                id = "select",
                title = "Два зеркала",
                description = "Файл лежит на двух зеркалах сервера. Экран `screen` просит его у обоих сразу: " +
                    "`mirror-1` ответит через 1.2s, `mirror-2` — через 0.7s. Проверяем, чей ответ возьмёт " +
                    "`select` и что станет с проигравшим.\n" +
                    "Предскажи: какой файл покажет экран и чем кончится `mirror-1`?",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(name("screen")) {
                    watch()
                    val first = async(name("mirror-1")) {
                        watch()
                        pause(1200)
                        "файл с mirror-1"
                    }
                    val second = async(name("mirror-2")) {
                        watch()
                        pause(700)
                        "файл с mirror-2"
                    }
                    val file = suspended("select") {
                        select {
                            first.onAwait { it }
                            second.onAwait { it }
                        }
                    }
                    log("показываю $file")
                    first.cancel()
                    second.cancel()
                }
            },
        )
    }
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

/** Медленный получатель: 0.5s на значение. */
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
