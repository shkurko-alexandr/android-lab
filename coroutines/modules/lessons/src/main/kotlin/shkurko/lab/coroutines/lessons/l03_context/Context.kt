package shkurko.lab.coroutines.lessons.l03_context

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.currentCoroutineContext

// Урок 3: что изучаем. Эту логику проверяют тесты (src/test/.../l03_context), опыты экрана — в ContextExperiments.kt.

/**
 * Свой элемент контекста. Как MDC/trace-id в бэкенде: «прикрепляем» значение к корутине,
 * и оно автоматически доступно во всех её детях — без передачи параметром.
 *
 * Шаблон: класс-элемент + companion object Key.
 */
class RequestId(val value: String) :
    AbstractCoroutineContextElement(Key) {
    companion object Key :
        CoroutineContext.Key<RequestId>

    override fun toString() =
        "RequestId($value)"
}

/** Достать RequestId из контекста текущей корутины (или null). */
suspend fun currentRequestId(): String? =
    currentCoroutineContext()[RequestId]?.value

/** Имя текущей корутины (CoroutineName) или null. */
suspend fun currentName(): String? {
    val context = currentCoroutineContext()
    return context[CoroutineName]?.name
}

/** Человекочитаемый список элементов контекста. fold — обход всех элементов. */
fun CoroutineContext.describe(): List<String> =
    fold(emptyList()) { acc, element ->
        acc + element.toString()
    }

/** Обычный ThreadLocal — привязан к ПОТОКУ, а корутина может менять потоки. */
val currentUser = ThreadLocal<String?>()
