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
                    val jobs = workers(scope, Dispatchers.Default) {
                        repeat(1_000_000) { count++ }
                    }
                    logTotal(scope, jobs, 4_000_000) { count }
                },

                Experiment(
                    id = "token-race",
                    title = "Токен четыре раза",
                    description = TOKEN_RACE,
                    timeline = Timeline(startWindow = 2.seconds),
                ) {
                    var saved: String? = null
                    repeat(4) { i ->
                        scope.launch(name("upload-${i + 1}")) {
                            watch()
                            if (saved == null) { // проверить
                                log("токена нет, иду на сервер")
                                saved = api.token() // сделать
                            }
                            log("токен есть, отправляю")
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
                    val jobs = workers(scope, Dispatchers.Default) {
                        repeat(1_000_000) {
                            count.incrementAndGet()
                        }
                    }
                    logTotal(scope, jobs, 4_000_000) { count.get() }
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
                    val jobs = workers(scope, Dispatchers.Default) {
                        repeat(1_000) {
                            // за один заход — тысяча прибавлений
                            withContext(single) {
                                repeat(1_000) { count++ }
                            }
                        }
                    }
                    logTotal(scope, jobs, 4_000_000) { count }
                },

                Experiment(
                    id = "mutex",
                    title = "Токен под Mutex",
                    description = MUTEX,
                    timeline = Timeline(startWindow = 2.seconds),
                ) {
                    val mutex = Mutex()
                    var saved: String? = null
                    repeat(4) { i ->
                        scope.launch(name("photo-${i + 1}")) {
                            watch()
                            mutex.withLock {
                                if (saved == null) {
                                    log("токена нет, иду на сервер")
                                    saved = api.token()
                                }
                            }
                            log("токен есть, качаю фильтры")
                            api.filters()
                            log("фильтры готовы")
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
                    title = "Неизменяемый снимок",
                    description = SNAPSHOT,
                    timeline = Timeline(startWindow = 2.seconds),
                    steps = listOf(
                        ExperimentStep("Изменяемый") {
                            val posts = MutableList(6) { "пост $it" }
                            loader(scope) { posts += it }
                            scope.launch(name("screen")) {
                                watch()
                                posts.forEach { draw(it) }
                                log("нарисовал все")
                            }
                        },
                        ExperimentStep("Неизменяемый") {
                            var posts = List(6) { "пост $it" }
                            loader(scope) { posts = posts + it }
                            scope.launch(name("screen")) {
                                watch()
                                val shown = posts
                                shown.forEach { draw(it) }
                                log("нарисовал ${shown.size}")
                                log("в ленте уже ${posts.size}")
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

private const val TOKEN_RACE = "Четыре корутины отправки фото upload-1…upload-4 стартуют разом на главном потоке, " +
    "и каждой нужен токен. api.token() — suspend-запрос к серверу на 0.5s: корутина ждёт, а поток свободен. " +
    "Спасёт ли один поток от гонки «проверить и сделать»? Сколько раз сходят за токеном? Предскажи и запусти."

private const val MUTEX = "Четыре фото photo-1…photo-4 открываются в редакторе на главном потоке. Каждому " +
    "нужны фильтры с сервера (api.filters(), 1s), а для запроса — токен. Его берут под mutex.withLock, сервер " +
    "выдаёт его за 0.5s. Сколько раз сходят за токеном и когда остальные три возьмутся за фильтры? Предскажи и " +
    "запусти."

private const val ATOMIC = "Тот же стресс-тест: четыре корутины на Default по миллиону прибавлений. Но count — " +
    "AtomicInteger, и единицу прибавляет incrementAndGet(), без замка. Сколько дойдёт до счётчика? Предскажи и " +
    "запусти несколько раз."

private const val ONE_THREAD = "Тот же стресс-тест: четыре корутины на Default по миллиону прибавлений. Но " +
    "прибавляют только внутри withContext(single) — диспетчера, который пускает одну корутину за раз; за один " +
    "заход — тысяча прибавлений. Сколько дойдёт до счётчика? Предскажи и запусти."

private const val SNAPSHOT = "Лента из 6 постов. Корутина экрана screen рисует их на главном потоке, по 100ms на " +
    "пост. Тем временем загрузка loader на IO добавляет посты. «Изменяемый» — лента в изменяемом списке, " +
    "«Неизменяемый» — каждое добавление делает новую копию. Дорисует ли screen ленту? Предскажи и запусти."
