package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update

// Урок 15: что изучаем. Эту логику проверяют тесты (src/test/.../l15_hot_flows), опыты экрана — в HotFlowsExperiments.kt.

/**
 * Состояние наружу только для чтения: MutableStateFlow
 * внутри, StateFlow снаружи — менять можно лишь через методы.
 */
class CounterModel {
    private val _count = MutableStateFlow(0)
    val count = _count.asStateFlow()

    fun set(value: Int) {
        _count.value = value
    }

    fun increment() {
        _count.update { it + 1 }
    }
}

/**
 * Один источник на всех подписчиков: стартует с первым,
 * засыпает через [stopMs] после ухода последнего.
 */
fun <T> Flow<T>.sharedWhileSubscribed(
    scope: CoroutineScope,
    stopMs: Long,
): SharedFlow<T> = shareIn(
    scope,
    SharingStarted.WhileSubscribed(stopMs),
)

/** Лайки экрана в StateFlow: менять с разных потоков можно только целым шагом. */
class LikesState {
    private val _count = MutableStateFlow(0)
    val count = _count.asStateFlow()

    /** Плохо: прочитать и записать — два шага, между ними соседи успевают записать своё. */
    fun addUnsafe(work: () -> Unit) {
        val read = _count.value
        work()
        _count.value = read + 1
    }

    /** update записывает, только если значение не поменяли, иначе повторяет блок с новым. */
    fun add(work: () -> Unit) {
        _count.update { count ->
            work()
            count + 1
        }
    }
}
