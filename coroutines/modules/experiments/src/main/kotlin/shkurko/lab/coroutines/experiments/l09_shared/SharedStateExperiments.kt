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

private const val RACE = "Так гонку ловят на практике — стресс-тестом: четыре корутины на Default одновременно и " +
    "вплотную прибавляют к общему count по миллиону раз. Гонка, которая у пользователя случилась бы раз в неделю, " +
    "проявится за секунду. Сколько из 4 000 000 дойдёт до count? Предскажи и запусти несколько раз."

private const val TOKEN_RACE = "Четыре отправки фото upload-1…upload-4 стартуют разом на главном потоке. Перед " +
    "отправкой (api.upload(), 1s) нужен токен: api.token() — suspend-запрос на 0.5s, поток он не держит. Спасёт " +
    "ли один поток от гонки «проверить и сделать»? Сколько раз сходят за токеном? Предскажи и запусти."

private const val MUTEX = "Тот же опыт, что «Токен четыре раза»: четыре отправки фото upload-1…upload-4 на " +
    "главном потоке, каждой нужен токен. Но проверка и загрузка токена теперь внутри mutex.withLock. Сколько раз " +
    "сходят за токеном и когда остальные три начнут отправку? Предскажи и запусти."

private const val ATOMIC =
    "Тот же «Стресс-тест счётчика»: четыре корутины на Default по миллиону прибавлений. Но count — " +
        "AtomicInteger, и единицу прибавляет incrementAndGet(), без замка. Сколько дойдёт до счётчика? Предскажи и " +
        "запусти несколько раз."

private const val ONE_THREAD =
    "Тот же «Стресс-тест счётчика»: четыре корутины на Default по миллиону прибавлений. Но " +
        "прибавляют только внутри withContext(single) — диспетчера, который пускает одну корутину за раз; за один " +
        "заход — тысяча прибавлений. Сколько дойдёт до счётчика? Предскажи и запусти."

private const val SNAPSHOT = "Корзина на 9000 ₽, пользователь переключил валюту на доллары. Корутина switch " +
    "грузит курс api.rate() (1s) и пересчитывает сумму, а screen показывает её раз в 300ms. «Изменяемые» — " +
    "поля меняют по одному, «Неизменяемые» — цену целиком. Что увидит пользователь, пока грузится курс? " +
    "Предскажи и запусти."
