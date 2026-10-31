package shkurko.lab.coroutines.lessons.l18_search

import java.io.IOException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 18: опыты для экрана. Что изучаем — в Search.kt.

@OptIn(ExperimentalCoroutinesApi::class)
object SearchExperiments : ExperimentTopic(
    number = 18,
    title = "Мини-фича «поиск»",
    summary = "Поиск по мере набора целиком: debounce и flatMapLatest против лишних запросов, UiState через " +
        "combine, сначала кэш — потом сеть, ошибка сети не ломает поиск.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        val cache = mutableMapOf<String, List<String>>()

        listOf(
            Experiment(
                id = "fast-typing",
                title = "Быстрый набор",
                description = "Пользователь печатает «поток» по букве раз в 0,1 с, запрос идёт 0,3 с. «Без " +
                    "debounce»: запрос на каждую букву — пять дорожек, старые отменяет flatMapLatest ✕. «С " +
                    "debounce»: searchAs ждёт паузу в наборе — один запрос по готовому слову.",
                timeline = Timeline(TimelineMode.COMPARE),
                steps = listOf(
                    ExperimentStep("Без debounce") {
                        scope.launch(CoroutineName("экран")) {
                            watch()
                            suspended("collect") {
                                typing("поток")
                                    .flatMapLatest { load(it) }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                    ExperimentStep("С debounce") {
                        scope.launch(CoroutineName("экран")) {
                            watch()
                            suspended("collect") {
                                typing("поток")
                                    .searchAs { load(it) }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "search-state",
                title = "UiState: combine",
                description = "Ввод — StateFlow, ответы — searchAs по нему. searchState() собирает их через " +
                    "combine в одно состояние экрана: на каждую букву и каждый ответ — новая строка в логе. " +
                    "Во ViewModel поверх — stateIn(viewModelScope), экран только рисует.",
            ) {
                val input = MutableStateFlow("")
                scope.launch(CoroutineName("ввод")) {
                    watch()
                    typing("поток").collect { input.value = it }
                }
                scope.launch(CoroutineName("экран")) {
                    watch()
                    suspended("collect") {
                        val answers = input.searchAs { load(it) }
                        searchState(input, answers)
                            .onEach { log(it.line) }
                            .first { it.items.isNotEmpty() }
                    }
                }
            },

            Experiment(
                id = "cache-first",
                title = "Сначала кэш",
                description = "Поиск «поток» через cachedSearch. «Первый раз»: кэш пуст — экран ждёт сеть 0,3 с. " +
                    "«Второй раз»: результат из кэша сразу, свежий из сети — следом. Так работает " +
                    "offline-first: экран не пустой, даже пока сеть думает или её нет.",
                timeline = Timeline(TimelineMode.COMPARE),
                steps = listOf(
                    ExperimentStep("Первый раз") {
                        cache.clear()
                        scope.launch(CoroutineName("экран")) {
                            watch()
                            suspended("collect") {
                                cachedSearch("поток", cache) {
                                    network(it)
                                }.collect { log(it.line) }
                            }
                        }
                    },
                    ExperimentStep("Второй раз") {
                        scope.launch(CoroutineName("экран")) {
                            watch()
                            suspended("collect") {
                                cachedSearch("поток", cache) {
                                    network(it)
                                }.collect { log(it.line) }
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "network-error",
                title = "Ошибка сети",
                description = "Запросы «кот» (сеть падает) и через 0,6 с «поток». «catch снаружи»: ошибка " +
                    "доходит до catch за flatMapLatest — поток поиска закончен, «поток» уже не ищется. " +
                    "«catch внутри»: orError ловит ошибку одного запроса — следующий работает.",
                steps = listOf(
                    ExperimentStep("catch снаружи") {
                        scope.launch(CoroutineName("экран")) {
                            watch()
                            suspended("collect") {
                                twoQueries()
                                    .searchAs { load(it) }
                                    .catch { log("💥 поиск закончен") }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                    ExperimentStep("catch внутри") {
                        scope.launch(CoroutineName("экран")) {
                            watch()
                            suspended("collect") {
                                twoQueries()
                                    .searchAs { load(it).orError(it) }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                ),
            ),
        )
    }

    /** «Пользователь печатает» [word] по букве раз в 0,1 с. */
    private fun typing(word: String): Flow<String> = flow {
        for (i in 1..word.length) {
            delay(100)
            emit(word.take(i))
        }
    }

    /** Два запроса с паузой длиннее debounce: «кот», через 0,6 с — «поток». */
    private fun twoQueries(): Flow<String> = flow {
        emit("кот")
        delay(600)
        emit("поток")
    }

    /** Сеть: 0,3 с; по «кот» падает. */
    private suspend fun Tracer.network(
        query: String,
    ): List<String> {
        pause(300)
        if (query == "кот") {
            throw IOException("сеть упала")
        }
        return (1..3).map { "$query $it" }
    }

    /** Запрос по [query] — своя дорожка: видно, сколько запросов ушло и какие отменены. */
    private fun Tracer.load(query: String): Flow<Answer> = flow {
        watch()
        log("запрос «$query»")
        emit(Answer(query, network(query)))
    }.flowOn(CoroutineName("поиск $query"))

    private val Answer.line: String
        get() = when {
            error != null -> "«$query»: ошибка — $error"
            fromCache -> "«$query»: из кэша ${items.size}"
            else -> "«$query»: найдено ${items.size}"
        }

    private val SearchState.line: String
        get() = when {
            query.isEmpty() -> "поле пустое"
            loading -> "«$query»: загрузка…"
            error != null -> "«$query»: ошибка"
            else -> "«$query»: ${items.size} на экране"
        }
}
