package shkurko.lab.coroutines.experiments.l18_search

import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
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
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 18: опыты для экрана. Что изучаем — в Search.kt.

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
val searchExperiments = ExperimentTopic(
    number = 18,
    title = "Мини-фича «поиск»",
    summary = "Поиск по мере набора целиком: debounce и flatMapLatest против лишних запросов, UiState через " +
        "combine, сначала кэш — потом сеть, ошибка сети не ломает поиск.",
) {
    with(tracer) {
        val cache = mutableMapOf<String, List<String>>()

        listOf(
            Experiment(
                id = "fast-typing",
                title = "Быстрый набор",
                description = "Сравним, сколько запросов уйдёт, пока человек набирает «поток» (пункты 1 и 2). " +
                    "Буква — раз в 0.1s, запрос идёт 0.3s, его дорожка названа текстом запроса. `экран` " +
                    "показывает ответ.\n" +
                    "Предскажи: сколько запросов начнётся без `debounce` и сколько с ним? Чей ответ дойдёт до экрана?",
                timeline = Timeline(TimelineMode.COMPARE),
                steps = listOf(
                    ExperimentStep("Без debounce") {
                        scope.launch(name("экран")) {
                            watch()
                            suspended("collect") {
                                typing("поток")
                                    .flatMapLatest { load(it) }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                    ExperimentStep("С debounce") {
                        scope.launch(name("экран")) {
                            watch()
                            suspended("collect") {
                                typing("поток")
                                    .debounce(300)
                                    .flatMapLatest { load(it) }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "search-state",
                title = "Что видит экран",
                description = "Проверим, что видит экран, если ввод и ответы собраны в одно состояние (пункт 3). " +
                    "`ввод` — человек печатает «поток» в поле, `экран` рисует состояние из `combine` ввода и " +
                    "ответов, `поток` — запрос после паузы в наборе. Поиск — с двух букв.\n" +
                    "Предскажи: в каких строках экран покажет «загрузка…»?",
            ) {
                val input = MutableStateFlow("")
                scope.launch(name("ввод")) {
                    watch()
                    typing("поток").collect { input.value = it }
                }
                scope.launch(name("экран")) {
                    watch()
                    suspended("collect") {
                        val answers = input
                            .debounce(300)
                            .flatMapLatest { load(it) }
                        searchState(input, answers)
                            .onEach { log(it.line) }
                            .first { it.items.isNotEmpty() }
                    }
                }
            },

            Experiment(
                id = "cache-first",
                title = "Сначала кэш",
                description = "Поиск «поток» через cachedSearch. «Первый раз»: кэш пуст — экран ждёт сеть 0.3s. " +
                    "«Второй раз»: результат из кэша сразу, свежий из сети — следом. Так работает " +
                    "offline-first: экран не пустой, даже пока сеть думает или её нет.",
                timeline = Timeline(TimelineMode.COMPARE),
                steps = listOf(
                    ExperimentStep("Первый раз") {
                        cache.clear()
                        scope.launch(name("экран")) {
                            watch()
                            suspended("collect") {
                                cachedSearch("поток", cache) {
                                    network(it)
                                }.collect { log(it.line) }
                            }
                        }
                    },
                    ExperimentStep("Второй раз") {
                        scope.launch(name("экран")) {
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
                description = "Проверим, переживёт ли поиск ошибку одного запроса (пункт 4). Человек ищет «кот», " +
                    "и на этом запросе сеть падает. Через 1s он ищет «поток». Дорожка запроса названа его " +
                    "текстом, `экран` показывает ответы.\n" +
                    "Предскажи: найдётся ли «поток», когда `catch` стоит снаружи и когда внутри?",
                steps = listOf(
                    ExperimentStep("catch снаружи") {
                        scope.launch(name("экран")) {
                            watch()
                            suspended("collect") {
                                twoQueries()
                                    .flatMapLatest { load(it) }
                                    .catch { log("💥 поиск закончен") }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                    ExperimentStep("catch внутри") {
                        scope.launch(name("экран")) {
                            watch()
                            suspended("collect") {
                                twoQueries()
                                    .flatMapLatest { q ->
                                        load(q).catch {
                                            emit(Answer(q, error = "сеть"))
                                        }
                                    }
                                    .collect { log(it.line) }
                            }
                        }
                    },
                ),
            ),
        )
    }
}

/** «Пользователь печатает» [word] по букве раз в 0.1s. */
private fun typing(word: String): Flow<String> = flow {
    for (i in 1..word.length) {
        delay(100)
        emit(word.take(i))
    }
    // человек дописал слово и ждёт ответа: поле ещё открыто
    delay(500)
}

/** Два запроса: «кот», через 1s — «поток»; к тому времени «кот» уже упал. */
private fun twoQueries(): Flow<String> = flow {
    emit("кот")
    delay(1000)
    emit("поток")
}

/** Сеть: 0.3s; по «кот» падает. */
private suspend fun Tracer.network(
    query: String,
): List<String> {
    pause(300)
    if (query == "кот") {
        throw IOException("сеть упала")
    }
    return (1..3).map { "$query $it" }
}

/** Запрос по [query] — своя дорожка с его текстом: видно, сколько запросов ушло и какие отменены. */
private fun Tracer.load(query: String): Flow<Answer> = flow {
    watch()
    log("запрос «$query»")
    emit(Answer(query, network(query)))
}.flowOn(name(query))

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
        items.isEmpty() && error == null -> "«$query»: пусто"
        error != null -> "«$query»: ошибка"
        else -> "«$query»: ${items.size} на экране"
    }
