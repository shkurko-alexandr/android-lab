package shkurko.lab.coroutines.lessons.l13_combining

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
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

// Урок 13: опыты для экрана. Что изучаем — в Combining.kt.

@OptIn(ExperimentalCoroutinesApi::class)
object CombiningExperiments : ExperimentTopic(
    number = 13,
    title = "Flow: комбинирование",
    summary = "Поток из потоков: flatMapConcat по очереди, flatMapMerge сразу, flatMapLatest — только " +
        "последний. Два потока в один: combine — на каждое изменение, zip — строго парами.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        listOf(
            Experiment(
                id = "flat-map-concat",
                title = "flatMapConcat/Merge",
                description = "Для 3 пользователей грузим детали — 2 шага по 0,4 с. «Concat»: внутренние " +
                    "потоки по очереди, в той же корутине — одна дорожка, 2,4 с, порядок 1, 2, 3. «Merge»: " +
                    "каждый в своей корутине, все сразу — три дорожки, 0,8 с, порядок в логе перемешан.",
                timeline = Timeline(TimelineMode.COMPARE, startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("Concat") {
                        scope.launch(CoroutineName("concat")) {
                            watch()
                            flowOf(1, 2, 3)
                                .flatMapConcat { details(it) }
                                .collect { log(it) }
                        }
                    },
                    ExperimentStep("Merge") {
                        scope.launch(CoroutineName("merge")) {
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
                title = "flatMapLatest",
                description = "Запросы приходят раз в 0,5 с, поиск длится 0,8 с. results " +
                    "(flatMapLatest) отменяет поиск по старому запросу ✕, как только пришёл новый. " +
                    "Ответ — только на последний.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    suspended("collect") {
                        results(queries()) { search(it) }
                            .collect { log(it) }
                    }
                }
            },

            Experiment(
                id = "combine",
                title = "combine и zip",
                description = "Два потока в один. «combine»: пользователь сменился раз, корзина — трижды; " +
                    "новая строка на КАЖДОЕ изменение любого — с последними значениями обоих, так собирают " +
                    "UiState. «zip»: строго парами — быстрый ждёт медленного, лишнее из быстрого пропадает.",
                timeline = Timeline(startWindow = 3.seconds),
                steps = listOf(
                    ExperimentStep("combine") {
                        scope.launch(CoroutineName("screen")) {
                            watch()
                            suspended("collect") {
                                uiState(user(), cart())
                                    .collect { log(it) }
                            }
                        }
                    },
                    ExperimentStep("zip") {
                        scope.launch(CoroutineName("pairs")) {
                            watch()
                            val digits = ticks("digits", 300, "1234")
                            val letters = ticks("letters", 700, "abc")
                            suspended("collect") {
                                digits.zip(letters) { d, l -> "$d$l" }
                                    .collect { log("пара $it") }
                            }
                        }
                    },
                ),
            ),
        )
    }

    /** Детали пользователя [id]: имя и заказы по 0,4 с. */
    private fun Tracer.details(id: Int): Flow<String> = flow {
        watch()
        pause(400)
        emit("$id: имя")
        pause(400)
        emit("$id: заказы")
    }.flowOn(CoroutineName("user $id"))

    /** Запросы «ko», «kot», «kotlin» раз в 0,5 с. */
    private fun Tracer.queries(): Flow<String> = flow {
        for (q in listOf("ko", "kot", "kotlin")) {
            emit(q)
            pause(500)
        }
    }

    /** Поиск по [query] — 0,8 с. */
    private fun Tracer.search(query: String): Flow<String> = flow {
        watch()
        pause(800)
        emit("найдено по \"$query\"")
    }.flowOn(CoroutineName("load $query"))

    /** Пользователь: Аня, через 1,5 с — Боря. */
    private fun Tracer.user(): Flow<String> = flow {
        emit("Аня")
        pause(1500)
        emit("Боря")
    }

    /** Корзина: 1, 2, 3 товара раз в 0,7 с. */
    private fun Tracer.cart(): Flow<Int> = flow {
        for (items in 1..3) {
            pause(700)
            emit(items)
        }
    }

    /** [values] раз в [ms]; своя дорожка [name], если поток идёт в своей корутине. */
    private fun Tracer.ticks(
        name: String,
        ms: Long,
        values: String,
    ): Flow<Char> = flow {
        watch()
        for (v in values) {
            pause(ms)
            emit(v)
        }
    }.flowOn(CoroutineName(name))
}
