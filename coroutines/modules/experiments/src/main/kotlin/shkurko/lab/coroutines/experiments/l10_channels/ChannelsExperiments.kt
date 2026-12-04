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
                description = "Проверим, дойдёт ли событие, отправленное через `trySend`, пока экрана нет. " +
                    "Человек удалил сообщение во время поворота, и ViewModel `vm` шлёт событие. Новый " +
                    "экран `screen` начнёт слушать канал через 1.5s.\n" +
                    "Предскажи: увидит ли человек Snackbar без буфера и с `BUFFERED`?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("Channel()") {
                        val events = Channel<String>()
                        scope.launch(name("vm")) {
                            watch()
                            pause(300)
                            val sent = events.trySend("удалено")
                            if (sent.isFailure) log("потеряно")
                        }
                        scope.launch(name("screen")) {
                            watch()
                            pause(1500)
                            val event = suspended("receive") { events.receive() }
                            log("Snackbar: $event")
                        }.cancelAfter(2500.milliseconds)
                    },
                    ExperimentStep("BUFFERED") {
                        val events = Channel<String>(Channel.BUFFERED)
                        scope.launch(name("vm")) {
                            watch()
                            pause(300)
                            val sent = events.trySend("удалено")
                            if (sent.isFailure) log("потеряно")
                        }
                        scope.launch(name("screen")) {
                            watch()
                            pause(1500)
                            val event = suspended("receive") { events.receive() }
                            log("Snackbar: $event")
                        }.cancelAfter(2500.milliseconds)
                    },
                ),
            ),

            Experiment(
                id = "after-rotation",
                title = "После поворота",
                description = "Сравним, как StateFlow и Channel доставляют событие, когда экран поворачивают. " +
                    "Человек удалил сообщение, и ViewModel чата `vm` просит показать Snackbar. Потом старый " +
                    "экран `screen-1` сменяет новый `screen-2`.\n" +
                    "Предскажи: покажет ли `screen-2` Snackbar ещё раз?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("StateFlow") {
                        val snackbar = MutableStateFlow<String?>(null)
                        scope.launch(name("vm")) {
                            watch()
                            pause(300)
                            snackbar.value = "сообщение удалено"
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
                            events.send("сообщение удалено")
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
                description = "Сравним, сколько выигрывает конвейер. Мессенджер отправляет альбом из 4 фото, " +
                    "каждое сжимается 0.3s и грузится 0.3s. «по очереди» всё делает одна корутина `album`. " +
                    "В «конвейере» `compress` сжимает фото, а `upload` грузит.\n" +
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
                description = "Проверим, как три корутины делят один канал. 9 сжатых фото альбома лежат в " +
                    "канале `compressed`, их грузят `upload-1`, `upload-2` и `upload-3`, каждое фото — 0.6s.\n" +
                    "Предскажи: сколько фото грузится одновременно и когда загрузчики увидят, что канал пуст?",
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
                        log("канал пуст")
                    }
                }
            },

            Experiment(
                id = "select",
                title = "Два зеркала",
                description = "Проверим, чей ответ возьмёт `select` и что станет с проигравшим. Файл лежит на " +
                    "двух зеркалах сервера, экран `screen` просит его у обоих сразу: `mirror-1` ответит через " +
                    "1.2s, `mirror-2` — через 0.7s.\n" +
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
