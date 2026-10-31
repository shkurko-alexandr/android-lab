package shkurko.lab.coroutines.lessons.l12_backpressure

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 12: опыты для экрана. Что изучаем — в Backpressure.kt.

object BackpressureExperiments : ExperimentTopic(
    number = 12,
    title = "Flow: backpressure",
    summary = "Быстрый источник и медленный коллектор: без буфера источник ждёт. buffer, conflate, " +
        "collectLatest, debounce и sample — пять способов развести их по-разному.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        listOf(
            Experiment(
                id = "slow-collector",
                title = "Медленный коллектор",
                description = "Источник даёт значение раз в 0,2 с, коллектор тратит на каждое 0,5 с. " +
                    "Без буфера это одна корутина: emit ждёт, пока коллектор закончит. " +
                    "6 значений — 4,2 с, источник идёт темпом коллектора.",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    numbers().collect { show(it) }
                    log("готово")
                }
            },

            Experiment(
                id = "buffer",
                title = "buffer",
                description = "buffer() ставит канал между источником и коллектором: источник уходит " +
                    "в свою корутину и выдаёт всё за 1,2 с, не дожидаясь. Коллектор разбирает " +
                    "очередь своим темпом — все 6 значений, 3,2 с.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    suspended("collect") {
                        numbers().buffer().collect { show(it) }
                    }
                    log("готово")
                }
            },

            Experiment(
                id = "conflate",
                title = "conflate",
                description = "conflate() — буфер на одно последнее значение. Пока коллектор занят, " +
                    "новые значения затирают друг друга: \"показал\" есть не у всех чисел. " +
                    "Подходит для состояния: важно свежее, а не каждое.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    suspended("collect") {
                        numbers().conflate().collect { show(it) }
                    }
                    log("готово")
                }
            },

            Experiment(
                id = "collect-latest",
                title = "collectLatest",
                description = "Новое значение ОТМЕНЯЕТ обработку старого и начинает заново. Каждое " +
                    "\"начал\" в логе, но \"показал\" — только 6: на остальные не хватило 0,5 с. " +
                    "Так делают поиск: устаревший запрос не нужен.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                scope.launch(CoroutineName("collector")) {
                    watch()
                    numbers().collectLatest { show(it) }
                    log("готово")
                }
            },

            Experiment(
                id = "debounce",
                title = "debounce",
                description = "Набор текста: буквы через 0,1 с, потом пауза. searchQueries ждёт 0,3 с " +
                    "тишины — запрос уходит только на \"kot\" и \"kotlin\", а не на каждую букву. " +
                    "Повтор и запросы короче 2 букв отброшены.",
                timeline = null,
            ) {
                scope.launch(CoroutineName("search")) {
                    watch()
                    searchQueries(typing()).collect {
                        log("ищу \"$it\"")
                    }
                }
            },

            Experiment(
                id = "sample",
                title = "sample",
                description = "Загрузка сообщает прогресс каждые 0,1 с, а экрану хватит раза в " +
                    "0,5 с. progressUpdates (sample) раз в период отдаёт последнее значение — " +
                    "в логе несколько строк вместо 20.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                scope.launch(CoroutineName("progress")) {
                    watch()
                    progressUpdates(download(), 500).collect {
                        log("показываю $it %")
                    }
                }
                // под вопросом: похож на 12.5
            },
        )
    }

    /** Источник: 1..6 раз в 0,2 с; при буфере — своя дорожка «source». */
    private fun Tracer.numbers(): Flow<Int> = flow {
        watch()
        for (i in 1..6) {
            pause(200)
            log("emit $i")
            emit(i)
        }
    }.flowOn(CoroutineName("source"))

    /** Медленный показ значения — 0,5 с. */
    private suspend fun Tracer.show(value: Int) {
        log("начал $value")
        pause(500)
        log("показал $value")
    }

    /** Набор «kot», пауза, «kotlin», пауза — как человек печатает. */
    private fun Tracer.typing(): Flow<String> = flow {
        for (word in listOf("kot", "kotlin")) {
            for (n in 1..word.length) {
                emit(word.take(n))
                pause(100)
            }
            pause(500)
        }
    }

    /** Прогресс 5, 10 … 100 % раз в 0,1 с. */
    private fun Tracer.download(): Flow<Int> = flow {
        for (p in 5..100 step 5) {
            pause(100)
            emit(p)
        }
    }
}
