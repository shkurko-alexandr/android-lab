package shkurko.lab.coroutines.experiments.l09_shared

import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 9: опыты для экрана. Что изучаем — в SharedState.kt.

val sharedStateExperiments = ExperimentTopic(
    number = 9,
    title = "Общее состояние: Mutex, atomic",
    summary = "Корутины на разных потоках, которые меняют одно поле, теряют обновления. Три починки: " +
        "Mutex, atomic и один поток (thread confinement). И чем Mutex лучше synchronized.",
) {
    with(tracer) {
        with(LockTrace(tracer)) {
            listOf(
                Experiment(
                    id = "race",
                    title = "Стресс-тест счётчика",
                    logThreads = true,
                    description = RACE,
                ) {
                    var count = 0
                    scope.launchMany(4, Dispatchers.Default) {
                        repeat(1_000_000) { count++ }
                    }.logOnComplete {
                        "получили $count из 4 000 000"
                    }
                },

                Experiment(
                    id = "token-race",
                    title = "Токен четыре раза",
                    description = TOKEN_RACE,
                    timeline = Timeline(startWindow = 3.seconds),
                ) {
                    var saved: String? = null
                    repeat(4) { i ->
                        scope.launch(name("upload", i)) {
                            watch()
                            if (saved == null) { // проверить
                                log("токена нет, иду на сервер")
                                saved = api.token() // сделать
                            }
                            api.upload() // отправка фото
                            log("фото отправлено")
                        }
                    }
                },

                Experiment(
                    id = "atomic",
                    title = "Счётчик на atomic",
                    logThreads = true,
                    description = ATOMIC,
                ) {
                    val count = AtomicInteger()
                    scope.launchMany(4, Dispatchers.Default) {
                        repeat(1_000_000) {
                            count.incrementAndGet()
                        }
                    }.logOnComplete {
                        "получили ${count.get()} из 4 000 000"
                    }
                },

                Experiment(
                    id = "one-thread",
                    title = "Один поток",
                    logThreads = true,
                    description = ONE_THREAD,
                ) {
                    val single = Dispatchers.Default
                        .limitedParallelism(1)
                    var count = 0
                    scope.launchMany(4, Dispatchers.Default) {
                        repeat(1_000) {
                            // за один заход — тысяча прибавлений
                            withContext(single) {
                                repeat(1_000) { count++ }
                            }
                        }
                    }.logOnComplete {
                        "получили $count из 4 000 000"
                    }
                },

                Experiment(
                    id = "mutex",
                    title = "Токен под Mutex",
                    description = MUTEX,
                    timeline = Timeline(startWindow = 3.seconds),
                ) {
                    val mutex = Mutex()
                    var saved: String? = null
                    repeat(4) { i ->
                        scope.launch(name("upload", i)) {
                            watch()
                            mutex.withLock {
                                if (saved == null) { // проверить
                                    log("токена нет, иду на сервер")
                                    saved = api.token() // сделать
                                }
                            }
                            api.upload() // отправка фото
                            log("фото отправлено")
                        }
                    }
                },

                Experiment(
                    id = "nested-lock",
                    title = "withLock дважды",
                    description = "Mutex не реентерабельный: корутина взяла замок и просит его снова — " +
                        "и ждёт сама себя вечно, пунктир не кончается. «Отменить всё»: lock() отменяемый, " +
                        "корутина завершится ✕.",
                    timeline = Timeline(TimelineMode.CHRONOLOGY),
                    steps = listOf(
                        ExperimentStep("Запустить") {
                            val mutex = Mutex()
                            scope.launch(name("twice")) {
                                watch()
                                mutex.withLock {
                                    log("взял замок, прошу ещё раз")
                                    mutex.withLock { log("не дойдём") }
                                }
                            }
                        },
                        ExperimentStep("Отменить всё", cancels = true) {
                            scope.coroutineContext.cancelChildren()
                        },
                    ),
                ),

                Experiment(
                    id = "immutable-snapshot",
                    title = "Смена валюты",
                    description = SNAPSHOT,
                    timeline = Timeline(startWindow = 2.seconds),
                    steps = listOf(
                        ExperimentStep("Изменяемые") {
                            val price = MutablePrice(9_000, "₽")
                            screen { "${price.amount} ${price.currency}" }
                            scope.launch(name("switch")) {
                                watch()
                                price.currency = "$"
                                val rate = api.rate()
                                price.amount = price.amount / rate
                            }
                        },
                        ExperimentStep("Неизменяемые") {
                            var price = Price(9_000, "₽")
                            screen { "${price.amount} ${price.currency}" }
                            scope.launch(name("switch")) {
                                watch()
                                val rate = api.rate()
                                price = Price(price.amount / rate, "$")
                            }
                        },
                    ),
                ),
            )
        }
    }
}

private const val RACE = "Проверим, теряет ли `count++` прибавления на разных потоках. Стресс-тест: четыре " +
    "корутины на `Dispatchers.Default` вплотную прибавляют к общему `count` по миллиону раз — гонка, редкая у " +
    "пользователя, проявится за секунду.\n" +
    "Предскажи: сколько из 4 000 000 дойдёт до `count`? Запусти несколько раз."

private const val TOKEN_RACE = "Проверим, бывает ли гонка «проверить и сделать» на одном потоке. Четыре отправки " +
    "фото upload-1…upload-4 стартуют разом на главном потоке, и каждой перед отправкой нужен токен. Запрос " +
    "`api.token()` — suspend, поток он не держит.\n" +
    "Предскажи: сколько раз сходят за токеном?"

private const val MUTEX = "Проверим, спасёт ли от гонки «проверить и сделать» замок вокруг обоих шагов. Тот же " +
    "«Токен четыре раза» на главном потоке, но проверка и загрузка токена — внутри `mutex.withLock`. Ожидание " +
    "замка — пунктир «lock».\n" +
    "Предскажи: сколько раз сходят за токеном и когда остальные три начнут отправку?"

private const val ATOMIC = "Проверим, хватит ли счётчику `AtomicInteger` без замка. Тот же «Стресс-тест " +
    "счётчика»: четыре корутины на `Dispatchers.Default` по миллиону прибавлений, но `count` — `AtomicInteger`, " +
    "и единицу прибавляет `incrementAndGet()`.\n" +
    "Предскажи: сколько из 4 000 000 дойдёт до счётчика? Запусти несколько раз."

private const val ONE_THREAD = "Проверим, уберёт ли гонку диспетчер, который пускает одну корутину за раз. Тот же " +
    "«Стресс-тест счётчика»: четыре корутины на `Dispatchers.Default` по миллиону прибавлений, но прибавляют " +
    "только внутри `withContext(single)`, по тысяче за один заход.\n" +
    "Предскажи: сколько из 4 000 000 дойдёт до счётчика?"

private const val SNAPSHOT = "Сравним, что видит экран, когда цену меняют по полю и когда целиком. Корзину на " +
    "9000 ₽ перевели в доллары: корутина switch грузит курс и пересчитывает сумму, screen — экран. " +
    "«Изменяемые» меняют поля по одному, «Неизменяемые» — цену целиком.\n" +
    "Предскажи: что увидит пользователь, пока грузится курс?"
