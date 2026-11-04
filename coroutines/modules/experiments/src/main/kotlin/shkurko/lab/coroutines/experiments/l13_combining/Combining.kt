package shkurko.lab.coroutines.experiments.l13_combining

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

// Урок 13: что изучаем. Эту логику проверяют тесты (src/test/.../l13_combining), опыты экрана — в CombiningExperiments.kt.

/**
 * Результаты поиска по мере ввода: новый запрос отменяет
 * поиск по старому — показываем ответ только на последний.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun results(
    queries: Flow<String>,
    search: (String) -> Flow<String>,
): Flow<String> = queries.flatMapLatest(search)

/**
 * Состояние экрана из двух источников: каждое изменение
 * любого из них даёт новую строку с последними значениями обоих.
 */
fun uiState(
    user: Flow<String>,
    cart: Flow<Int>,
): Flow<String> =
    combine(user, cart) { name, items ->
        "$name: в корзине $items"
    }
