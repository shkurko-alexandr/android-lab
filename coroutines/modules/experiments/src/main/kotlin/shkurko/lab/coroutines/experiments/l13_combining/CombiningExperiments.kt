package shkurko.lab.coroutines.experiments.l13_combining

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 13: опыты для экрана. Что изучаем — в Combining.kt.

@OptIn(ExperimentalCoroutinesApi::class)
val combiningExperiments = ExperimentTopic(
    number = 13,
    title = "Flow: комбинирование",
    summary = "Поток из потоков: flatMapConcat по очереди, flatMapMerge сразу, flatMapLatest — только " +
        "последний. Два потока в один: combine — на каждое изменение, zip — строго парами.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "flat-map-concat",
                title = "flatMapConcat/Merge",
                description = "Для 3 пользователей грузим детали — 2 шага по 0.4s. «Concat»: внутренние потоки " +
                    "по очереди, в той же корутине — одна дорожка, 2.4s, порядок 1, 2, 3. «Merge»: каждый в своей " +
                    "корутине, все сразу — три дорожки, 0.8s, порядок в логе перемешан.",
                timeline = Timeline(TimelineMode.COMPARE, startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("Concat") {
                        scope.launch(name("concat")) {
                            watch()
                            flowOf(1, 2, 3)
                                .flatMapConcat { details(it) }
                                .collect { log(it) }
                        }
                    },
                    ExperimentStep("Merge") {
                        scope.launch(name("merge")) {
                            watch()
                            suspended("collect") {
                                flowOf(1, 2, 3)
                                    .flatMapMerge { details(it) }
                                    .collect { log(it) }
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "flat-map-latest",
                title = "Новый запрос",
                description = "Поиск в мессенджере. Человек вводит \"ko\", \"kot\", \"kotlin\" раз в 0.5s, " +
                    "а сервер ищет 0.8s. Корутина экрана `screen` собирает ответы через `flatMapLatest`. " +
                    "У каждого поиска своя дорожка, подписанная запросом.\nПредскажи: сколько строк «найдено» " +
                    "будет в логе и чьи дорожки кончатся ✕?",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                scope.launch(name("screen")) {
                    watch()
                    suspended("collect") {
                        results(queries()) { search(it) }
                            .collect { log(it) }
                    }
                }
            },

            Experiment(
                id = "combine",
                title = "Экран чата",
                description = "Экран чата: поток `status` — статус собеседника, поток `messages` — число " +
                    "сообщений. Статус меняется один раз, сообщения приходят трижды. Корутина экрана " +
                    "`chat` соединяет их через `combine` или `zip`.\nПредскажи: сколько строк напишет " +
                    "`chat` с `combine` и сколько — с `zip`?",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("combine") {
                        scope.launch(name("chat")) {
                            watch()
                            suspended("collect") {
                                chatState(status(), messages())
                                    .collect { log(it) }
                            }
                        }
                    },
                    ExperimentStep("zip") {
                        scope.launch(name("chat")) {
                            watch()
                            suspended("collect") {
                                status()
                                    .zip(messages(), ::chatLine)
                                    .collect { log(it) }
                            }
                        }
                    },
                ),
            ),
        )
    }
}

/** Детали пользователя [id]: имя и заказы по 0.4s. */
private fun Tracer.details(id: Int): Flow<String> = flow {
    watch()
    pause(400)
    emit("$id: имя")
    pause(400)
    emit("$id: заказы")
}.flowOn(name("user $id"))

/** Запросы «ko», «kot», «kotlin» раз в 0.5s. */
private fun Tracer.queries(): Flow<String> = flow {
    for (q in listOf("ko", "kot", "kotlin")) {
        emit(q)
        pause(500)
    }
}

/** Поиск по запросу [q] — 0.8s. */
private fun Tracer.search(q: String): Flow<String> = flow {
    watch()
    pause(800)
    emit("найдено по \"$q\"")
}.flowOn(name(q))

/** Статус собеседника: «в сети», через 1.5s — «печатает». */
private fun Tracer.status(): Flow<String> = flow {
    emit("в сети")
    pause(1500)
    emit("печатает")
}

/** Число сообщений: 1, 2, 3 раз в 0.7s. */
private fun Tracer.messages(): Flow<Int> = flow {
    for (count in 1..3) {
        pause(700)
        emit(count)
    }
}
