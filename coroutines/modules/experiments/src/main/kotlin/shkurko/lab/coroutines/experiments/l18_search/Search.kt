package shkurko.lab.coroutines.experiments.l18_search

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

// Урок 18: что изучаем. Эту логику проверяют тесты (src/test/.../l18_search), опыты экрана — в SearchExperiments.kt.

/** Ответ на запрос [query]: найденное или ошибка; [fromCache] — показали из кэша, сеть ещё идёт. */
data class Answer(
    val query: String,
    val items: List<String> = emptyList(),
    val fromCache: Boolean = false,
    val error: String? = null,
)

/** Состояние экрана поиска — одно на экран: его рисуют, а не набор разрозненных полей. */
data class SearchState(
    val query: String,
    val loading: Boolean,
    val items: List<String>,
    val error: String?,
)

/**
 * Поиск по мере набора: ждём паузу в наборе, короткие и повторные запросы отбрасываем, новый ввод
 * отменяет запрос по старому ([flatMapLatest]).
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class) // debounce и flatMapLatest — ещё не стабильные
fun Flow<String>.searchAs(
    load: (String) -> Flow<Answer>,
): Flow<Answer> =
    debounce(300)
        .filter { it.length >= 2 }
        .distinctUntilChanged()
        .flatMapLatest(load)

/** Ошибка одного запроса — ответ с ошибкой, а не конец всего поиска: catch внутри flatMapLatest. */
fun Flow<Answer>.orError(
    query: String,
): Flow<Answer> =
    catch {
        emit(Answer(query, error = it.message))
    }

/** Сначала кэш, потом сеть: экран не пустой, пока идёт запрос; свежий ответ кладём в кэш. */
fun cachedSearch(
    query: String,
    cache: MutableMap<String, List<String>>,
    network: suspend (String) -> List<String>,
): Flow<Answer> =
    flow {
        cache[query]?.let {
            emit(Answer(query, it, true))
        }
        val fresh = network(query)
        cache[query] = fresh
        emit(Answer(query, fresh))
    }

/** UiState из ввода и ответов: combine даёт новое состояние на каждое изменение любого из них. */
fun searchState(
    queries: Flow<String>,
    answers: Flow<Answer>,
): Flow<SearchState> =
    combine(
        queries,
        answers.map<Answer, Answer?> { it }
            .onStart { emit(null) },
    ) { query, answer ->
        SearchState(
            query = query,
            loading = query.length >= 2 &&
                answer?.query != query,
            items = answer?.items.orEmpty(),
            error = answer?.error,
        )
    }
